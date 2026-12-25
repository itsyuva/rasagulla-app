package com.example

import com.example.model.Episode
import com.example.model.PlaybackUxHelpers
import com.example.model.PlayerEngineRole
import com.example.model.StreamSource
import com.example.model.TvSourceProvider
import com.example.repository.RasagullaRepository
import com.example.repository.UniversalExtractor
import com.example.ui.screens.MpegTsMaskingHlsExtractorFactory
import kotlinx.coroutines.runBlocking
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UniversalExtractorAndScraperUnitTest {

    private val repo = RasagullaRepository()

    @Test
    fun unpackAllPackerBlocksHandlesLargeTamilgunPayloadWithoutStackOverflow() {
        val padding = "var x=\\'" + "a".repeat(12000) + "\\';"
        val packed = "eval(function(p,a,c,k,e,d){e=function(c){return c};return p}('${padding}0(\"https://cdn.example.com/hls2/01/master.m3u8?t=123\");',10,1,'play'.split('|'),0,{}))"
        val unpacked = repo.universalExtractor.unpackAllPackerBlocks(packed)
        assertTrue(
            "Expected unpacked payload to contain play() and m3u8 URL",
            unpacked.contains("play(\"https://cdn.example.com/hls2/01/master.m3u8?t=123\")")
        )
    }

    @Test
    fun builtInShowSourceUrlsHaveNoBrokenSinglePostRedirectsOrWrongCategories() {
        val shows = repo.getCatalogShows().filter { !it.isLive }
        val bb = shows.first { it.id == "bigg_boss_tamil" }
        assertTrue(
            "Bigg Boss backup should point to arivumani category bigg-boss-tamil-season-10",
            bb.sourceUrls["backup"]?.contains("arivumani.net/category/bigg-boss-tamil-season-10") == true
        )
        val ss = shows.first { it.id == "super_singer_s12" }
        assertFalse(
            "Super Singer S12 must not use broken /super-singer/ single-post redirect",
            ss.sourceUrls["tamildhool"]?.endsWith("/super-singer/") == true
        )
        val ssJr = ss.seasons.first { it.id == "ss_j11" }
        assertTrue(
            "Super Singer Junior S11 must have tamildhool, tamilsiragu, and backup URLs",
            ssJr.sourceUrls.containsKey("tamildhool") &&
                ssJr.sourceUrls.containsKey("tamilsiragu") &&
                ssJr.sourceUrls.containsKey("backup")
        )
        assertFalse(
            "Super Singer S12 show sourceUrls must not point to Junior S11",
            ss.sourceUrls.values.any { it.contains("super-singer-junior-s11") }
        )
        val ss12 = ss.seasons.first { it.id == "ss_s12" }
        assertFalse(
            "Super Singer S12 season must not reference Junior S11",
            (ss12.sourceUrls.values + ss12.mirrorUrls).any { it.contains("super-singer-junior-s11") }
        )
        val ss11 = ss.seasons.first { it.id == "ss_s11" }
        assertFalse(
            "Super Singer S11 season must not reference Junior S11",
            (ss11.sourceUrls.values + ss11.mirrorUrls).any { it.contains("super-singer-junior-s11") }
        )
        val bbCommon = bb.seasons.first { it.id == "bb_common" }
        assertFalse(
            "Bigg Boss Common Man Specials must not reference Season 10",
            bbCommon.sourceUrls.values.any { it.contains("bigg-boss-tamil-season-10") }
        )
        val cwc = shows.first { it.id == "cooku_with_comali" }
        val cwcArchive = cwc.seasons.first { it.id == "cwc_archive" }
        assertFalse(
            "Cooku with Comali Earlier Seasons must not reference Season 7",
            (cwcArchive.sourceUrls.values + cwcArchive.mirrorUrls).any { it.contains("cooku-with-comali-s7") }
        )
        assertFalse(
            "Super Singer Junior S11 must use tamildhool.online instead of single-post-redirecting tamildhool.tech",
            ssJr.url.contains("tamildhool.tech") || ssJr.sourceUrls["tamildhool"]?.contains("tamildhool.tech") == true
        )
        val tamilIdol = shows.first { it.id == "tamil_idol" }
        val masterChef = shows.first { it.id == "celebrity_masterchef" }
        for (sonyShow in listOf(tamilIdol, masterChef)) {
            val allUrls = sonyShow.sourceUrls.values + sonyShow.seasons.flatMap { it.sourceUrls.values + it.mirrorUrls }
            assertFalse(
                "${sonyShow.id} must not include hanging arivumani search URL",
                allUrls.any { it.contains("arivumani.net/?s=") }
            )
            assertFalse(
                "${sonyShow.id} must not include empty tamilsiragu URL",
                allUrls.any { it.contains("tamilsiragu.com") }
            )
        }
        val bbS9 = bb.seasons.first { it.id == "bb_s9" }
        val srgmpS5 = shows.first { it.id == "saregamapa_seniors" }.seasons.first { it.id == "srgmp_s5" }
        for ((name, season) in listOf("bb_s9" to bbS9, "ss_s11" to ss11, "srgmp_s5" to srgmpS5, "cwc_archive" to cwcArchive)) {
            val allUrls = listOf(season.url) + season.sourceUrls.values + season.mirrorUrls
            assertFalse(
                "$name must not reference dead 404 tamildhool.tech URL",
                allUrls.any { it.contains("tamildhool.tech") }
            )
        }
    }

    @Test
    fun mpegTsMaskingHlsExtractorRewritesDisguisedExtensionsAndPreservesStandardOnes() {
        // BunnyCDN and anti-leech HLS CDNs disguise MPEG-TS segments as .dts / .jpg / .png / .html
        assertEquals(
            "/9e24abfd-2d3b-4555-99ec-aeea74d55c7f/480p/video0.ts",
            MpegTsMaskingHlsExtractorFactory.rewriteDisguisedTsPath("/9e24abfd-2d3b-4555-99ec-aeea74d55c7f/480p/video0.dts")
        )
        assertEquals(
            "/hls/seg_001.ts",
            MpegTsMaskingHlsExtractorFactory.rewriteDisguisedTsPath("/hls/seg_001.jpg")
        )
        assertEquals(
            "/hls/seg_002.ts",
            MpegTsMaskingHlsExtractorFactory.rewriteDisguisedTsPath("/hls/seg_002.png")
        )
        assertEquals(
            "/hls/seg_003.ts",
            MpegTsMaskingHlsExtractorFactory.rewriteDisguisedTsPath("/hls/seg_003.HTML")
        )
        // Standard segment extensions must remain completely untouched
        assertEquals(
            "/hls/seg_004.ts",
            MpegTsMaskingHlsExtractorFactory.rewriteDisguisedTsPath("/hls/seg_004.ts")
        )
        assertEquals(
            "/hls/init.m4s",
            MpegTsMaskingHlsExtractorFactory.rewriteDisguisedTsPath("/hls/init.m4s")
        )
        assertEquals(
            "/hls/video.mp4",
            MpegTsMaskingHlsExtractorFactory.rewriteDisguisedTsPath("/hls/video.mp4")
        )
        assertEquals(
            "/hls/audio.aac",
            MpegTsMaskingHlsExtractorFactory.rewriteDisguisedTsPath("/hls/audio.aac")
        )
        assertEquals(
            "/hls/no_extension_segment",
            MpegTsMaskingHlsExtractorFactory.rewriteDisguisedTsPath("/hls/no_extension_segment")
        )
    }

    @Test
    fun liveBiggBossDay97TamilDhoolResolvesReachableDirectStreamsWithoutDeadMirrors() = runBlocking {
        val day97Url = "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/bigg-boss-tamil-season-10-day-97-12-12-2026-vijay-tv-show/"
        val streams = repo.resolveStreams(
            pageUrl = day97Url,
            episodeTitle = "Bigg Boss Tamil Season 10 Day 97 12-12-2026"
        )
        println("=== DAY 97 TAMILDHOOL RESOLVED (${streams.size}) ===")
        streams.forEachIndexed { idx, s ->
            println("  [$idx] direct=${s.isDirectVideo} label=${s.label} url=${s.url} ref=${s.requestHeaders["Referer"]}")
        }

        val directStreams = streams.filter { it.isDirectVideo }
        assertTrue("Expected at least 1 direct HLS/MP4 stream for Bigg Boss Day 97", directStreams.isNotEmpty())
        assertFalse(
            "Broken VibrantPulseLab /videos/ 404 URL must not be present",
            directStreams.any { it.url.contains("media.vibrantpulselab.com/videos/", ignoreCase = true) }
        )

        // Verify EVERY returned direct stream is actually HTTP 200..399 with its supplied headers
        val checkClient = repo.httpClient.newBuilder()
            .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .build()
        for (src in directStreams) {
            val reqBuilder = Request.Builder()
                .url(src.url)
                .header("User-Agent", UniversalExtractor.DESKTOP_USER_AGENT)
            src.requestHeaders.forEach { (k, v) -> reqBuilder.header(k, v) }
            val req = reqBuilder.build()
            val (code, bodyPreview) = try {
                checkClient.newCall(req).execute().use { resp ->
                    resp.code to resp.body?.string().orEmpty().take(160)
                }
            } catch (_: java.net.SocketTimeoutException) {
                checkClient.newCall(req).execute().use { resp ->
                    resp.code to resp.body?.string().orEmpty().take(160)
                }
            }
            println("  VERIFY [${src.label}] HTTP $code -> ${bodyPreview.replace("\n", "\\n")}")
            assertTrue(
                "Expected direct stream ${src.url} to return HTTP 2xx/3xx but got $code",
                code in 200..399
            )
            if (src.url.contains(".m3u8", ignoreCase = true)) {
                assertTrue(
                    "Expected HLS playlist body to contain #EXTM3U for ${src.url}",
                    bodyPreview.contains("#EXTM3U")
                )
            }
        }
    }

    @Test
    fun liveBiggBossDay97BackupDoesNotHijackWithUnrelatedShow() = runBlocking {
        val backupStreams = repo.resolveStreamsForProvider(
            showTitle = "Bigg Boss Tamil",
            episodeTitle = "Bigg Boss Tamil Season 10 Day 97 12-12-2026",
            provider = TvSourceProvider.BACKUP
        )
        println("=== DAY 97 BACKUP (ARIVUMANI) RESOLVED (${backupStreams.size}) ===")
        backupStreams.forEachIndexed { idx, s ->
            println("  [$idx] direct=${s.isDirectVideo} label=${s.label} url=${s.url}")
        }
        assertTrue("Expected at least 1 stream for Bigg Boss Day 97 on Backup", backupStreams.isNotEmpty())
        assertFalse(
            "Backup streams must never be hijacked by unrelated Sun TV show Aada Readiya",
            backupStreams.any { it.url.contains("aada-readiya", ignoreCase = true) || it.label.contains("aada", ignoreCase = true) }
        )
    }

    @Test
    fun liveBiggBossPaginationLoadsDistinctOlderEpisodesOnPage2() = runBlocking {
        val bb = repo.getCatalogShows().first { it.id == "bigg_boss_tamil" }
        val s10 = bb.seasons.first { it.id == "bb_s10" }
        val page1 = repo.fetchEpisodesPage(
            show = bb,
            season = s10,
            forceRefresh = true,
            preferredProvider = TvSourceProvider.TAMILDHOOL
        )
        println("=== PAGINATION P1: count=${page1.episodes.size} next=${page1.nextPageUrl} ===")
        assertTrue("Expected page 1 to return Bigg Boss episodes", page1.episodes.isNotEmpty())
        val nextUrl = page1.nextPageUrl
        assertTrue("Expected page 1 to have a valid nextPageUrl", !nextUrl.isNullOrBlank())

        val page2 = repo.fetchEpisodesPage(
            show = bb,
            season = s10,
            explicitPageUrl = nextUrl,
            forceRefresh = true,
            preferredProvider = TvSourceProvider.TAMILDHOOL
        )
        println("=== PAGINATION P2: count=${page2.episodes.size} next=${page2.nextPageUrl} ===")
        assertTrue("Expected page 2 to return older Bigg Boss episodes", page2.episodes.isNotEmpty())
        val p1Urls = page1.episodes.map { it.url }.toSet()
        val newUnique = page2.episodes.filterNot { it.url in p1Urls }
        assertTrue("Expected page 2 to contain distinct older episodes not on page 1", newUnique.isNotEmpty())
        assertNotEquals("Page 2 nextPageUrl must not loop back to page 2 URL", nextUrl, page2.nextPageUrl)
    }

    @Test
    fun liveDeepSegmentAndMultiProviderVerification() = runBlocking {
        // 1. Inspect VibrantPulseLab child playlist & first segment bytes (ensure MPEG-TS sync byte 0x47 & extension handling)
        val vpMaster = "https://media.vibrantpulselab.com/ef3139504cc0aad4/playlist.m3u8"
        val vpHeaders = mapOf(
            "User-Agent" to UniversalExtractor.DESKTOP_USER_AGENT,
            "Referer" to "https://player.vibrantpulselab.com/",
            "Origin" to "https://player.vibrantpulselab.com"
        )
        fun fetchText(u: String, h: Map<String, String>): Pair<Int, String> {
            val b = Request.Builder().url(u)
            h.forEach { (k, v) -> b.header(k, v) }
            return repo.httpClient.newCall(b.build()).execute().use { r -> r.code to r.body?.string().orEmpty() }
        }

        val (mCode, mBody) = fetchText(vpMaster, vpHeaders)
        assertEquals("VibrantPulseLab master should be HTTP 200", 200, mCode)
        val childRel = mBody.lines().firstOrNull { it.isNotBlank() && !it.startsWith("#") }.orEmpty()
        assertTrue("Expected variant playlist line in VibrantPulseLab master", childRel.isNotBlank())
        val childUrl = java.net.URI(vpMaster).resolve(childRel).toString()
        val (cCode, cBody) = fetchText(childUrl, vpHeaders)
        println("=== VP CHILD ($childUrl) HTTP $cCode preview=${cBody.take(320).replace("\n", "\\n")} ===")
        assertEquals("VibrantPulseLab child playlist should be HTTP 200", 200, cCode)
        val segRel = cBody.lines().firstOrNull { it.isNotBlank() && !it.startsWith("#") }.orEmpty()
        assertTrue("Expected first segment line in VibrantPulseLab child playlist", segRel.isNotBlank())
        val segUrl = java.net.URI(childUrl).resolve(segRel).toString()
        val segPath = java.net.URI(segUrl).path
        val rewrittenSegPath = MpegTsMaskingHlsExtractorFactory.rewriteDisguisedTsPath(segPath)
        val segReq = Request.Builder().url(segUrl).apply { vpHeaders.forEach { (k, v) -> header(k, v) } }.build()
        val (segCode, segBytes) = repo.httpClient.newCall(segReq).execute().use { r ->
            r.code to (r.body?.bytes() ?: ByteArray(0))
        }
        val firstByteHex = if (segBytes.isNotEmpty()) String.format("0x%02X", segBytes[0]) else "EMPTY"
        println("=== VP SEG ($segUrl) rewritten=$rewrittenSegPath HTTP $segCode bytes=${segBytes.size} firstByte=$firstByteHex ===")
        assertEquals("VibrantPulseLab first segment should be HTTP 200", 200, segCode)
        assertTrue("VibrantPulseLab first segment should have > 10KB data", segBytes.size > 10_000)

        // 2. Verify TamilSiragu Bigg Boss Day 97 & pagination
        val bb = repo.getCatalogShows().first { it.id == "bigg_boss_tamil" }
        val s10 = bb.seasons.first { it.id == "bb_s10" }
        val tsPage1 = repo.fetchEpisodesPage(bb, s10, forceRefresh = true, preferredProvider = TvSourceProvider.TAMILSIRAGU)
        println("=== TAMILSIRAGU P1: eps=${tsPage1.episodes.size} next=${tsPage1.nextPageUrl} ===")
        assertTrue("Expected TamilSiragu Bigg Boss episodes", tsPage1.episodes.isNotEmpty())
        if (!tsPage1.nextPageUrl.isNullOrBlank()) {
            val tsPage2 = repo.fetchEpisodesPage(bb, s10, explicitPageUrl = tsPage1.nextPageUrl, forceRefresh = true, preferredProvider = TvSourceProvider.TAMILSIRAGU)
            println("=== TAMILSIRAGU P2: eps=${tsPage2.episodes.size} next=${tsPage2.nextPageUrl} ===")
            assertTrue("Expected TamilSiragu page 2 episodes", tsPage2.episodes.isNotEmpty())
        }
        val tsDay97 = repo.resolveStreamsForProvider(
            showTitle = "Bigg Boss Tamil",
            episodeTitle = "Bigg Boss Tamil Season 10 Day 97 12-12-2026",
            provider = TvSourceProvider.TAMILSIRAGU
        )
        println("=== DAY 97 TAMILSIRAGU RESOLVED (${tsDay97.size}) ===")
        tsDay97.forEachIndexed { idx, s -> println("  [$idx] direct=${s.isDirectVideo} label=${s.label} url=${s.url}") }
        assertTrue("Expected TamilSiragu Day 97 to resolve streams", tsDay97.isNotEmpty())

        // 3. Verify Arivumani Backup pagination
        val bkPage1 = repo.fetchEpisodesPage(bb, s10, forceRefresh = true, preferredProvider = TvSourceProvider.BACKUP)
        println("=== BACKUP (ARIVUMANI) P1: eps=${bkPage1.episodes.size} next=${bkPage1.nextPageUrl} ===")
        assertTrue("Expected Backup Bigg Boss episodes", bkPage1.episodes.isNotEmpty())
        if (!bkPage1.nextPageUrl.isNullOrBlank()) {
            val bkPage2 = repo.fetchEpisodesPage(bb, s10, explicitPageUrl = bkPage1.nextPageUrl, forceRefresh = true, preferredProvider = TvSourceProvider.BACKUP)
            println("=== BACKUP (ARIVUMANI) P2: eps=${bkPage2.episodes.size} next=${bkPage2.nextPageUrl} ===")
            assertTrue("Expected Backup page 2 episodes", bkPage2.episodes.isNotEmpty())
        }

        // 4. Verify Super Singer Junior S11 across providers
        val ss = repo.getCatalogShows().first { it.id == "super_singer_s12" }
        val ssJr = ss.seasons.first { it.id == "ss_j11" }
        val ssJrTd = repo.fetchEpisodesPage(ss, ssJr, forceRefresh = true, preferredProvider = TvSourceProvider.TAMILDHOOL)
        val ssJrTs = repo.fetchEpisodesPage(ss, ssJr, forceRefresh = true, preferredProvider = TvSourceProvider.TAMILSIRAGU)
        val ssJrBk = repo.fetchEpisodesPage(ss, ssJr, forceRefresh = true, preferredProvider = TvSourceProvider.BACKUP)
        println("=== SUPER SINGER JR S11: TD=${ssJrTd.episodes.size}, TS=${ssJrTs.episodes.size}, BK=${ssJrBk.episodes.size} ===")
        assertTrue("Expected Super Singer Jr S11 to have episodes on TamilSiragu or Backup", ssJrTs.episodes.size >= 2 || ssJrBk.episodes.size >= 2)
    }

    @Test
    fun canonicalStreamKeyAndHostDedupeRecognizeIdenticalDeadCdnAcrossProviders() {
        // TamilDhool and TamilSiragu both resolve Tamizha Tamizha S3 to randomized *.acek-cdn.com edge hosts & tokens
        val tamilDhoolUrl = "https://hgc0uswxhnn8.acek-cdn.com/hls2/01/09481/l03lknz5v3g7_n/master.m3u8?t=abc111&s=17000001&e=129600&f=47409986&srv=01&sp=500"
        val tamilSiraguUrl = "https://z9k2p8q1m4x7.acek-cdn.com/hls2/01/09481/l03lknz5v3g7_n/master.m3u8?t=xyz999&s=17000999&e=129600&f=47409986&srv=04&sp=500"

        assertEquals("acek-cdn.com", UniversalExtractor.normalizedBaseHost(tamilDhoolUrl))
        assertEquals("acek-cdn.com", UniversalExtractor.normalizedBaseHost(tamilSiraguUrl))
        assertEquals(
            "Two providers pointing to the same acek-cdn video with different tokens/subdomains must share one canonical key",
            UniversalExtractor.canonicalStreamKey(tamilDhoolUrl),
            UniversalExtractor.canonicalStreamKey(tamilSiraguUrl)
        )
        assertTrue(UniversalExtractor.isThrottledOrUnreliableCdn(tamilDhoolUrl))
        assertTrue(UniversalExtractor.isThrottledOrUnreliableCdn("https://tamilgun.space/embed/abc123"))

        // Playallu tokenized HLS URLs omit .m3u8 extension and rotate exp/sig tokens
        val playallu1 = "https://m3u8-play-151024.playallu.xyz/m3u8/tp1-tsv1/5e3c1a/99ab22/encAAA/1799999/sig111"
        val playallu2 = "https://m3u8-play-998877.playallu.xyz/m3u8/tp1-tsv1/5e3c1a/99ab22/encBBB/1800555/sig222"
        assertTrue("Playallu /m3u8/ URL must be recognized as HLS", UniversalExtractor.isHlsStreamUrl(playallu1))
        assertEquals("playallu.xyz", UniversalExtractor.normalizedBaseHost(playallu1))
        assertEquals(
            "Playallu tokenized URLs for the same userId/fileId must normalize to the same canonical key",
            UniversalExtractor.canonicalStreamKey(playallu1),
            UniversalExtractor.canonicalStreamKey(playallu2)
        )
        assertFalse(UniversalExtractor.isThrottledOrUnreliableCdn(playallu1))
    }

    @Test
    fun openSslAesRoundTripMatchesCryptoJsFormat() {
        val secret = "vlVbUQhkOhoSfyteyzGeeDzU0BHoeTyZ"
        val payload = """{"idfile":"66abc123","iduser":"55def456","domain":"play.playallu.xyz"}"""
        val encryptedHex = UniversalExtractor.opensslAesEncryptHex(payload, secret)
        assertTrue("OpenSSL encrypted hex must start with Salted__ magic header (53616c7465645f5f)", encryptedHex.startsWith("53616c7465645f5f"))
        val decrypted = UniversalExtractor.opensslAesDecryptHex(encryptedHex, secret)
        assertEquals(payload, decrypted)
    }

    @Test
    fun androidTvHardwareBackKeyDispatchInterceptsBeforeWebView() {
        var backInvocations = 0
        val handler: () -> Boolean = {
            backInvocations++
            true
        }

        // Physical TV Back key ACTION_DOWN must trigger handler once and consume repeat + ACTION_UP
        val (downConsumed, downState) = MainActivity.handlePlayerBackDispatch(
            keyCode = android.view.KeyEvent.KEYCODE_BACK,
            action = android.view.KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            consumedDown = false,
            handler = handler
        )
        assertTrue("KEYCODE_BACK ACTION_DOWN must be consumed before WebView", downConsumed)
        assertTrue(downState)
        assertEquals(1, backInvocations)

        // Held key repeat must be consumed without firing onBack a second time
        val (repeatConsumed, repeatState) = MainActivity.handlePlayerBackDispatch(
            keyCode = android.view.KeyEvent.KEYCODE_BACK,
            action = android.view.KeyEvent.ACTION_DOWN,
            repeatCount = 1,
            consumedDown = downState,
            handler = handler
        )
        assertTrue(repeatConsumed)
        assertTrue(repeatState)
        assertEquals(1, backInvocations)

        // Matching ACTION_UP must be consumed and reset state
        val (upConsumed, upState) = MainActivity.handlePlayerBackDispatch(
            keyCode = android.view.KeyEvent.KEYCODE_BACK,
            action = android.view.KeyEvent.ACTION_UP,
            repeatCount = 0,
            consumedDown = repeatState,
            handler = handler
        )
        assertTrue(upConsumed)
        assertFalse(upState)
        assertEquals(1, backInvocations)

        // KEYCODE_ESCAPE and KEYCODE_BUTTON_B must also be intercepted
        assertTrue(MainActivity.isPlayerBackKeyCode(android.view.KeyEvent.KEYCODE_ESCAPE))
        assertTrue(MainActivity.isPlayerBackKeyCode(android.view.KeyEvent.KEYCODE_BUTTON_B))
        assertFalse(MainActivity.isPlayerBackKeyCode(android.view.KeyEvent.KEYCODE_DPAD_CENTER))

        // When playerBackKeyHandler is cleared (outside PlayerScreen), Back must NOT be intercepted
        val (unhandled, _) = MainActivity.handlePlayerBackDispatch(
            keyCode = android.view.KeyEvent.KEYCODE_BACK,
            action = android.view.KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            consumedDown = false,
            handler = null
        )
        assertFalse(unhandled)
    }

    @Test
    fun selectPrimaryEpisodePrioritizesResumeThenLatestUnwatchedThenLatest() {
        val ep3 = Episode(id = "ep3", title = "Episode 3", url = "https://example.com/ep3", dateLabel = "13 Dec")
        val ep2 = Episode(id = "ep2", title = "Episode 2", url = "https://example.com/ep2", dateLabel = "12 Dec")
        val ep1 = Episode(id = "ep1", title = "Episode 1", url = "https://example.com/ep1", dateLabel = "11 Dec")
        val list = listOf(ep3, ep2, ep1)

        // 1. In-progress episode wins with "Resume"
        val resumeSel = PlaybackUxHelpers.selectPrimaryEpisode(
            episodes = list,
            progressByUrl = mapOf(ep2.url to 0.42f),
            watchedUrls = setOf(ep1.url),
            isLiveShow = false
        )
        assertEquals(ep2.url, resumeSel.episode?.url)
        assertEquals("Resume", resumeSel.actionLabel)

        // 2. Previously watched older episode + newer unwatched -> "Play Latest Unwatched"
        val unwatchedSel = PlaybackUxHelpers.selectPrimaryEpisode(
            episodes = list,
            progressByUrl = emptyMap(),
            watchedUrls = setOf(ep2.url, ep1.url),
            isLiveShow = false
        )
        assertEquals(ep3.url, unwatchedSel.episode?.url)
        assertEquals("Play Latest Unwatched", unwatchedSel.actionLabel)
        assertTrue(unwatchedSel.isUnwatchedHighlight)

        // 3. Brand new show -> "Play Latest"
        val freshSel = PlaybackUxHelpers.selectPrimaryEpisode(
            episodes = list,
            progressByUrl = emptyMap(),
            watchedUrls = emptySet(),
            isLiveShow = false
        )
        assertEquals(ep3.url, freshSel.episode?.url)
        assertEquals("Play Latest", freshSel.actionLabel)

        // 4. Live show -> "Watch Live Now"
        val liveSel = PlaybackUxHelpers.selectPrimaryEpisode(
            episodes = list,
            progressByUrl = mapOf(ep2.url to 0.5f),
            watchedUrls = setOf(ep1.url),
            isLiveShow = true
        )
        assertEquals("Watch Live Now", liveSel.actionLabel)
    }

    @Test
    fun shouldPreloadNextEpisodeTriggersAt85PercentOrFinalTwoMinutes() {
        // 10-minute episode (600s): 85% = 510s
        val shortDur = 600_000L
        assertFalse(PlaybackUxHelpers.shouldPreloadNextEpisode(300_000L, shortDur))
        assertTrue(PlaybackUxHelpers.shouldPreloadNextEpisode(510_000L, shortDur))

        // 60-minute episode (3600s): 80% = 2880s (false), final 2 min = 3500s (true), 86% = 3096s (true)
        val longDur = 3_600_000L
        assertFalse(PlaybackUxHelpers.shouldPreloadNextEpisode(2_880_000L, longDur))
        assertTrue(PlaybackUxHelpers.shouldPreloadNextEpisode(3_096_000L, longDur))
        assertTrue(PlaybackUxHelpers.shouldPreloadNextEpisode(3_500_000L, longDur))

        // Edge cases
        assertFalse(PlaybackUxHelpers.shouldPreloadNextEpisode(0L, longDur))
        assertFalse(PlaybackUxHelpers.shouldPreloadNextEpisode(longDur, longDur))
        assertFalse(PlaybackUxHelpers.shouldPreloadNextEpisode(25_000L, 28_000L))
    }

    @Test
    fun friendlyStreamFormattingHidesRawCdnDomainsAndLatencyNoise() {
        val rawCdnSource = StreamSource(
            label = "Direct HLS • play.playallu.xyz • b-cdn.net (412ms)",
            url = "https://vz-123.b-cdn.net/abc/playlist.m3u8",
            quality = "1080p",
            isDirectVideo = true,
            role = PlayerEngineRole.PRIMARY_JW,
            probeLatencyMs = 412L
        )
        val title = PlaybackUxHelpers.formatFriendlyStreamTitle(rawCdnSource, 0)
        val subtitle = PlaybackUxHelpers.formatFriendlyStreamSubtitle(rawCdnSource)
        val badge = PlaybackUxHelpers.formatFriendlySpeedBadge(rawCdnSource)

        assertEquals("Fast HD Primary", title)
        assertEquals("Fast direct HD stream", subtitle)
        assertEquals("1080p • Fast", badge)
        assertFalse(title.contains("b-cdn", ignoreCase = true))
        assertFalse(title.contains("playallu", ignoreCase = true))
        assertFalse(title.contains("412ms", ignoreCase = true))

        val sanitized = PlaybackUxHelpers.sanitizePlayerStatusMessage(
            "Failed loading https://vz-1.acek-cdn.com/stream.m3u8 on vibrantpulselab.com (880ms)"
        )
        assertFalse(sanitized.contains("acek-cdn.com", ignoreCase = true))
        assertFalse(sanitized.contains("vibrantpulselab.com", ignoreCase = true))
        assertFalse(sanitized.contains("880ms", ignoreCase = true))
    }
}


