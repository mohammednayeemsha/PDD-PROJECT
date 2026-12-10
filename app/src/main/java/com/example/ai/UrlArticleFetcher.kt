package com.example.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.util.concurrent.TimeUnit

data class FetchedArticle(
    val normalizedUrl: String,
    val domain: String,
    val title: String,
    val extractedText: String
)

class UrlArticleFetcher(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    suspend fun fetchArticle(rawUrl: String): Result<FetchedArticle> = withContext(Dispatchers.IO) {
        try {
            val trimmed = rawUrl.trim()
            val normalized = if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) trimmed else "https://$trimmed"

            val uri = URI(normalized)
            val scheme = uri.scheme?.lowercase()
            if (scheme != "http" && scheme != "https") {
                return@withContext Result.failure(IllegalArgumentException("Only HTTP and HTTPS article URLs are supported."))
            }
            val host = uri.host?.takeIf { it.isNotBlank() && it.contains(".") }
                ?: return@withContext Result.failure(IllegalArgumentException("Please enter a valid article URL with a domain name."))

            val request = Request.Builder()
                .url(normalized)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0 Mobile Safari/537.36"
                )
                .header("Accept", "text/html,application/xhtml+xml,text/plain")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Could not load article (HTTP ${response.code}). You can copy and paste the article text instead.")
                    )
                }
                val bodyStr = response.body?.string().orEmpty()
                if (bodyStr.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("The URL returned empty content."))
                }

                val cappedHtml = if (bodyStr.length > 250_000) bodyStr.substring(0, 250_000) else bodyStr
                val title = extractTitle(cappedHtml).ifBlank { host }
                val metaDesc = extractMetaDescription(cappedHtml)
                val bodyText = stripHtmlToText(cappedHtml)
                val combined = buildString {
                    if (title.isNotBlank()) appendLine("Title: $title")
                    if (metaDesc.isNotBlank()) appendLine("Summary: $metaDesc")
                    append(bodyText)
                }.trim().take(6000)

                if (combined.length < 30) {
                    return@withContext Result.failure(
                        IllegalStateException("Article text could not be extracted from this page (it may require JavaScript or a paywall). Paste the text into News Text Analyzer.")
                    )
                }

                Result.success(
                    FetchedArticle(
                        normalizedUrl = normalized,
                        domain = host.removePrefix("www."),
                        title = title.take(180),
                        extractedText = combined
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    e.localizedMessage ?: "Failed to fetch URL content. Check the address and your internet connection."
                )
            )
        }
    }

    private fun extractTitle(html: String): String {
        val ogMatch = Regex(
            """<meta[^>]+property=["']og:title["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        ).find(html)?.groupValues?.getOrNull(1)
        if (!ogMatch.isNullOrBlank()) return decodeHtmlEntities(ogMatch).trim()

        val titleMatch = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.getOrNull(1)
        return decodeHtmlEntities(titleMatch.orEmpty()).replace(Regex("\\s+"), " ").trim()
    }

    private fun extractMetaDescription(html: String): String {
        val descMatch = Regex(
            """<meta[^>]+name=["']description["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        ).find(html)?.groupValues?.getOrNull(1)
        return decodeHtmlEntities(descMatch.orEmpty()).replace(Regex("\\s+"), " ").trim()
    }

    private fun stripHtmlToText(html: String): String {
        var text = html
        text = text.replace(Regex("""<script\b[^>]*>.*?</script>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
        text = text.replace(Regex("""<style\b[^>]*>.*?</style>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
        text = text.replace(Regex("""<noscript\b[^>]*>.*?</noscript>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
        text = text.replace(Regex("""<nav\b[^>]*>.*?</nav>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
        text = text.replace(Regex("""<footer\b[^>]*>.*?</footer>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
        text = text.replace(Regex("""<[^>]+>"""), " ")
        text = decodeHtmlEntities(text)
        return text.replace(Regex("\\s+"), " ").trim()
    }

    private fun decodeHtmlEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
    }
}
