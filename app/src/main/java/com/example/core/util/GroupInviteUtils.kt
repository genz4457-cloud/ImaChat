package com.example.core.util

import java.security.SecureRandom

object GroupInviteUtils {
    const val INVITE_WEB_HOST = "imachat.app"
    const val INVITE_WEB_PREFIX = "https://imachat.app/join/"
    const val INVITE_SCHEME_PREFIX = "imachat://join/"

    private val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789".toCharArray()
    private val CODE_REGEX = Regex("^[A-Za-z0-9_-]{8,32}$")
    private val URL_EXTRACT_REGEX = Regex(
        """(?:https?://imachat\.app/join/|imachat://join/)([A-Za-z0-9_-]{8,32})(?:[/?#][^\s]*)?""",
        RegexOption.IGNORE_CASE
    )
    private val SECURE_RANDOM = SecureRandom()

    fun generateInviteCode(length: Int = 12): String {
        val safeLen = length.coerceIn(8, 32)
        return buildString(safeLen) {
            repeat(safeLen) {
                append(CODE_ALPHABET[SECURE_RANDOM.nextInt(CODE_ALPHABET.size)])
            }
        }
    }

    fun buildInviteUrl(inviteCode: String): String {
        val clean = inviteCode.trim()
        return if (clean.isEmpty()) "" else "$INVITE_WEB_PREFIX$clean"
    }

    fun buildDeepLinkUrl(inviteCode: String): String {
        val clean = inviteCode.trim()
        return if (clean.isEmpty()) "" else "$INVITE_SCHEME_PREFIX$clean"
    }

    fun extractInviteCode(rawInput: String?): String? {
        val trimmed = rawInput?.trim()?.trimEnd('.', ',', '!', '?', ';', ')').orEmpty()
        if (trimmed.isEmpty()) return null

        URL_EXTRACT_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.let { matched ->
            if (CODE_REGEX.matches(matched)) return matched
        }

        val cleanedPath = trimmed
            .substringBefore('?')
            .substringBefore('#')
            .trimEnd('/')
            .substringAfterLast('/')
            .trim()

        return cleanedPath.takeIf { CODE_REGEX.matches(it) }
    }

    fun extractInviteLinksFromText(text: String?): List<Pair<String, String>> {
        if (text.isNullOrBlank()) return emptyList()
        return URL_EXTRACT_REGEX.findAll(text)
            .mapNotNull { match ->
                val fullUrl = match.value.trimEnd('.', ',', '!', '?', ';', ')')
                val code = match.groupValues.getOrNull(1)?.takeIf { CODE_REGEX.matches(it) }
                if (code != null) fullUrl to code else null
            }
            .distinctBy { it.second }
            .toList()
    }
}
