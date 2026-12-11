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
import kotlinx.coroutines.Dispatchers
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
    }

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private data class CachedPage(val html: String, val timestamp: Long)
    private val htmlCache = ConcurrentHashMap<String, CachedPage>()

    fun getCatalogShows(): List<Show> = listOf(
        Show(
            id = "bigg_boss_live_247",
            title = "Bigg Boss 10 — 24/7 Live TV",
            subtitle = "Uninterrupted 24/7 house cameras & HD live feeds",
            channel = "Vijay TV • Live",
            posterUrl = "https://www.1tamilcrow.net/wp-content/uploads/2026/09/bigg-boss-season-10-live-2026-768x432-1-420x237.jpg",
            categoryUrl = "https://www.1tamilcrow.net/watch-live-stream-bigg-boss-tamil-season-10/",
            badge = "24/7 LIVE",
            isLive = true,
            directStreams = listOf(
                StreamSource(
                    label = "Live HLS Cam 1 (Primary HD)",
                    url = "https://newcdn.tamils.click/live1channel/index.m3u8",
                    quality = "LIVE HD",
                    isDirectVideo = true,
                    role = PlayerEngineRole.PRIMARY_JW,
                    engineLabel = "JW Primary",
                    requestHeaders = mapOf(
                        "Referer" to "https://www.1tamilcrow.net/",
                        "User-Agent" to USER_AGENT
                    )
                ),
                StreamSource(
                    label = "Live HLS Cam 2 (Backup HD)",
                    url = "https://newcdn.tamils.click/live2channel/index.m3u8",
                    quality = "LIVE HD",
                    isDirectVideo = true,
                    role = PlayerEngineRole.BACKUP_PLYR,
                    engineLabel = "Plyr Backup",
                    requestHeaders = mapOf(
                        "Referer" to "https://www.1tamilcrow.net/",
                        "User-Agent" to USER_AGENT
                    )
                ),
                StreamSource(
                    label = "Live Web Player 1 (NamTamil)",
                    url = "https://player4.namtamil.com/videos/abbd4fae-f28d-41c6-8ff0-1942faf3aec2",
                    quality = "WEB",
                    isDirectVideo = false,
                    role = PlayerEngineRole.MIRROR
                ),
                StreamSource(
                    label = "Live Web Player 2 (Mirror)",
                    url = "https://player4.spirituallifewell.com/videos/97e0c6a0-7edf-4050-81cc-d5b22203687a",
                    quality = "WEB",
                    isDirectVideo = false,
                    role = PlayerEngineRole.MIRROR
                )
            )
        ),
        Show(
            id = "bigg_boss_tamil",
            title = "Bigg Boss Tamil",
            subtitle = "Daily full episodes, weekend evictions & Vijay Sethupathi specials",
            channel = "Vijay TV",
            posterUrl = "https://www.1tamilcrow.net/wp-content/uploads/2026/09/biggboss10-420x237.jpg",
            categoryUrl = "https://www.1tamilcrow.net/category/bigg-boss-tamil/",
            badge = "SEASON 10",
            seasons = listOf(
                ShowSeason(
                    id = "bb_s10",
                    label = "Season 10",
                    url = "https://www.1tamilcrow.net/category/bigg-boss-tamil/",
                    sourceLabel = "1TamilCrow",
                    mirrorUrls = listOf("https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/")
                ),
                ShowSeason("bb_s9", "Season 9", "https://www.1tamilcrow.net/category/bigg-boss-tamil-season-9/", "1TamilCrow"),
                ShowSeason("bb_s8", "Season 8", "https://www.1tamilcrow.net/category/bigg-boss-season-8/", "1TamilCrow"),
                ShowSeason("bb_s7", "Season 7", "https://www.1tamilcrow.net/category/bigg-boss-tamil-7-live/", "1TamilCrow")
            )
        ),
        Show(
            id = "super_singer_s12",
            title = "Super Singer Season 12",
            subtitle = "Tamil Nadu's flagship singing reality show on Vijay TV",
            channel = "Vijay TV",
            posterUrl = "https://www.tamildhool.tech/wp-content/uploads/2026/05/ssj11.jpg",
            categoryUrl = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-12/",
            badge = "SEASON 12",
            seasons = listOf(
                ShowSeason(
                    id = "ss_s12",
                    label = "Season 12",
                    url = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-12/",
                    sourceLabel = "TamilDhool",
                    mirrorUrls = listOf("https://www.1tamilcrow.net/category/super-singer/")
                ),
                ShowSeason("ss_j11", "Junior S11", "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-junior/", "TamilDhool"),
                ShowSeason("ss_s10", "Senior S10", "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-10/", "TamilDhool")
            )
        ),
        Show(
            id = "second_love",
            title = "Second Love",
            subtitle = "Heartfelt Vijay TV romance & relationship reality show",
            channel = "Vijay TV",
            posterUrl = "https://www.tamildhool.tech/wp-content/uploads/2026/04/second-love.jpg",
            categoryUrl = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/second-love/",
            badge = "VIJAY TV",
            seasons = listOf(
                ShowSeason("sl_s1", "Latest Episodes", "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/second-love/", "TamilDhool")
            )
        ),
        Show(
            id = "saregamapa_seniors",
            title = "SaReGaMaPa Seniors",
            subtitle = "Soulful live Tamil musical battles on Zee Tamil",
            channel = "Zee Tamil",
            posterUrl = "https://www.tamildhool.tech/wp-content/uploads/2026/04/saregama.jpg",
            categoryUrl = "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-seniors/",
            badge = "ZEE TAMIL",
            seasons = listOf(
                ShowSeason("srgmp_seniors", "Seniors Latest", "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-seniors/", "TamilDhool")
            )
        ),
        Show(
            id = "tamizha_tamizha_s3",
            title = "Tamizha Tamizha S3",
            subtitle = "Thought-provoking Tamil debates & stories on Zee Tamil",
            channel = "Zee Tamil",
            posterUrl = "https://www.tamildhool.tech/wp-content/uploads/2026/04/tamizha.jpg",
            categoryUrl = "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
            badge = "SEASON 3",
            seasons = listOf(
                ShowSeason("tt_s3", "Season 3", "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/", "TamilDhool")
            )
        ),
        Show(
            id = "dance_jodi_dance",
            title = "Dance Jodi Dance",
            subtitle = "High-energy celebrity & contestant dance show on Zee Tamil",
            channel = "Zee Tamil",
            posterUrl = "https://www.tamildhool.tech/wp-content/uploads/2026/04/djd.jpg",
            categoryUrl = "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/",
            badge = "ZEE TAMIL",
            seasons = listOf(
                ShowSeason("djd_latest", "Latest Season", "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/", "TamilDhool")
            )
        ),
        Show(
            id = "tamil_idol",
            title = "Tamil Idol",
            subtitle = "Next-generation Tamil music competition on Sony Vizha",
            channel = "Sony Vizha",
            posterUrl = "https://www.tamildhool.tech/wp-content/uploads/2026/04/tamil-idol.jpg",
            categoryUrl = "https://www.tamildhool.tech/sony-vizha/sony-vizha-show/tamil-idol/",
            badge = "SONY VIZHA",
            seasons = listOf(
                ShowSeason("ti_latest", "Latest Episodes", "https://www.tamildhool.tech/sony-vizha/sony-vizha-show/tamil-idol/", "TamilDhool")
            )
        ),
        Show(
            id = "cooku_with_comali",
            title = "Cooku with Comali",
            subtitle = "Comedy cooking madness with your favorite Comalis",
            channel = "Vijay TV",
            posterUrl = "https://www.tamildhool.tech/wp-content/uploads/2026/04/cwc7.jpg",
            categoryUrl = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
            badge = "SEASON 7",
            seasons = listOf(
                ShowSeason(
                    id = "cwc_s7",
                    label = "Season 7",
                    url = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
                    sourceLabel = "TamilDhool",
                    mirrorUrls = listOf("https://www.1tamilcrow.net/category/cooku-with-comali/")
                ),
                ShowSeason("cwc_s6", "Season 6", "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali-s6/", "TamilDhool"),
                ShowSeason("cwc_s5", "Season 5", "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali-s5/", "TamilDhool"),
                ShowSeason("cwc_s4", "Season 4", "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali-season-4/", "TamilDhool")
            )
        ),
        Show(
            id = "neeya_naana",
            title = "Neeya Naana",
            subtitle = "Iconic weekly Tamil debate show on Vijay TV",
            channel = "Vijay TV",
            posterUrl = "https://www.tamildhool.tech/wp-content/uploads/2025/07/nn.jpg",
            categoryUrl = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/",
            badge = "TALK SHOW",
            seasons = listOf(
                ShowSeason(
                    id = "nn_latest",
                    label = "Latest Episodes",
                    url = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/",
                    sourceLabel = "TamilDhool",
                    mirrorUrls = listOf("https://www.1tamilcrow.net/category/neeya-naana/")
                ),
                ShowSeason("nn_archive", "Classic Archive", "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/page/2/", "TamilDhool")
            )
        ),
        Show(
            id = "celebrity_masterchef",
            title = "Celebrity MasterChef Tamil",
            subtitle = "High-stakes culinary battles with Tamil stars",
            channel = "Sony Vizha",
            posterUrl = "https://www.tamildhool.tech/wp-content/uploads/2026/10/chef.jpg",
            categoryUrl = "https://www.tamildhool.tech/sony-vizha/sony-vizha-show/celebrity-master-chef-tamil/",
            badge = "SONY VIZHA",
            seasons = listOf(
                ShowSeason("cmc_s1", "Season 1", "https://www.tamildhool.tech/sony-vizha/sony-vizha-show/celebrity-master-chef-tamil/", "TamilDhool")
            )
        )
    )

    fun getShowById(id: String): Show? = getCatalogShows().firstOrNull { it.id == id }

    fun clearHtmlCache() {
        htmlCache.clear()
    }

    suspend fun fetchEpisodesPage(
        show: Show,
        season: ShowSeason? = null,
        explicitPageUrl: String? = null,
        forceRefresh: Boolean = false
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
            buildList {
                if (season != null) {
                    add(season.url)
                    addAll(season.mirrorUrls)
                } else {
                    add(show.categoryUrl)
                }
            }.filter { it.isNotBlank() }.distinct()
        }

        for (targetUrl in candidateUrls) {
            val html = fetchHtml(targetUrl, forceRefresh = forceRefresh) ?: continue
            val doc = Jsoup.parse(html, targetUrl)
            val episodes = parseEpisodesFromDocument(doc, show.title, show.channel, show.posterUrl)
            if (episodes.isNotEmpty()) {
                val nextPage = extractNextPageUrl(doc, targetUrl)
                return@withContext EpisodePageResult(episodes, nextPage)
            }
        }
        EpisodePageResult(emptyList(), null)
    }

    suspend fun extractCustomShow(
        rawUrl: String,
        onPhase: ((String) -> Unit)? = null
    ): CustomLibraryShow = withContext(Dispatchers.IO) {
        val cleanUrl = rawUrl.trim()
        require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
            "Invalid URL format"
        }

        onPhase?.invoke("fetching")
        val html = fetchHtml(cleanUrl, forceRefresh = true)
            ?: throw IllegalStateException("Could not fetch page")

        onPhase?.invoke("parsing")
        val doc = Jsoup.parse(html, cleanUrl)

        val pageTitle = extractReliableShowTitle(doc, cleanUrl)

        val channel = detectChannel(cleanUrl, pageTitle)
        val ogImage = normalizeImageUrl(
            doc.selectFirst("meta[property=og:image]")?.attr("content")?.trim().orEmpty(),
            cleanUrl
        )
        val episodes = parseEpisodesFromDocument(doc, pageTitle, channel, ogImage)

        val finalEpisodes = if (episodes.isNotEmpty()) {
            episodes
        } else {
            // Treat single episode page as a 1-episode custom show
            listOf(
                Episode(
                    id = cleanUrl.hashCode().toString(),
                    title = cleanTitle(pageTitle),
                    url = cleanUrl,
                    dateLabel = extractDateFromTitle(pageTitle).ifBlank { "Latest" },
                    thumbnailUrl = ogImage,
                    showTitle = pageTitle,
                    channelBadge = channel
                )
            )
        }

        val coverArtwork = ogImage.ifBlank {
            finalEpisodes.firstOrNull { it.thumbnailUrl.isNotBlank() }?.thumbnailUrl.orEmpty()
        }
        val nextPage = extractNextPageUrl(doc, cleanUrl)

        val slugId = "custom_" + cleanUrl.lowercase()
            .replace(Regex("""https?://(www\.)?"""), "")
            .replace(Regex("""[^a-z0-9]+"""), "_")
            .trim('_')
            .take(44)

        CustomLibraryShow(
            id = slugId,
            title = pageTitle,
            channel = channel,
            coverArtwork = coverArtwork,
            sourceUrl = cleanUrl,
            episodes = finalEpisodes,
            nextPageUrl = nextPage,
            updatedAt = System.currentTimeMillis()
        )
    }

    private fun parseEpisodesFromDocument(
        doc: Document,
        showTitle: String,
        defaultChannel: String,
        fallbackPoster: String
    ): List<Episode> {
        val results = mutableListOf<Episode>()
        val seenUrls = mutableSetOf<String>()

        val articleSelectors = listOf(
            "article",
            "div.post",
            "div.td_module_wrap",
            "div.jeg_post",
            "li.post-item",
            "div.post-item"
        )

        val nodes = articleSelectors.asSequence()
            .map { doc.select(it) }
            .firstOrNull { it.isNotEmpty() }
            ?: doc.select("h2 a, h3 a")

        for (el in nodes) {
            val link = if (el.tagName() == "a") el else {
                el.selectFirst("h2 a, h3 a, .entry-title a, .post-title a, a[rel=bookmark], a[href]")
            } ?: continue

            val href = link.absUrl("href").trim()
            if (href.isBlank() || !href.startsWith("http")) continue
            if (href.contains("/category/") || href.contains("/tag/") || href.contains("/page/") || href.contains("#")) continue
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

        val currentPageNum = Regex("""/page/(\d+)/?""").find(currentUrl)?.groupValues?.get(1)?.toIntOrNull() ?: 1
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

    private fun extractReliableShowTitle(doc: Document, cleanUrl: String): String {
        val genericSiteTitles = setOf(
            "tamildhool", "tamil dhool", "1tamilcrow", "tamilcrow", "5movierulz",
            "movierulz", "tamilgun", "arivumani", "home", "tamil tv", "tamil tv shows",
            "watch tamil tv shows", "vijay tv", "zee tamil", "sun tv", "sony vizha", "colors tamil"
        )

        fun normalizeHeading(raw: String): String {
            return raw
                .replace(Regex("""\s*[-|–:]\s*(TamilDhool|1TamilCrow|5MovieRulz|TamilGun|Watch Online).*$""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""^(Category|Tag|Archives?|Show)\s*:\s*""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""\s+"""), " ")
                .trim()
        }

        fun isValidShowHeading(candidate: String): Boolean {
            if (candidate.length < 3 || candidate.length > 90) return false
            val lower = candidate.lowercase()
            if (lower in genericSiteTitles) return false
            if (Regex("""^(tamildhool|1tamilcrow|5movierulz)\b""").containsMatchIn(lower) && candidate.split(" ").size <= 2) {
                return false
            }
            return true
        }

        val specificSelectors = listOf(
            "h1.page-title",
            "h1.entry-title",
            "h1.archive-title",
            "h1.td-page-title",
            "h1.jeg_cat_title",
            ".page-header h1",
            "main h1",
            "article h1"
        )
        for (selector in specificSelectors) {
            val text = doc.selectFirst(selector)?.text()?.let(::normalizeHeading).orEmpty()
            if (isValidShowHeading(text)) return text
        }

        // Scan remaining h1 tags while skipping site logo/brand headers
        for (h1 in doc.select("h1")) {
            val text = normalizeHeading(h1.text())
            if (isValidShowHeading(text)) return text
        }

        // Fallback cleanly to URL slug rather than generic <title>
        return deriveTitleFromUrl(cleanUrl)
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
                if (Regex("""^s\d+$""", RegexOption.IGNORE_CASE).matches(part)) {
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
                val year = Regex("""(202[0-9]|201[0-9])""").find(rawTitle)?.value ?: "Tamil"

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

    private fun fallbackMovies(): List<Show> = listOf(
        Show(
            id = "movie_maaya_oviyan",
            title = "Maaya Oviyan",
            subtitle = "2026 • Tamil Cinema",
            channel = "5MovieRulz",
            posterUrl = "https://www.5movierulz.green/uploads/Maaya-Oviyan-Tamil.jpg",
            categoryUrl = "https://www.5movierulz.green/maaya-oviyan-2026-tamil-movie-watch-online-free/",
            badge = "HDRip",
            isMovie = true,
            qualityTag = "HDRip"
        ),
        Show(
            id = "movie_ranabaali",
            title = "Ranabaali",
            subtitle = "2026 • Tamil Cinema",
            channel = "5MovieRulz",
            posterUrl = "https://www.5movierulz.green/uploads/Ranabaali-Tamil.jpg",
            categoryUrl = "https://www.5movierulz.green/ranabaali-2026-tamil-movie-watch-online-free/",
            badge = "1080p",
            isMovie = true,
            qualityTag = "1080p"
        ),
        Show(
            id = "movie_sandakari",
            title = "Sandakari",
            subtitle = "2026 • Tamil Cinema",
            channel = "5MovieRulz",
            posterUrl = "https://www.5movierulz.green/uploads/Sandakari-Tamil.jpg",
            categoryUrl = "https://www.5movierulz.green/sandakari-2026-tamil-movie-watch-online-free/",
            badge = "HDRip",
            isMovie = true,
            qualityTag = "HDRip"
        ),
        Show(
            id = "movie_adaikalam",
            title = "Adaikalam",
            subtitle = "2026 • Tamil Cinema",
            channel = "5MovieRulz",
            posterUrl = "https://www.5movierulz.green/uploads/Adaikalam-Tamil.jpg",
            categoryUrl = "https://www.5movierulz.green/adaikalam-2026-tamil-movie-watch-online-free/",
            badge = "HD",
            isMovie = true,
            qualityTag = "HD"
        )
    )

    suspend fun resolveStreams(
        pageUrl: String,
        episodeTitle: String = "",
        presetStreams: List<StreamSource> = emptyList(),
        onStage: ((StreamExtractionStage) -> Unit)? = null
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val found = mutableListOf<StreamSource>()
        val seenUrls = mutableSetOf<String>()

        fun addStream(source: StreamSource) {
            val clean = source.url.trim()
            if (clean.startsWith("http") && seenUrls.add(clean)) {
                found.add(source.copy(url = clean))
            }
        }

        presetStreams.forEach { addStream(it) }

        if (pageUrl.contains(".m3u8", ignoreCase = true) || pageUrl.contains(".mp4", ignoreCase = true)) {
            onStage?.invoke(StreamExtractionStage.RESOLVING_PRIMARY)
            addStream(
                StreamSource(
                    label = "Primary Direct Stream",
                    url = pageUrl,
                    quality = "1080p",
                    isDirectVideo = true,
                    role = PlayerEngineRole.PRIMARY_JW,
                    engineLabel = "JW Primary",
                    requestHeaders = mapOf("User-Agent" to USER_AGENT)
                )
            )
            return@withContext found
        }

        onStage?.invoke(StreamExtractionStage.FETCHING_PAGE)
        val pageHtml = fetchHtml(pageUrl, forceRefresh = true)
        if (!pageHtml.isNullOrBlank()) {
            onStage?.invoke(StreamExtractionStage.RESOLVING_PRIMARY)
            extractStreamsFromPageHtml(pageHtml, pageUrl).forEach { addStream(it) }
        }

        if (found.none { it.isDirectVideo } && episodeTitle.isNotBlank()) {
            onStage?.invoke(StreamExtractionStage.SWITCHING_BACKUP)
            probeAlternatePortals(episodeTitle).forEach { addStream(it) }
        }

        if (found.none { it.isDirectVideo }) {
            onStage?.invoke(StreamExtractionStage.SWITCHING_BACKUP)
        }

        if (pageUrl.startsWith("http")) {
            addStream(
                StreamSource(
                    label = "Backup Web Player",
                    url = pageUrl,
                    quality = "WEB",
                    isDirectVideo = false,
                    role = PlayerEngineRole.MIRROR,
                    engineLabel = "Web Fallback"
                )
            )
        }

        // Order: PRIMARY_JW direct -> BACKUP_PLYR direct -> other direct -> web embeds
        found.sortedWith(
            compareByDescending<StreamSource> { it.isDirectVideo }
                .thenBy {
                    when (it.role) {
                        PlayerEngineRole.PRIMARY_JW -> 0
                        PlayerEngineRole.BACKUP_PLYR -> 1
                        PlayerEngineRole.MIRROR -> 2
                    }
                }
        )
    }

    private fun extractStreamsFromPageHtml(html: String, baseUrl: String): List<StreamSource> {
        val streams = mutableListOf<StreamSource>()
        val seen = mutableSetOf<String>()
        val doc = Jsoup.parse(html, baseUrl)

        fun push(source: StreamSource) {
            if (source.url.startsWith("http") && seen.add(source.url)) {
                streams.add(source)
            }
        }

        // 1. Recommended Player (JW Player / TamilDhool BunnyCDN primary HLS)
        val bunnyRegex = Regex("""https?://(vz-[a-zA-Z0-9\-]+\.b-cdn\.net)/([a-f0-9\-]{8,})/""")
        bunnyRegex.findAll(html).forEachIndexed { idx, match ->
            val host = match.groupValues[1]
            val uuid = match.groupValues[2]
            push(
                StreamSource(
                    label = if (idx == 0) "Recommended Player (JW HLS)" else "Alternative Player ${idx + 1} (Plyr HLS)",
                    url = "https://$host/$uuid/playlist.m3u8",
                    quality = "1080p HLS",
                    isDirectVideo = true,
                    role = if (idx == 0) PlayerEngineRole.PRIMARY_JW else PlayerEngineRole.BACKUP_PLYR,
                    engineLabel = if (idx == 0) "JW Player" else "Plyr Player",
                    requestHeaders = mapOf(
                        "Referer" to "https://www.tamildhool.tech/",
                        "Origin" to "https://www.tamildhool.tech",
                        "User-Agent" to USER_AGENT
                    )
                )
            )
        }

        // 2. Alternative Player / VibrantPulseLab & TeamsToday
        val vplThumbRegex = Regex("""media\.vibrantpulselab\.com/thumbs/([a-zA-Z0-9_\-]+)\.(?:webp|jpg|png)""")
        vplThumbRegex.findAll(html).forEach { match ->
            val vid = match.groupValues[1]
            push(
                StreamSource(
                    label = "Alternative Player (Plyr HLS)",
                    url = "https://media.vibrantpulselab.com/videos/$vid/playlist.m3u8",
                    quality = "1080p HLS",
                    isDirectVideo = true,
                    role = if (streams.none { it.role == PlayerEngineRole.PRIMARY_JW }) PlayerEngineRole.PRIMARY_JW else PlayerEngineRole.BACKUP_PLYR,
                    engineLabel = "Plyr Player",
                    requestHeaders = mapOf(
                        "Referer" to baseUrl,
                        "User-Agent" to USER_AGENT
                    )
                )
            )
        }
        val teamsTodayRegex = Regex("""teamstoday\.com/\?video=([a-zA-Z0-9_\-]+)""")
        teamsTodayRegex.findAll(html).forEach { match ->
            val vid = match.groupValues[1]
            push(
                StreamSource(
                    label = "Alternative Player (TeamsToday HLS)",
                    url = "https://media.vibrantpulselab.com/videos/$vid/playlist.m3u8",
                    quality = "720p HLS",
                    isDirectVideo = true,
                    role = PlayerEngineRole.BACKUP_PLYR,
                    engineLabel = "Plyr Player",
                    requestHeaders = mapOf(
                        "Referer" to "https://teamstoday.com/",
                        "User-Agent" to USER_AGENT
                    )
                )
            )
        }

        // 3. Direct <video> / <source> tags & JWPlayer/Plyr script configs
        doc.select("video source[src], video[src]").forEachIndexed { idx, el ->
            val src = el.absUrl("src").ifBlank { el.attr("src") }
            if (src.startsWith("http")) {
                val isPrimary = idx == 0 && streams.none { it.role == PlayerEngineRole.PRIMARY_JW }
                push(
                    StreamSource(
                        label = if (isPrimary) "Recommended Player (JW)" else "Alternative Player (Plyr)",
                        url = src,
                        quality = if (src.contains(".m3u8")) "1080p HLS" else "HD MP4",
                        isDirectVideo = true,
                        role = if (isPrimary) PlayerEngineRole.PRIMARY_JW else PlayerEngineRole.BACKUP_PLYR,
                        engineLabel = if (isPrimary) "JW Player" else "Plyr Player",
                        requestHeaders = mapOf("Referer" to baseUrl, "User-Agent" to USER_AGENT)
                    )
                )
            }
        }
        extractDirectMediaUrls(html, baseUrl, "Direct Stream").forEachIndexed { idx, src ->
            val role = when {
                idx == 0 && streams.none { it.role == PlayerEngineRole.PRIMARY_JW } -> PlayerEngineRole.PRIMARY_JW
                streams.none { it.role == PlayerEngineRole.BACKUP_PLYR } -> PlayerEngineRole.BACKUP_PLYR
                else -> PlayerEngineRole.MIRROR
            }
            push(src.copy(role = role, engineLabel = if (role == PlayerEngineRole.PRIMARY_JW) "JW Player" else "Plyr Player"))
        }

        // 4. Inspect iframes & alternate player tabs (JW Player / Plyr Player / Vimeo / OK.ru / Dailymotion / Streamlare / Streamwish)
        val embedUrls = linkedSetOf<String>()
        doc.select("iframe[src], iframe[data-src], iframe[data-lazy-src]").forEach { iframe ->
            val src = iframe.absUrl("src")
                .ifBlank { iframe.absUrl("data-src") }
                .ifBlank { iframe.absUrl("data-lazy-src") }
            if (src.startsWith("http")) embedUrls.add(src)
        }
        doc.select("a[href]").forEach { a ->
            val href = a.absUrl("href")
            if (isKnownVideoHost(href)) {
                embedUrls.add(href)
            }
        }

        embedUrls.take(8).forEachIndexed { idx, embedUrl ->
            extractFromEmbed(embedUrl, baseUrl).forEach { src ->
                val assignedRole = when {
                    idx == 0 && streams.none { it.role == PlayerEngineRole.PRIMARY_JW } -> PlayerEngineRole.PRIMARY_JW
                    streams.none { it.role == PlayerEngineRole.BACKUP_PLYR } -> PlayerEngineRole.BACKUP_PLYR
                    else -> PlayerEngineRole.MIRROR
                }
                val engine = if (assignedRole == PlayerEngineRole.PRIMARY_JW) "JW Player" else "Plyr Player"
                push(src.copy(role = assignedRole, engineLabel = engine))
            }
        }

        return streams
    }

    private fun isKnownVideoHost(url: String): Boolean {
        val lower = url.lowercase()
        return listOf(
            "vcdnlare.com", "streamlare", "hglink.to", "minochinos.com", "filelions",
            "streamwish", "vidhide", "morencius", "player.vimeo.com", "ok.ru/videoembed",
            "dailymotion.com/embed", "geo.dailymotion.com", "namtamil.com", "spirituallifewell.com",
            "teamstoday.com", "tamildhool", "jwplayer", "plyr"
        ).any { lower.contains(it) }
    }

    private fun extractFromEmbed(embedUrl: String, referer: String): List<StreamSource> {
        val lower = embedUrl.lowercase()
        val found = mutableListOf<StreamSource>()

        if (lower.contains("dailymotion.com")) {
            val dmId = Regex("""(?:video/|video=)([a-zA-Z0-9]+)""").find(embedUrl)?.groupValues?.get(1)
            if (!dmId.isNullOrBlank()) {
                val meta = fetchHtml("https://www.dailymotion.com/player/metadata/video/$dmId", referer = embedUrl)
                if (!meta.isNullOrBlank()) {
                    val m3u8 = Regex("""https?:\\?/\\?/[^"'\s]+\.m3u8[^"'\s]*""").find(meta)?.value
                        ?.replace("\\/", "/")
                    if (!m3u8.isNullOrBlank()) {
                        found.add(
                            StreamSource(
                                label = "Dailymotion HD",
                                url = m3u8,
                                quality = "HD HLS",
                                isDirectVideo = true,
                                requestHeaders = mapOf("Referer" to "https://www.dailymotion.com/", "User-Agent" to USER_AGENT)
                            )
                        )
                        return found
                    }
                }
            }
        }

        if (lower.contains("spirituallifewell.com") || lower.contains("namtamil.com")) {
            val vidId = Regex("""/videos/([a-f0-9\-]+)""").find(embedUrl)?.groupValues?.get(1)
            if (!vidId.isNullOrBlank()) {
                val host = Regex("""https?://[^/]+""").find(embedUrl)?.value.orEmpty()
                val resolveJson = fetchHtml("$host/api/playback/resolve?videoId=$vidId", referer = embedUrl)
                if (!resolveJson.isNullOrBlank()) {
                    extractDirectMediaUrls(resolveJson.replace("\\/", "/"), embedUrl, "Live Mirror HLS")
                        .forEach { found.add(it) }
                }
            }
        }

        val embedHtml = fetchHtml(embedUrl, referer = referer) ?: return found

        if (lower.contains("vimeo.com")) {
            val vimeoUrls = Regex("""https?:\\?/\\?/[^"'\s\\]+(?:playlist\.m3u8|avc_url[^"'\s\\]*)[^"'\s\\]*""")
                .findAll(embedHtml)
                .map { it.value.replace("\\/", "/").replace("sf=fmp4", "sf=ts") }
                .distinct()
                .toList()
            vimeoUrls.forEachIndexed { idx, u ->
                if (u.contains(".m3u8") || u.contains(".mp4")) {
                    found.add(
                        StreamSource(
                            label = "Vimeo HD ${idx + 1}",
                            url = u,
                            quality = "1080p",
                            isDirectVideo = true,
                            requestHeaders = mapOf("Referer" to "https://player.vimeo.com/", "User-Agent" to USER_AGENT)
                        )
                    )
                }
            }
            if (found.isNotEmpty()) return found
        }

        if (lower.contains("ok.ru")) {
            val unescaped = embedHtml
                .replace("&quot;", "\"")
                .replace("\\u0026", "&")
                .replace("\\/", "/")
                .replace("\\\\", "\\")
            Regex("""hlsManifestUrl\\?"?:\\?"?(https?://[^"'\s\\]+)""").find(unescaped)?.let { m ->
                found.add(
                    StreamSource(
                        label = "OK.ru Direct HLS",
                        url = m.groupValues[1],
                        quality = "HD HLS",
                        isDirectVideo = true,
                        requestHeaders = mapOf("Referer" to "https://ok.ru/", "User-Agent" to USER_AGENT)
                    )
                )
            }
            if (found.isNotEmpty()) return found
        }

        if (lower.contains("vcdnlare.com") || lower.contains("streamlare")) {
            val doc = Jsoup.parse(embedHtml, embedUrl)
            doc.select("source[src]").forEach { srcEl ->
                val url = srcEl.absUrl("src").ifBlank { srcEl.attr("src") }
                if (url.startsWith("http")) {
                    found.add(
                        StreamSource(
                            label = "Streamlare HD",
                            url = url,
                            quality = "1080p",
                            isDirectVideo = true,
                            requestHeaders = mapOf("Referer" to embedUrl, "User-Agent" to USER_AGENT)
                        )
                    )
                }
            }
        }

        if (embedHtml.contains("eval(function(p,a,c,k,e,d)")) {
            val unpacked = unpackDeanEdwards(embedHtml)
            if (unpacked.isNotBlank()) {
                extractDirectMediaUrls(unpacked, embedUrl, "HD Mirror Server").forEach { found.add(it) }
            }
        }

        extractDirectMediaUrls(embedHtml.replace("\\/", "/"), embedUrl, "Embedded HD Stream")
            .forEach { src ->
                if (found.none { it.url == src.url }) found.add(src)
            }

        if (found.isEmpty() && isKnownVideoHost(embedUrl)) {
            found.add(
                StreamSource(
                    label = "Web Embed (${hostName(embedUrl)})",
                    url = embedUrl,
                    quality = "WEB",
                    isDirectVideo = false
                )
            )
        }

        return found
    }

    private fun probeAlternatePortals(episodeTitle: String): List<StreamSource> {
        val query = episodeTitle
            .replace(Regex("""\b(Watch Online|Full Episode|Tamil Show|HD|Free)\b""", RegexOption.IGNORE_CASE), "")
            .trim()
            .take(45)
        if (query.length < 5) return emptyList()

        val encoded = URLEncoder.encode(query, "UTF-8")
        val portals = listOf(
            "https://www.tamildhool.tech/?s=$encoded",
            "https://www.1tamilcrow.net/?s=$encoded",
            "https://www.arivumani.net/?s=$encoded",
            "https://tamilgun.now/?s=$encoded"
        )

        for (searchUrl in portals) {
            val searchHtml = fetchHtml(searchUrl) ?: continue
            val doc = Jsoup.parse(searchHtml, searchUrl)
            val firstPostUrl = doc.selectFirst("article h2 a, article h3 a, .entry-title a, .post-title a")
                ?.absUrl("href")
                ?.takeIf { it.startsWith("http") } ?: continue

            val postHtml = fetchHtml(firstPostUrl, referer = searchUrl) ?: continue
            val streams = extractStreamsFromPageHtml(postHtml, firstPostUrl)
            if (streams.any { it.isDirectVideo }) {
                return streams.map { it.copy(label = "${it.label} (${hostName(firstPostUrl)})") }
            }
        }
        return emptyList()
    }

    private fun extractDirectMediaUrls(text: String, referer: String, labelPrefix: String): List<StreamSource> {
        val results = mutableListOf<StreamSource>()
        val seen = mutableSetOf<String>()
        val mediaRegex = Regex("""https?://[^\s"'<>\\]+\.(?:m3u8|mp4)(?:\?[^\s"'<>\\]*)?""", RegexOption.IGNORE_CASE)

        mediaRegex.findAll(text).forEach { match ->
            val url = match.value.trimEnd(',', ';', ')', ']')
            val lower = url.lowercase()
            if (lower.contains(".jpg") || lower.contains(".png") || lower.contains("thumb") || lower.contains("preview")) {
                return@forEach
            }
            if (seen.add(url)) {
                val isHls = lower.contains(".m3u8")
                results.add(
                    StreamSource(
                        label = "$labelPrefix ${results.size + 1}",
                        url = url,
                        quality = if (isHls) "HD HLS" else "HD MP4",
                        isDirectVideo = true,
                        requestHeaders = mapOf(
                            "Referer" to referer,
                            "User-Agent" to USER_AGENT
                        )
                    )
                )
            }
        }
        return results
    }

    private fun unpackDeanEdwards(html: String): String {
        val regex = Regex(
            """eval\(function\(p,a,c,k,e,[dr]\)\{.*?\}\('((?:\\'|[^'])*)',\s*(\d+),\s*(\d+),\s*'((?:\\'|[^'])*)'\.split\('\|'\)""",
            setOf(RegexOption.DOT_MATCHES_ALL)
        )
        val sb = StringBuilder()
        regex.findAll(html).forEach { match ->
            val payload = match.groupValues[1].replace("\\'", "'").replace("\\\\", "\\")
            val radix = match.groupValues[2].toIntOrNull() ?: return@forEach
            val count = match.groupValues[3].toIntOrNull() ?: return@forEach
            val symtab = match.groupValues[4].split("|")

            val unpacked = Regex("""\b\w+\b""").replace(payload) { wordMatch ->
                val token = wordMatch.value
                val idx = decodeBase(token, radix)
                if (idx in 0 until count && idx < symtab.size && symtab[idx].isNotEmpty()) {
                    symtab[idx]
                } else {
                    token
                }
            }
            sb.append(unpacked).append('\n')
        }
        return sb.toString()
    }

    private fun decodeBase(token: String, radix: Int): Int {
        val alphabet = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"
        var value = 0
        for (ch in token) {
            val digit = alphabet.indexOf(ch)
            if (digit < 0 || digit >= radix) return -1
            value = value * radix + digit
        }
        return value
    }

    private fun fetchHtml(url: String, referer: String? = null, forceRefresh: Boolean = false): String? {
        if (!forceRefresh) {
            htmlCache[url]?.let { cached ->
                if (System.currentTimeMillis() - cached.timestamp < CACHE_TTL_MS) {
                    return cached.html
                }
            }
        }

        return runCatching {
            val builder = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")

            if (!referer.isNullOrBlank()) {
                builder.header("Referer", referer)
            }

            httpClient.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string()
                if (!body.isNullOrBlank()) {
                    htmlCache[url] = CachedPage(body, System.currentTimeMillis())
                }
                body
            }
        }.getOrNull()
    }

    private fun cleanTitle(raw: String): String {
        return raw
            .replace(Regex("""\s+"""), " ")
            .replace(Regex("""Watch Online.*$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { raw.trim() }
    }

    private fun cleanMovieTitle(raw: String): String {
        return raw
            .replace(Regex("""\s*\(\d{4}\).*$"""), "")
            .replace(Regex("""Full Movie.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""Watch Online.*$""", RegexOption.IGNORE_CASE), "")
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
        val match = Regex("""\b(\d{1,2}[-/ ]\w{3,9}[-/ ]\d{2,4}|\d{1,2}[-/]\d{1,2}[-/]\d{2,4})\b""").find(title)
        return match?.value ?: ""
    }

    private fun hostName(url: String): String {
        return Regex("""https?://(?:www\.)?([^/]+)""").find(url)?.groupValues?.get(1) ?: "Web"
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
                val parts = entry.split(Regex("""\s+"""))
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

            var apkUrl: String? = null
            var apkName: String? = null
            val assets = root.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val url = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("http")) {
                        apkUrl = url
                        apkName = name
                        break
                    }
                }
            }

            return OtaReleaseInfo(
                version = remoteVersion,
                hasUpdate = compareSemver(remoteVersion, AppMeta.APP_VERSION) > 0,
                releaseNotes = notes,
                apkDownloadUrl = apkUrl,
                apkFileName = apkName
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

        // 2. Any GitHub Release including pre-releases (/releases?per_page=10)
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

        // 3. Fallback: Latest committed .apk file in the repository root (/contents)
        val (contentsCode, contentsBody) = githubGet("https://api.github.com/repos/$cleanRepo/contents")
        if (contentsCode in 200..299 && contentsBody.trim().startsWith("[")) {
            val items = JSONArray(contentsBody)
            val apkCandidates = mutableListOf<Pair<String, String>>()
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                if (item.optString("type") != "file") continue
                val name = item.optString("name", "")
                val downloadUrl = item.optString("download_url", "")
                if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.startsWith("http")) {
                    apkCandidates.add(name to downloadUrl)
                }
            }
            val best = apkCandidates
                .sortedWith(
                    compareByDescending<Pair<String, String>> { it.first.startsWith("Rasagulla", ignoreCase = true) }
                        .thenByDescending { it.first }
                )
                .firstOrNull()
            if (best != null) {
                val (fileName, downloadUrl) = best
                return@withContext OtaReleaseInfo(
                    version = fileName.removeSuffix(".apk"),
                    hasUpdate = true,
                    releaseNotes = "Latest APK found in $cleanRepo repository ($fileName).",
                    apkDownloadUrl = downloadUrl,
                    apkFileName = fileName
                )
            }
            throw IllegalStateException(
                "No published GitHub Release or .apk file found in $cleanRepo. Run the Build & Release workflow or attach an .apk to a GitHub Release."
            )
        }

        if (contentsCode == 404) {
            throw IllegalStateException(
                "Repository $cleanRepo not found or is private. Make the repo Public to use GitHub OTA updates, or paste a Direct .apk URL below."
            )
        }
        throw IllegalStateException("GitHub API returned HTTP $contentsCode for $cleanRepo")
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
            .replace(Regex("""[—–\-|].*(24/7|Live TV|Vijay TV|Zee Tamil|Sony Vizha|Sun TV|Colors Tamil).*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\b(Season|S)\s*\d+\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\b(Vijay TV|Star Vijay|Zee Tamil|Sony Vizha|Sun TV|Colors Tamil|TamilDhool|1TamilCrow|Watch Online|Full Episode|HD|Live TV|24/7)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\b\d{1,2}[-/]\d{1,2}[-/]\d{2,4}\b"""), "")
            .replace(Regex("""\b\d{1,2}\s+(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\s+\d{2,4}\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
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
        val aliasMap = mapOf(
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
        return aliasMap[rawLower]
            ?: aliasMap[normLower]
            ?: aliasMap.entries.firstOrNull { (k, _) -> rawLower.contains(k) || normLower.contains(k) }?.value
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
        val monthShort = arrayOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")[month - 1]
        val monthFull = arrayOf("january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december")[month - 1]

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
