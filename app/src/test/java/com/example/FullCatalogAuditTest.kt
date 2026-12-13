package com.example

import com.example.model.StreamSource
import com.example.model.TvSourceProvider
import com.example.repository.RasagullaRepository
import com.example.repository.UniversalExtractor
import kotlinx.coroutines.runBlocking
import okhttp3.Request
import org.junit.Test
import java.util.concurrent.TimeUnit

class FullCatalogAuditTest {

    private val repo = RasagullaRepository()

    private data class DecodeProbe(
        val ok: Boolean,
        val ttffMs: Long,
        val detail: String
    )

    private fun verifyStreamWithFfmpeg(source: StreamSource): DecodeProbe {
        if (!source.isDirectVideo) {
            return DecodeProbe(false, -1L, "Not direct video (${source.engineLabel})")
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
            "-rw_timeout", "10000000",
            "-headers", headersArg,
            "-i", source.url,
            "-t", "2.0",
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
            val finished = proc.waitFor(18, TimeUnit.SECONDS)
            if (!finished) {
                proc.destroyForcibly()
                reader.join(1000)
                return DecodeProbe(false, System.currentTimeMillis() - t0, "FFMPEG TIMEOUT (>18s)")
            }
            reader.join(2000)
            val elapsed = System.currentTimeMillis() - t0
            val output = outBuf.toString()
            val videoLine = output.lines().firstOrNull { it.contains("Video:") }?.trim().orEmpty()
            val frameMatch = Regex("""frame=\s*(\d+)""").findAll(output).lastOrNull()?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val timeMatch = Regex("""time=(\d{2}:\d{2}:\d{2}\.\d{2})""").findAll(output).lastOrNull()?.groupValues?.get(1).orEmpty()
            val ok = proc.exitValue() == 0 && frameMatch > 10 && timeMatch.isNotBlank() && timeMatch != "00:00:00.00"
            if (ok) {
                val res = Regex("""(\d{3,4}x\d{3,4})""").find(videoLine)?.groupValues?.get(1) ?: "video"
                DecodeProbe(true, elapsed, "DECODED frames=$frameMatch time=$timeMatch res=$res")
            } else {
                val errLine = output.lines().lastOrNull {
                    it.contains("Error", ignoreCase = true) ||
                        it.contains("403") ||
                        it.contains("404") ||
                        it.contains("Invalid", ignoreCase = true) ||
                        it.contains("Failed", ignoreCase = true) ||
                        it.contains("timed out", ignoreCase = true)
                }?.trim() ?: output.lines().lastOrNull { it.isNotBlank() }.orEmpty()
                DecodeProbe(false, elapsed, "FAIL exit=${proc.exitValue()} frames=$frameMatch time=$timeMatch err=${errLine.take(140)}")
            }
        }.getOrElse { e ->
            DecodeProbe(false, System.currentTimeMillis() - t0, "EXCEPTION ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    @Test
    fun auditAllCatalogShowsBaseline() = runBlocking {
        val shows = repo.getCatalogShows()
        println("=== BASELINE AUDIT OF ALL ${shows.size} CATALOG SHOWS ===")
        for (show in shows) {
            val season = show.seasons.firstOrNull()
            val page = repo.fetchEpisodesPage(show, season, forceRefresh = true, preferredProvider = TvSourceProvider.TAMILDHOOL)
            val ep = page.episodes.firstOrNull()
            if (ep == null) {
                println("[NO_EPS] ${show.title} (id=${show.id})")
                continue
            }
            val streams = repo.resolveStreams(
                pageUrl = ep.url,
                episodeTitle = ep.title,
                presetStreams = ep.directStreams
            )
            println("\nSHOW: ${show.title} | ep='${ep.title}' | url=${ep.url} | resolved=${streams.size}")
            streams.forEachIndexed { idx, s ->
                val host = runCatching { java.net.URI(s.url).host }.getOrDefault("?")
                println("  [$idx] direct=${s.isDirectVideo} host=$host label='${s.label}' url=${s.url.take(110)}")
            }
            val firstDirect = streams.firstOrNull { it.isDirectVideo }
            if (firstDirect != null) {
                val probe = verifyStreamWithFfmpeg(firstDirect)
                println("  FFMPEG[0]: ok=${probe.ok} ttff=${probe.ttffMs}ms ${probe.detail}")
            } else {
                println("  FFMPEG[0]: NO DIRECT STREAM")
            }
        }

        // Also check Second Love older episodes (Ep 27 / Ep 1) on TamilDhool vs Backup
        val secondLove = shows.first { it.id == "second_love" }
        println("\n=== SECOND LOVE SPECIFIC CHECK (Ep 27 & Ep 1) ===")
        for (provider in listOf(TvSourceProvider.TAMILDHOOL, TvSourceProvider.TAMILSIRAGU, TvSourceProvider.BACKUP)) {
            val p1 = repo.fetchEpisodesPage(secondLove, secondLove.seasons[0], forceRefresh = true, preferredProvider = provider)
            println("  Second Love [$provider] p1=${p1.episodes.size} first='${p1.episodes.firstOrNull()?.title}' last='${p1.episodes.lastOrNull()?.title}'")
            val ep27 = p1.episodes.firstOrNull { it.title.contains("27") || it.url.contains("27") }
            if (ep27 != null) {
                val st = repo.resolveStreams(ep27.url, ep27.title)
                println("    Ep27 [$provider] url=${ep27.url} -> streams=${st.size} first=${st.firstOrNull()?.let { "${it.isDirectVideo} ${it.label} ${it.url.take(90)}" }}")
                st.firstOrNull { it.isDirectVideo }?.let {
                    val pr = verifyStreamWithFfmpeg(it)
                    println("    Ep27 [$provider] FFMPEG: ok=${pr.ok} ttff=${pr.ttffMs}ms ${pr.detail}")
                }
            }
        }
    }
}
