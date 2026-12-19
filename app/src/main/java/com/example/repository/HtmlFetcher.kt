package com.example.repository

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap

/**
 * TTL-cached HTML fetcher with transparent TamilDhool `.tech` <-> `.online` failover.
 */
internal class HtmlFetcher(
    private val httpClient: OkHttpClient,
    private val userAgent: String
) {
    private data class CachedPage(val html: String, val timestamp: Long)
    private val htmlCache = ConcurrentHashMap<String, CachedPage>()

    fun clearCache() {
        htmlCache.clear()
    }

    fun fetchHtml(url: String, referer: String? = null, forceRefresh: Boolean = false): String? {
        if (!forceRefresh) {
            htmlCache[url]?.let { cached ->
                if (System.currentTimeMillis() - cached.timestamp < CACHE_TTL_MS) {
                    return cached.html
                }
            }
        }

        val primary = fetchSingle(cacheKey = url, target = url, referer = referer)
        if (!primary.isNullOrBlank()) return primary

        val alternate = PageMetadataExtractor.getTamilDhoolFallbackUrl(url)
        return if (!alternate.isNullOrBlank()) {
            fetchSingle(cacheKey = url, target = alternate, referer = referer)
        } else {
            null
        }
    }

    private fun fetchSingle(cacheKey: String, target: String, referer: String?): String? = runCatching {
        val effectiveReferer = referer ?: when {
            target.contains("tamildhool.", ignoreCase = true) -> "https://www.tamildhool.tech/"
            target.contains("tamilsiragu.", ignoreCase = true) -> "https://tamilsiragu.com/"
            else -> null
        }
        val builder = Request.Builder()
            .url(target)
            .header("User-Agent", userAgent)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
        if (!effectiveReferer.isNullOrBlank()) {
            builder.header("Referer", effectiveReferer)
        }
        httpClient.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val body = response.body?.string()
            if (body.isNullOrBlank() || body.contains("Just a moment...", ignoreCase = true)) return@use null
            putCache(cacheKey, body)
            body
        }
    }.getOrNull()

    private fun putCache(key: String, html: String) {
        val now = System.currentTimeMillis()
        if (htmlCache.size >= MAX_HTML_CACHE_ENTRIES) {
            htmlCache.entries.removeIf { now - it.value.timestamp >= CACHE_TTL_MS }
            while (htmlCache.size >= MAX_HTML_CACHE_ENTRIES) {
                val oldestKey = htmlCache.entries.minByOrNull { it.value.timestamp }?.key ?: break
                htmlCache.remove(oldestKey)
            }
        }
        htmlCache[key] = CachedPage(html, now)
    }

    companion object {
        private const val CACHE_TTL_MS = 5 * 60 * 1000L
        private const val MAX_HTML_CACHE_ENTRIES = 64
    }
}
