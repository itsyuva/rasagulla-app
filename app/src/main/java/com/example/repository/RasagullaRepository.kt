package com.example.repository

import com.example.BuildConfig
import com.example.model.AppMeta
import com.example.model.CustomLibraryShow
import com.example.model.Episode
import com.example.model.EpisodePageResult
import com.example.model.MovieCategory
import com.example.model.OtaReleaseInfo
import com.example.model.PlayerEngineRole
import com.example.model.Show
import com.example.model.ShowSeason
import com.example.model.StreamExtractionStage
import com.example.model.StreamSource
import com.example.model.TmdbArtwork
import com.example.model.TvSourceProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class RasagullaRepository {

    companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
        private const val CACHE_TTL_MS = 5 * 60 * 1000L
        private const val MAX_HTML_CACHE_ENTRIES = 64

        private val RX_PAGE_NUM = Regex("""/page/(\d+)/?""")
        private val RX_SEASON_SLUG = Regex("""^s\d+$""", RegexOption.IGNORE_CASE)
        private val RX_MOVIE_YEAR = Regex("""(202[0-9]|201[0-9])""")
        private val RX_ALT_QUERY_NOISE = Regex("""\b(Watch Online|Full Episode|Tamil Show|HD|Free)\b""", RegexOption.IGNORE_CASE)
        private val RX_TAMILDHOOL_TECH = Regex("""https?://(?:www\.)?tamildhool\.tech""", RegexOption.IGNORE_CASE)
        private val RX_TAMILDHOOL_ONLINE = Regex("""https?://(?:www\.)?tamildhool\.online""", RegexOption.IGNORE_CASE)
        private val RX_WHITESPACE = Regex("""\s+""")
        private val RX_WATCH_ONLINE = Regex("""Watch Online.*$""", RegexOption.IGNORE_CASE)
        private val RX_MOVIE_YEAR_SUFFIX = Regex("""\s*\(\d{4}\).*$""")
        private val RX_FULL_MOVIE = Regex("""Full Movie.*$""", RegexOption.IGNORE_CASE)
        private val RX_DATE_IN_TITLE = Regex("""\b(\d{1,2}[-/ ]\w{3,9}[-/ ]\d{2,4}|\d{1,2}[-/]\d{1,2}[-/]\d{2,4})\b""")
        private val RX_HOST_NAME = Regex("""https?://(?:www\.)?([^/]+)""")
        private val RX_TMDB_CHANNEL_SUFFIX = Regex("""[—–\-|].*(24/7|Live TV|Vijay TV|Zee Tamil|Sony Vizha|Sun TV|Colors Tamil).*$""", RegexOption.IGNORE_CASE)
        private val RX_TMDB_SEASON = Regex("""\b(Season|S)\s*\d+\b""", RegexOption.IGNORE_CASE)
        private val RX_TMDB_NOISE = Regex("""\b(Vijay TV|Star Vijay|Zee Tamil|Sony Vizha|Sun TV|Colors Tamil|TamilDhool|1TamilCrow|Watch Online|Full Episode|HD|Live TV|24/7)\b""", RegexOption.IGNORE_CASE)
        private val RX_TMDB_NUMERIC_DATE = Regex("""\b\d{1,2}[-/]\d{1,2}[-/]\d{2,4}\b""")
        private val RX_TMDB_TEXT_DATE = Regex("""\b\d{1,2}\s+(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\s+\d{2,4}\b""", RegexOption.IGNORE_CASE)

        private val TMDB_ALIAS_MAP = mapOf(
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
        private val MONTHS_SHORT = arrayOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
        private val MONTHS_FULL = arrayOf("january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december")
    }

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    val universalExtractor: UniversalExtractor = UniversalExtractor(httpClient)

    private data class CachedPage(val html: String, val timestamp: Long)
    private val htmlCache = ConcurrentHashMap<String, CachedPage>()

    fun getCatalogShows(): List<Show> = CatalogSeedData.builtInShows(USER_AGENT)


    fun getShowById(id: String): Show? = getCatalogShows().firstOrNull { it.id == id }

    fun clearHtmlCache() {
        htmlCache.clear()
    }

    suspend fun fetchEpisodesPage(
        show: Show,
        season: ShowSeason? = null,
        explicitPageUrl: String? = null,
        forceRefresh: Boolean = false,
        preferredProvider: TvSourceProvider = TvSourceProvider.TAMILDHOOL
    ): EpisodePageResult = withContext(Dispatchers.IO) {
        if (show.isLive) {
            val liveEpisode = Episode(
                id = "${show.id}_live",
                title = "24/7 Live Feed — Bigg Boss House",
                url = show.categoryUrl,
                dateLabel = "LIVE NOW",
                thumbnailUrl = show.posterUrl,
                showTitle = show.title,
                channelBadge = show.channel,
                isLive = true,
                directStreams = show.directStreams
            )
            return@withContext EpisodePageResult(listOf(liveEpisode), null)
        }

        val candidateUrls = if (!explicitPageUrl.isNullOrBlank()) {
            listOf(explicitPageUrl)
        } else {
            val sourceMap = (season?.sourceUrls.orEmpty().ifEmpty { show.sourceUrls })
            val providerOrder = when (preferredProvider) {
                TvSourceProvider.TAMILDHOOL -> listOf("tamildhool", "backup", "tamilsiragu")
                TvSourceProvider.TAMILSIRAGU -> listOf("tamilsiragu", "backup", "tamildhool")
                TvSourceProvider.BACKUP -> listOf("backup", "tamilsiragu", "tamildhool")
            }
            buildList {
                providerOrder.forEach { key ->
                    sourceMap[key]?.takeIf { it.isNotBlank() }?.let { add(it) }
                }
                if (season != null) {
                    add(season.url)
                    addAll(season.mirrorUrls)
                } else {
                    add(show.categoryUrl)
                }
            }.filter { it.isNotBlank() }.distinct()
        }

        var weakSingleFallback: EpisodePageResult? = null
        for (targetUrl in candidateUrls) {
            val html = fetchHtml(targetUrl, forceRefresh = forceRefresh) ?: continue
            val doc = Jsoup.parse(html, targetUrl)
            // Reject single-post redirects (e.g. /super-singer/ redirecting to 1 single post)
            val isSinglePost = doc.selectFirst("body.single, body.single-post") != null
            val episodes = parseEpisodesFromDocument(doc, show.title, show.channel, show.posterUrl)
            if (episodes.size >= 2 && !isSinglePost) {
                val nextPage = extractNextPageUrl(doc, targetUrl)
                return@withContext EpisodePageResult(episodes, nextPage)
            }
            if (episodes.isNotEmpty() && !isSinglePost && weakSingleFallback == null) {
                val nextPage = extractNextPageUrl(doc, targetUrl)
                weakSingleFallback = EpisodePageResult(episodes, nextPage)
            }
        }
        weakSingleFallback ?: EpisodePageResult(emptyList(), null)
    }

    /**
     * Resolves matching episode streams from a specific TV provider (TamilDhool, TamilSiragu, or Backup)
     * for instant in-player Source Switching and Stall Watchdog failover while preserving timestamp.
     */
    suspend fun resolveStreamsForProvider(
        showTitle: String,
        episodeTitle: String,
        provider: TvSourceProvider,
        excludedCanonicalKeys: Set<String> = emptySet(),
        excludedHosts: Set<String> = emptySet()
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val matchingShow = getCatalogShows().firstOrNull {
            !it.isLive && (it.title.equals(showTitle, ignoreCase = true) ||
                showTitle.contains(it.title, ignoreCase = true) ||
                it.title.contains(showTitle, ignoreCase = true))
        }

        val showKeywords = (matchingShow?.title ?: showTitle)
            .lowercase()
            .replace(Regex("""\b(season|s\d+|tamil|tv|show|live)\b"""), " ")
            .split(Regex("""[^a-z0-9]+"""))
            .filter { it.length >= 3 }
            .distinct()

        fun titleMatchesShow(candidateText: String): Boolean {
            if (showKeywords.isEmpty()) return true
            val hay = candidateText.lowercase()
            return showKeywords.any { hay.contains(it) }
        }

        val seasonUrl = matchingShow?.seasons?.firstOrNull()?.sourceUrls?.get(provider.id)
            ?: matchingShow?.sourceUrls?.get(provider.id)

        val dateMatch = extractDateFromTitle(episodeTitle)
            .replace("/", "-")
            .trim()
        val dayNum = Regex("""\bday\s*[-_]?0*(\d{1,3})\b""", RegexOption.IGNORE_CASE)
            .find(episodeTitle)?.groupValues?.get(1)
        val epNum = Regex("""\b(?:s\d+\s*ep|ep(?:isode)?)\s*[-_]?0*(\d{1,4})\b""", RegexOption.IGNORE_CASE)
            .find(episodeTitle)?.groupValues?.get(1)

        val candidatePages = mutableListOf<String>()

        if (!seasonUrl.isNullOrBlank()) {
            val html = fetchHtml(seasonUrl, forceRefresh = false)
            if (!html.isNullOrBlank()) {
                val doc = Jsoup.parse(html, seasonUrl)
                val eps = parseEpisodesFromDocument(doc, showTitle, matchingShow?.channel ?: "Tamil TV", "")
                    .filter { titleMatchesShow("${it.title} ${it.url}") }
                val matched = eps.firstOrNull { ep ->
                    val hay = "${ep.title} ${ep.dateLabel} ${ep.url}".lowercase().replace("/", "-")
                    dateMatch.isNotBlank() && hay.contains(dateMatch.lowercase())
                } ?: eps.firstOrNull { ep ->
                    val hay = "${ep.title} ${ep.url}".lowercase()
                    (!dayNum.isNullOrBlank() && Regex("""\bday\s*[-_]?0*$dayNum\b""").containsMatchIn(hay)) ||
                        (!epNum.isNullOrBlank() && Regex("""\b(?:s\d+\s*ep|ep(?:isode)?)\s*[-_]?0*$epNum\b""").containsMatchIn(hay))
                } ?: eps.firstOrNull()
                if (matched != null) {
                    candidatePages.add(matched.url)
                }
            }
        }

        // Only search if the category page didn't yield a verified episode for this show
        if (candidatePages.isEmpty()) {
            val suffix = dateMatch
                .ifBlank { dayNum?.let { "Day $it" } ?: "" }
                .ifBlank { epNum?.let { "Episode $it" } ?: "" }
            val cleanQuery = "${matchingShow?.title ?: showTitle} $suffix"
                .replace(Regex("""\s+"""), " ")
                .trim()
                .take(48)
            if (cleanQuery.length >= 4) {
                val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
                val searchUrl = when (provider) {
                    TvSourceProvider.TAMILDHOOL -> "https://www.tamildhool.tech/?s=$encoded"
                    TvSourceProvider.TAMILSIRAGU -> "https://tamilsiragu.com/?s=$encoded"
                    TvSourceProvider.BACKUP -> "https://arivumani.net/?s=$encoded"
                }
                val searchHtml = fetchHtml(searchUrl, forceRefresh = false)
                if (!searchHtml.isNullOrBlank()) {
                    val doc = Jsoup.parse(searchHtml, searchUrl)
                    parseEpisodesFromDocument(doc, showTitle, matchingShow?.channel ?: "Tamil TV", "")
                        .filter { titleMatchesShow("${it.title} ${it.url}") }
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
                val canonical = UniversalExtractor.canonicalStreamKey(src.url)
                val baseHost = UniversalExtractor.normalizedBaseHost(src.url)
                canonical !in excludedCanonicalKeys &&
                    (baseHost.isBlank() || baseHost !in excludedHosts) &&
                    seenKeys.add(canonical)
            }
            if (fresh.isNotEmpty()) {
                collected.addAll(
                    fresh.map { src ->
                        src.copy(label = "${provider.shortLabel} • ${src.label}")
                    }
                )
                if (collected.any { it.isDirectVideo }) break
            }
        }
        collected
    }

    suspend fun extractUniversalLink(
        rawUrl: String,
        fallbackIndex: Int = 1,
        onPhase: ((String) -> Unit)? = null
    ): UniversalExtractor.UniversalLibraryExtraction {
        return universalExtractor.extractLibraryItem(
            rawUrl = rawUrl,
            fallbackIndex = fallbackIndex,
            scrapeMultiEpisodePage = { doc, pageTitle, defaultChannel, ogImage ->
                val detectedChan = detectChannel(rawUrl, pageTitle).takeIf { it != "Tamil TV" } ?: defaultChannel
                val eps = parseEpisodesFromDocument(doc, pageTitle, detectedChan, ogImage)
                val next = extractNextPageUrl(doc, rawUrl)
                eps to next
            },
            onPhase = onPhase
        )
    }

    suspend fun extractCustomShow(
        rawUrl: String,
        onPhase: ((String) -> Unit)? = null
    ): CustomLibraryShow = extractUniversalLink(rawUrl, 1, onPhase).show

    private fun parseEpisodesFromDocument(
        doc: Document,
        showTitle: String,
        defaultChannel: String,
        fallbackPoster: String
    ): List<Episode> {
        val results = mutableListOf<Episode>()
        val seenUrls = mutableSetOf<String>()

        // Work on a scoped clone with sidebars/widgets/header/footer removed so unrelated sidebar
        // posts (e.g. Neeya Naana in Arivumani's recent-posts widget) NEVER pollute another show!
        val scopedRoot: Element = (doc.selectFirst("main, #primary, #main, .site-main, .content-area, #content")
            ?: doc.body()
            ?: doc).clone()
        scopedRoot.select("aside, #sidebar, .sidebar, .widget, .widget-area, footer, #footer, nav, .related-posts, .yarpp-related").remove()

        val articleSelectors = listOf(
            "article",
            "div.post",
            "div.td_module_wrap",
            "div.jeg_post",
            "li.post-item",
            "div.post-item"
        )

        val nodes = articleSelectors.asSequence()
            .map { scopedRoot.select(it) }
            .firstOrNull { it.isNotEmpty() }
            ?: scopedRoot.select("h2 a, h3 a")

        // Strict selector priority order (Jsoup comma-separated selectFirst picks DOM order, NOT priority,
        // which previously matched empty image <a href> before <h3 class="post-title"><a> on Arivumani!)
        val titleLinkSelectors = listOf(
            "h2 a[href]",
            "h3 a[href]",
            ".entry-title a[href]",
            ".post-title a[href]",
            "a[rel=bookmark][href]",
            "a[title][href]",
            "a[href]"
        )

        for (el in nodes) {
            val link = if (el.tagName() == "a") {
                el
            } else {
                titleLinkSelectors.asSequence()
                    .flatMap { sel -> el.select(sel).asSequence() }
                    .firstOrNull { candidate ->
                        val t = candidate.attr("title").ifBlank { candidate.text() }.trim()
                        t.length >= 4
                    }
            } ?: continue

            val href = link.absUrl("href")
                .replace("&amp;", "&")
                .replace("&#038;", "&")
                .trim()
            if (href.isBlank() || !href.startsWith("http")) continue
            val normalizedHref = href.trimEnd('/')
            val normalizedBase = doc.baseUri().trim().trimEnd('/')
            if (normalizedBase.isNotBlank() && normalizedHref.equals(normalizedBase, ignoreCase = true)) continue
            if (href.contains("/category/") || href.contains("/categories/") || href.contains("/tag/") || href.contains("/page/") || href.contains("#")) continue
            if (href.contains("live-24-7", ignoreCase = true) || href.contains("24x7-live", ignoreCase = true)) continue
            if (!seenUrls.add(href)) continue

            val rawTitle = link.attr("title").ifBlank { link.text() }.trim()
            if (rawTitle.length < 4) continue

            val imgEl = el.selectFirst("img")
            val thumb = extractBestImageUrl(
                imgEl = imgEl,
                doc = doc,
                baseUrl = doc.baseUri().ifBlank { href },
                fallbackPoster = fallbackPoster
            )

            val parsed = parseTamilDhoolTitle(rawTitle)
            val domDate = el.selectFirst("time, .entry-date, .post-date, .td-post-date")?.text()?.trim().orEmpty()
            val dateText = parsed.date.ifBlank { domDate.ifBlank { extractDateFromTitle(rawTitle) } }
            val channelBadge = detectChannel(href, rawTitle).ifBlank { defaultChannel }

            results.add(
                Episode(
                    id = href.hashCode().toString(),
                    title = parsed.title,
                    url = href,
                    dateLabel = dateText,
                    thumbnailUrl = thumb,
                    showTitle = showTitle,
                    channelBadge = channelBadge
                )
            )
            if (results.size >= 45) break
        }

        return results
    }

    private data class ParsedEpisodeTitle(val title: String, val date: String)

    /**
     * Parses both pipe-delimited ("Super Singer Season 12 | 12-04-2026 | Episode 18")
     * and space-delimited ("Super Singer Season 12 12-04-2026 Episode 18") TamilDhool titles.
     */
    private fun parseTamilDhoolTitle(raw: String): ParsedEpisodeTitle {
        val normalized = raw
            .replace(Regex("""\s+"""), " ")
            .replace(Regex("""\b(Watch Online|Full Episode|Tamil Show|Tamil TV Show|HD|Free)\b""", RegexOption.IGNORE_CASE), "")
            .trim()

        val extractedDate = extractDateFromTitle(normalized)
        val pipeParts = normalized.split("|").map { it.trim() }.filter { it.isNotEmpty() }

        val finalTitle = if (pipeParts.size >= 2) {
            val nonDateParts = pipeParts.filterNot { part ->
                extractedDate.isNotBlank() && part.equals(extractedDate, ignoreCase = true)
            }
            nonDateParts.joinToString(" • ").ifBlank { pipeParts.first() }
        } else {
            normalized
                .replace(Regex("""\s*[-–]\s*$"""), "")
                .trim()
        }

        return ParsedEpisodeTitle(
            title = cleanTitle(finalTitle).ifBlank { raw.trim() },
            date = extractedDate
        )
    }

    private fun extractNextPageUrl(doc: Document, currentUrl: String): String? {
        val nextLink = doc.selectFirst("a.next.page-numbers, a.next, link[rel=next], .nav-previous a, .pagination a[rel=next]")
            ?.absUrl("href")
            ?.trim()
            ?.takeIf { it.startsWith("http") && it != currentUrl }
        if (!nextLink.isNullOrBlank()) return nextLink

        val currentPageNum = RX_PAGE_NUM.find(currentUrl)?.groupValues?.get(1)?.toIntOrNull() ?: 1
        val targetNextNum = currentPageNum + 1
        return doc.select("a[href*=/page/]").firstOrNull { a ->
            val href = a.absUrl("href")
            href.contains("/page/$targetNextNum/") || href.endsWith("/page/$targetNextNum")
        }?.absUrl("href")?.takeIf { it.startsWith("http") }
    }

    private fun detectChannel(url: String, title: String): String {
        val combined = "$url $title".lowercase()
        return when {
            combined.contains("vijay-tv") || combined.contains("vijay tv") || combined.contains("star vijay") -> "Vijay TV"
            combined.contains("zee-tamil") || combined.contains("zee tamil") -> "Zee Tamil"
            combined.contains("sony-vizha") || combined.contains("sony vizha") || combined.contains("tamil-idol") -> "Sony Vizha"
            combined.contains("sun-tv") || combined.contains("sun tv") -> "Sun TV"
            combined.contains("colors-tamil") || combined.contains("colors tamil") -> "Colors Tamil"
            else -> "Tamil TV"
        }
    }

    private fun deriveTitleFromUrl(url: String): String {
        val pathParts = runCatching { URI(url).path }.getOrNull()
            .orEmpty()
            .split('/')
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals("page", ignoreCase = true) && it.toIntOrNull() == null }
        val slug = pathParts.lastOrNull() ?: url.trimEnd('/').substringAfterLast('/')
        return slug.split('-', '_')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                if (RX_SEASON_SLUG.matches(part)) {
                    "Season ${part.drop(1)}"
                } else {
                    part.replaceFirstChar { it.uppercase() }
                }
            }
            .ifBlank { "Custom Show" }
    }

    suspend fun fetchMovies(category: MovieCategory, forceRefresh: Boolean = false): List<Show> =
        withContext(Dispatchers.IO) {
            val html = fetchHtml(category.url, forceRefresh = forceRefresh)
            if (html.isNullOrBlank()) {
                return@withContext fallbackMovies()
            }

            val doc = Jsoup.parse(html, category.url)
            val boxes = doc.select("div.boxed.film, li div.boxed")
            val movies = mutableListOf<Show>()
            val seen = mutableSetOf<String>()

            for (box in boxes) {
                val anchor = box.selectFirst("a[href]") ?: continue
                val href = anchor.absUrl("href").trim()
                if (href.isBlank() || !seen.add(href)) continue

                val rawTitle = anchor.attr("title")
                    .ifBlank { box.selectFirst("p, b, h2, h3")?.text().orEmpty() }
                    .ifBlank { anchor.text() }
                    .trim()
                if (rawTitle.isBlank()) continue

                val img = box.selectFirst("img")
                val poster = extractBestImageUrl(
                    imgEl = img,
                    doc = doc,
                    baseUrl = category.url,
                    fallbackPoster = ""
                )

                val cleanName = cleanMovieTitle(rawTitle)
                val quality = extractQualityBadge(rawTitle)
                val year = RX_MOVIE_YEAR.find(rawTitle)?.value ?: "Tamil"

                movies.add(
                    Show(
                        id = "movie_${href.hashCode()}",
                        title = cleanName,
                        subtitle = "$year • Tamil Cinema",
                        channel = "5MovieRulz",
                        posterUrl = poster,
                        categoryUrl = href,
                        badge = quality,
                        isMovie = true,
                        qualityTag = quality
                    )
                )
            }

            if (movies.isEmpty()) fallbackMovies() else movies
        }

    private fun fallbackMovies(): List<Show> = CatalogSeedData.fallbackMovies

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
            if (seenKeys.add(UniversalExtractor.canonicalStreamKey(src.url))) {
                found.add(src)
            }
        }

        val directStreams = found.filter { it.isDirectVideo }
        val onlyThrottledDirect = directStreams.isNotEmpty() &&
            directStreams.all { UniversalExtractor.isThrottledOrUnreliableCdn(it.url) }

        if ((directStreams.isEmpty() || onlyThrottledDirect) &&
            episodeTitle.isNotBlank() &&
            !universalExtractor.isKnownEmbedHost(pageUrl)
        ) {
            onStage?.invoke(StreamExtractionStage.SWITCHING_BACKUP)
            val altStreams = probeAlternatePortals(episodeTitle, pageUrl)
            if (altStreams.isNotEmpty()) {
                altStreams.forEach { src ->
                    if (seenKeys.add(UniversalExtractor.canonicalStreamKey(src.url))) {
                        found.add(src)
                    }
                }
            }
        }

        val baseSorted = found.sortedWith(
            compareByDescending<StreamSource> { it.isDirectVideo }
                .thenBy { UniversalExtractor.isThrottledOrUnreliableCdn(it.url) }
                .thenBy {
                    when (it.role) {
                        PlayerEngineRole.PRIMARY_JW -> 0
                        PlayerEngineRole.BACKUP_PLYR -> 1
                        PlayerEngineRole.MIRROR -> 2
                    }
                }
        )
        // Re-rank merged direct streams (primary + alternate portals) by verified segment speed
        // so fast Playallu/VibrantPulseLab/Vimeo/BunnyCDN streams ALWAYS win #1 over throttled CDNs.
        if (baseSorted.count { it.isDirectVideo } > 1) {
            universalExtractor.rankDirectStreamsBySpeed(baseSorted)
        } else {
            baseSorted
        }
    }

    private suspend fun probeAlternatePortals(
        episodeTitle: String,
        originPageUrl: String = ""
    ): List<StreamSource> = coroutineScope {
        val query = episodeTitle
            .replace(RX_ALT_QUERY_NOISE, "")
            .replace(Regex("""\bS\d+\s*Ep\s*\d+\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(45)
        if (query.length < 4) return@coroutineScope emptyList()

        val stopWords = setOf(
            "the", "and", "for", "with", "from", "watch", "online", "full", "episode",
            "episodes", "tamil", "show", "tv", "vijay", "sun", "zee", "colors", "sony",
            "season", "day", "part", "promo", "hd", "free", "latest", "today", "serial"
        )
        val requiredWords = query.lowercase()
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .split(Regex("""\s+"""))
            .filter { it.length >= 3 && it !in stopWords && it.toIntOrNull() == null }
            .distinct()
            .take(3)
        if (requiredWords.isEmpty()) return@coroutineScope emptyList()

        val dayNum = Regex("""\bday\s*[-_]?(\d{1,3})\b""", RegexOption.IGNORE_CASE)
            .find(episodeTitle)?.groupValues?.get(1)
        val epNum = Regex("""\b(?:s\d+\s*ep|ep(?:isode)?)\s*[-_]?(\d{1,4})\b""", RegexOption.IGNORE_CASE)
            .find(episodeTitle)?.groupValues?.get(1)
        val dateMatch = extractDateFromTitle(episodeTitle)
        val originHost = hostName(originPageUrl).lowercase()

        fun matchesStrictly(candidateTitle: String, candidateUrl: String): Boolean {
            val hay = "$candidateTitle $candidateUrl".lowercase().replace("/", "-")
            val minWords = if (requiredWords.size >= 2) 2 else 1
            val matchedWords = requiredWords.count { hay.contains(it) }
            if (matchedWords < minWords) return false
            if (!dayNum.isNullOrBlank()) {
                if (Regex("""\bday\s*[-_]?0*$dayNum\b""").containsMatchIn(hay)) return true
                // Fallback when portal uses date instead of Day number
                if (dateMatch.isNotBlank() && hay.contains(dateMatch.lowercase())) return true
                return false
            }
            if (!epNum.isNullOrBlank()) {
                if (Regex("""\b(?:s\d+\s*ep|ep(?:isode)?)\s*[-_]?0*$epNum\b""").containsMatchIn(hay)) return true
                if (dateMatch.isNotBlank() && hay.contains(dateMatch.lowercase())) return true
                // Arivumani titles daily shows by date (e.g. "Tamizha Tamizha S3 | 13-12-2026") without Ep#;
                // accept only when date matches or candidate has no conflicting episode number.
                if (candidateUrl.contains("arivumani.net", ignoreCase = true) &&
                    !Regex("""\bep(?:isode)?\s*[-_]?\d+\b""").containsMatchIn(hay)
                ) {
                    return true
                }
                return false
            }
            if (dateMatch.isNotBlank()) {
                return hay.contains(dateMatch.lowercase())
            }
            return true
        }

        val encoded = URLEncoder.encode(query, "UTF-8")
        // Prioritize Arivumani (Playallu direct 720p HD) first when probing alternate portals
        val portals = listOf(
            "https://arivumani.net/?s=$encoded",
            "https://tamilsiragu.com/?s=$encoded",
            "https://www.tamildhool.tech/?s=$encoded"
        ).filterNot { originHost.isNotBlank() && it.contains(originHost, ignoreCase = true) }

        // Probe backup portals in parallel, collecting ALL verified direct streams deduplicated by canonical key
        val results = portals.map { searchUrl ->
            async(Dispatchers.IO) {
                val searchHtml = fetchHtml(searchUrl) ?: return@async emptyList<StreamSource>()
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
                    .firstOrNull() ?: return@async emptyList<StreamSource>()

                val subResult = universalExtractor.resolveUniversalStreams(matchingPostUrl)
                val direct = subResult.sources.filter { it.isDirectVideo }
                if (direct.isNotEmpty()) {
                    val host = hostName(matchingPostUrl)
                    direct.map { it.copy(label = "${it.label} ($host)") }
                } else {
                    emptyList()
                }
            }
        }.awaitAll()

        val merged = mutableListOf<StreamSource>()
        val seen = mutableSetOf<String>()
        results.flatten().forEach { src ->
            if (seen.add(UniversalExtractor.canonicalStreamKey(src.url))) {
                merged.add(src)
            }
        }
        merged
    }

    private fun putHtmlCache(key: String, html: String) {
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

    private fun fetchHtml(url: String, referer: String? = null, forceRefresh: Boolean = false): String? {
        if (!forceRefresh) {
            htmlCache[url]?.let { cached ->
                if (System.currentTimeMillis() - cached.timestamp < CACHE_TTL_MS) {
                    return cached.html
                }
            }
        }

        fun fetchSingle(target: String): String? = runCatching {
            val effectiveReferer = referer ?: when {
                target.contains("tamildhool.", ignoreCase = true) -> "https://www.tamildhool.tech/"
                target.contains("tamilsiragu.", ignoreCase = true) -> "https://tamilsiragu.com/"
                else -> null
            }
            val builder = Request.Builder()
                .url(target)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")

            if (!effectiveReferer.isNullOrBlank()) {
                builder.header("Referer", effectiveReferer)
            }

            httpClient.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string()
                if (body.isNullOrBlank() || body.contains("Just a moment...", ignoreCase = true)) return@use null
                putHtmlCache(url, body)
                body
            }
        }.getOrNull()

        val primary = fetchSingle(url)
        if (!primary.isNullOrBlank()) return primary

        // Transparent TamilDhool .tech <-> .online Cloudflare resilience fallback
        val alternate = when {
            url.contains("tamildhool.tech", ignoreCase = true) ->
                url.replace(RX_TAMILDHOOL_TECH, "https://tamildhool.online")
            url.contains("tamildhool.online", ignoreCase = true) ->
                url.replace(RX_TAMILDHOOL_ONLINE, "https://www.tamildhool.tech")
            else -> null
        }
        return if (!alternate.isNullOrBlank()) fetchSingle(alternate) else null
    }

    private fun cleanTitle(raw: String): String {
        return raw
            .replace(RX_WHITESPACE, " ")
            .replace(RX_WATCH_ONLINE, "")
            .trim()
            .ifBlank { raw.trim() }
    }

    private fun cleanMovieTitle(raw: String): String {
        return raw
            .replace(RX_MOVIE_YEAR_SUFFIX, "")
            .replace(RX_FULL_MOVIE, "")
            .replace(RX_WATCH_ONLINE, "")
            .trim()
            .ifBlank { raw.trim() }
    }

    private fun extractQualityBadge(raw: String): String {
        val lower = raw.lowercase()
        return when {
            lower.contains("1080p") -> "1080p"
            lower.contains("hdrip") -> "HDRip"
            lower.contains("web-dl") || lower.contains("webrip") -> "WEB-DL"
            lower.contains("dvdscr") || lower.contains("cam") -> "PRE-HD"
            else -> "HD"
        }
    }

    private fun extractDateFromTitle(title: String): String {
        val match = RX_DATE_IN_TITLE.find(title)
        return match?.value ?: ""
    }

    private fun hostName(url: String): String {
        return RX_HOST_NAME.find(url)?.groupValues?.get(1) ?: "Web"
    }

    /**
     * Strict thumbnail extraction fallback chain:
     * data-lazy-src -> data-src -> data-original -> highest-res data-srcset / srcset -> meta[property="og:image"] -> src
     * Filters placeholder assets (data:image/, blank.gif, 1x1, spacer) and normalizes relative URLs.
     */
    private fun extractBestImageUrl(
        imgEl: Element?,
        doc: Document,
        baseUrl: String,
        fallbackPoster: String
    ): String {
        val candidates = mutableListOf<String>()
        if (imgEl != null) {
            candidates.add(imgEl.attr("data-lazy-src"))
            candidates.add(imgEl.attr("data-src"))
            candidates.add(imgEl.attr("data-original"))
            candidates.add(pickHighestResSrcset(imgEl.attr("data-srcset")))
            candidates.add(pickHighestResSrcset(imgEl.attr("srcset")))
            candidates.add(imgEl.attr("src"))
        }
        val ogImage = doc.selectFirst("meta[property=og:image]")?.attr("content").orEmpty()
        if (ogImage.isNotBlank()) {
            candidates.add(ogImage)
        }
        if (fallbackPoster.isNotBlank()) {
            candidates.add(fallbackPoster)
        }

        for (raw in candidates) {
            val normalized = normalizeImageUrl(raw, baseUrl)
            if (normalized.isNotBlank()) return normalized
        }
        return ""
    }

    private fun pickHighestResSrcset(srcset: String): String {
        if (srcset.isBlank()) return ""
        return srcset.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .mapNotNull { entry ->
                val parts = entry.split(RX_WHITESPACE)
                val url = parts.firstOrNull().orEmpty()
                if (url.isBlank()) return@mapNotNull null
                val descriptor = parts.getOrNull(1).orEmpty().lowercase()
                val score = when {
                    descriptor.endsWith("w") -> descriptor.dropLast(1).toFloatOrNull() ?: 0f
                    descriptor.endsWith("x") -> (descriptor.dropLast(1).toFloatOrNull() ?: 1f) * 1000f
                    else -> 1f
                }
                url to score
            }
            .maxByOrNull { it.second }
            ?.first
            .orEmpty()
    }

    private fun normalizeImageUrl(raw: String, baseUrl: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        val lower = trimmed.lowercase()
        if (
            lower.startsWith("data:") ||
            lower.contains("blank.gif") ||
            lower.contains("1x1") ||
            lower.contains("spacer") ||
            lower.contains("transparent.png") ||
            lower.contains("placeholder")
        ) {
            return ""
        }
        return when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            else -> runCatching {
                URI(baseUrl).resolve(trimmed).toString()
            }.getOrDefault("")
        }
    }

    private fun formatReleasePublishedAt(isoRaw: String): String {
        val clean = isoRaw.trim()
        if (clean.isBlank()) return ""
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX"
        )
        for (pattern in patterns) {
            val parsedDate = runCatching {
                val parser = java.text.SimpleDateFormat(pattern, java.util.Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }
                parser.parse(clean)
            }.getOrNull()
            if (parsedDate != null) {
                val localFormatter = java.text.SimpleDateFormat("MMM d, h:mm a", java.util.Locale.getDefault()).apply {
                    timeZone = java.util.TimeZone.getDefault()
                }
                return localFormatter.format(parsedDate)
            }
        }
        return ""
    }

    suspend fun checkGithubLatestRelease(repoInput: String): OtaReleaseInfo = withContext(Dispatchers.IO) {
        val cleanRepo = repoInput.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removeSuffix(".git")
            .trim('/')
        require(cleanRepo.contains("/")) { "Repository must be in owner/repo format" }

        fun parseReleaseObject(root: JSONObject): OtaReleaseInfo {
            val tagName = root.optString("tag_name", "").trim()
            val remoteVersion = tagName.removePrefix("v").removePrefix("V").ifBlank { "0.0.0" }
            val notes = root.optString("body", "").trim()
                .ifBlank { root.optString("name", "Latest Rasagulla update") }
            val publishedIso = root.optString("published_at", "").ifBlank { root.optString("created_at", "") }.trim()
            val publishedFormatted = formatReleasePublishedAt(publishedIso)

            var apkUrl: String? = null
            var apkName: String? = null
            val assets = root.optJSONArray("assets")
            if (assets != null) {
                val apkAssets = mutableListOf<Pair<String, String>>()
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val url = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("http")) {
                        apkAssets.add(name to url)
                    }
                }
                val preferred = apkAssets.firstOrNull { it.first.startsWith("Rasagulla", ignoreCase = true) }
                    ?: apkAssets.firstOrNull()
                if (preferred != null) {
                    apkName = preferred.first
                    apkUrl = preferred.second
                }
            }

            return OtaReleaseInfo(
                version = remoteVersion,
                hasUpdate = compareSemver(remoteVersion, AppMeta.APP_VERSION) > 0,
                releaseNotes = notes,
                apkDownloadUrl = apkUrl,
                apkFileName = apkName,
                publishedAtIso = publishedIso,
                publishedAtFormatted = publishedFormatted
            )
        }

        fun githubGet(url: String): Pair<Int, String> {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "Rasagulla-Android/${AppMeta.APP_VERSION}")
                .build()
            return httpClient.newCall(req).execute().use { resp ->
                resp.code to resp.body?.string().orEmpty()
            }
        }

        // 1. Official published GitHub Release (/releases/latest)
        val (latestCode, latestBody) = githubGet("https://api.github.com/repos/$cleanRepo/releases/latest")
        if (latestCode in 200..299 && latestBody.isNotBlank()) {
            val parsed = parseReleaseObject(JSONObject(latestBody))
            if (!parsed.apkDownloadUrl.isNullOrBlank()) return@withContext parsed
        } else if (latestCode == 403 || latestCode == 429) {
            throw IllegalStateException("GitHub API rate limit reached (HTTP $latestCode). Try again shortly.")
        }

        // 2. Fallback to recent published GitHub Releases (/releases?per_page=10)
        val (allRelCode, allRelBody) = githubGet("https://api.github.com/repos/$cleanRepo/releases?per_page=10")
        if (allRelCode in 200..299 && allRelBody.trim().startsWith("[")) {
            val arr = JSONArray(allRelBody)
            var fallbackRelease: OtaReleaseInfo? = null
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optBoolean("draft", false)) continue
                val parsed = parseReleaseObject(obj)
                if (!parsed.apkDownloadUrl.isNullOrBlank()) return@withContext parsed
                if (fallbackRelease == null) fallbackRelease = parsed
            }
            if (fallbackRelease != null) return@withContext fallbackRelease
        }

        if (latestCode == 404 || allRelCode == 404) {
            throw IllegalStateException(
                "No published GitHub Releases found yet for $cleanRepo. Push to main to build a release or use a Direct .apk URL."
            )
        }
        throw IllegalStateException("GitHub API returned HTTP $latestCode for $cleanRepo")
    }

    suspend fun downloadApkWithProgress(
        apkUrl: String,
        destination: File,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        destination.parentFile?.mkdirs()
        if (destination.exists()) destination.delete()

        val downloadClient = httpClient.newBuilder()
            .readTimeout(120, TimeUnit.SECONDS)
            .build()

        val request = Request.Builder()
            .url(apkUrl.trim())
            .header("User-Agent", "Rasagulla-Android/${AppMeta.APP_VERSION}")
            .build()

        downloadClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("APK download failed (HTTP ${response.code})")
            }
            val body = response.body ?: throw IllegalStateException("Empty APK response")
            val totalBytes = body.contentLength()
            var copiedBytes = 0L
            var lastPercent = -1

            body.byteStream().use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        copiedBytes += read
                        if (totalBytes > 0L) {
                            val pct = ((copiedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastPercent) {
                                lastPercent = pct
                                onProgress(pct)
                            }
                        }
                    }
                    output.flush()
                }
            }
            onProgress(100)
        }
        destination
    }

    private fun compareSemver(a: String, b: String): Int {
        val partsA = a.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val partsB = b.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    fun normalizeTmdbShowName(raw: String): String {
        return raw
            .replace(RX_TMDB_CHANNEL_SUFFIX, "")
            .replace(RX_TMDB_SEASON, "")
            .replace(RX_TMDB_NOISE, "")
            .replace(RX_TMDB_NUMERIC_DATE, "")
            .replace(RX_TMDB_TEXT_DATE, "")
            .replace(RX_WHITESPACE, " ")
            .trim()
            .ifBlank { raw.trim() }
    }

    fun tmdbCacheKey(raw: String): String = normalizeTmdbShowName(raw).lowercase()

    private fun isValidTmdbCredential(value: String): Boolean {
        val clean = value.trim()
        return clean.isNotBlank() && !clean.endsWith("_DEFAULT_VALUE")
    }

    fun resolveTmdbQueryAlias(showTitle: String): String {
        val rawLower = showTitle.trim().lowercase()
        val normalized = normalizeTmdbShowName(showTitle)
        val normLower = normalized.lowercase()
        return TMDB_ALIAS_MAP[rawLower]
            ?: TMDB_ALIAS_MAP[normLower]
            ?: TMDB_ALIAS_MAP.entries.firstOrNull { (k, _) -> rawLower.contains(k) || normLower.contains(k) }?.value
            ?: normalized
    }

    suspend fun lookupTmdbArtwork(showTitle: String, userTokenOrKey: String): TmdbArtwork? = withContext(Dispatchers.IO) {
        val cleanName = resolveTmdbQueryAlias(showTitle)
        if (cleanName.length < 2) return@withContext null

        val cred = listOf(
            userTokenOrKey,
            BuildConfig.TMDB_API_KEY,
            BuildConfig.TMDB_READ_ACCESS_TOKEN
        ).firstOrNull { isValidTmdbCredential(it) }?.trim() ?: return@withContext null

        val isBearer = cred.contains('.') || cred.length > 48
        val encoded = URLEncoder.encode(cleanName, "UTF-8")

        fun executeSearch(withTamilLang: Boolean, strictIndian: Boolean): TmdbArtwork? {
            val url = buildString {
                append("https://api.themoviedb.org/3/search/tv?")
                if (!isBearer) {
                    append("api_key=")
                    append(URLEncoder.encode(cred, "UTF-8"))
                    append("&")
                }
                append("query=")
                append(encoded)
                append("&include_adult=false&page=1")
                if (withTamilLang) {
                    append("&language=ta-IN")
                }
            }

            val reqBuilder = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "Rasagulla-Android/${AppMeta.APP_VERSION}")
            if (isBearer) {
                reqBuilder.header("Authorization", "Bearer $cred")
            }

            return runCatching {
                httpClient.newCall(reqBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val body = response.body?.string().orEmpty()
                    val root = JSONObject(body)
                    val results = root.optJSONArray("results") ?: return@use null
                    if (results.length() == 0) return@use null

                    var bestScore = Int.MIN_VALUE
                    var bestBackdrop: String? = null
                    var bestPoster: String? = null
                    val queryLower = cleanName.lowercase()

                    for (i in 0 until results.length()) {
                        val item = results.optJSONObject(i) ?: continue
                        val backdropPath = item.optString("backdrop_path", "").takeIf { it.startsWith("/") }
                        val posterPath = item.optString("poster_path", "").takeIf { it.startsWith("/") }
                        // Accept poster_path fallback whenever backdrop_path is null
                        if (backdropPath == null && posterPath == null) continue

                        val origLang = item.optString("original_language", "").lowercase()
                        var isIndia = false
                        val countries = item.optJSONArray("origin_country")
                        if (countries != null) {
                            for (c in 0 until countries.length()) {
                                if (countries.optString(c).equals("IN", ignoreCase = true)) {
                                    isIndia = true
                                    break
                                }
                            }
                        }
                        if (strictIndian && origLang != "ta" && !isIndia) continue

                        var score = 0
                        if (origLang == "ta") score += 100
                        if (isIndia) score += 60
                        val name = item.optString("name", "").lowercase()
                        val origName = item.optString("original_name", "").lowercase()
                        if (name == queryLower || origName == queryLower) score += 45
                        else if (name.contains(queryLower) || queryLower.contains(name)) score += 25
                        if (backdropPath != null) score += 15
                        if (posterPath != null) score += 10
                        // Favor top-ranked results slightly when scores tie
                        score -= i

                        if (score > bestScore) {
                            bestScore = score
                            bestBackdrop = backdropPath?.let { "https://image.tmdb.org/t/p/w780$it" }
                            bestPoster = posterPath?.let { "https://image.tmdb.org/t/p/w780$it" }
                        }
                    }

                    if (bestBackdrop != null || bestPoster != null) {
                        TmdbArtwork(
                            backdropUrl = bestBackdrop,
                            posterUrl = bestPoster,
                            found = true,
                            cachedAt = System.currentTimeMillis()
                        )
                    } else {
                        null
                    }
                }
            }.getOrNull()
        }

        // Pass 1: Tamil / Indian prioritized search
        val regional = executeSearch(withTamilLang = true, strictIndian = true)
        if (regional != null && regional.found) return@withContext regional

        // Pass 2: Relaxed retry without language or IN filter — pick top result with any valid image
        val relaxed = executeSearch(withTamilLang = false, strictIndian = false)
        if (relaxed != null && relaxed.found) return@withContext relaxed

        TmdbArtwork(found = false, cachedAt = System.currentTimeMillis())
    }

    suspend fun testTmdbConnection(userTokenOrKey: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val cred = listOf(
            userTokenOrKey,
            BuildConfig.TMDB_API_KEY,
            BuildConfig.TMDB_READ_ACCESS_TOKEN
        ).firstOrNull { isValidTmdbCredential(it) }?.trim()
            ?: return@withContext (false to "No TMDB key configured. Paste your TMDB API key above or set TMDB_API_KEY in AI Studio Secrets.")

        val isBearer = cred.contains('.') || cred.length > 48
        val encoded = URLEncoder.encode("Bigg Boss Tamil", "UTF-8")
        val url = buildString {
            append("https://api.themoviedb.org/3/search/tv?")
            if (!isBearer) {
                append("api_key=")
                append(URLEncoder.encode(cred, "UTF-8"))
                append("&")
            }
            append("query=")
            append(encoded)
            append("&include_adult=false&page=1")
        }

        val reqBuilder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "Rasagulla-Android/${AppMeta.APP_VERSION}")
        if (isBearer) {
            reqBuilder.header("Authorization", "Bearer $cred")
        }

        try {
            httpClient.newCall(reqBuilder.build()).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val statusMsg = runCatching { JSONObject(body).optString("status_message", "") }.getOrDefault("")
                    val detail = statusMsg.ifBlank { "HTTP ${response.code}" }
                    return@withContext (false to "TMDB error (${response.code}): $detail")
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

    fun isEpisodeFromToday(dateLabel: String): Boolean {
        val clean = dateLabel.trim().lowercase()
        if (clean.isBlank()) return false
        if (clean.contains("today") || clean.contains("live")) return true

        val cal = java.util.Calendar.getInstance()
        val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
        val month = cal.get(java.util.Calendar.MONTH) + 1
        val year = cal.get(java.util.Calendar.YEAR)
        val dd = day.toString().padStart(2, '0')
        val mm = month.toString().padStart(2, '0')
        val monthShort = MONTHS_SHORT[month - 1]
        val monthFull = MONTHS_FULL[month - 1]

        val patterns = listOf(
            "$dd-$mm-$year",
            "$day-$mm-$year",
            "$dd/$mm/$year",
            "$year-$mm-$dd",
            "$dd $monthShort $year",
            "$day $monthShort $year",
            "$dd-$monthShort-$year",
            "$dd $monthFull $year",
            "$day $monthFull $year",
            "$monthShort $dd, $year",
            "$monthShort $day, $year"
        )
        return patterns.any { clean.contains(it) }
    }
}
