package com.example.repository

import com.example.BuildConfig
import com.example.model.AppMeta
import com.example.model.TmdbArtwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder

/**
 * TMDB artwork lookup, title normalization/aliasing, and connection testing.
 */
internal class TmdbRepository(
    private val httpClient: OkHttpClient
) {
    fun normalizeShowName(raw: String): String = raw
        .replace(RX_CHANNEL_SUFFIX, "")
        .replace(RX_SEASON, "")
        .replace(RX_NOISE, "")
        .replace(RX_NUMERIC_DATE, "")
        .replace(RX_TEXT_DATE, "")
        .replace(RX_WHITESPACE, " ")
        .trim()
        .ifBlank { raw.trim() }

    fun cacheKey(raw: String): String = normalizeShowName(raw).lowercase()

    fun resolveQueryAlias(showTitle: String): String {
        val rawLower = showTitle.trim().lowercase()
        val normalized = normalizeShowName(showTitle)
        val normLower = normalized.lowercase()
        return ALIAS_MAP[rawLower]
            ?: ALIAS_MAP[normLower]
            ?: ALIAS_MAP.entries.firstOrNull { (k, _) -> rawLower.contains(k) || normLower.contains(k) }?.value
            ?: normalized
    }

    suspend fun lookupArtwork(showTitle: String, userTokenOrKey: String): TmdbArtwork? = withContext(Dispatchers.IO) {
        val cleanName = resolveQueryAlias(showTitle)
        if (cleanName.length < 2) return@withContext null

        val cred = resolveCredential(userTokenOrKey) ?: return@withContext null
        val isBearer = cred.contains('.') || cred.length > 48
        val encoded = URLEncoder.encode(cleanName, "UTF-8")

        fun executeSearch(withTamilLang: Boolean, strictIndian: Boolean): TmdbArtwork? {
            val url = buildSearchUrl(cred, isBearer, encoded, withTamilLang)
            val req = buildTmdbRequest(url, cred, isBearer)
            return runCatching {
                httpClient.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val results = JSONObject(response.body?.string().orEmpty()).optJSONArray("results") ?: return@use null
                    if (results.length() == 0) return@use null
                    pickBestArtwork(results, cleanName.lowercase(), strictIndian)
                }
            }.getOrNull()
        }

        executeSearch(withTamilLang = true, strictIndian = true)?.takeIf { it.found }?.let { return@withContext it }
        executeSearch(withTamilLang = false, strictIndian = false)?.takeIf { it.found }?.let { return@withContext it }
        TmdbArtwork(found = false, cachedAt = System.currentTimeMillis())
    }

    suspend fun testConnection(userTokenOrKey: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val cred = resolveCredential(userTokenOrKey)
            ?: return@withContext (false to "No TMDB key configured. Paste your TMDB API key above or set TMDB_API_KEY in AI Studio Secrets.")
        val isBearer = cred.contains('.') || cred.length > 48
        val encoded = URLEncoder.encode("Bigg Boss Tamil", "UTF-8")
        val req = buildTmdbRequest(buildSearchUrl(cred, isBearer, encoded, withTamilLang = false), cred, isBearer)

        try {
            httpClient.newCall(req).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val statusMsg = runCatching { JSONObject(body).optString("status_message", "") }.getOrDefault("")
                    return@withContext (false to "TMDB error (${response.code}): ${statusMsg.ifBlank { "HTTP ${response.code}" }}")
                }
                val results = JSONObject(body).optJSONArray("results")
                val count = results?.length() ?: 0
                if (count > 0) {
                    val topName = results?.optJSONObject(0)?.optString("name", "Bigg Boss Tamil").orEmpty()
                        .ifBlank { "Bigg Boss Tamil" }
                    true to "Connected ($count matches, e.g. $topName)"
                } else {
                    false to "TMDB returned 0 results for Bigg Boss Tamil"
                }
            }
        } catch (e: Exception) {
            false to "Network error: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    private fun resolveCredential(userTokenOrKey: String): String? =
        listOf(userTokenOrKey, BuildConfig.TMDB_API_KEY, BuildConfig.TMDB_READ_ACCESS_TOKEN)
            .firstOrNull { it.trim().isNotBlank() && !it.trim().endsWith("_DEFAULT_VALUE") }
            ?.trim()

    private fun buildSearchUrl(cred: String, isBearer: Boolean, encodedQuery: String, withTamilLang: Boolean): String = buildString {
        append("https://api.themoviedb.org/3/search/tv?")
        if (!isBearer) {
            append("api_key=").append(URLEncoder.encode(cred, "UTF-8")).append("&")
        }
        append("query=").append(encodedQuery).append("&include_adult=false&page=1")
        if (withTamilLang) append("&language=ta-IN")
    }

    private fun buildTmdbRequest(url: String, cred: String, isBearer: Boolean): Request =
        Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "Rasagulla-Android/${AppMeta.APP_VERSION}")
            .apply { if (isBearer) header("Authorization", "Bearer $cred") }
            .build()

    private fun pickBestArtwork(results: org.json.JSONArray, queryLower: String, strictIndian: Boolean): TmdbArtwork? {
        var bestScore = Int.MIN_VALUE
        var bestBackdrop: String? = null
        var bestPoster: String? = null

        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val backdropPath = item.optString("backdrop_path", "").takeIf { it.startsWith("/") }
            val posterPath = item.optString("poster_path", "").takeIf { it.startsWith("/") }
            if (backdropPath == null && posterPath == null) continue

            val origLang = item.optString("original_language", "").lowercase()
            val countries = item.optJSONArray("origin_country")
            var isIndia = false
            if (countries != null) {
                for (c in 0 until countries.length()) {
                    if (countries.optString(c).equals("IN", ignoreCase = true)) {
                        isIndia = true
                        break
                    }
                }
            }
            if (strictIndian && origLang != "ta" && !isIndia) continue

            var score = -i
            if (origLang == "ta") score += 100
            if (isIndia) score += 60
            val name = item.optString("name", "").lowercase()
            val origName = item.optString("original_name", "").lowercase()
            if (name == queryLower || origName == queryLower) score += 45
            else if (name.contains(queryLower) || queryLower.contains(name)) score += 25
            if (backdropPath != null) score += 15
            if (posterPath != null) score += 10

            if (score > bestScore) {
                bestScore = score
                bestBackdrop = backdropPath?.let { "https://image.tmdb.org/t/p/w780$it" }
                bestPoster = posterPath?.let { "https://image.tmdb.org/t/p/w780$it" }
            }
        }

        return if (bestBackdrop != null || bestPoster != null) {
            TmdbArtwork(bestBackdrop, bestPoster, found = true, cachedAt = System.currentTimeMillis())
        } else null
    }

    companion object {
        private val RX_WHITESPACE = Regex("""\s+""")
        private val RX_CHANNEL_SUFFIX = Regex("""[—–\-|].*(24/7|Live TV|Vijay TV|Zee Tamil|Sony Vizha|Sun TV|Colors Tamil).*$""", RegexOption.IGNORE_CASE)
        private val RX_SEASON = Regex("""\b(Season|S)\s*\d+\b""", RegexOption.IGNORE_CASE)
        private val RX_NOISE = Regex("""\b(Vijay TV|Star Vijay|Zee Tamil|Sony Vizha|Sun TV|Colors Tamil|TamilDhool|1TamilCrow|Watch Online|Full Episode|HD|Live TV|24/7)\b""", RegexOption.IGNORE_CASE)
        private val RX_NUMERIC_DATE = Regex("""\b\d{1,2}[-/]\d{1,2}[-/]\d{2,4}\b""")
        private val RX_TEXT_DATE = Regex("""\b\d{1,2}\s+(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\s+\d{2,4}\b""", RegexOption.IGNORE_CASE)
        private val ALIAS_MAP = mapOf(
            "saregamapa seniors" to "Sa Re Ga Ma Pa",
            "sa re ga ma pa seniors" to "Sa Re Ga Ma Pa",
            "saregamapa" to "Sa Re Ga Ma Pa",
            "super singer season 12" to "Super Singer",
            "super singer" to "Super Singer",
            "tamizha tamizha s3" to "Tamizha Tamizha",
            "tamizha tamizha" to "Tamizha Tamizha",
            "bigg boss tamil" to "Bigg Boss Tamil",
            "cooku with comali" to "Cooku with Comali",
            "neeya naana" to "Neeya Naana",
            "tamil idol" to "Tamil Idol"
        )
    }
}
