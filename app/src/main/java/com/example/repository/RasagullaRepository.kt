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

    val universalExtractor: UniversalExtractor = UniversalExtractor(httpClient)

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
            posterUrl = "https://arivumani.net/wp-content/uploads/2026/09/bigg-boss-live--230x150.jpg",
            categoryUrl = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
            badge = "SEASON 10",
            sourceUrls = mapOf(
                "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
                "tamilsiragu" to "https://tamilsiragu.com/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
                "backup" to "https://arivumani.net/category/bigg-boss-tamil-season-10/"
            ),
            seasons = listOf(
                ShowSeason(
                    id = "bb_s10",
                    label = "Season 10",
                    url = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
                        "https://arivumani.net/category/bigg-boss-tamil-season-10/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
                        "tamilsiragu" to "https://tamilsiragu.com/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
                        "backup" to "https://arivumani.net/category/bigg-boss-tamil-season-10/"
                    )
                ),
                ShowSeason(
                    id = "bb_s9",
                    label = "Season 9",
                    url = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-9/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/?s=bigg+boss+tamil+season+9",
                        "https://arivumani.net/categories/bigg-boss-tamil-season-9/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-9/",
                        "tamilsiragu" to "https://tamilsiragu.com/?s=bigg+boss+tamil+season+9",
                        "backup" to "https://arivumani.net/categories/bigg-boss-tamil-season-9/"
                    )
                ),
                ShowSeason(
                    id = "bb_common",
                    label = "Common Man Specials",
                    url = "https://arivumani.net/categories/bigg-boss-the-common-man/",
                    sourceLabel = "Backup",
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
                        "tamilsiragu" to "https://tamilsiragu.com/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
                        "backup" to "https://arivumani.net/categories/bigg-boss-the-common-man/"
                    )
                )
            )
        ),
        Show(
            id = "super_singer_s12",
            title = "Super Singer Season 12",
            subtitle = "Tamil Nadu's flagship singing reality show on Vijay TV",
            channel = "Vijay TV",
            posterUrl = "https://arivumani.net/wp-content/uploads/2026/11/sss12.jpg-230x150.webp",
            categoryUrl = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-12/",
            badge = "SEASON 12",
            sourceUrls = mapOf(
                "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-12/",
                "tamilsiragu" to "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
                "backup" to "https://arivumani.net/categories/super-singer-s12/"
            ),
            seasons = listOf(
                ShowSeason(
                    id = "ss_s12",
                    label = "Season 12",
                    url = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-12/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://arivumani.net/categories/super-singer-s12/",
                        "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-12/",
                        "tamilsiragu" to "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
                        "backup" to "https://arivumani.net/categories/super-singer-s12/"
                    )
                ),
                ShowSeason(
                    id = "ss_j11",
                    label = "Junior S11",
                    url = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
                        "https://arivumani.net/categories/super-singer-junior-11/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
                        "tamilsiragu" to "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
                        "backup" to "https://arivumani.net/categories/super-singer-junior-11/"
                    )
                ),
                ShowSeason(
                    id = "ss_s11",
                    label = "Season 11",
                    url = "https://arivumani.net/categories/super-singer-s11/",
                    sourceLabel = "Backup",
                    mirrorUrls = listOf(
                        "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-11/",
                        "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-11/",
                        "tamilsiragu" to "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
                        "backup" to "https://arivumani.net/categories/super-singer-s11/"
                    )
                )
            )
        ),
        Show(
            id = "second_love",
            title = "Second Love",
            subtitle = "Heartfelt Vijay TV romance & relationship reality show",
            channel = "Vijay TV",
            posterUrl = "https://arivumani.net/wp-content/uploads/2026/07/2nd-love-230x150.jpg",
            categoryUrl = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/second-love/",
            badge = "VIJAY TV",
            sourceUrls = mapOf(
                "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/second-love/",
                "tamilsiragu" to "https://tamilsiragu.com/vijay-tv/vijay-tv-show/second-love/",
                "backup" to "https://arivumani.net/categories/second-love/"
            ),
            seasons = listOf(
                ShowSeason(
                    id = "sl_s1",
                    label = "Latest Episodes",
                    url = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/second-love/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/vijay-tv/vijay-tv-show/second-love/",
                        "https://arivumani.net/categories/second-love/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/second-love/",
                        "tamilsiragu" to "https://tamilsiragu.com/vijay-tv/vijay-tv-show/second-love/",
                        "backup" to "https://arivumani.net/categories/second-love/"
                    )
                ),
                ShowSeason(
                    id = "sl_s2",
                    label = "Older Episodes",
                    url = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/second-love/page/2/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/vijay-tv/vijay-tv-show/second-love/page/2/",
                        "https://arivumani.net/categories/second-love/page/2/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/second-love/page/2/",
                        "tamilsiragu" to "https://tamilsiragu.com/vijay-tv/vijay-tv-show/second-love/page/2/",
                        "backup" to "https://arivumani.net/categories/second-love/page/2/"
                    )
                )
            )
        ),
        Show(
            id = "saregamapa_seniors",
            title = "SaReGaMaPa Seniors",
            subtitle = "Soulful live Tamil musical battles on Zee Tamil",
            channel = "Zee Tamil",
            posterUrl = "https://arivumani.net/wp-content/uploads/2026/10/images-3-230x150.jpeg",
            categoryUrl = "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-seniors/",
            badge = "ZEE TAMIL",
            sourceUrls = mapOf(
                "tamildhool" to "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-seniors/",
                "tamilsiragu" to "https://tamilsiragu.com/?s=saregamapa",
                "backup" to "https://arivumani.net/categories/saregamapa-seniors-s6/"
            ),
            seasons = listOf(
                ShowSeason(
                    id = "srgmp_s6",
                    label = "Season 6 (Latest)",
                    url = "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-seniors/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/?s=saregamapa",
                        "https://arivumani.net/categories/saregamapa-seniors-s6/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-seniors/",
                        "tamilsiragu" to "https://tamilsiragu.com/?s=saregamapa",
                        "backup" to "https://arivumani.net/categories/saregamapa-seniors-s6/"
                    )
                ),
                ShowSeason(
                    id = "srgmp_s5",
                    label = "Season 5",
                    url = "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-seniors-s5/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/?s=saregamapa+seniors",
                        "https://arivumani.net/categories/saregamapa-seniors-s5/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-seniors-s5/",
                        "tamilsiragu" to "https://tamilsiragu.com/?s=saregamapa+seniors",
                        "backup" to "https://arivumani.net/categories/saregamapa-seniors-s5/"
                    )
                ),
                ShowSeason(
                    id = "srgmp_lc5",
                    label = "Little Champs S5",
                    url = "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-little-champs-s5/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/?s=saregamapa+little+champs",
                        "https://arivumani.net/categories/saregamapa-little-champs-s5/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-little-champs-s5/",
                        "tamilsiragu" to "https://tamilsiragu.com/?s=saregamapa+little+champs",
                        "backup" to "https://arivumani.net/categories/saregamapa-little-champs-s5/"
                    )
                )
            )
        ),
        Show(
            id = "tamizha_tamizha_s3",
            title = "Tamizha Tamizha S3",
            subtitle = "Thought-provoking Tamil debates & stories on Zee Tamil",
            channel = "Zee Tamil",
            posterUrl = "https://arivumani.net/wp-content/uploads/2025/10/Tamizha-Tamizha-S3-12-10-2025-230x150.webp",
            categoryUrl = "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
            badge = "SEASON 3",
            sourceUrls = mapOf(
                "tamildhool" to "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
                "tamilsiragu" to "https://tamilsiragu.com/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
                "backup" to "https://arivumani.net/categories/tamizha-tamizha-s3/"
            ),
            seasons = listOf(
                ShowSeason(
                    id = "tt_s3",
                    label = "Season 3",
                    url = "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
                        "https://arivumani.net/categories/tamizha-tamizha-s3/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
                        "tamilsiragu" to "https://tamilsiragu.com/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
                        "backup" to "https://arivumani.net/categories/tamizha-tamizha-s3/"
                    )
                )
            )
        ),
        Show(
            id = "dance_jodi_dance",
            title = "Dance Jodi Dance",
            subtitle = "High-energy celebrity & contestant dance show on Zee Tamil",
            channel = "Zee Tamil",
            posterUrl = "https://arivumani.net/wp-content/uploads/2026/08/djd-230x150.webp",
            categoryUrl = "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/",
            badge = "ZEE TAMIL",
            sourceUrls = mapOf(
                "tamildhool" to "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/",
                "tamilsiragu" to "https://tamilsiragu.com/zee-tamil/zee-tamil-show/dance-jodi-dance/",
                "backup" to "https://arivumani.net/categories/dance-jodi-dance/"
            ),
            seasons = listOf(
                ShowSeason(
                    id = "djd_latest",
                    label = "Latest Season",
                    url = "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/zee-tamil/zee-tamil-show/dance-jodi-dance/",
                        "https://arivumani.net/categories/dance-jodi-dance/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/",
                        "tamilsiragu" to "https://tamilsiragu.com/zee-tamil/zee-tamil-show/dance-jodi-dance/",
                        "backup" to "https://arivumani.net/categories/dance-jodi-dance/"
                    )
                ),
                ShowSeason(
                    id = "djd_p2",
                    label = "Page 2",
                    url = "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/page/2/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/zee-tamil/zee-tamil-show/dance-jodi-dance/page/2/",
                        "https://arivumani.net/categories/dance-jodi-dance/page/2/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/page/2/",
                        "tamilsiragu" to "https://tamilsiragu.com/zee-tamil/zee-tamil-show/dance-jodi-dance/page/2/",
                        "backup" to "https://arivumani.net/categories/dance-jodi-dance/page/2/"
                    )
                )
            )
        ),
        Show(
            id = "tamil_idol",
            title = "Tamil Idol",
            subtitle = "Next-generation Tamil music competition on Sony Vizha",
            channel = "Sony Vizha",
            posterUrl = "https://i.ytimg.com/vi/YRAmpYpc6_U/hqdefault.jpg",
            categoryUrl = "https://www.tamildhool.tech/sony-vizha/sony-vizha-show/tamil-idol/",
            badge = "SONY VIZHA",
            sourceUrls = mapOf(
                "tamildhool" to "https://www.tamildhool.tech/sony-vizha/sony-vizha-show/tamil-idol/",
                "tamilsiragu" to "https://tamilsiragu.com/sony-vizha/sony-vizha-shows/tamil-idol/",
                "backup" to "https://arivumani.net/?s=tamil+idol"
            ),
            seasons = listOf(
                ShowSeason(
                    id = "ti_latest",
                    label = "Latest Episodes",
                    url = "https://www.tamildhool.tech/sony-vizha/sony-vizha-show/tamil-idol/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/sony-vizha/sony-vizha-shows/tamil-idol/",
                        "https://arivumani.net/?s=tamil+idol"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/sony-vizha/sony-vizha-show/tamil-idol/",
                        "tamilsiragu" to "https://tamilsiragu.com/sony-vizha/sony-vizha-shows/tamil-idol/",
                        "backup" to "https://arivumani.net/?s=tamil+idol"
                    )
                )
            )
        ),
        Show(
            id = "cooku_with_comali",
            title = "Cooku with Comali",
            subtitle = "Comedy cooking madness with your favorite Comalis",
            channel = "Vijay TV",
            posterUrl = "https://arivumani.net/wp-content/uploads/2026/04/COOKU-WITH-COMALI-230x150.webp",
            categoryUrl = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
            badge = "SEASON 7",
            sourceUrls = mapOf(
                "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
                "tamilsiragu" to "https://tamilsiragu.com/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
                "backup" to "https://arivumani.net/categories/cooku-with-comali-season-7/"
            ),
            seasons = listOf(
                ShowSeason(
                    id = "cwc_s7",
                    label = "Season 7",
                    url = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
                        "https://arivumani.net/categories/cooku-with-comali-season-7/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
                        "tamilsiragu" to "https://tamilsiragu.com/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
                        "backup" to "https://arivumani.net/categories/cooku-with-comali-season-7/"
                    )
                ),
                ShowSeason(
                    id = "cwc_archive",
                    label = "Earlier Seasons",
                    url = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
                        "https://arivumani.net/categories/cooku-with-comali/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali/",
                        "tamilsiragu" to "https://tamilsiragu.com/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
                        "backup" to "https://arivumani.net/categories/cooku-with-comali/"
                    )
                )
            )
        ),
        Show(
            id = "neeya_naana",
            title = "Neeya Naana",
            subtitle = "Iconic weekly Tamil debate show on Vijay TV",
            channel = "Vijay TV",
            posterUrl = "https://arivumani.net/wp-content/uploads/2025/11/neeja-nana-230x150.webp",
            categoryUrl = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/",
            badge = "TALK SHOW",
            sourceUrls = mapOf(
                "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/",
                "tamilsiragu" to "https://tamilsiragu.com/vijay-tv/vijay-tv-show/neeya-naana/",
                "backup" to "https://arivumani.net/categories/neeya-naana/"
            ),
            seasons = listOf(
                ShowSeason(
                    id = "nn_latest",
                    label = "Latest Episodes",
                    url = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/vijay-tv/vijay-tv-show/neeya-naana/",
                        "https://arivumani.net/categories/neeya-naana/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/",
                        "tamilsiragu" to "https://tamilsiragu.com/vijay-tv/vijay-tv-show/neeya-naana/",
                        "backup" to "https://arivumani.net/categories/neeya-naana/"
                    )
                ),
                ShowSeason(
                    id = "nn_archive",
                    label = "Classic Archive",
                    url = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/page/2/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/vijay-tv/vijay-tv-show/neeya-naana/page/2/",
                        "https://arivumani.net/categories/neeya-naana/page/2/"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/page/2/",
                        "tamilsiragu" to "https://tamilsiragu.com/vijay-tv/vijay-tv-show/neeya-naana/page/2/",
                        "backup" to "https://arivumani.net/categories/neeya-naana/page/2/"
                    )
                )
            )
        ),
        Show(
            id = "celebrity_masterchef",
            title = "Celebrity MasterChef Tamil",
            subtitle = "High-stakes culinary battles with Tamil stars",
            channel = "Sony Vizha",
            posterUrl = "https://i.ytimg.com/vi/gHXYs5Tjnxs/hqdefault.jpg",
            categoryUrl = "https://www.tamildhool.tech/sony-vizha/sony-vizha-show/celebrity-master-chef-tamil/",
            badge = "SONY VIZHA",
            sourceUrls = mapOf(
                "tamildhool" to "https://www.tamildhool.tech/sony-vizha/sony-vizha-show/celebrity-master-chef-tamil/",
                "tamilsiragu" to "https://tamilsiragu.com/?s=masterchef+tamil",
                "backup" to "https://arivumani.net/?s=masterchef+tamil"
            ),
            seasons = listOf(
                ShowSeason(
                    id = "cmc_s1",
                    label = "Season 1",
                    url = "https://www.tamildhool.tech/sony-vizha/sony-vizha-show/celebrity-master-chef-tamil/",
                    sourceLabel = "TamilDhool HD",
                    mirrorUrls = listOf(
                        "https://tamilsiragu.com/?s=masterchef+tamil",
                        "https://arivumani.net/?s=masterchef+tamil"
                    ),
                    sourceUrls = mapOf(
                        "tamildhool" to "https://www.tamildhool.tech/sony-vizha/sony-vizha-show/celebrity-master-chef-tamil/",
                        "tamilsiragu" to "https://tamilsiragu.com/?s=masterchef+tamil",
                        "backup" to "https://arivumani.net/?s=masterchef+tamil"
                    )
                )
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
        provider: TvSourceProvider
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
            val cleanQuery = "${matchingShow?.title ?: showTitle} ${dateMatch.ifBlank { dayNum?.let { "Day $it" } ?: "" }}"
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
                        .take(2)
                        .forEach { if (it.url !in candidatePages) candidatePages.add(it.url) }
                }
            }
        }

        for (epUrl in candidatePages.distinct()) {
            val result = universalExtractor.resolveUniversalStreams(epUrl)
            if (result.sources.isNotEmpty()) {
                return@withContext result.sources.map { src ->
                    src.copy(label = "${provider.shortLabel} • ${src.label}")
                }
            }
        }
        emptyList()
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
        val result = universalExtractor.resolveUniversalStreams(
            targetUrl = pageUrl,
            presetStreams = presetStreams,
            onStage = onStage
        )
        val found = result.sources.toMutableList()

        if (found.none { it.isDirectVideo } && episodeTitle.isNotBlank() && !universalExtractor.isKnownEmbedHost(pageUrl)) {
            onStage?.invoke(StreamExtractionStage.SWITCHING_BACKUP)
            val altStreams = probeAlternatePortals(episodeTitle)
            if (altStreams.isNotEmpty()) {
                val seen = found.map { it.url }.toMutableSet()
                altStreams.forEach { src ->
                    if (seen.add(src.url)) found.add(src)
                }
            }
        }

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

    private suspend fun probeAlternatePortals(episodeTitle: String): List<StreamSource> {
        val query = episodeTitle
            .replace(Regex("""\b(Watch Online|Full Episode|Tamil Show|HD|Free)\b""", RegexOption.IGNORE_CASE), "")
            .trim()
            .take(45)
        if (query.length < 5) return emptyList()

        val encoded = URLEncoder.encode(query, "UTF-8")
        val portals = listOf(
            "https://tamilsiragu.com/?s=$encoded",
            "https://www.tamildhool.tech/?s=$encoded",
            "https://arivumani.net/?s=$encoded"
        )

        for (searchUrl in portals) {
            val searchHtml = fetchHtml(searchUrl) ?: continue
            val doc = Jsoup.parse(searchHtml, searchUrl)
            val firstPostUrl = doc.selectFirst("article h2 a, article h3 a, .entry-title a, .post-title a")
                ?.absUrl("href")
                ?.takeIf { it.startsWith("http") } ?: continue

            val subResult = universalExtractor.resolveUniversalStreams(firstPostUrl)
            val direct = subResult.sources.filter { it.isDirectVideo }
            if (direct.isNotEmpty()) {
                return direct.map { it.copy(label = "${it.label} (${hostName(firstPostUrl)})") }
            }
        }
        return emptyList()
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
                htmlCache[url] = CachedPage(body, System.currentTimeMillis())
                body
            }
        }.getOrNull()

        val primary = fetchSingle(url)
        if (!primary.isNullOrBlank()) return primary

        // Transparent TamilDhool .tech <-> .online Cloudflare resilience fallback
        val alternate = when {
            url.contains("tamildhool.tech", ignoreCase = true) ->
                url.replace(Regex("""https?://(?:www\.)?tamildhool\.tech""", RegexOption.IGNORE_CASE), "https://tamildhool.online")
            url.contains("tamildhool.online", ignoreCase = true) ->
                url.replace(Regex("""https?://(?:www\.)?tamildhool\.online""", RegexOption.IGNORE_CASE), "https://www.tamildhool.tech")
            else -> null
        }
        return if (!alternate.isNullOrBlank()) fetchSingle(alternate) else null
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
