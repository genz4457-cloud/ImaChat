package com.example.core.util

import com.example.core.model.PublicProfile
import com.example.core.model.StatusOverlayItem
import java.util.Locale

data class MentionQuery(
    val startIndex: Int,
    val query: String
)

object MentionAndPresenceUtils {
    /** Consider a user actively in the app if onlineNow == true and lastSeen updated within 3 minutes. */
    const val ACTIVE_PRESENCE_WINDOW_MS = 3L * 60L * 1000L

    private const val MAX_FUTURE_SKEW_MS = 60L * 1000L
    private val TURKISH_LOCALE = Locale.forLanguageTag("tr-TR")
    private val MENTION_REGEX = Regex("""(?<![\p{L}\p{N}_.])@([\p{L}\p{N}_.]{1,32})""")

    fun isProfileActiveNow(
        profile: PublicProfile?,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (profile == null || profile.accountFrozen || !profile.onlineNow) return false
        val lastSeenMs = profile.lastSeen?.toDate()?.time ?: return false
        val ageMs = nowMs - lastSeenMs
        return ageMs in -MAX_FUTURE_SKEW_MS..ACTIVE_PRESENCE_WINDOW_MS
    }

    fun normalizeUsername(raw: String): String =
        raw.trim().removePrefix("@").lowercase(TURKISH_LOCALE)

    fun extractMentionUsernames(text: String): Set<String> {
        if (text.isBlank() || !text.contains('@')) return emptySet()
        return MENTION_REGEX.findAll(text)
            .map { match -> normalizeUsername(match.groupValues[1]) }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    fun containsMentionOfUser(text: String, username: String): Boolean {
        val target = normalizeUsername(username)
        if (target.isEmpty() || !text.contains('@')) return false
        return target in extractMentionUsernames(text)
    }

    fun containsEveryoneMention(text: String): Boolean {
        if (!text.contains('@')) return false
        val mentions = extractMentionUsernames(text)
        return "herkes" in mentions || "everyone" in mentions
    }

    fun findActiveMentionQuery(text: String): MentionQuery? {
        val atIndex = text.lastIndexOf('@')
        if (atIndex < 0) return null
        if (atIndex > 0 && !text[atIndex - 1].isWhitespace()) return null
        val fragment = text.substring(atIndex + 1)
        if (fragment.any { it.isWhitespace() }) return null
        if (fragment.length > 32) return null
        return MentionQuery(startIndex = atIndex, query = fragment)
    }

    fun applyMentionSuggestion(
        text: String,
        query: MentionQuery,
        insertHandle: String
    ): String {
        val prefix = text.substring(0, query.startIndex.coerceIn(0, text.length))
        val cleanHandle = insertHandle.trim().removePrefix("@")
        return "$prefix@$cleanHandle "
    }

    fun resolveTaggedProfilesFromStatus(
        explicitTaggedUids: Set<String>,
        textContent: String,
        overlays: List<StatusOverlayItem>,
        authorUid: String,
        candidates: List<PublicProfile>
    ): List<PublicProfile> {
        val mentionedUsernames = mutableSetOf<String>()
        mentionedUsernames.addAll(extractMentionUsernames(textContent))
        overlays.forEach { item ->
            if (item.kind == "TEXT" || item.kind == "MENTION") {
                mentionedUsernames.addAll(extractMentionUsernames(item.text))
            }
        }
        return candidates
            .asSequence()
            .filter { it.uid.isNotBlank() && it.uid != authorUid && !it.accountFrozen }
            .filter { profile ->
                profile.uid in explicitTaggedUids ||
                    normalizeUsername(profile.username) in mentionedUsernames
            }
            .distinctBy { it.uid }
            .toList()
    }
}
