package com.example.repository

import com.example.model.MovieCategory
import com.example.model.Show
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup

/**
 * Movie catalog scraper for 5MovieRulz categories with offline seed fallback.
 */
internal class MovieRepository(
    private val htmlFetcher: HtmlFetcher,
    private val episodeScraper: EpisodeScraper
) {
    suspend fun fetchMovies(category: MovieCategory, forceRefresh: Boolean = false): List<Show> =
        withContext(Dispatchers.IO) {
            val html = htmlFetcher.fetchHtml(category.url, forceRefresh = forceRefresh)
            if (html.isNullOrBlank()) return@withContext CatalogSeedData.fallbackMovies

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

                val poster = episodeScraper.extractBestImageUrl(box.selectFirst("img"), doc, category.url, "")
                val quality = extractQualityBadge(rawTitle)
                val year = RX_MOVIE_YEAR.find(rawTitle)?.value ?: "Tamil"
                movies.add(
                    Show(
                        id = "movie_${href.hashCode()}",
                        title = cleanMovieTitle(rawTitle),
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
            movies.ifEmpty { CatalogSeedData.fallbackMovies }
        }

    private fun cleanMovieTitle(raw: String): String = raw
        .replace(RX_MOVIE_YEAR_SUFFIX, "")
        .replace(RX_FULL_MOVIE, "")
        .replace(RX_WATCH_ONLINE, "")
        .trim()
        .ifBlank { raw.trim() }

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

    companion object {
        private val RX_MOVIE_YEAR = Regex("""(202[0-9]|201[0-9])""")
        private val RX_MOVIE_YEAR_SUFFIX = Regex("""\s*\(\d{4}\).*$""")
        private val RX_FULL_MOVIE = Regex("""Full Movie.*$""", RegexOption.IGNORE_CASE)
        private val RX_WATCH_ONLINE = Regex("""Watch Online.*$""", RegexOption.IGNORE_CASE)
    }
}
