package com.example.core.util

import com.example.core.model.PostComment
import java.util.Locale

data class PostMeta(
    val isPinned: Boolean = false,
    val taggedUsernames: List<String> = emptyList(),
    val pinnedCommentIds: Set<String> = emptySet(),
    val cleanDescription: String = ""
)

data class ParsedComment(
    val parentCommentId: String? = null,
    val displayText: String = ""
)

data class CommentThread(
    val root: PostComment,
    val rootParsed: ParsedComment,
    val isPinned: Boolean,
    val replies: List<Pair<PostComment, ParsedComment>>
)

object PostMetaUtils {
    const val MAX_DESCRIPTION_LENGTH = 1000
    const val MAX_COMMENT_LENGTH = 500
    const val MAX_TAGGED_USERS = 10

    private val TURKISH_LOCALE = Locale.forLanguageTag("tr-TR")
    private val META_BLOCK_REGEX = Regex("""\s*\[\[meta:([^\]\n]*)]]\s*$""")
    private val REPLY_PREFIX_REGEX = Regex("""^\[\[reply:([A-Za-z0-9_-]{1,128})]]\s*""")

    fun parsePostMeta(rawDescription: String): PostMeta {
        if (rawDescription.isEmpty()) return PostMeta()
        val match = META_BLOCK_REGEX.find(rawDescription)
            ?: return PostMeta(cleanDescription = rawDescription)

        val cleanDesc = rawDescription.substring(0, match.range.first).trimEnd()
        val payload = match.groupValues[1]
        var isPinned = false
        val tagged = mutableListOf<String>()
        val pinnedComments = mutableSetOf<String>()

        payload.split('|').forEach { segment ->
            val key = segment.substringBefore('=', "").trim()
            val value = segment.substringAfter('=', "").trim()
            when (key) {
                "p" -> isPinned = value == "1" || value.equals("true", ignoreCase = true)
                "t" -> {
                    value.split(',')
                        .map { normalizeHandle(it) }
                        .filter { it.isNotEmpty() }
                        .forEach { if (it !in tagged) tagged.add(it) }
                }
                "pc" -> {
                    value.split(',')
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .forEach { pinnedComments.add(it) }
                }
            }
        }
        return PostMeta(
            isPinned = isPinned,
            taggedUsernames = tagged.take(MAX_TAGGED_USERS),
            pinnedCommentIds = pinnedComments,
            cleanDescription = cleanDesc
        )
    }

    fun cleanDescription(rawDescription: String): String =
        parsePostMeta(rawDescription).cleanDescription

    fun encodePostDescription(
        cleanDescription: String,
        isPinned: Boolean,
        taggedUsernames: List<String>,
        pinnedCommentIds: Set<String>
    ): String {
        val cleanText = META_BLOCK_REGEX.replace(cleanDescription, "").trimEnd()
        val cleanTags = taggedUsernames
            .map { normalizeHandle(it) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_TAGGED_USERS)
        val cleanPinnedComments = pinnedCommentIds
            .map { it.trim().filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' } }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(5)

        val parts = mutableListOf<String>()
        if (isPinned) parts.add("p=1")
        if (cleanTags.isNotEmpty()) parts.add("t=${cleanTags.joinToString(",")}")
        if (cleanPinnedComments.isNotEmpty()) parts.add("pc=${cleanPinnedComments.joinToString(",")}")

        if (parts.isEmpty()) return cleanText.take(MAX_DESCRIPTION_LENGTH)
        val suffix = "\n[[meta:${parts.joinToString("|")}]]"
        val maxBodyLen = (MAX_DESCRIPTION_LENGTH - suffix.length).coerceAtLeast(0)
        return cleanText.take(maxBodyLen) + suffix
    }

    fun resolveAllTaggedHandles(
        meta: PostMeta,
        title: String,
        cleanDescription: String
    ): List<String> {
        val inline = MentionAndPresenceUtils.extractMentionUsernames("$title $cleanDescription")
        return (meta.taggedUsernames + inline)
            .map { normalizeHandle(it) }
            .filter { it.isNotEmpty() && it != "herkes" && it != "everyone" }
            .distinct()
            .take(MAX_TAGGED_USERS)
    }

    fun parseCommentText(rawText: String): ParsedComment {
        if (rawText.isEmpty()) return ParsedComment()
        val match = REPLY_PREFIX_REGEX.find(rawText)
            ?: return ParsedComment(parentCommentId = null, displayText = rawText)
        val parentId = match.groupValues[1].trim().ifBlank { null }
        val display = rawText.substring(match.range.last + 1)
        return ParsedComment(parentCommentId = parentId, displayText = display)
    }

    fun encodeReplyComment(parentCommentId: String, rawText: String): String {
        val safeParentId = parentCommentId.trim().filter { it.isLetterOrDigit() || it == '_' || it == '-' }
        val cleanText = rawText.trim()
        if (safeParentId.isEmpty()) return cleanText.take(MAX_COMMENT_LENGTH)
        val prefix = "[[reply:$safeParentId]]"
        val maxTextLen = (MAX_COMMENT_LENGTH - prefix.length).coerceAtLeast(1)
        return prefix + cleanText.take(maxTextLen)
    }

    fun groupCommentsIntoThreads(
        comments: List<PostComment>,
        pinnedCommentIds: Set<String>
    ): List<CommentThread> {
        if (comments.isEmpty()) return emptyList()
        val sortedByTime = comments.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        val existingIds = sortedByTime.map { it.id }.toSet()
        val parsedById = sortedByTime.associate { it.id to parseCommentText(it.text) }

        val roots = mutableListOf<PostComment>()
        val repliesByParent = mutableMapOf<String, MutableList<Pair<PostComment, ParsedComment>>>()

        sortedByTime.forEach { comment ->
            val parsed = parsedById[comment.id] ?: ParsedComment(displayText = comment.text)
            val parentId = parsed.parentCommentId
            if (parentId != null && parentId != comment.id && parentId in existingIds) {
                // Flatten nested replies under the root parent if someone replied to a reply
                val parentParsed = parsedById[parentId]
                val resolvedRootId = parentParsed?.parentCommentId?.takeIf { it in existingIds } ?: parentId
                repliesByParent.getOrPut(resolvedRootId) { mutableListOf() }.add(comment to parsed)
            } else {
                roots.add(comment)
            }
        }

        val threads = roots.map { root ->
            val rootParsed = parsedById[root.id] ?: ParsedComment(displayText = root.text)
            val isPinned = root.id in pinnedCommentIds
            CommentThread(
                root = root,
                rootParsed = rootParsed,
                isPinned = isPinned,
                replies = repliesByParent[root.id].orEmpty()
            )
        }

        return threads.sortedWith(
            compareByDescending<CommentThread> { it.isPinned }
                .thenBy { it.root.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        )
    }

    private fun normalizeHandle(raw: String): String =
        raw.trim().removePrefix("@").lowercase(TURKISH_LOCALE)
            .filter { it.isLetterOrDigit() || it == '_' || it == '.' }
            .take(32)
}
