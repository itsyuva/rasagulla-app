package com.example.repository

import com.example.model.PlayerEngineRole
import com.example.model.StreamSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * Deep HLS & progressive media health prober.
 *
 * For HLS manifests, verifies:
 *  1. Master playlist returns HTTP 2xx/3xx and starts with `#EXTM3U` (not HTML).
 *  2. First variant playlist (if `#EXT-X-STREAM-INF`) returns HTTP 2xx/3xx with `#EXTM3U`.
 *  3. `#EXT-X-KEY` URI (if encrypted and METHOD != NONE) transfers non-empty, non-HTML key bytes.
 *  4. First media segment transfers real bytes cleanly within the tight call deadline without
 *     TCP reset, `unexpected end of stream`, or HTML error payloads.
 */
class HlsHealthProber(
    baseClient: OkHttpClient,
    private val probeTimeoutMs: Long = DEFAULT_PROBE_TIMEOUT_MS
) {

    data class ProbeResult(
        val latencyMs: Long,
        val httpCode: Int,
        val segmentVerified: Boolean = false,
        val bytesTransferred: Int = 0,
        val failureReason: String = ""
    ) {
        val isHealthy: Boolean get() = httpCode in 200..399 && segmentVerified && latencyMs < Long.MAX_VALUE
        val isDefinitivelyDead: Boolean get() = httpCode in DEAD_HTTP_CODES
    }

    private val probeClient: OkHttpClient = baseClient.newBuilder()
        .connectTimeout(minOf(probeTimeoutMs, 3_000L), TimeUnit.MILLISECONDS)
        .readTimeout(probeTimeoutMs, TimeUnit.MILLISECONDS)
        .callTimeout(probeTimeoutMs + 400L, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(false)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun probeStream(source: StreamSource): ProbeResult {
        val startNs = System.nanoTime()
        return try {
            if (StreamIdentity.isHlsStreamUrl(source.url)) {
                probeHlsStream(source, startNs)
            } else {
                probeProgressiveStream(source, startNs)
            }
        } catch (e: IOException) {
            ProbeResult(
                latencyMs = Long.MAX_VALUE,
                httpCode = 0,
                segmentVerified = false,
                failureReason = e.message ?: e.javaClass.simpleName
            )
        } catch (e: Exception) {
            ProbeResult(
                latencyMs = Long.MAX_VALUE,
                httpCode = 0,
                segmentVerified = false,
                failureReason = e.message ?: e.javaClass.simpleName
            )
        }
    }

    private fun probeHlsStream(source: StreamSource, startNs: Long): ProbeResult {
        val (manifestCode, manifestBody) = fetchPlaylist(source.url, source.requestHeaders)
            ?: return ProbeResult(Long.MAX_VALUE, 0, false, failureReason = "Manifest fetch failed")
        if (manifestCode !in 200..399) {
            return ProbeResult(Long.MAX_VALUE, manifestCode, false, failureReason = "Manifest HTTP $manifestCode")
        }
        if (!manifestBody.contains("#EXTM3U", ignoreCase = true)) {
            return ProbeResult(Long.MAX_VALUE, 404, false, failureReason = "Manifest missing #EXTM3U")
        }

        var mediaPlaylistUrl = source.url
        var mediaPlaylistBody = manifestBody

        // Follow the first variant playlist when given a master playlist
        if (manifestBody.contains("#EXT-X-STREAM-INF", ignoreCase = true)) {
            val variantRel = manifestBody.lineSequence()
                .map { it.trim() }
                .firstOrNull { it.isNotBlank() && !it.startsWith("#") }
            if (variantRel.isNullOrBlank()) {
                return ProbeResult(Long.MAX_VALUE, 502, false, failureReason = "Empty master playlist")
            }
            val variantAbs = resolveUrl(variantRel, source.url)
            if (!variantAbs.startsWith("http")) {
                return ProbeResult(Long.MAX_VALUE, 502, false, failureReason = "Invalid variant URL")
            }
            val (varCode, varBody) = fetchPlaylist(variantAbs, source.requestHeaders)
                ?: return ProbeResult(Long.MAX_VALUE, 0, false, failureReason = "Variant fetch failed")
            if (varCode !in 200..399) {
                return ProbeResult(Long.MAX_VALUE, varCode, false, failureReason = "Variant HTTP $varCode")
            }
            if (!varBody.contains("#EXTM3U", ignoreCase = true)) {
                return ProbeResult(Long.MAX_VALUE, 404, false, failureReason = "Variant missing #EXTM3U")
            }
            mediaPlaylistUrl = variantAbs
            mediaPlaylistBody = varBody
        }

        // Verify #EXT-X-KEY URI if stream is encrypted (METHOD != NONE)
        val keyUri = extractActiveKeyUri(mediaPlaylistBody, mediaPlaylistUrl)
        if (keyUri != null) {
            val keyProbe = readBytesWithIntegrityCheck(
                url = keyUri,
                headers = source.requestHeaders,
                rangeHeader = null,
                minDesiredBytes = 16,
                targetBytes = 1024
            )
            if (!keyProbe.segmentVerified) {
                return keyProbe.copy(failureReason = "EXT-X-KEY failed: ${keyProbe.failureReason}")
            }
        }

        // Extract and probe first real media segment (handles init maps too only after segment check)
        val firstSegRel = mediaPlaylistBody.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() && !it.startsWith("#") }
            ?: return ProbeResult(Long.MAX_VALUE, 502, false, failureReason = "No media segment listed")
        val firstSegAbs = resolveUrl(firstSegRel, mediaPlaylistUrl)
        if (!firstSegAbs.startsWith("http")) {
            return ProbeResult(Long.MAX_VALUE, 502, false, failureReason = "Invalid segment URL")
        }

        val segResult = readBytesWithIntegrityCheck(
            url = firstSegAbs,
            headers = source.requestHeaders,
            rangeHeader = "bytes=0-${PROBE_RANGE_END}",
            minDesiredBytes = MIN_SEGMENT_BYTES,
            targetBytes = TARGET_SEGMENT_BYTES
        )
        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        return if (segResult.segmentVerified) {
            segResult.copy(latencyMs = elapsedMs, httpCode = manifestCode)
        } else {
            segResult.copy(latencyMs = Long.MAX_VALUE)
        }
    }

    private fun probeProgressiveStream(source: StreamSource, startNs: Long): ProbeResult {
        val result = readBytesWithIntegrityCheck(
            url = source.url,
            headers = source.requestHeaders,
            rangeHeader = "bytes=0-${PROBE_RANGE_END}",
            minDesiredBytes = MIN_SEGMENT_BYTES,
            targetBytes = TARGET_SEGMENT_BYTES
        )
        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        return if (result.segmentVerified) result.copy(latencyMs = elapsedMs) else result.copy(latencyMs = Long.MAX_VALUE)
    }

    private fun fetchPlaylist(url: String, headers: Map<String, String>): Pair<Int, String>? {
        val req = buildProbeRequest(url, headers, rangeHeader = null)
        return probeClient.newCall(req).execute().use { resp ->
            val code = resp.code
            val body = if (code in 200..399) resp.body?.string().orEmpty().take(MAX_PLAYLIST_CHARS) else ""
            code to body
        }
    }

    /**
     * Reads bytes from the segment/key/media stream in a loop until [targetBytes] are read
     * or a clean EOF occurs with >= [minDesiredBytes] (or a valid shorter non-HTML key/segment).
     * Any IOException (TCP reset, unexpected end of stream, timeout) marks the stream unhealthy.
     */
    private fun readBytesWithIntegrityCheck(
        url: String,
        headers: Map<String, String>,
        rangeHeader: String?,
        minDesiredBytes: Int,
        targetBytes: Int
    ): ProbeResult {
        val req = buildProbeRequest(url, headers, rangeHeader)
        return try {
            probeClient.newCall(req).execute().use { resp ->
                val code = resp.code
                if (code !in 200..399) {
                    return ProbeResult(Long.MAX_VALUE, code, false, failureReason = "HTTP $code")
                }
                val contentType = resp.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("text/html")) {
                    return ProbeResult(Long.MAX_VALUE, 403, false, failureReason = "HTML response")
                }
                val expectedLen = resp.body?.contentLength() ?: -1L
                val body = resp.body ?: return ProbeResult(Long.MAX_VALUE, 502, false, failureReason = "Empty body")

                var totalRead = 0
                val buf = ByteArray(8_192)
                var checkedPrefix = false

                body.byteStream().use { stream ->
                    while (totalRead < targetBytes) {
                        val remaining = targetBytes - totalRead
                        val n = stream.read(buf, 0, minOf(buf.size, remaining))
                        if (n == -1) break
                        if (n > 0) {
                            if (!checkedPrefix) {
                                checkedPrefix = true
                                val prefix = String(buf, 0, minOf(n, 64), Charsets.ISO_8859_1)
                                    .trimStart()
                                    .lowercase()
                                if (prefix.startsWith("<!doctype") || prefix.startsWith("<html") || prefix.startsWith("{\"error")) {
                                    return ProbeResult(Long.MAX_VALUE, 403, false, failureReason = "Error/HTML body")
                                }
                            }
                            totalRead += n
                        }
                    }
                }

                // Detect premature EOF when server promised a longer Content-Length than what arrived
                if (totalRead < targetBytes && expectedLen > 0L && totalRead.toLong() < expectedLen) {
                    return ProbeResult(
                        Long.MAX_VALUE,
                        502,
                        false,
                        bytesTransferred = totalRead,
                        failureReason = "Truncated stream ($totalRead/$expectedLen bytes)"
                    )
                }

                val isOk = totalRead >= minDesiredBytes ||
                    (totalRead > 0 && expectedLen > 0L && totalRead.toLong() == expectedLen)
                if (!isOk) {
                    return ProbeResult(
                        Long.MAX_VALUE,
                        502,
                        false,
                        bytesTransferred = totalRead,
                        failureReason = "Insufficient bytes ($totalRead)"
                    )
                }
                ProbeResult(
                    latencyMs = 1L,
                    httpCode = code,
                    segmentVerified = true,
                    bytesTransferred = totalRead
                )
            }
        } catch (e: IOException) {
            ProbeResult(
                Long.MAX_VALUE,
                0,
                false,
                failureReason = e.message ?: "IO failure"
            )
        }
    }

    /**
     * Probes direct stream candidates concurrently and strictly drops ALL unhealthy direct streams
     * (4xx/5xx, HTML, missing #EXTM3U, failed #EXT-X-KEY, truncated/stalled TCP segments, or timeouts).
     * Non-direct web embeds are preserved at the end as last-resort fallbacks.
     */
    suspend fun rankDirectStreamsBySpeed(sources: List<StreamSource>): List<StreamSource> {
        val directList = sources.filter { it.isDirectVideo }
        val embedList = sources.filterNot { it.isDirectVideo }
        if (directList.isEmpty()) return sources

        val toProbe = directList.take(MAX_DIRECT_PROBES)
        val probeResults = coroutineScope {
            toProbe.map { src ->
                async(Dispatchers.IO) {
                    val result = withTimeoutOrNull(probeTimeoutMs + 800L) {
                        probeStream(src)
                    } ?: ProbeResult(Long.MAX_VALUE, 0, false, failureReason = "Probe timeout")
                    src.url to result
                }
            }.awaitAll().toMap()
        }

        // Only keep direct streams that passed real segment (+ key) byte verification.
        val healthyDirect = directList.filter { src ->
            probeResults[src.url]?.isHealthy == true
        }

        val rankedDirect = healthyDirect.sortedWith(
            compareBy<StreamSource> { StreamIdentity.isTamilgunPortal(it.url) }
                .thenBy { StreamIdentity.isThrottledOrUnreliableCdn(it.url) }
                .thenBy {
                    val raw = probeResults[it.url]?.latencyMs ?: Long.MAX_VALUE
                    if (raw == Long.MAX_VALUE) {
                        Long.MAX_VALUE
                    } else {
                        when {
                            StreamIdentity.isThrottledOrUnreliableCdn(it.url) -> raw + 2_500L
                            StreamIdentity.isFastPreferredCdn(it.url) -> (raw - 300L).coerceAtLeast(1L)
                            else -> raw
                        }
                    }
                }
        ).mapIndexed { idx, src ->
            val role = when (idx) {
                0 -> PlayerEngineRole.PRIMARY_JW
                1 -> PlayerEngineRole.BACKUP_PLYR
                else -> PlayerEngineRole.MIRROR
            }
            val res = probeResults[src.url]
            val cleanLabel = src.label.replace(RX_LATENCY_SUFFIX, "")
            src.copy(
                role = role,
                probeLatencyMs = res?.latencyMs?.takeIf { it < Long.MAX_VALUE },
                label = if (res != null && res.isHealthy) "$cleanLabel (${res.latencyMs}ms)" else cleanLabel
            )
        }

        return rankedDirect + embedList
    }

    private fun extractActiveKeyUri(playlistBody: String, playlistUrl: String): String? {
        val keyLine = playlistBody.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith("#EXT-X-KEY", ignoreCase = true) }
            ?: return null
        val method = RX_KEY_METHOD.find(keyLine)?.groupValues?.get(1)?.uppercase().orEmpty()
        if (method == "NONE") return null
        val rawUri = RX_KEY_URI.find(keyLine)?.groupValues?.get(1)?.trim().orEmpty()
        if (rawUri.isBlank()) return null
        return resolveUrl(rawUri, playlistUrl).takeIf { it.startsWith("http") }
    }

    private fun buildProbeRequest(url: String, headers: Map<String, String>, rangeHeader: String?): Request {
        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", headers["User-Agent"]?.takeIf { it.isNotBlank() } ?: UniversalExtractor.DESKTOP_USER_AGENT)
            .get()
        if (!rangeHeader.isNullOrBlank()) {
            reqBuilder.header("Range", rangeHeader)
        }
        headers["Referer"]?.takeIf { it.isNotBlank() }?.let { reqBuilder.header("Referer", it) }
        headers["Origin"]?.takeIf { it.isNotBlank() }?.let { reqBuilder.header("Origin", it) }
        return reqBuilder.build()
    }

    private fun resolveUrl(raw: String, baseUrl: String): String {
        val clean = raw.trim()
        if (clean.isBlank()) return ""
        return when {
            clean.startsWith("http://") || clean.startsWith("https://") -> clean
            clean.startsWith("//") -> "https:$clean"
            else -> runCatching { URI(baseUrl).resolve(clean).toString() }.getOrDefault("")
        }
    }

    companion object {
        const val DEFAULT_PROBE_TIMEOUT_MS = 3_800L
        private const val MAX_DIRECT_PROBES = 6
        private const val MAX_PLAYLIST_CHARS = 96_000
        private const val PROBE_RANGE_END = 65_535
        private const val MIN_SEGMENT_BYTES = 188 // >= 1 MPEG-TS packet (allows small valid test segments cleanly)
        private const val TARGET_SEGMENT_BYTES = 32_768
        private val DEAD_HTTP_CODES = setOf(403, 404, 410, 451)
        private val RX_KEY_METHOD = Regex("""METHOD=([A-Za-z0-9-]+)""", RegexOption.IGNORE_CASE)
        private val RX_KEY_URI = Regex("""URI="([^"]+)"""", RegexOption.IGNORE_CASE)
        private val RX_LATENCY_SUFFIX = Regex("""\s*\(\d+ms\)$""")
    }
}
