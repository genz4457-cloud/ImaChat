package com.example.core.util

object PostShareLinkUtils {
    const val POST_WEB_HOST = "imachat.app"
    const val POST_WEB_PREFIX = "https://imachat.app/post/"
    const val POST_SCHEME_PREFIX = "imachat://post/"

    private val POST_ID_REGEX = Regex("^[A-Za-z0-9_-]{1,128}$")
    private val URL_EXTRACT_REGEX = Regex(
        """(?:https?://imachat\.app/post/|imachat://post/)([A-Za-z0-9_-]{1,128})(?:[/?#][^\s]*)?""",
        RegexOption.IGNORE_CASE
    )

    fun buildPostUrl(postId: String): String {
        val clean = postId.trim()
        return if (clean.isEmpty() || !POST_ID_REGEX.matches(clean)) "" else "$POST_WEB_PREFIX$clean"
    }

    fun buildDeepLinkUrl(postId: String): String {
        val clean = postId.trim()
        return if (clean.isEmpty() || !POST_ID_REGEX.matches(clean)) "" else "$POST_SCHEME_PREFIX$clean"
    }

    fun extractPostId(rawInput: String?): String? {
        val trimmed = rawInput?.trim()?.trimEnd('.', ',', '!', '?', ';', ')').orEmpty()
        if (trimmed.isEmpty()) return null
        URL_EXTRACT_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.let { matched ->
            if (POST_ID_REGEX.matches(matched)) return matched
        }
        return null
    }

    fun extractPostLinksFromText(text: String?): List<Pair<String, String>> {
        if (text.isNullOrBlank()) return emptyList()
        return URL_EXTRACT_REGEX.findAll(text)
            .mapNotNull { match ->
                val fullUrl = match.value.trimEnd('.', ',', '!', '?', ';', ')')
                val id = match.groupValues.getOrNull(1)?.takeIf { POST_ID_REGEX.matches(it) }
                if (id != null) fullUrl to id else null
            }
            .distinctBy { it.second }
            .toList()
    }
}
