package com.example.repository

import android.util.Base64
import com.example.model.Episode
import com.example.model.PlayerEngineRole
import com.example.model.StreamSource

/**
 * Pure-Kotlin Dean Edwards P.A.C.K.E.R. unpacker (O(N), zero unsafe eval), script/HTML stream
 * URL scanner, and IPTV/HLS M3U playlist parser.
 */
object PackerUnpacker {

    private val RX_PACKER_WORD = Regex("""\b\w+\b""")
    private val RX_NON_MEDIA_EXT = Regex("""\.(?:jpg|jpeg|png|webp|gif|svg|css|js|vtt|srt|ico|woff2?|ttf)(?:$|[?#])""")
    private val RX_STRUCTURED_STREAM_PATTERNS = listOf(
        Regex("""["']?(?:file|src|source|hls|streamUrl|hlsManifestUrl|manifestUrl|video_url|url)["']?\s*[:=]\s*["'](https?://[^"'\s<>\\]+\.(?:m3u8|mpd|mp4|webm|mkv)(?:\?[^"'\s<>\\]*)?)["']""", RegexOption.IGNORE_CASE),
        Regex("""<source[^>]+src=["'](https?://[^"'\s<>]+)["']""", RegexOption.IGNORE_CASE),
        Regex("""<video[^>]+src=["'](https?://[^"'\s<>]+)["']""", RegexOption.IGNORE_CASE)
    )
    private val RX_DIRECT_MEDIA_SCAN = Regex("""https?://[^\s"'<>\\`]+\.(?:m3u8|mpd|mp4|webm|mkv)(?:\?[^\s"'<>\\`]*)?""", RegexOption.IGNORE_CASE)
    private val RX_HLS_PATH_SCAN = Regex("""https?://[^\s"'<>\\`]+/(?:hls|m3u8)/[a-zA-Z0-9_=\-!+/]{8,}[^\s"'<>\\`]*""", RegexOption.IGNORE_CASE)
    private val RX_ATOB_CALL = Regex("""atob\(\s*["']([A-Za-z0-9+/=]{16,})["']\s*\)""")
    private const val PACKER_ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"

    fun unpackAllPackerBlocks(html: String): String {
        if (!html.contains("eval(function(p,a,c,k,e,")) return ""
        val sb = StringBuilder()
        var searchIdx = 0

        while (true) {
            val markerIdx = html.indexOf("eval(function(p,a,c,k,e,", searchIdx)
            if (markerIdx == -1) break
            val bodyStart = html.indexOf("return p}", markerIdx)
            if (bodyStart == -1) {
                searchIdx = markerIdx + 24
                continue
            }
            val openArgsIdx = html.indexOf("(", bodyStart + 9)
            if (openArgsIdx == -1) {
                searchIdx = bodyStart + 9
                continue
            }

            val quoteChar = html.getOrNull(openArgsIdx + 1)
            if (quoteChar != '\'' && quoteChar != '"') {
                searchIdx = openArgsIdx + 1
                continue
            }

            var i = openArgsIdx + 2
            val payloadBuilder = StringBuilder()
            while (i < html.length) {
                val ch = html[i]
                if (ch == '\\' && i + 1 < html.length) {
                    val next = html[i + 1]
                    when (next) {
                        '\'', '"', '\\' -> payloadBuilder.append(next)
                        'n' -> payloadBuilder.append('\n')
                        'r' -> payloadBuilder.append('\r')
                        't' -> payloadBuilder.append('\t')
                        else -> payloadBuilder.append(next)
                    }
                    i += 2
                    continue
                }
                if (ch == quoteChar) {
                    i += 1
                    break
                }
                payloadBuilder.append(ch)
                i += 1
            }

            // Linear O(N) scanner avoids StackOverflowError on Android ART for 10KB+ packer blocks
            var j = i
            fun skipWs() {
                while (j < html.length && html[j].isWhitespace()) j++
            }
            fun readIntToken(): Int? {
                skipWs()
                val start = j
                while (j < html.length && html[j].isDigit()) j++
                return if (j > start) html.substring(start, j).toIntOrNull() else null
            }

            skipWs()
            if (j >= html.length || html[j] != ',') {
                searchIdx = i
                continue
            }
            j++
            val radix = readIntToken()
            skipWs()
            if (radix == null || j >= html.length || html[j] != ',') {
                searchIdx = i
                continue
            }
            j++
            val count = readIntToken()
            skipWs()
            if (count == null || j >= html.length || html[j] != ',') {
                searchIdx = i
                continue
            }
            j++
            skipWs()
            val symQuote = html.getOrNull(j)
            if (symQuote != '\'' && symQuote != '"') {
                searchIdx = i
                continue
            }
            j++
            val symBuilder = StringBuilder()
            while (j < html.length) {
                val ch = html[j]
                if (ch == '\\' && j + 1 < html.length) {
                    symBuilder.append(html[j + 1])
                    j += 2
                    continue
                }
                if (ch == symQuote) {
                    j++
                    break
                }
                symBuilder.append(ch)
                j++
            }
            skipWs()
            if (!html.startsWith(".split(", j)) {
                searchIdx = j
                continue
            }

            val symtab = symBuilder.toString().split('|')
            val payload = payloadBuilder.toString()

            val unpacked = RX_PACKER_WORD.replace(payload) { wordMatch ->
                val token = wordMatch.value
                val idx = decodePackerBase(token, radix)
                if (idx in 0 until count && idx < symtab.size && symtab[idx].isNotEmpty()) {
                    symtab[idx]
                } else {
                    token
                }
            }
            sb.append(unpacked).append('\n')
            searchIdx = j + 7
        }

        return sb.toString()
    }

    private fun decodePackerBase(token: String, radix: Int): Int {
        var value = 0
        for (ch in token) {
            val digit = PACKER_ALPHABET.indexOf(ch)
            if (digit < 0 || digit >= radix) return -1
            value = value * radix + digit
        }
        return value
    }

    fun extractStreamUrlsFromText(
        text: String,
        embedReferer: String,
        labelPrefix: String,
        stageName: String
    ): List<StreamSource> {
        val normalized = text
            .replace("\\/", "/")
            .replace("\\u0026", "&")
            .replace("&amp;", "&")

        val origin = PageMetadataExtractor.getOriginSafe(embedReferer)
        val headers = buildMap {
            put("User-Agent", UniversalExtractor.DESKTOP_USER_AGENT)
            if (embedReferer.startsWith("http")) put("Referer", embedReferer)
            if (origin.startsWith("http")) put("Origin", origin)
        }

        val candidates = linkedSetOf<String>()
        fun addCandidate(rawUrl: String) {
            val clean = rawUrl.trim().trimEnd(',', ';', ')', ']', '"', '\'')
            if (!clean.startsWith("http://") && !clean.startsWith("https://")) return
            val lower = clean.lowercase()
            if (RX_NON_MEDIA_EXT.containsMatchIn(lower)) return
            if (lower.contains("thumb") && !StreamIdentity.isDirectMediaUrl(lower)) return
            candidates.add(clean)
        }

        for (rx in RX_STRUCTURED_STREAM_PATTERNS) {
            rx.findAll(normalized).forEach { addCandidate(it.groupValues[1]) }
        }
        RX_DIRECT_MEDIA_SCAN.findAll(normalized).forEach { addCandidate(it.value) }
        RX_HLS_PATH_SCAN.findAll(normalized).forEach { addCandidate(it.value) }
        RX_ATOB_CALL.findAll(normalized).forEach { match ->
            runCatching {
                val decoded = String(Base64.decode(match.groupValues[1], Base64.DEFAULT), Charsets.UTF_8)
                if ((decoded.startsWith("http://") || decoded.startsWith("https://")) &&
                    StreamIdentity.isDirectMediaUrl(decoded)
                ) {
                    addCandidate(decoded)
                }
            }
        }

        val rankedCandidates = candidates.sortedByDescending { url ->
            val lower = url.lowercase()
            var score = when {
                lower.contains(".m3u8") || lower.contains("/hls/") -> 300
                lower.contains(".mpd") -> 200
                else -> 100
            }
            if (lower.contains("vcdnx.com")) score += 80
            if (lower.contains("dramiyos-cdn.com")) score -= 60
            if (lower.contains("master.m3u8") || lower.contains("playlist.m3u8")) score += 50
            if (lower.contains("1080") || lower.contains("fhd")) score += 20
            if (lower.contains("240p") || lower.contains("360p") || lower.contains("480p") ||
                lower.contains("index-v1-a1") || lower.contains("chunklist")
            ) {
                score -= 40
            }
            score
        }

        return rankedCandidates.mapIndexed { idx, url ->
            val lower = url.lowercase()
            val extLabel = when {
                lower.contains(".m3u8") || lower.contains("/hls/") -> "HLS HD"
                lower.contains(".mpd") -> "DASH HD"
                lower.contains(".webm") -> "WEBM HD"
                lower.contains(".mkv") -> "MKV HD"
                else -> "MP4 HD"
            }
            StreamSource(
                label = if (idx == 0) "$labelPrefix ($extLabel)" else "$labelPrefix ${idx + 1} ($extLabel)",
                url = url,
                quality = extLabel,
                isDirectVideo = true,
                requestHeaders = headers,
                role = if (idx == 0) PlayerEngineRole.PRIMARY_JW else PlayerEngineRole.BACKUP_PLYR,
                engineLabel = labelPrefix,
                isLive = false,
                extractionStage = stageName
            )
        }
    }

    fun parseM3uPlaylist(
        body: String,
        @Suppress("UNUSED_PARAMETER") sourceUrl: String
    ): Triple<List<Episode>, Boolean, Boolean> {
        val trimmed = body.trim()
        if (!trimmed.startsWith("#EXTM3U")) return Triple(emptyList(), false, false)

        val isHlsMediaPlaylist = trimmed.contains("#EXT-X-TARGETDURATION") ||
            trimmed.contains("#EXT-X-STREAM-INF")
        if (isHlsMediaPlaylist) {
            val isLiveHls = trimmed.contains("#EXT-X-TARGETDURATION") &&
                !trimmed.contains("#EXT-X-ENDLIST")
            return Triple(emptyList(), true, isLiveHls)
        }

        val channels = mutableListOf<Episode>()
        val lines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
        var pendingTitle = ""
        var pendingLogo = ""
        var pendingGroup = "Live TV"
        val headers = mapOf("User-Agent" to UniversalExtractor.DESKTOP_USER_AGENT)

        for (line in lines) {
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                pendingLogo = Regex("""tvg-logo=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                    .find(line)?.groupValues?.get(1).orEmpty()
                pendingGroup = Regex("""group-title=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                    .find(line)?.groupValues?.get(1).orEmpty().ifBlank { "Live TV" }
                pendingTitle = line.substringAfterLast(',', "").trim()
            } else if (!line.startsWith("#") && (line.startsWith("http://") || line.startsWith("https://"))) {
                val title = pendingTitle.ifBlank { "Live Channel ${channels.size + 1}" }
                channels.add(
                    Episode(
                        id = "iptv_${line.hashCode()}",
                        title = title,
                        url = line,
                        dateLabel = "LIVE",
                        thumbnailUrl = pendingLogo,
                        showTitle = pendingGroup,
                        channelBadge = pendingGroup,
                        isLive = true,
                        directStreams = listOf(
                            StreamSource(
                                label = "$title (Live IPTV)",
                                url = line,
                                quality = "LIVE HD",
                                isDirectVideo = true,
                                requestHeaders = headers,
                                role = PlayerEngineRole.PRIMARY_JW,
                                engineLabel = "Live IPTV",
                                isLive = true,
                                extractionStage = "stage-4-iptv"
                            )
                        )
                    )
                )
                pendingTitle = ""
                pendingLogo = ""
                if (channels.size >= 120) break
            }
        }
        return Triple(channels, false, channels.isNotEmpty())
    }
}
