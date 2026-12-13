package com.example.repository

import com.example.model.PlayerEngineRole
import com.example.model.Show
import com.example.model.ShowSeason
import com.example.model.StreamSource

/**
 * Static built-in show catalog & offline fallback movies extracted from [RasagullaRepository]
 * to keep repository networking/scraping code lean and modular.
 */
internal object CatalogSeedData {

    fun builtInShows(userAgent: String): List<Show> = listOf(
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
                        "User-Agent" to userAgent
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
                        "User-Agent" to userAgent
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

    val fallbackMovies: List<Show> = listOf(
        Show(
            id = "movie_maaya_oviyan",
            title = "Maaya Oviyan",
            subtitle = "2026 • Tamil Cinema",
            channel = "5MovieRulz",
            posterUrl = "https://www.5movierulz.mortgage/uploads/Maaya-Oviyan-Tamil.jpg",
            categoryUrl = "https://www.5movierulz.mortgage/maaya-oviyan-2026-tamil-movie-watch-online-free/",
            badge = "HDRip",
            isMovie = true,
            qualityTag = "HDRip"
        ),
        Show(
            id = "movie_ranabaali",
            title = "Ranabaali",
            subtitle = "2026 • Tamil Cinema",
            channel = "5MovieRulz",
            posterUrl = "https://www.5movierulz.mortgage/uploads/Ranabaali-Tamil.jpg",
            categoryUrl = "https://www.5movierulz.mortgage/ranabaali-2026-tamil-movie-watch-online-free/",
            badge = "1080p",
            isMovie = true,
            qualityTag = "1080p"
        ),
        Show(
            id = "movie_sandakari",
            title = "Sandakari",
            subtitle = "2026 • Tamil Cinema",
            channel = "5MovieRulz",
            posterUrl = "https://www.5movierulz.mortgage/uploads/Sandakari-Tamil.jpg",
            categoryUrl = "https://www.5movierulz.mortgage/sandakari-2026-tamil-movie-watch-online-free/",
            badge = "HDRip",
            isMovie = true,
            qualityTag = "HDRip"
        ),
        Show(
            id = "movie_adaikalam",
            title = "Adaikalam",
            subtitle = "2026 • Tamil Cinema",
            channel = "5MovieRulz",
            posterUrl = "https://www.5movierulz.mortgage/uploads/Adaikalam-Tamil.jpg",
            categoryUrl = "https://www.5movierulz.mortgage/adaikalam-2026-tamil-movie-watch-online-free/",
            badge = "HD",
            isMovie = true,
            qualityTag = "HD"
        )
    )
}
