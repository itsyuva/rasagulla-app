package com.example.repository

import com.example.model.Episode
import com.example.model.EpisodePageResult
import com.example.model.Show
import com.example.model.ShowSeason
import com.example.model.TvSourceProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URI
import java.util.Calendar

/**
 * Episode listing scraper, title/date parser, pagination extractor, and best-resolution image helper.
 */
internal class EpisodeScraper(
    private val htmlFetcher: HtmlFetcher
) {
    private data class ParsedEpisodeTitle(val title: String, val date: String)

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
            val sourceMap = season?.sourceUrls.orEmpty().ifEmpty { show.sourceUrls }
            val providerOrder = when (preferredProvider) {
                TvSourceProvider.TAMILDHOOL -> listOf("tamildhool", "backup", "tamilsiragu")
                TvSourceProvider.TAMILSIRAGU -> listOf("tamilsiragu", "backup", "tamildhool")
                TvSourceProvider.BACKUP -> listOf("backup", "tamilsiragu", "tamildhool")
            }
            buildList {
                providerOrder.forEach { key -> sourceMap[key]?.takeIf { it.isNotBlank() }?.let { add(it) } }
                if (season != null) {
                    add(season.url)
                    addAll(season.mirrorUrls)
                } else {
                    add(show.categoryUrl)
                }
            }.filter { it.isNotBlank() }.distinct()
        }

        var weakSingleFallback: EpisodePageResult? = null
        val showKeywords = show.title.lowercase()
            .replace(RX_SHOW_STOPWORDS, " ")
            .split(RX_NON_ALNUM)
            .filter { it.length >= 3 }
            .distinct()
        val minKeywordHits = if (showKeywords.size >= 2) 2 else 1

        for (targetUrl in candidateUrls) {
            val html = htmlFetcher.fetchHtml(targetUrl, forceRefresh = forceRefresh) ?: continue
            val doc = Jsoup.parse(html, targetUrl)
            val isSinglePost = doc.selectFirst("body.single, body.single-post") != null
            val rawEpisodes = parseEpisodesFromDocument(doc, show.title, show.channel, show.posterUrl)
            val episodes = if (targetUrl.contains("?s=", ignoreCase = true) && showKeywords.isNotEmpty()) {
                rawEpisodes.filter { ep ->
                    val hay = "${ep.title} ${ep.url}".lowercase()
                    showKeywords.count { hay.contains(it) } >= minKeywordHits
                }
            } else {
                rawEpisodes
            }
            if (episodes.size >= 2 && !isSinglePost) {
                return@withContext EpisodePageResult(episodes, extractNextPageUrl(doc, targetUrl))
            }
            if (episodes.isNotEmpty() && !isSinglePost && weakSingleFallback == null) {
                weakSingleFallback = EpisodePageResult(episodes, extractNextPageUrl(doc, targetUrl))
            }
        }
        weakSingleFallback ?: EpisodePageResult(emptyList(), null)
    }

    fun parseEpisodesFromDocument(
        doc: Document,
        showTitle: String,
        defaultChannel: String,
        fallbackPoster: String
    ): List<Episode> {
        val results = mutableListOf<Episode>()
        val seenUrls = mutableSetOf<String>()

        // Strip sidebars/widgets/footer so unrelated recent posts never pollute another show
        val scopedRoot: Element = (doc.selectFirst("main, #primary, #main, .site-main, .content-area, #content")
            ?: doc.body()
            ?: doc).clone()
        scopedRoot.select("aside, #sidebar, .sidebar, .widget, .widget-area, footer, #footer, nav, .related-posts, .yarpp-related").remove()

        val nodes = ARTICLE_SELECTORS.asSequence()
            .map { scopedRoot.select(it) }
            .firstOrNull { it.isNotEmpty() }
            ?: scopedRoot.select("h2 a, h3 a")

        for (el in nodes) {
            val link = if (el.tagName() == "a") {
                el
            } else {
                TITLE_LINK_SELECTORS.asSequence()
                    .flatMap { sel -> el.select(sel).asSequence() }
                    .firstOrNull { candidate ->
                        candidate.attr("title").ifBlank { candidate.text() }.trim().length >= 4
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
            if (href.contains("/category/") || href.contains("/categories/") || href.contains("/tag/") ||
                href.contains("/page/") || href.contains("#")
            ) continue
            if (href.contains("live-24-7", ignoreCase = true) || href.contains("24x7-live", ignoreCase = true)) continue
            if (!seenUrls.add(href)) continue

            val rawTitle = link.attr("title").ifBlank { link.text() }.trim()
            if (rawTitle.length < 4) continue

            val thumb = extractBestImageUrl(el.selectFirst("img"), doc, doc.baseUri().ifBlank { href }, fallbackPoster)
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

    fun extractNextPageUrl(doc: Document, currentUrl: String): String? {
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

    fun detectChannel(url: String, title: String): String {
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

    fun extractDateFromTitle(title: String): String = RX_DATE_IN_TITLE.find(title)?.value.orEmpty()

    fun extractBestImageUrl(imgEl: Element?, doc: Document, baseUrl: String, fallbackPoster: String): String {
        val candidates = mutableListOf<String>()
        if (imgEl != null) {
            candidates.add(imgEl.attr("data-lazy-src"))
            candidates.add(imgEl.attr("data-src"))
            candidates.add(imgEl.attr("data-original"))
            candidates.add(pickHighestResSrcset(imgEl.attr("data-srcset")))
            candidates.add(pickHighestResSrcset(imgEl.attr("srcset")))
            candidates.add(imgEl.attr("src"))
        }
        doc.selectFirst("meta[property=og:image]")?.attr("content")?.takeIf { it.isNotBlank() }?.let { candidates.add(it) }
        if (fallbackPoster.isNotBlank()) candidates.add(fallbackPoster)
        return candidates.firstNotNullOfOrNull { raw -> normalizeImageUrl(raw, baseUrl).takeIf { it.isNotBlank() } }.orEmpty()
    }

    fun isEpisodeFromToday(dateLabel: String): Boolean {
        val clean = dateLabel.trim().lowercase()
        if (clean.isBlank()) return false
        if (clean.contains("today") || clean.contains("live")) return true

        val cal = Calendar.getInstance()
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        val dd = day.toString().padStart(2, '0')
        val mm = month.toString().padStart(2, '0')
        val monthShort = MONTHS_SHORT[month - 1]
        val monthFull = MONTHS_FULL[month - 1]

        return listOf(
            "$dd-$mm-$year", "$day-$mm-$year", "$dd/$mm/$year", "$year-$mm-$dd",
            "$dd $monthShort $year", "$day $monthShort $year", "$dd-$monthShort-$year",
            "$dd $monthFull $year", "$day $monthFull $year",
            "$monthShort $dd, $year", "$monthShort $day, $year"
        ).any { clean.contains(it) }
    }

    private fun parseTamilDhoolTitle(raw: String): ParsedEpisodeTitle {
        val normalized = raw
            .replace(RX_WHITESPACE, " ")
            .replace(RX_EPISODE_NOISE, "")
            .trim()
        val extractedDate = extractDateFromTitle(normalized)
        val pipeParts = normalized.split("|").map { it.trim() }.filter { it.isNotEmpty() }
        val finalTitle = if (pipeParts.size >= 2) {
            pipeParts.filterNot { extractedDate.isNotBlank() && it.equals(extractedDate, ignoreCase = true) }
                .joinToString(" • ")
                .ifBlank { pipeParts.first() }
        } else {
            normalized.replace(RX_TRAILING_DASH, "").trim()
        }
        return ParsedEpisodeTitle(
            title = finalTitle.replace(RX_WHITESPACE, " ").replace(RX_WATCH_ONLINE, "").trim().ifBlank { raw.trim() },
            date = extractedDate
        )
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
        if (lower.startsWith("data:") || lower.contains("blank.gif") || lower.contains("1x1") ||
            lower.contains("spacer") || lower.contains("transparent.png") || lower.contains("placeholder")
        ) return ""
        return when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            else -> runCatching { URI(baseUrl).resolve(trimmed).toString() }.getOrDefault("")
        }
    }

    companion object {
        private val ARTICLE_SELECTORS = listOf("article", "div.post", "div.td_module_wrap", "div.jeg_post", "li.post-item", "div.post-item")
        private val TITLE_LINK_SELECTORS = listOf("h2 a[href]", "h3 a[href]", ".entry-title a[href]", ".post-title a[href]", "a[rel=bookmark][href]", "a[title][href]", "a[href]")
        private val RX_PAGE_NUM = Regex("""/page/(\d+)/?""")
        private val RX_WHITESPACE = Regex("""\s+""")
        private val RX_SHOW_STOPWORDS = Regex("""\b(season|s\d+|tamil|tv|show|live)\b""")
        private val RX_NON_ALNUM = Regex("""[^a-z0-9]+""")
        private val RX_WATCH_ONLINE = Regex("""Watch Online.*$""", RegexOption.IGNORE_CASE)
        private val RX_EPISODE_NOISE = Regex("""\b(Watch Online|Full Episode|Tamil Show|Tamil TV Show|HD|Free)\b""", RegexOption.IGNORE_CASE)
        private val RX_TRAILING_DASH = Regex("""\s*[-–]\s*$""")
        private val RX_DATE_IN_TITLE = Regex("""\b(\d{1,2}[-/ ]\w{3,9}[-/ ]\d{2,4}|\d{1,2}[-/]\d{1,2}[-/]\d{2,4})\b""")
        private val MONTHS_SHORT = arrayOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
        private val MONTHS_FULL = arrayOf("january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december")
    }
}
