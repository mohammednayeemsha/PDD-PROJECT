package com.example.supabase

import com.example.BuildConfig
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object SupabaseConfig {
    val url: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = url.startsWith("https://") &&
            !url.contains("your-project-ref", ignoreCase = true) &&
            anonKey.length >= 20 &&
            !anonKey.contains("YOUR_SUPABASE_ANON_KEY", ignoreCase = true)
}

object InputValidators {
    private val PRIVATE_HOST_REGEXES = listOf(
        Regex("^localhost$", RegexOption.IGNORE_CASE),
        Regex("\\.local$", RegexOption.IGNORE_CASE),
        Regex("\\.internal$", RegexOption.IGNORE_CASE),
        Regex("^127\\."),
        Regex("^10\\."),
        Regex("^0\\."),
        Regex("^169\\.254\\."),
        Regex("^192\\.168\\."),
        Regex("^172\\.(1[6-9]|2\\d|3[01])\\."),
        Regex("^\\[?::1]?$"),
        Regex("^\\[?fe80:", RegexOption.IGNORE_CASE)
    )

    fun validatePublicHttpUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return Result.failure(IllegalArgumentException("Please enter an article URL."))
        val normalized = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return try {
            val uri = URI(normalized)
            val scheme = uri.scheme?.lowercase()
            if (scheme != "http" && scheme != "https") {
                return Result.failure(IllegalArgumentException("Only HTTP and HTTPS article URLs are supported."))
            }
            val host = uri.host?.lowercase()
                ?: return Result.failure(IllegalArgumentException("URL must include a valid domain name."))
            if (!host.contains(".")) {
                return Result.failure(IllegalArgumentException("URL must include a public domain name."))
            }
            if (PRIVATE_HOST_REGEXES.any { it.containsMatchIn(host) }) {
                return Result.failure(IllegalArgumentException("Local, private, or metadata network URLs are blocked for security."))
            }
            Result.success(normalized)
        } catch (_: Exception) {
            Result.failure(IllegalArgumentException("Invalid article URL format."))
        }
    }

    fun validateNewsText(text: String): String? {
        val trimmed = text.trim()
        return when {
            trimmed.length < 15 -> "Please enter at least 15 characters of news text to analyze."
            trimmed.length > 6000 -> "News text exceeds the 6,000 character request limit."
            else -> null
        }
    }

    fun parseIsoTimestampMillis(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(iso)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return null
    }
}
