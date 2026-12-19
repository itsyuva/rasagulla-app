package com.example

import com.example.model.Episode
import com.example.model.Show
import com.example.model.StreamSource
import com.example.model.TvSourceProvider
import com.example.repository.RasagullaRepository
import com.example.repository.UniversalExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.TimeUnit

class FullCatalogAuditTest {

    private val repo = RasagullaRepository()

    private data class DecodeProbe(
        val ok: Boolean,
        val ttffMs: Long,
        val frames: Int,
        val timeStr: String,
        val resolution: String,
        val detail: String
    )

    private data class AuditRow(
        val showName: String,
        val episodeLabel: String,
        val passed: Boolean,
        val workingSource: String,
        val ttffMs: Long,
        val proof: String,
        val notes: String
    )

    private fun verifyStreamWithFfmpeg(source: StreamSource): DecodeProbe {
        if (!source.isDirectVideo) {
            return DecodeProbe(false, -1L, 0, "00:00:00.00", "-", "Not direct video (${source.engineLabel})")
        }
        val headersArg = buildString {
            val ua = source.requestHeaders["User-Agent"] ?: UniversalExtractor.DESKTOP_USER_AGENT
            append("User-Agent: ").append(ua).append("\r\n")
            source.requestHeaders["Referer"]?.takeIf { it.isNotBlank() }?.let {
                append("Referer: ").append(it).append("\r\n")
            }
            source.requestHeaders["Origin"]?.takeIf { it.isNotBlank() }?.let {
                append("Origin: ").append(it).append("\r\n")
            }
        }
        val cmd = listOf(
            "/usr/bin/ffmpeg",
            "-hide_banner",
            "-loglevel", "info",
            "-allowed_extensions", "ALL",
            "-rw_timeout", "8000000",
            "-headers", headersArg,
            "-i", source.url,
            "-t", "1.5",
            "-f", "null",
            "-"
        )
        val t0 = System.currentTimeMillis()
        return runCatching {
            val proc = ProcessBuilder(cmd)
                .redirectErrorStream(true)
                .start()
            val outBuf = StringBuilder()
            val reader = Thread {
                proc.inputStream.bufferedReader().useLines { lines ->
                    lines.forEach { outBuf.appendLine(it) }
                }
            }
            reader.start()
            val finished = proc.waitFor(14, TimeUnit.SECONDS)
            if (!finished) {
                proc.destroyForcibly()
                reader.join(1000)
                return DecodeProbe(false, System.currentTimeMillis() - t0, 0, "00:00:00.00", "-", "FFMPEG TIMEOUT (>14s)")
            }
            reader.join(1500)
            val elapsed = System.currentTimeMillis() - t0
            val output = outBuf.toString()
            val videoLine = output.lines().firstOrNull { it.contains("Video:") }?.trim().orEmpty()
            val frameMatch = Regex("""frame=\s*(\d+)""").findAll(output).lastOrNull()?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val timeMatch = Regex("""time=(\d{2}:\d{2}:\d{2}\.\d{2})""").findAll(output).lastOrNull()?.groupValues?.get(1).orEmpty()
            val res = Regex("""(\d{3,4}x\d{3,4})""").find(videoLine)?.groupValues?.get(1) ?: "video"
            val ok = proc.exitValue() == 0 && frameMatch > 10 && timeMatch.isNotBlank() && timeMatch != "00:00:00.00"
            if (ok) {
                DecodeProbe(true, elapsed, frameMatch, timeMatch, res, "frames=$frameMatch time=$timeMatch res=$res")
            } else if (output.contains("Video: png", ignoreCase = true) || output.contains(".png", ignoreCase = true)) {
                verifyDisguisedMpegTsSegment(source, t0)
            } else {
                val errLine = output.lines().lastOrNull {
                    it.contains("Error", ignoreCase = true) ||
                        it.contains("403") ||
                        it.contains("404") ||
                        it.contains("Invalid", ignoreCase = true) ||
                        it.contains("Failed", ignoreCase = true) ||
                        it.contains("timed out", ignoreCase = true)
                }?.trim() ?: output.lines().lastOrNull { it.isNotBlank() }.orEmpty()
                DecodeProbe(false, elapsed, frameMatch, timeMatch.ifBlank { "00:00:00.00" }, res, "FAIL exit=${proc.exitValue()} frames=$frameMatch err=${errLine.take(100)}")
            }
        }.getOrElse { e ->
            DecodeProbe(false, System.currentTimeMillis() - t0, 0, "00:00:00.00", "-", "EXCEPTION ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    private fun verifyDisguisedMpegTsSegment(source: StreamSource, t0: Long): DecodeProbe {
        return runCatching {
            val ua = source.requestHeaders["User-Agent"] ?: UniversalExtractor.DESKTOP_USER_AGENT
            fun fetchText(url: String): String {
                val req = okhttp3.Request.Builder().url(url).header("User-Agent", ua).apply {
                    source.requestHeaders["Referer"]?.takeIf { it.isNotBlank() }?.let { header("Referer", it) }
                    source.requestHeaders["Origin"]?.takeIf { it.isNotBlank() }?.let { header("Origin", it) }
                }.build()
                return repo.httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) "" else resp.body?.string().orEmpty()
                }
            }
            val master = fetchText(source.url)
            val variantRel = master.lineSequence().map { it.trim() }.firstOrNull { it.isNotBlank() && !it.startsWith("#") }
            val variantUrl = if (!variantRel.isNullOrBlank()) java.net.URI(source.url).resolve(variantRel).toString() else source.url
            val variantBody = if (variantUrl != source.url) fetchText(variantUrl) else master
            val segRel = variantBody.lineSequence().map { it.trim() }.firstOrNull { it.isNotBlank() && !it.startsWith("#") }
                ?: return DecodeProbe(false, System.currentTimeMillis() - t0, 0, "00:00:00.00", "-", "No disguised segment found")
            val segUrl = java.net.URI(variantUrl).resolve(segRel).toString()
            val segReq = okhttp3.Request.Builder().url(segUrl).header("User-Agent", ua).apply {
                source.requestHeaders["Referer"]?.takeIf { it.isNotBlank() }?.let { header("Referer", it) }
                source.requestHeaders["Origin"]?.takeIf { it.isNotBlank() }?.let { header("Origin", it) }
            }.build()
            val tmpFile = File.createTempFile("rasagulla_live_seg_", ".ts")
            try {
                repo.httpClient.newCall(segReq).execute().use { resp ->
                    if (!resp.isSuccessful) return DecodeProbe(false, System.currentTimeMillis() - t0, 0, "00:00:00.00", "-", "Segment HTTP ${resp.code}")
                    resp.body?.byteStream()?.use { input ->
                        tmpFile.outputStream().use { out -> input.copyTo(out) }
                    }
                }
                val proc = ProcessBuilder(
                    "/usr/bin/ffmpeg", "-hide_banner", "-loglevel", "info",
                    "-f", "mpegts", "-i", tmpFile.absolutePath, "-t", "1.5", "-f", "null", "-"
                ).redirectErrorStream(true).start()
                val outBuf = StringBuilder()
                val reader = Thread { proc.inputStream.bufferedReader().useLines { it.forEach(outBuf::appendLine) } }
                reader.start()
                val done = proc.waitFor(10, TimeUnit.SECONDS)
                if (!done) {
                    proc.destroyForcibly()
                    reader.join(1000)
                    return DecodeProbe(false, System.currentTimeMillis() - t0, 0, "00:00:00.00", "-", "Disguised TS ffmpeg timeout")
                }
                reader.join(1000)
                val elapsed = System.currentTimeMillis() - t0
                val output = outBuf.toString()
                val videoLine = output.lines().firstOrNull { it.contains("Video:") }?.trim().orEmpty()
                val frameMatch = Regex("""frame=\s*(\d+)""").findAll(output).lastOrNull()?.groupValues?.get(1)?.toIntOrNull() ?: 0
                val timeMatch = Regex("""time=(\d{2}:\d{2}:\d{2}\.\d{2})""").findAll(output).lastOrNull()?.groupValues?.get(1).orEmpty()
                val res = Regex("""(\d{3,4}x\d{3,4})""").find(videoLine)?.groupValues?.get(1) ?: "video"
                val ok = proc.exitValue() == 0 && frameMatch > 10 && timeMatch.isNotBlank() && timeMatch != "00:00:00.00"
                DecodeProbe(ok, elapsed, frameMatch, timeMatch.ifBlank { "00:00:00.00" }, res, "frames=$frameMatch time=$timeMatch res=$res (disguised-ts)")
            } finally {
                tmpFile.delete()
            }
        }.getOrElse { e ->
            DecodeProbe(false, System.currentTimeMillis() - t0, 0, "00:00:00.00", "-", "DISGUISED-TS ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    private suspend fun auditEpisodeWithFailover(
        showLabel: String,
        showTitleForProvider: String,
        episode: Episode,
        isLive: Boolean = false
    ): AuditRow {
        val failedRegistry = com.example.repository.FailedSourceRegistry()
        val notes = mutableListOf<String>()

        // Step 1: Primary resolveStreams (matches PlayerScreen initial load)
        val initialStreams = repo.resolveStreams(
            pageUrl = episode.url,
            episodeTitle = episode.title,
            presetStreams = episode.directStreams
        )
        val directInitial = initialStreams.filter { it.isDirectVideo }
        for (src in directInitial.take(3)) {
            if (failedRegistry.isExcluded(src.url)) continue
            val baseHost = UniversalExtractor.normalizedBaseHost(src.url)
            val probe = verifyStreamWithFfmpeg(src)
            if (probe.ok) {
                return AuditRow(
                    showName = showLabel,
                    episodeLabel = episode.title.take(42),
                    passed = true,
                    workingSource = "${src.label} [${baseHost.ifBlank { "direct" }}]",
                    ttffMs = probe.ttffMs,
                    proof = probe.detail,
                    notes = notes.joinToString("; ").ifBlank { "Direct primary" }
                )
            } else {
                failedRegistry.recordFailure(src.url)
                notes.add("Primary failed ($baseHost: ${probe.detail.take(45)})")
            }
        }

        // Step 2: Deduplicated provider cascade (matches PlayerFailoverController: BACKUP -> TAMILSIRAGU -> TAMILDHOOL)
        if (!isLive) {
            for (provider in listOf(TvSourceProvider.BACKUP, TvSourceProvider.TAMILSIRAGU, TvSourceProvider.TAMILDHOOL)) {
                val altStreams = repo.resolveStreamsForProvider(
                    showTitle = showTitleForProvider,
                    episodeTitle = episode.title,
                    provider = provider,
                    excludedCanonicalKeys = failedRegistry.excludedCanonicalKeys(),
                    excludedHosts = failedRegistry.excludedHosts()
                ).filter { it.isDirectVideo && !failedRegistry.isExcluded(it.url) }

                if (altStreams.isEmpty()) {
                    notes.add("${provider.shortLabel}: 0 fresh direct")
                    continue
                }

                for (src in altStreams.take(2)) {
                    val baseHost = UniversalExtractor.normalizedBaseHost(src.url)
                    val probe = verifyStreamWithFfmpeg(src)
                    if (probe.ok) {
                        return AuditRow(
                            showName = showLabel,
                            episodeLabel = episode.title.take(42),
                            passed = true,
                            workingSource = "${provider.shortLabel} -> ${src.label} [${baseHost.ifBlank { "direct" }}]",
                            ttffMs = probe.ttffMs,
                            proof = probe.detail,
                            notes = notes.joinToString("; ").ifBlank { "Failover OK" }
                        )
                    } else {
                        failedRegistry.recordFailure(src.url)
                        notes.add("${provider.shortLabel} failed ($baseHost)")
                    }
                }
            }
        }

        val fallbackInfo = initialStreams.firstOrNull()?.let {
            "only ${it.engineLabel} (direct=${it.isDirectVideo})"
        } ?: "0 streams"
        return AuditRow(
            showName = showLabel,
            episodeLabel = episode.title.take(42),
            passed = false,
            workingSource = "NONE ($fallbackInfo)",
            ttffMs = -1L,
            proof = "NO DECODED FRAMES",
            notes = notes.joinToString("; ").take(140)
        )
    }

    private suspend fun findSecondLoveEpisode(show: Show, episodeNumber: Int): Episode? {
        val epPattern = Regex("""\bep(?:isode)?\s*[-_:]?\s*0*$episodeNumber\b""", RegexOption.IGNORE_CASE)
        val urlPattern = Regex("""episode-0*$episodeNumber\b""", RegexOption.IGNORE_CASE)

        // Search across providers & pages (including Older Episodes / Backup pages)
        for (provider in listOf(TvSourceProvider.TAMILDHOOL, TvSourceProvider.BACKUP, TvSourceProvider.TAMILSIRAGU)) {
            var nextUrl: String? = null
            for (pageNum in 1..4) {
                val page = repo.fetchEpisodesPage(
                    show = show,
                    season = show.seasons.firstOrNull(),
                    explicitPageUrl = nextUrl,
                    forceRefresh = false,
                    preferredProvider = provider
                )
                val found = page.episodes.firstOrNull { ep ->
                    epPattern.containsMatchIn(ep.title) || urlPattern.containsMatchIn(ep.url)
                }
                if (found != null) return found
                nextUrl = page.nextPageUrl
                if (nextUrl.isNullOrBlank()) break
            }
        }
        return null
    }

    @Test
    fun auditAllElevenShowsPlusCriticalRegressions() = runBlocking {
        val shows = repo.getCatalogShows()
        val semaphore = Semaphore(4)

        val catalogJobs = shows.map { show ->
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    if (show.isLive && show.directStreams.isNotEmpty()) {
                        val liveEp = Episode(
                            id = show.id,
                            title = "${show.title} (Live)",
                            url = show.categoryUrl,
                            thumbnailUrl = show.posterUrl,
                            directStreams = show.directStreams,
                            isLive = true,
                            showTitle = show.title
                        )
                        return@withPermit auditEpisodeWithFailover(
                            showLabel = show.title,
                            showTitleForProvider = show.title,
                            episode = liveEp,
                            isLive = true
                        )
                    }
                    val season = show.seasons.firstOrNull()
                    val page = repo.fetchEpisodesPage(
                        show = show,
                        season = season,
                        forceRefresh = true,
                        preferredProvider = TvSourceProvider.TAMILDHOOL
                    )
                    val ep = page.episodes.firstOrNull()
                        ?: repo.fetchEpisodesPage(show, season, forceRefresh = true, preferredProvider = TvSourceProvider.BACKUP).episodes.firstOrNull()
                        ?: repo.fetchEpisodesPage(show, season, forceRefresh = true, preferredProvider = TvSourceProvider.TAMILSIRAGU).episodes.firstOrNull()

                    if (ep == null) {
                        AuditRow(
                            showName = show.title,
                            episodeLabel = "(no episodes found)",
                            passed = false,
                            workingSource = "NONE",
                            ttffMs = -1L,
                            proof = "NO EPISODES SCRAPED",
                            notes = "id=${show.id}"
                        )
                    } else {
                        auditEpisodeWithFailover(
                            showLabel = show.title,
                            showTitleForProvider = show.title,
                            episode = ep
                        )
                    }
                }
            }
        }

        // Explicit regression tests for Second Love Ep 27, Second Love Ep 1, and Bigg Boss Tamil Day 97
        val secondLove = shows.first { it.id == "second_love" }
        val slEp27Job = async(Dispatchers.IO) {
            semaphore.withPermit {
                val ep27 = findSecondLoveEpisode(secondLove, 27)
                if (ep27 == null) {
                    AuditRow("Second Love [Regression Ep 27]", "Episode 27 (not found)", false, "NONE", -1L, "NOT FOUND", "Missing in pages 1..4")
                } else {
                    auditEpisodeWithFailover("Second Love [Regression Ep 27]", secondLove.title, ep27)
                }
            }
        }
        val slEp1Job = async(Dispatchers.IO) {
            semaphore.withPermit {
                val ep1 = findSecondLoveEpisode(secondLove, 1)
                if (ep1 == null) {
                    AuditRow("Second Love [Regression Ep 1]", "Episode 1 (not found)", false, "NONE", -1L, "NOT FOUND", "Missing in pages 1..4")
                } else {
                    auditEpisodeWithFailover("Second Love [Regression Ep 1]", secondLove.title, ep1)
                }
            }
        }
        val biggBoss = shows.first { it.id == "bigg_boss_tamil" }
        val bbDay97Job = async(Dispatchers.IO) {
            semaphore.withPermit {
                val dayPattern = Regex("""\bday\s*[-_:]?\s*97\b""", RegexOption.IGNORE_CASE)
                var matched: Episode? = null
                for (provider in listOf(TvSourceProvider.TAMILDHOOL, TvSourceProvider.BACKUP, TvSourceProvider.TAMILSIRAGU)) {
                    var nextUrl: String? = null
                    for (pageNum in 1..3) {
                        val page = repo.fetchEpisodesPage(biggBoss, biggBoss.seasons.firstOrNull(), nextUrl, false, provider)
                        matched = page.episodes.firstOrNull { dayPattern.containsMatchIn(it.title) || dayPattern.containsMatchIn(it.url) }
                        if (matched != null) break
                        nextUrl = page.nextPageUrl
                        if (nextUrl.isNullOrBlank()) break
                    }
                    if (matched != null) break
                }
                if (matched == null) {
                    AuditRow("Bigg Boss Tamil [Day 97]", "Day 97 (not in pages 1..3)", false, "NONE", -1L, "NOT FOUND", "Check latest season/day")
                } else {
                    auditEpisodeWithFailover("Bigg Boss Tamil [Day 97]", biggBoss.title, matched)
                }
            }
        }

        val rows = catalogJobs.awaitAll() + listOf(slEp27Job.await(), slEp1Job.await(), bbDay97Job.await())

        val table = buildString {
            appendLine("\n=== FULL CATALOG FFMPEG PLAYBACK AUDIT (${rows.count { it.passed }}/${rows.size} PASSED) ===")
            appendLine("| # | Show | Episode | Status | Working Source / CDN | TTFF | Decoded Proof | Notes |")
            appendLine("|---|------|---------|--------|----------------------|------|---------------|-------|")
            rows.forEachIndexed { idx, r ->
                val status = if (r.passed) "PASS" else "FAIL"
                val ttff = if (r.ttffMs > 0) "${r.ttffMs}ms" else "-"
                appendLine("| ${idx + 1} | ${r.showName} | ${r.episodeLabel} | $status | ${r.workingSource} | $ttff | ${r.proof} | ${r.notes} |")
            }
        }
        println(table)
        runCatching {
            val outFile = File("build/catalog_audit_report.md")
            outFile.parentFile?.mkdirs()
            outFile.writeText(table)
        }

        val failed = rows.filterNot { it.passed }
        assertTrue(
            "Expected all ${rows.size} audited shows/regressions to decode real video frames via ffmpeg, but ${failed.size} failed: ${failed.joinToString { "${it.showName} (${it.proof})" }}",
            failed.isEmpty()
        )
    }

    @Test
    fun verifyPlayalluDirectHlsExtractionAndDecode() = runBlocking {
        val ttShow = repo.getCatalogShows().first { it.id == "tamizha_tamizha_s3" }
        val backupPage = repo.fetchEpisodesPage(
            show = ttShow,
            season = ttShow.seasons.firstOrNull(),
            forceRefresh = true,
            preferredProvider = TvSourceProvider.BACKUP
        )
        val latestBackupEp = backupPage.episodes.firstOrNull()
        assertTrue("Expected at least 1 Backup (Arivumani) episode for Tamizha Tamizha S3", latestBackupEp != null)
        val streams = repo.universalExtractor.resolveUniversalStreams(latestBackupEp!!.url).sources
        val directPlayallu = streams.firstOrNull {
            it.isDirectVideo && it.url.contains("playallu.xyz", ignoreCase = true)
        } ?: streams.firstOrNull { it.isDirectVideo }
        assertTrue(
            "Expected Backup episode '${latestBackupEp.title}' (${latestBackupEp.url}) to extract a direct native HLS stream instead of WebView embed, got: ${streams.map { "${it.isDirectVideo}:${it.label}:${it.url.take(60)}" }}",
            directPlayallu != null
        )
        val probe = verifyStreamWithFfmpeg(directPlayallu!!)
        val summary = "PLAYALLU DIRECT AUDIT | ep='${latestBackupEp.title}' | label='${directPlayallu.label}' | host=${UniversalExtractor.normalizedBaseHost(directPlayallu.url)} | ttff=${probe.ttffMs}ms | ${probe.detail}"
        println(summary)
        runCatching {
            File("build/playallu_audit_report.txt").apply {
                parentFile?.mkdirs()
                writeText(summary + "\n")
            }
        }
        assertTrue("Expected Playallu native HLS stream to decode real frames via ffmpeg: $summary", probe.ok)
    }
}

