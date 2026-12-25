package com.example.repository

import com.example.model.PlayerEngineRole
import com.example.model.Show
import com.example.model.StreamExtractionStage
import com.example.model.StreamSource
import com.example.model.TvSourceProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.net.URLEncoder

/**
 * Coordinates primary stream resolution, strict show+episode/date alternate-provider matching,
 * and cross-provider CDN host-family deduplication so dead hosts are never retried.
 */
internal class StreamResolver(
    private val universalExtractor: UniversalExtractor,
    private val htmlFetcher: HtmlFetcher,
    private val episodeScraper: EpisodeScraper,
    private val catalogProvider: () -> List<Show>
) {
    suspend fun resolveStreams(
        pageUrl: String,
        episodeTitle: String = "",
        presetStreams: List<StreamSource> = emptyList(),
        onStage: ((StreamExtractionStage) -> Unit)? = null
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val result = universalExtractor.resolveUniversalStreams(
            targetUrl = pageUrl,
            presetStreams = presetStreams,
            onStage = onStage
        )
        val found = mutableListOf<StreamSource>()
        val seenKeys = mutableSetOf<String>()
        result.sources.forEach { src ->
            if (seenKeys.add(StreamIdentity.canonicalStreamKey(src.url))) {
                found.add(src)
            }
        }

        val directStreams = found.filter { it.isDirectVideo }
        val onlyThrottledDirect = directStreams.isNotEmpty() &&
            directStreams.all { StreamIdentity.isThrottledOrUnreliableCdn(it.url) }

        if ((directStreams.isEmpty() || onlyThrottledDirect) &&
            episodeTitle.isNotBlank() &&
            !universalExtractor.isKnownEmbedHost(pageUrl)
        ) {
            onStage?.invoke(StreamExtractionStage.SWITCHING_BACKUP)
            val altStreams = probeAlternatePortals(episodeTitle, pageUrl)
            altStreams.forEach { src ->
                if (seenKeys.add(StreamIdentity.canonicalStreamKey(src.url))) {
                    found.add(src)
                }
            }
        }

        val baseSorted = found.sortedWith(
            compareByDescending<StreamSource> { it.isDirectVideo }
                .thenBy { StreamIdentity.isThrottledOrUnreliableCdn(it.url) }
                .thenBy {
                    when (it.role) {
                        PlayerEngineRole.PRIMARY_JW -> 0
                        PlayerEngineRole.BACKUP_PLYR -> 1
                        PlayerEngineRole.MIRROR -> 2
                    }
                }
        )
        // Re-rank merged primary + alternate direct streams by verified segment health & speed
        val hadAltMerged = baseSorted.count { it.isDirectVideo } > directStreams.size
        if (hadAltMerged || baseSorted.count { it.isDirectVideo } > 1) {
            universalExtractor.rankDirectStreamsBySpeed(baseSorted)
        } else {
            baseSorted
        }
    }

    suspend fun resolveStreamsForProvider(
        showTitle: String,
        episodeTitle: String,
        provider: TvSourceProvider,
        excludedCanonicalKeys: Set<String> = emptySet(),
        excludedHosts: Set<String> = emptySet()
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val matchingShow = catalogProvider().firstOrNull {
            !it.isLive && (it.title.equals(showTitle, ignoreCase = true) ||
                showTitle.contains(it.title, ignoreCase = true) ||
                it.title.contains(showTitle, ignoreCase = true))
        }

        val showKeywords = (matchingShow?.title ?: showTitle)
            .lowercase()
            .replace(RX_SHOW_STOPWORDS, " ")
            .split(RX_NON_ALNUM)
            .filter { it.length >= 3 }
            .distinct()

        val dateMatch = episodeScraper.extractDateFromTitle(episodeTitle).replace("/", "-").trim()
        val dayNum = RX_DAY_NUM.find(episodeTitle)?.groupValues?.get(1)
        val epNum = RX_EP_NUM.find(episodeTitle)?.groupValues?.get(1)
        val hasEpisodeIdentifier = dateMatch.isNotBlank() || !dayNum.isNullOrBlank() || !epNum.isNullOrBlank()

        fun titleMatchesShow(candidateText: String): Boolean {
            if (showKeywords.isEmpty()) return true
            val hay = candidateText.lowercase()
            return showKeywords.all { hay.contains(it) } ||
                (showKeywords.size >= 2 && showKeywords.count { hay.contains(it) } >= 2)
        }

        fun matchesEpisodeStrictly(candidateTitle: String, candidateUrl: String): Boolean {
            val hay = "$candidateTitle $candidateUrl".lowercase().replace("/", "-")
            if (!titleMatchesShow(hay)) return false
            if (dateMatch.isNotBlank() && hay.contains(dateMatch.lowercase())) return true
            if (!dayNum.isNullOrBlank() && Regex("""\bday\s*[-_]?0*$dayNum\b""").containsMatchIn(hay)) return true
            if (!epNum.isNullOrBlank() && Regex("""\b(?:s\d+\s*ep|ep(?:isode)?)\s*[-_]?0*$epNum\b""").containsMatchIn(hay)) return true
            // Never return an unrelated episode when a specific date, day, or episode number was requested
            return !hasEpisodeIdentifier
        }

        if (matchingShow != null && matchingShow.sourceUrls.isNotEmpty() &&
            provider.id !in matchingShow.sourceUrls &&
            matchingShow.seasons.none { provider.id in it.sourceUrls }
        ) {
            return@withContext emptyList()
        }

        val seasonUrl = matchingShow?.seasons?.firstOrNull()?.sourceUrls?.get(provider.id)
            ?: matchingShow?.sourceUrls?.get(provider.id)

        val candidatePages = mutableListOf<String>()
        if (!seasonUrl.isNullOrBlank()) {
            val html = htmlFetcher.fetchHtml(seasonUrl, forceRefresh = false)
            if (!html.isNullOrBlank()) {
                val doc = Jsoup.parse(html, seasonUrl)
                val eps = episodeScraper.parseEpisodesFromDocument(doc, showTitle, matchingShow?.channel ?: "Tamil TV", "")
                val matched = eps.firstOrNull { matchesEpisodeStrictly(it.title, it.url) }
                if (matched != null) candidatePages.add(matched.url)
            }
        }

        // Fall back to provider search when page 1 did not contain the requested episode (skip if seasonUrl was already a ?s= search)
        val alreadySearched = seasonUrl?.contains("?s=", ignoreCase = true) == true
        if (candidatePages.isEmpty() && !alreadySearched) {
            val suffix = dateMatch
                .ifBlank { dayNum?.let { "Day $it" } ?: "" }
                .ifBlank { epNum?.let { "Episode $it" } ?: "" }
            val cleanQuery = "${matchingShow?.title ?: showTitle} $suffix"
                .replace(RX_WHITESPACE, " ")
                .trim()
                .take(48)
            if (cleanQuery.length >= 4) {
                val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
                val searchUrl = when (provider) {
                    TvSourceProvider.TAMILDHOOL -> "https://www.tamildhool.tech/?s=$encoded"
                    TvSourceProvider.TAMILSIRAGU -> "https://tamilsiragu.com/?s=$encoded"
                    TvSourceProvider.BACKUP -> "https://arivumani.net/?s=$encoded"
                }
                val searchHtml = kotlinx.coroutines.withTimeoutOrNull(5_000L) {
                    htmlFetcher.fetchHtml(searchUrl, forceRefresh = false)
                }
                if (!searchHtml.isNullOrBlank()) {
                    val doc = Jsoup.parse(searchHtml, searchUrl)
                    episodeScraper.parseEpisodesFromDocument(doc, showTitle, matchingShow?.channel ?: "Tamil TV", "")
                        .filter { matchesEpisodeStrictly(it.title, it.url) }
                        .take(3)
                        .forEach { if (it.url !in candidatePages) candidatePages.add(it.url) }
                }
            }
        }

        val collected = mutableListOf<StreamSource>()
        val seenKeys = excludedCanonicalKeys.toMutableSet()

        for (epUrl in candidatePages.distinct()) {
            val result = universalExtractor.resolveUniversalStreams(epUrl)
            val fresh = result.sources.filter { src ->
                val canonical = StreamIdentity.canonicalStreamKey(src.url)
                val baseHost = StreamIdentity.normalizedBaseHost(src.url)
                val familyKey = StreamIdentity.hostFamilyKey(src.url)
                canonical !in excludedCanonicalKeys &&
                    (baseHost.isBlank() || baseHost !in excludedHosts) &&
                    (familyKey.isBlank() || familyKey !in excludedHosts) &&
                    seenKeys.add(canonical)
            }
            if (fresh.isNotEmpty()) {
                collected.addAll(fresh.map { it.copy(label = "${provider.shortLabel} • ${it.label}") })
                if (collected.any { it.isDirectVideo }) break
            }
        }
        collected
    }

    private suspend fun probeAlternatePortals(
        episodeTitle: String,
        originPageUrl: String
    ): List<StreamSource> = coroutineScope {
        val query = episodeTitle
            .replace(RX_ALT_QUERY_NOISE, "")
            .replace(Regex("""\bS\d+\s*Ep\s*\d+\b""", RegexOption.IGNORE_CASE), "")
            .replace(RX_WHITESPACE, " ")
            .trim()
            .take(45)
        if (query.length < 4) return@coroutineScope emptyList()

        val requiredWords = query.lowercase()
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .split(RX_WHITESPACE)
            .filter { it.length >= 3 && it !in ALT_STOP_WORDS && it.toIntOrNull() == null }
            .distinct()
            .take(3)
        if (requiredWords.isEmpty()) return@coroutineScope emptyList()

        val dayNum = RX_DAY_NUM.find(episodeTitle)?.groupValues?.get(1)
        val epNum = RX_EP_NUM.find(episodeTitle)?.groupValues?.get(1)
        val dateMatch = episodeScraper.extractDateFromTitle(episodeTitle).replace("/", "-").trim()
        val originHost = RX_HOST_NAME.find(originPageUrl)?.groupValues?.get(1)?.lowercase().orEmpty()

        fun matchesStrictly(candidateTitle: String, candidateUrl: String): Boolean {
            val hay = "$candidateTitle $candidateUrl".lowercase().replace("/", "-")
            val minWords = if (requiredWords.size >= 2) 2 else 1
            if (requiredWords.count { hay.contains(it) } < minWords) return false
            if (!dayNum.isNullOrBlank()) {
                return Regex("""\bday\s*[-_]?0*$dayNum\b""").containsMatchIn(hay) ||
                    (dateMatch.isNotBlank() && hay.contains(dateMatch.lowercase()))
            }
            if (!epNum.isNullOrBlank()) {
                return Regex("""\b(?:s\d+\s*ep|ep(?:isode)?)\s*[-_]?0*$epNum\b""").containsMatchIn(hay) ||
                    (dateMatch.isNotBlank() && hay.contains(dateMatch.lowercase()))
            }
            if (dateMatch.isNotBlank()) return hay.contains(dateMatch.lowercase())
            return true
        }

        val encoded = URLEncoder.encode(query, "UTF-8")
        // Prioritize Arivumani (Playallu direct 720p HD) ahead of TamilSiragu & TamilDhool
        val portals = listOf(
            "https://arivumani.net/?s=$encoded",
            "https://tamilsiragu.com/?s=$encoded",
            "https://www.tamildhool.tech/?s=$encoded"
        ).filterNot { originHost.isNotBlank() && it.contains(originHost, ignoreCase = true) }

        val results = portals.map { searchUrl ->
            async(Dispatchers.IO) {
                val searchHtml = htmlFetcher.fetchHtml(searchUrl) ?: return@async emptyList()
                val doc = Jsoup.parse(searchHtml, searchUrl)
                val scopedRoot = (doc.selectFirst("main, #primary, #main, .site-main, .content-area, #content")
                    ?: doc.body()
                    ?: doc).clone()
                scopedRoot.select("aside, #sidebar, .sidebar, .widget, .widget-area, footer, #footer, nav").remove()
                val matchingPostUrl = scopedRoot.select("article h2 a, article h3 a, .entry-title a, .post-title a, h2 a, h3 a")
                    .asSequence()
                    .mapNotNull { link ->
                        val href = link.absUrl("href").trim()
                        val text = link.attr("title").ifBlank { link.text() }.trim()
                        if (href.startsWith("http") && matchesStrictly(text, href)) href else null
                    }
                    .firstOrNull() ?: return@async emptyList()

                val subResult = universalExtractor.resolveUniversalStreams(matchingPostUrl)
                val direct = subResult.sources.filter { it.isDirectVideo }
                if (direct.isNotEmpty()) {
                    val host = RX_HOST_NAME.find(matchingPostUrl)?.groupValues?.get(1) ?: "Web"
                    direct.map { it.copy(label = "${it.label} ($host)") }
                } else {
                    emptyList()
                }
            }
        }.awaitAll()

        val merged = mutableListOf<StreamSource>()
        val seen = mutableSetOf<String>()
        results.flatten().forEach { src ->
            if (seen.add(StreamIdentity.canonicalStreamKey(src.url))) {
                merged.add(src)
            }
        }
        merged
    }

    companion object {
        private val RX_SHOW_STOPWORDS = Regex("""\b(season|s\d+|tamil|tv|show|live)\b""")
        private val RX_NON_ALNUM = Regex("""[^a-z0-9]+""")
        private val RX_WHITESPACE = Regex("""\s+""")
        private val RX_ALT_QUERY_NOISE = Regex("""\b(Watch Online|Full Episode|Tamil Show|HD|Free)\b""", RegexOption.IGNORE_CASE)
        private val RX_DAY_NUM = Regex("""\bday\s*[-_]?0*(\d{1,3})\b""", RegexOption.IGNORE_CASE)
        private val RX_EP_NUM = Regex("""\b(?:s\d+\s*ep|ep(?:isode)?)\s*[-_]?0*(\d{1,4})\b""", RegexOption.IGNORE_CASE)
        private val RX_HOST_NAME = Regex("""https?://(?:www\.)?([^/]+)""")
        private val ALT_STOP_WORDS = setOf(
            "the", "and", "for", "with", "from", "watch", "online", "full", "episode",
            "episodes", "tamil", "show", "tv", "vijay", "sun", "zee", "colors", "sony",
            "season", "day", "part", "promo", "hd", "free", "latest", "today", "serial"
        )
    }
}
