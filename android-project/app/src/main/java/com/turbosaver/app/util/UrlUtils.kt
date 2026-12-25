package com.turbosaver.app.util

import java.net.URI
import java.util.regex.Pattern

object UrlUtils {
    private val URL_PATTERN = Pattern.compile(
        "https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+",
        Pattern.CASE_INSENSITIVE
    )

    private val DIRECT_MEDIA_EXTENSIONS = setOf(
        "mp4", "mkv", "webm", "mov", "avi", "m4v",
        "mp3", "m4a", "aac", "ogg", "flac", "wav", "opus",
        "jpg", "jpeg", "png", "webp", "gif", "bmp", "svg",
        "pdf", "zip"
    )

    fun extractFirstUrl(rawText: String?): String? {
        if (rawText.isNullOrBlank()) return null
        val matcher = URL_PATTERN.matcher(rawText.trim())
        return if (matcher.find()) {
            matcher.group().trimEnd('.', ',', ')', ']', ';', '"', '\'')
        } else {
            null
        }
    }

    fun isValidHttpUrl(input: String): Boolean {
        val candidate = input.trim()
        return try {
            val uri = URI(candidate)
            val scheme = uri.scheme?.lowercase()
            (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun detectPlatformLabel(url: String): String {
        val host = try {
            URI(url).host?.lowercase().orEmpty()
        } catch (_: Exception) {
            ""
        }
        return when {
            host.contains("youtu") -> if (url.contains("/shorts/", ignoreCase = true)) "YouTube Shorts" else "YouTube"
            host.contains("instagram") -> if (url.contains("/reel/", ignoreCase = true)) "Instagram Reels" else "Instagram"
            host.contains("facebook") || host.contains("fb.watch") -> "Facebook"
            host.contains("twitter.com") || host.contains("x.com") -> "X (Twitter)"
            host.contains("reddit") || host.contains("redd.it") -> "Reddit"
            host.contains("pinterest") || host.contains("pin.it") -> "Pinterest"
            host.contains("tiktok") -> "TikTok"
            host.contains("vimeo") -> "Vimeo"
            isDirectMediaUrl(url) -> "Direct Link"
            else -> host.removePrefix("www.").ifBlank { "Web Link" }
        }
    }

    fun isDirectMediaUrl(url: String): Boolean {
        return try {
            val path = URI(url).path?.lowercase().orEmpty()
            val ext = path.substringAfterLast('.', missingDelimiterValue = "")
            ext in DIRECT_MEDIA_EXTENSIONS
        } catch (_: Exception) {
            false
        }
    }

    fun guessExtension(url: String, fallback: String = "mp4"): String {
        return try {
            val path = URI(url).path?.lowercase().orEmpty()
            val ext = path.substringAfterLast('.', missingDelimiterValue = "")
            if (ext in DIRECT_MEDIA_EXTENSIONS) ext else fallback
        } catch (_: Exception) {
            fallback
        }
    }

    fun sanitizeFileName(name: String, maxLength: Int = 96): String {
        val cleaned = name
            .replace(Regex("[\\\\/:*?\"<>|\\x00-\\x1F]"), "_")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('.')
        return cleaned.ifBlank { "turbo_saver_media" }.take(maxLength)
    }
}
