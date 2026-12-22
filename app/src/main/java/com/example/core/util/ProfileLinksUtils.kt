package com.example.core.util

import java.util.Locale

data class ProfileLinkItem(
    val id: String = "lnk_${System.nanoTime()}",
    val label: String,
    val url: String
)

enum class ProfileLinkPlatform(val defaultLabel: String, val accentHex: Long) {
    INSTAGRAM("Instagram", 0xFFE1306C),
    YOUTUBE("YouTube", 0xFFFF0033),
    TIKTOK("TikTok", 0xFF00F2EA),
    X("X / Twitter", 0xFF0F172A),
    GITHUB("GitHub", 0xFF334155),
    LINKEDIN("LinkedIn", 0xFF0A66C2),
    TELEGRAM("Telegram", 0xFF229ED9),
    WHATSAPP("WhatsApp", 0xFF25D366),
    DISCORD("Discord", 0xFF5865F2),
    SPOTIFY("Spotify", 0xFF1DB954),
    WEBSITE("Web Sitesi", 0xFF2563EB)
}

object ProfileLinksUtils {
    /** Matches deployed firestore.rules max length for users.website & public_profiles.website */
    const val MAX_SERIALIZED_LENGTH = 200
    const val MAX_LINKS_COUNT = 6

    private val TURKISH_LOCALE = Locale.forLanguageTag("tr-TR")

    fun normalizeOpenUrl(raw: String): String? {
        val clean = raw.trim().replace("|", "").replace("\n", "").replace("\r", "")
        if (clean.isEmpty() || clean.any { it.isWhitespace() }) return null
        val withScheme = when {
            clean.startsWith("https://", ignoreCase = true) -> clean
            clean.startsWith("http://", ignoreCase = true) -> clean
            else -> "https://$clean"
        }
        val host = withScheme.substringAfter("://")
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
        if (host.isBlank() || !host.contains('.') || host.startsWith('.') || host.endsWith('.')) {
            return null
        }
        return withScheme
    }

    fun compactUrlForStorage(raw: String): String? {
        val normalized = normalizeOpenUrl(raw) ?: return null
        return normalized
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("HTTPS://")
            .removePrefix("HTTP://")
            .trimEnd('/')
    }

    fun detectPlatform(url: String): ProfileLinkPlatform {
        val host = formatHostOnly(url).lowercase(Locale.ROOT)
        return when {
            "instagram.com" in host || host == "instagr.am" -> ProfileLinkPlatform.INSTAGRAM
            "youtube.com" in host || host == "youtu.be" -> ProfileLinkPlatform.YOUTUBE
            "tiktok.com" in host -> ProfileLinkPlatform.TIKTOK
            host == "x.com" || host.endsWith(".x.com") || "twitter.com" in host -> ProfileLinkPlatform.X
            "github.com" in host -> ProfileLinkPlatform.GITHUB
            "linkedin.com" in host -> ProfileLinkPlatform.LINKEDIN
            host == "t.me" || "telegram.me" in host || "telegram.org" in host -> ProfileLinkPlatform.TELEGRAM
            "wa.me" in host || "whatsapp.com" in host -> ProfileLinkPlatform.WHATSAPP
            "discord.gg" in host || "discord.com" in host -> ProfileLinkPlatform.DISCORD
            "spotify.com" in host -> ProfileLinkPlatform.SPOTIFY
            else -> ProfileLinkPlatform.WEBSITE
        }
    }

    fun formatHostOnly(rawUrl: String): String {
        val withoutScheme = rawUrl.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("HTTPS://")
            .removePrefix("HTTP://")
            .removePrefix("www.")
        return withoutScheme
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
    }

    fun formatDisplayUrl(rawUrl: String): String {
        return rawUrl.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("HTTPS://")
            .removePrefix("HTTP://")
            .removePrefix("www.")
            .trimEnd('/')
    }

    fun displayTitleFor(item: ProfileLinkItem): String {
        val custom = item.label.trim()
        if (custom.isNotEmpty()) return custom
        val platform = detectPlatform(item.url)
        return if (platform != ProfileLinkPlatform.WEBSITE) {
            platform.defaultLabel
        } else {
            formatHostOnly(item.url).ifBlank { platform.defaultLabel }
        }
    }

    fun parseLinks(rawSerialized: String): List<ProfileLinkItem> {
        if (rawSerialized.isBlank()) return emptyList()
        return rawSerialized
            .split('\n')
            .mapIndexedNotNull { idx, rawLine ->
                val line = rawLine.trim()
                if (line.isEmpty()) return@mapIndexedNotNull null
                val parts = line.split('|', limit = 2)
                val rawLabel = if (parts.size == 2) parts[0].trim() else ""
                val rawUrl = if (parts.size == 2) parts[1].trim() else parts[0].trim()
                val normalizedUrl = normalizeOpenUrl(rawUrl) ?: return@mapIndexedNotNull null
                ProfileLinkItem(
                    id = "lnk_${idx}_${normalizedUrl.hashCode()}",
                    label = rawLabel.take(24),
                    url = normalizedUrl
                )
            }
            .distinctBy { it.url.lowercase(TURKISH_LOCALE) }
            .take(MAX_LINKS_COUNT)
    }

    fun serializeLinks(items: List<ProfileLinkItem>): String {
        val lines = mutableListOf<String>()
        var totalLen = 0
        for (item in items.take(MAX_LINKS_COUNT)) {
            val compactUrl = compactUrlForStorage(item.url) ?: continue
            val cleanLabel = item.label
                .trim()
                .replace("|", "")
                .replace("\n", " ")
                .replace("\r", " ")
                .take(24)
            val entry = if (cleanLabel.isNotEmpty()) "$cleanLabel|$compactUrl" else compactUrl
            val needed = if (lines.isEmpty()) entry.length else entry.length + 1
            if (totalLen + needed > MAX_SERIALIZED_LENGTH) {
                // Fallback without label if URL alone fits
                val fallbackNeeded = if (lines.isEmpty()) compactUrl.length else compactUrl.length + 1
                if (totalLen + fallbackNeeded <= MAX_SERIALIZED_LENGTH) {
                    lines.add(compactUrl)
                    totalLen += fallbackNeeded
                }
                break
            }
            lines.add(entry)
            totalLen += needed
        }
        return lines.joinToString("\n")
    }

    fun estimatedSerializedLength(items: List<ProfileLinkItem>): Int =
        serializeLinks(items).length
}
