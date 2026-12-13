package com.example.repository

import android.util.Base64
import com.example.model.CustomLibraryShow
import com.example.model.Episode
import com.example.model.PlayerEngineRole
import com.example.model.StreamExtractionStage
import com.example.model.StreamSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.URI
import java.net.URLDecoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Rasagulla Universal 5-Stage Show & Stream Extractor (Android / OkHttp).
 *
 * Deterministic 5-stage pipeline:
 *  - Stage 1: Direct Media (.m3u8, .mpd, .mp4, .webm, .mkv) & IPTV .m3u/.m3u8 playlists
 *  - Stage 2: Known Embed Hosts (luplaylu.com, lulustream, streamwish, filemoon, vidhide,
 *             doodstream, voe, streamtape, mixdrop, ok.ru, vk, dailymotion, vimeo,
 *             streamlare/vcdnlare, namtamil/spirituallifewell) with pure-Kotlin Dean Edwards
 *             P.A.C.K.E.R. unpacker (zero unsafe eval) and host-matched Referer/Origin headers
 *  - Stage 3: Generic Webpage & Multi-Episode Show Scraper (BunnyCDN, VibrantPulseLab,
 *             TeamsToday, og:video, JSON-LD VideoObject, recursive <iframe> up to depth 2)
 *  - Stage 4: Live Stream & IPTV Auto-Detection (live HLS without #EXT-X-ENDLIST, DASH,
 *             YouTube/Twitch/Kick live, multi-channel M3U packs)
 *  - Stage 5: Clean Ad-Blocked Sandboxed Embed Fallback after 8s watchdog or anti-bot/DRM
 */
class UniversalExtractor(
    private val httpClient: OkHttpClient
) {
    companion object {
        const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
        const val EXTRACTION_WATCHDOG_MS = 8_000L

        private val KNOWN_EMBED_HOST_PATTERNS = listOf(
            Regex("""playallu\.xyz""", RegexOption.IGNORE_CASE),
            Regex("""abyssplayer\.com|abysscdn\.com""", RegexOption.IGNORE_CASE),
            Regex("""tamilgun\.space/embed/""", RegexOption.IGNORE_CASE),
            Regex("""earnvids\.""", RegexOption.IGNORE_CASE),
            Regex("""youtube\.com|youtu\.be|youtube-nocookie\.com""", RegexOption.IGNORE_CASE),
            Regex("""luplaylu\.com""", RegexOption.IGNORE_CASE),
            Regex("""lulustream\.""", RegexOption.IGNORE_CASE),
            Regex("""luluvdo\.""", RegexOption.IGNORE_CASE),
            Regex("""streamwish\.""", RegexOption.IGNORE_CASE),
            Regex("""swishsrv\.""", RegexOption.IGNORE_CASE),
            Regex("""hglink\.to""", RegexOption.IGNORE_CASE),
            Regex("""filemoon\.""", RegexOption.IGNORE_CASE),
            Regex("""vidhide""", RegexOption.IGNORE_CASE),
            Regex("""minochinos\.com""", RegexOption.IGNORE_CASE),
            Regex("""filelions\.""", RegexOption.IGNORE_CASE),
            Regex("""morencius\.com""", RegexOption.IGNORE_CASE),
            Regex("""dood(?:stream)?\.|d000d\.|ds2play\.|dood\.""", RegexOption.IGNORE_CASE),
            Regex("""voe\.sx|voeunblock""", RegexOption.IGNORE_CASE),
            Regex("""streamtape\.""", RegexOption.IGNORE_CASE),
            Regex("""mixdrop\.""", RegexOption.IGNORE_CASE),
            Regex("""ok\.ru""", RegexOption.IGNORE_CASE),
            Regex("""vk\.com|vkvideo\.ru""", RegexOption.IGNORE_CASE),
            Regex("""dailymotion\.com|dai\.ly""", RegexOption.IGNORE_CASE),
            Regex("""vimeo\.com""", RegexOption.IGNORE_CASE),
            Regex("""vcdnlare\.com|streamlare\.""", RegexOption.IGNORE_CASE),
            Regex("""spirituallifewell\.com|namtamil\.com""", RegexOption.IGNORE_CASE),
            Regex("""vibrantpulselab\.com""", RegexOption.IGNORE_CASE)
        )

        private val SOURCE_WEBPAGE_PORTAL_PATTERNS = listOf(
            Regex("""arivumani\.net""", RegexOption.IGNORE_CASE),
            Regex("""tamildhool\.""", RegexOption.IGNORE_CASE),
            Regex("""tamilsiragu\.""", RegexOption.IGNORE_CASE),
            Regex("""tamiltvserial\.""", RegexOption.IGNORE_CASE),
            Regex("""5movierulz\.""", RegexOption.IGNORE_CASE),
            Regex("""1tamilcrow\.""", RegexOption.IGNORE_CASE),
            Regex("""tamilgun\.(?:now|tv|org|com|net|in)""", RegexOption.IGNORE_CASE),
            Regex("""tamilvip\.""", RegexOption.IGNORE_CASE),
            Regex("""tamildbox\.""", RegexOption.IGNORE_CASE),
            Regex("""tamilblasters\.""", RegexOption.IGNORE_CASE),
            Regex("""vtech-fu\.site""", RegexOption.IGNORE_CASE),
            Regex("""tamils\.click/watch""", RegexOption.IGNORE_CASE),
            Regex("""wellhabitatlas\.com""", RegexOption.IGNORE_CASE)
        )

        private val TAMILGUN_PORTAL_PATTERN =
            Regex("""tamilgun\.(?:now|tv|org|com|net|in)""", RegexOption.IGNORE_CASE)

        private const val MIRROR_PROBE_TIMEOUT_MS = 3_500L

        private val PLAYALLU_IDFILE_KEY = "jcLycoRJT6OWjoWspgLMOZwS3aSS0lEn"
        private val PLAYALLU_IDUSER_KEY = "PZZ3J3LDbLT0GY7qSA5wW5vchqgpO36O"
        private val PLAYALLU_PAYLOAD_KEY = "vlVbUQhkOhoSfyteyzGeeDzU0BHoeTyZ"
        private val PLAYALLU_SIGN_SECRET = "KRWN3AdgmxEMcd2vLN1ju9qKe8Feco5h"
        private val PLAYALLU_RESPONSE_KEY = "oJwmvmVBajMaRCTklxbfjavpQO7SZpsL"

        private val THROTTLED_CDN_PATTERNS = listOf(
            "acek-cdn.com",
            "dramiyos-cdn.com",
            "tamilgun.space"
        )

        private val GENERIC_TITLES = setOf(
            "", "loading", "loading...", "untitled", "video", "watch", "embed",
            "player", "stream", "luplaylu", "lulustream", "streamwish", "filemoon",
            "vidhide", "doodstream", "voe", "streamtape", "mixdrop", "ok.ru", "vk",
            "dailymotion", "vimeo", "tamildhool", "tamil dhool", "1tamilcrow",
            "tamilcrow", "5movierulz", "movierulz", "home", "index", "404",
            "just a moment", "just a moment...", "attention required",
            "vijay tv", "zee tamil", "sun tv", "sony vizha", "colors tamil",
            "tamil tv", "tamil tv shows"
        )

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

        /**
         * Returns true when a URL serves an HLS manifest (including tokenized endpoints like
         * Playallu's `m3u8-play-*.playallu.xyz/m3u8/tp1-tsv1/...` that omit the `.m3u8` suffix).
         */
        fun isHlsStreamUrl(url: String): Boolean {
            val lower = url.trim().lowercase()
            return lower.contains(".m3u8") || lower.contains("/m3u8/") || lower.contains("/hls/")
        }

        fun isThrottledOrUnreliableCdn(url: String): Boolean {
            val lower = url.trim().lowercase()
            return THROTTLED_CDN_PATTERNS.any { lower.contains(it) }
        }

        /**
         * Normalizes randomized CDN edge subdomains (e.g. `hgc0uswxhnn8.acek-cdn.com` -> `acek-cdn.com`,
         * `s12.dramiyos-cdn.com` -> `dramiyos-cdn.com`, `m3u8-play-151024.playallu.xyz` -> `playallu.xyz`)
         * to their root domain so dead-host deduplication works across provider switches.
         */
        fun normalizedBaseHost(url: String): String {
            val rawHost = runCatching { URI(url.trim()).host?.lowercase()?.removePrefix("www.") }
                .getOrNull()
                .orEmpty()
            if (rawHost.isBlank()) return ""
            val parts = rawHost.split('.').filter { it.isNotBlank() }
            if (parts.size <= 2) return rawHost
            val lastTwo = parts.takeLast(2).joinToString(".")
            val multiPartTlds = setOf("co.uk", "co.in", "com.au", "com.br", "org.uk", "net.in")
            return if (lastTwo in multiPartTlds && parts.size >= 3) {
                parts.takeLast(3).joinToString(".")
            } else {
                lastTwo
            }
        }

        /**
         * Canonical stream identity key stripping ephemeral signed tokens (`?t=...&s=...&e=...`)
         * and randomized edge subdomains so two providers pointing to the same dead host/video
         * (e.g. TamilDhool + TamilSiragu both resolving to `*.acek-cdn.com/.../l03lknz5v3g7_n/master.m3u8`)
         * are deterministically recognized as the EXACT same stream.
         */
        fun canonicalStreamKey(url: String): String {
            val trimmed = url.trim()
            return runCatching {
                val uri = URI(trimmed)
                val baseHost = normalizedBaseHost(trimmed).ifBlank { uri.host?.lowercase().orEmpty() }
                val rawPath = uri.path.orEmpty().lowercase().trimEnd('/')
                // For Playallu tokenized HLS URLs (/m3u8/tp1-tsv1/<userId>/<fileId>/<enc>/<exp>/<sig>),
                // the stable identity is baseHost + userId + fileId.
                val playalluMatch = Regex("""^/m3u8/[^/]+/([a-f0-9]+)/([a-f0-9]+)""").find(rawPath)
                if (playalluMatch != null) {
                    return@runCatching "$baseHost/playallu/${playalluMatch.groupValues[1]}/${playalluMatch.groupValues[2]}"
                }
                // Preserve non-token identity query params if present (e.g. video_id, v, id)
                val query = uri.rawQuery.orEmpty()
                val stableParams = query.split('&')
                    .filter { part ->
                        val k = part.substringBefore('=').lowercase()
                        k in setOf("v", "id", "video_id", "vid", "video", "h")
                    }
                    .sorted()
                    .joinToString("&")
                if (stableParams.isNotBlank()) "$baseHost$rawPath?$stableParams" else "$baseHost$rawPath"
            }.getOrDefault(trimmed.substringBefore('?').lowercase())
        }

        internal fun hexToBytes(hex: String): ByteArray {
            val clean = hex.trim()
            val len = clean.length / 2
            val out = ByteArray(len)
            for (i in 0 until len) {
                out[i] = ((Character.digit(clean[i * 2], 16) shl 4) + Character.digit(clean[i * 2 + 1], 16)).toByte()
            }
            return out
        }

        internal fun bytesToHex(bytes: ByteArray): String {
            val sb = StringBuilder(bytes.size * 2)
            for (b in bytes) {
                sb.append(String.format("%02x", b))
            }
            return sb.toString()
        }

        internal fun md5Hex(input: String): String {
            val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
            return bytesToHex(digest)
        }

        private fun evpBytesToKey(password: ByteArray, salt: ByteArray): Pair<ByteArray, ByteArray> {
            val derived = ByteArray(48)
            var prev = ByteArray(0)
            var offset = 0
            val md5 = MessageDigest.getInstance("MD5")
            while (offset < 48) {
                md5.reset()
                if (prev.isNotEmpty()) md5.update(prev)
                md5.update(password)
                md5.update(salt)
                prev = md5.digest()
                val toCopy = minOf(prev.size, 48 - offset)
                System.arraycopy(prev, 0, derived, offset, toCopy)
                offset += toCopy
            }
            return derived.copyOfRange(0, 32) to derived.copyOfRange(32, 48)
        }

        internal fun opensslAesDecryptHex(cipherHex: String, passphrase: String): String? = runCatching {
            val raw = hexToBytes(cipherHex)
            if (raw.size <= 16) return@runCatching null
            val header = String(raw, 0, 8, Charsets.US_ASCII)
            if (header != "Salted__") return@runCatching null
            val salt = raw.copyOfRange(8, 16)
            val ct = raw.copyOfRange(16, raw.size)
            val (key, iv) = evpBytesToKey(passphrase.toByteArray(Charsets.UTF_8), salt)
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
            String(cipher.doFinal(ct), Charsets.UTF_8)
        }.getOrNull()

        internal fun opensslAesEncryptHex(plaintext: String, passphrase: String): String {
            val salt = ByteArray(8).also { SecureRandom().nextBytes(it) }
            val (key, iv) = evpBytesToKey(passphrase.toByteArray(Charsets.UTF_8), salt)
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
            val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val header = "Salted__".toByteArray(Charsets.US_ASCII)
            val out = ByteArray(header.size + salt.size + encrypted.size)
            System.arraycopy(header, 0, out, 0, header.size)
            System.arraycopy(salt, 0, out, header.size, salt.size)
            System.arraycopy(encrypted, 0, out, header.size + salt.size, encrypted.size)
            return bytesToHex(out)
        }
    }

    data class UniversalStreamResult(
        val sources: List<StreamSource>,
        val stage: String,
        val isLive: Boolean = false,
        val title: String = "",
        val needsUserTitle: Boolean = false,
        val thumbnailUrl: String = "",
        val iptvChannels: List<Episode> = emptyList(),
        val failedHosts: List<String> = emptyList()
    )

    data class UniversalLibraryExtraction(
        val show: CustomLibraryShow,
        val statusBadge: String,
        val needsUserTitle: Boolean,
        val isLive: Boolean,
        val extractionStage: String
    )

    data class PageMetadata(
        val title: String,
        val needsUserTitle: Boolean,
        val thumbnailUrl: String
    )

    private val fastClient: OkHttpClient = httpClient.newBuilder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun isDirectMediaUrl(url: String): Boolean =
        Regex("""(?:\.(?:m3u8|mpd|mp4|webm|mkv)(?:$|[?#&])|/(?:hls|m3u8)/[a-zA-Z0-9_=\-!+/]{8,})""", RegexOption.IGNORE_CASE).containsMatchIn(url.trim())

    fun isIptvPlaylistUrl(url: String): Boolean =
        Regex("""\.m3u8?(?:$|[?#&])""", RegexOption.IGNORE_CASE).containsMatchIn(url.trim())

    fun isLivePlatformUrl(url: String): Boolean =
        Regex("""(?:youtube\.com/(?:live/|watch\?.*live|@[^/]+/live)|youtu\.be/|twitch\.tv/[a-zA-Z0-9_]+|kick\.com/[a-zA-Z0-9_-]+|live\d*channel|watch-live-stream)""", RegexOption.IGNORE_CASE)
            .containsMatchIn(url.trim())

    fun isKnownEmbedHost(url: String): Boolean =
        KNOWN_EMBED_HOST_PATTERNS.any { it.containsMatchIn(url) }

    fun isCloakedVideoWrapperUrl(url: String): Boolean {
        val s = url.trim()
        if (!s.startsWith("http://") && !s.startsWith("https://")) return false
        return Regex("""[?&](?:video_id|vid|video|v_id|player_id)=[a-zA-Z0-9_-]{4,}""", RegexOption.IGNORE_CASE)
            .containsMatchIn(s)
    }

    fun isSourceWebpagePortal(url: String): Boolean =
        SOURCE_WEBPAGE_PORTAL_PATTERNS.any { it.containsMatchIn(url) } || isCloakedVideoWrapperUrl(url)

    fun isDedicatedVideoEmbedUrl(url: String): Boolean {
        val s = url.trim()
        if (!s.startsWith("http://") && !s.startsWith("https://")) return false
        if (isSourceWebpagePortal(s)) return false
        return isKnownEmbedHost(s) || Regex("""/(?:embed|play|player|e|v|videoplayer)/""", RegexOption.IGNORE_CASE).containsMatchIn(s)
    }

    private fun isCloudflareChallenge(html: String?): Boolean {
        if (html.isNullOrBlank()) return false
        val lower = html.lowercase()
        return lower.contains("<title>just a moment") ||
            lower.contains("cf-browser-verification") ||
            lower.contains("challenge-platform")
    }

    private fun getTamilDhoolFallbackUrl(url: String): String? {
        return when {
            Regex("""^https?://(?:www\.)?tamildhool\.tech""", RegexOption.IGNORE_CASE).containsMatchIn(url) ->
                url.replace(Regex("""^https?://(?:www\.)?tamildhool\.tech""", RegexOption.IGNORE_CASE), "https://tamildhool.online")
            Regex("""^https?://(?:www\.)?tamildhool\.online""", RegexOption.IGNORE_CASE).containsMatchIn(url) ->
                url.replace(Regex("""^https?://(?:www\.)?tamildhool\.online""", RegexOption.IGNORE_CASE), "https://www.tamildhool.tech")
            else -> null
        }
    }

    fun getOriginSafe(targetUrl: String): String = runCatching {
        val uri = URI(targetUrl)
        val scheme = uri.scheme ?: return@runCatching ""
        val host = uri.host ?: return@runCatching ""
        val port = if (uri.port > 0) ":${uri.port}" else ""
        "$scheme://$host$port"
    }.getOrDefault("")

    fun getHostLabel(targetUrl: String): String = runCatching {
        URI(targetUrl).host?.removePrefix("www.") ?: "Web"
    }.getOrDefault("Web")

    private fun looksLikeHashOrId(text: String): Boolean {
        val clean = text.trim()
        if (clean.length <= 2) return true
        if (Regex("""^[a-z0-9_-]{6,40}$""", RegexOption.IGNORE_CASE).matches(clean) && !clean.contains(' ')) {
            val hasDigit = clean.any { it.isDigit() }
            val hasLetter = clean.any { it.isLetter() }
            val looksUuid = Regex("""^[0-9a-f-]{16,}$""", RegexOption.IGNORE_CASE).matches(clean)
            if (looksUuid || (hasDigit && hasLetter && !Regex("""^[A-Z][a-z]+\d+$""").matches(clean))) {
                return true
            }
            if (!clean.contains('-') && !clean.contains('_') && clean.length >= 9 &&
                !Regex("""[aeiou]{1,2}[bcdfghjklmnpqrstvwxyz]{1,2}[aeiou]""", RegexOption.IGNORE_CASE).containsMatchIn(clean)
            ) {
                return true
            }
        }
        return false
    }

    fun stripTitleSuffixes(raw: String): String {
        return raw
            .replace(Regex("""<[^>]+>"""), " ")
            .replace(Regex("""\s+"""), " ")
            .replace(
                Regex(
                    """\s*[-|–—:]\s*(?:Watch\s+Online.*|Full\s+(?:Episode|Movie|Video).*|Luplaylu.*|LuluStream.*|StreamWish.*|FileMoon.*|VidHide.*|DoodStream.*|StreamTape.*|MixDrop.*|TamilDhool.*|1TamilCrow.*|5MovieRulz.*|OK\.RU.*|Dailymotion.*|Vimeo.*)$""",
                    RegexOption.IGNORE_CASE
                ),
                ""
            )
            .replace(Regex("""^(?:Watch|Stream|Download|Embed|Category|Tag|Archives?|Show)\s*:?\s+""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\b(?:Archives?|Watch\s+Online|Full\s+Episodes?)\b.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun isReadableTitle(candidate: String): Boolean {
        val clean = stripTitleSuffixes(candidate)
        if (clean.length < 3 || clean.length > 140) return false
        val lower = clean.lowercase()
        if (lower in GENERIC_TITLES) return false
        if (Regex("""^loading\.{0,3}$""", RegexOption.IGNORE_CASE).matches(lower)) return false
        if (Regex("""^(?:error|403|404|502|503|access denied|cloudflare)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower)) {
            return false
        }
        if (Regex("""(?:disable\s+console|devtools|adblock|enable\s+javascript|please\s+wait|checking\s+your\s+browser|browser\s+not\s+supported)""", RegexOption.IGNORE_CASE).containsMatchIn(lower)) {
            return false
        }
        if (looksLikeHashOrId(clean)) return false
        return true
    }

    fun deriveFallbackTitle(targetUrl: String, fallbackIndex: Int = 1): Pair<String, Boolean> {
        runCatching {
            val path = URI(targetUrl).rawPath.orEmpty()
            val segments = path.split('/')
                .map { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it).trim() }
                .filter {
                    it.isNotBlank() &&
                        !Regex("""^(?:e|v|d|f|embed|watch|video|videos|play|player|live|hls|page|\d+)$""", RegexOption.IGNORE_CASE)
                            .matches(it)
                }
            for (segRaw in segments.asReversed()) {
                val seg = segRaw.replace(Regex("""\.(?:html?|php|m3u8?|mpd|mp4|webm|mkv)$""", RegexOption.IGNORE_CASE), "")
                if (seg.isBlank() || looksLikeHashOrId(seg)) continue
                val pretty = seg.split('-', '_')
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { part ->
                        if (Regex("""^s\d+$""", RegexOption.IGNORE_CASE).matches(part)) {
                            "Season ${part.drop(1)}"
                        } else {
                            part.replaceFirstChar { c -> c.uppercase() }
                        }
                    }
                if (isReadableTitle(pretty)) {
                    return pretty to false
                }
            }
        }
        return "Custom Video $fallbackIndex" to true
    }

    fun extractPageMetadata(
        html: String,
        targetUrl: String,
        unpackedText: String = "",
        fallbackIndex: Int = 1
    ): PageMetadata {
        val doc = Jsoup.parse(html, targetUrl)
        val combined = "$html\n$unpackedText"

        // Priority 1: og:title / twitter:title / meta[name=title]
        val ogTitle = doc.selectFirst("meta[property=og:title]")?.attr("content")?.trim().orEmpty()
        val metaTitle = doc.selectFirst("meta[name=title], meta[name=twitter:title]")?.attr("content")?.trim().orEmpty()

        // Priority 2: semantic h1 -> any h1 -> JSON-LD VideoObject name -> <title>
        val semanticSelectors = listOf(
            "h1.page-title", "h1.entry-title", "h1.archive-title",
            "h1.td-page-title", "h1.jeg_cat_title", "h1.video-title", "main h1", "article h1"
        )
        val semanticH1 = semanticSelectors.asSequence()
            .mapNotNull { doc.selectFirst(it)?.text()?.trim() }
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
        val allH1s = doc.select("h1").map { it.text().trim() }
        val jsonLdName = Regex(""""@type"\s*:\s*"VideoObject"[\s\S]{0,600}?"name"\s*:\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1).orEmpty()
        val titleTag = doc.title().trim()

        val candidates = buildList {
            add(ogTitle)
            add(metaTitle)
            add(semanticH1)
            addAll(allH1s)
            add(jsonLdName)
            add(titleTag)
        }

        var chosenTitle = ""
        var needsUserTitle = false
        for (cand in candidates) {
            val cleaned = stripTitleSuffixes(cand)
            if (isReadableTitle(cleaned)) {
                chosenTitle = cleaned
                break
            }
        }

        if (chosenTitle.isBlank()) {
            val (fallback, needsInput) = deriveFallbackTitle(targetUrl, fallbackIndex)
            chosenTitle = fallback
            needsUserTitle = needsInput
        }

        // Thumbnail priority: og:image -> twitter:image -> JWPlayer image:"..." -> <video poster>
        val rawThumbs = listOf(
            doc.selectFirst("meta[property=og:image]")?.attr("content").orEmpty(),
            doc.selectFirst("meta[name=twitter:image]")?.attr("content").orEmpty(),
            Regex("""["']?image["']?\s*[:=]\s*["'](https?://[^"'\s\\]+\.(?:jpg|jpeg|png|webp)[^"'\s\\]*)["']""", RegexOption.IGNORE_CASE)
                .find(combined)?.groupValues?.get(1).orEmpty(),
            doc.selectFirst("video[poster]")?.absUrl("poster").orEmpty(),
            Regex("""poster\s*[:=]\s*["'](https?://[^"'\s\\]+)["']""", RegexOption.IGNORE_CASE)
                .find(combined)?.groupValues?.get(1).orEmpty()
        )
        val thumbnail = rawThumbs.firstNotNullOfOrNull { raw ->
            normalizeUrl(raw.replace("\\/", "/"), targetUrl).takeIf { isValidPosterUrl(it) }
        }.orEmpty()

        return PageMetadata(
            title = chosenTitle,
            needsUserTitle = needsUserTitle,
            thumbnailUrl = thumbnail
        )
    }

    private fun isValidPosterUrl(url: String): Boolean {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return false
        val lower = url.lowercase()
        return !lower.contains("blank.gif") &&
            !lower.contains("1x1") &&
            !lower.contains("spacer") &&
            !lower.contains("placeholder")
    }

    private fun normalizeUrl(raw: String, baseUrl: String): String {
        val clean = raw.trim()
        if (clean.isBlank()) return ""
        return when {
            clean.startsWith("http://") || clean.startsWith("https://") -> clean
            clean.startsWith("//") -> "https:$clean"
            else -> runCatching { URI(baseUrl).resolve(clean).toString() }.getOrDefault("")
        }
    }

    /**
     * Pure-Kotlin Dean Edwards P.A.C.K.E.R. unpacker — ZERO unsafe eval().
     * Decodes all eval(function(p,a,c,k,e,d){...}('payload', radix, count, 'sym|tab'.split('|'))) blocks.
     */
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

            // Parse escaped payload string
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

            // Parse ", radix, count, 'sym|tab'.split('|')" using linear O(N) scanner (NO backtracking regex!)
            // Prevents StackOverflowError on Android ART for 10KB+ tamilgun.space / earnvids packer blocks.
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
        val alphabet = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"
        var value = 0
        for (ch in token) {
            val digit = alphabet.indexOf(ch)
            if (digit < 0 || digit >= radix) return -1
            value = value * radix + digit
        }
        return value
    }

    /**
     * Extract direct playable media URLs from raw HTML + unpacked JWPlayer/Clappr/VideoJS scripts
     * and inline atob("...") base64 payloads.
     */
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

        val origin = getOriginSafe(embedReferer)
        val headers = buildMap {
            put("User-Agent", DESKTOP_USER_AGENT)
            if (embedReferer.startsWith("http")) put("Referer", embedReferer)
            if (origin.startsWith("http")) put("Origin", origin)
        }

        val candidates = linkedSetOf<String>()

        fun addCandidate(rawUrl: String) {
            val clean = rawUrl.trim().trimEnd(',', ';', ')', ']', '"', '\'')
            if (!clean.startsWith("http://") && !clean.startsWith("https://")) return
            val lower = clean.lowercase()
            if (RX_NON_MEDIA_EXT.containsMatchIn(lower)) {
                return
            }
            if (lower.contains("thumb") && !isDirectMediaUrl(lower)) return
            candidates.add(clean)
        }

        // 1. Structured player configs: file:"...", src:"...", hlsManifestUrl:"..."
        for (rx in RX_STRUCTURED_STREAM_PATTERNS) {
            rx.findAll(normalized).forEach { addCandidate(it.groupValues[1]) }
        }

        // 2. Direct media regex scan (including extensionless /hls/... streams from vcdnlare/vcdnx)
        RX_DIRECT_MEDIA_SCAN
            .findAll(normalized)
            .forEach { addCandidate(it.value) }
        RX_HLS_PATH_SCAN
            .findAll(normalized)
            .forEach { addCandidate(it.value) }

        // 3. Safe base64 atob("...") decoding
        RX_ATOB_CALL.findAll(normalized).forEach { match ->
            runCatching {
                val decoded = String(Base64.decode(match.groupValues[1], Base64.DEFAULT), Charsets.UTF_8)
                if (decoded.startsWith("http://") || decoded.startsWith("https://")) {
                    if (isDirectMediaUrl(decoded)) addCandidate(decoded)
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

    /**
     * Parses multi-channel IPTV .m3u / .m3u8 playlists (#EXTINF + tvg-logo) OR detects live HLS media playlists.
     */
    fun parseM3uPlaylist(
        body: String,
        sourceUrl: String
    ): Triple<List<Episode>, Boolean, Boolean> {
        val trimmed = body.trim()
        if (!trimmed.startsWith("#EXTM3U")) {
            return Triple(emptyList(), false, false)
        }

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
        val headers = mapOf("User-Agent" to DESKTOP_USER_AGENT)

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

    private val probeClient: OkHttpClient = httpClient.newBuilder()
        .connectTimeout(MIRROR_PROBE_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .readTimeout(MIRROR_PROBE_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private fun fetchText(
        url: String,
        referer: String? = null,
        origin: String? = null
    ): String? {
        return runCatching {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("User-Agent", DESKTOP_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
            if (!referer.isNullOrBlank()) reqBuilder.header("Referer", referer)
            if (!origin.isNullOrBlank()) reqBuilder.header("Origin", origin)

            fastClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            }
        }.getOrNull()
    }

    private data class MirrorProbeResult(
        val latencyMs: Long,
        val httpCode: Int,
        val segmentVerified: Boolean = false
    ) {
        val isReachable: Boolean get() = httpCode in 200..399 && latencyMs < Long.MAX_VALUE
        val isDefinitivelyDead: Boolean get() = httpCode in listOf(403, 404, 410, 451)
    }

    private fun buildProbeRequest(url: String, headers: Map<String, String>, rangeHeader: String? = null): Request {
        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", headers["User-Agent"]?.takeIf { it.isNotBlank() } ?: DESKTOP_USER_AGENT)
            .get()
        if (!rangeHeader.isNullOrBlank()) {
            reqBuilder.header("Range", rangeHeader)
        }
        headers["Referer"]?.takeIf { it.isNotBlank() }?.let { reqBuilder.header("Referer", it) }
        headers["Origin"]?.takeIf { it.isNotBlank() }?.let { reqBuilder.header("Origin", it) }
        return reqBuilder.build()
    }

    /**
     * Deep 3.5s stream probe:
     * - For HLS manifests (.m3u8 / /m3u8/), downloads the manifest, resolves 1 hop from master -> media playlist,
     *   and downloads the first 32KB of the FIRST ACTUAL MEDIA SEGMENT to prove video bytes are reachable
     *   and measure real segment throughput (catches dead 403/throttled `acek-cdn.com` segments even when
     *   `master.m3u8` returns HTTP 200!).
     * - For progressive MP4/MKV/WEBM, fetches a 32KB byte-range sample and verifies non-HTML bytes.
     */
    private fun probeStream(source: StreamSource): MirrorProbeResult {
        val start = System.nanoTime()
        return runCatching {
            val isHls = isHlsStreamUrl(source.url)
            if (isHls) {
                val manifestResp = probeClient.newCall(buildProbeRequest(source.url, source.requestHeaders)).execute()
                val manifestCode = manifestResp.code
                val manifestBody = manifestResp.use { resp ->
                    if (resp.code !in 200..399) return@runCatching MirrorProbeResult(Long.MAX_VALUE, resp.code, false)
                    resp.body?.string().orEmpty().take(96_000)
                }
                if (!manifestBody.contains("#EXTM3U", ignoreCase = true)) {
                    return@runCatching MirrorProbeResult(Long.MAX_VALUE, 404, false)
                }

                // If master playlist, hop to first variant playlist
                var mediaPlaylistUrl = source.url
                var mediaPlaylistBody = manifestBody
                if (manifestBody.contains("#EXT-X-STREAM-INF", ignoreCase = true)) {
                    val variantRel = manifestBody.lineSequence()
                        .map { it.trim() }
                        .firstOrNull { it.isNotBlank() && !it.startsWith("#") }
                    if (!variantRel.isNullOrBlank()) {
                        val variantAbs = normalizeUrl(variantRel, source.url)
                        if (variantAbs.startsWith("http")) {
                            val varResp = probeClient.newCall(buildProbeRequest(variantAbs, source.requestHeaders)).execute()
                            val varBody = varResp.use { resp ->
                                if (resp.code !in 200..399) {
                                    return@runCatching MirrorProbeResult(Long.MAX_VALUE, resp.code, false)
                                }
                                resp.body?.string().orEmpty().take(96_000)
                            }
                            if (varBody.contains("#EXTM3U", ignoreCase = true)) {
                                mediaPlaylistUrl = variantAbs
                                mediaPlaylistBody = varBody
                            }
                        }
                    }
                }

                // Extract first real media segment URL and verify actual bytes download!
                val firstSegRel = mediaPlaylistBody.lineSequence()
                    .map { it.trim() }
                    .firstOrNull { it.isNotBlank() && !it.startsWith("#") }
                if (!firstSegRel.isNullOrBlank()) {
                    val firstSegAbs = normalizeUrl(firstSegRel, mediaPlaylistUrl)
                    if (firstSegAbs.startsWith("http")) {
                        probeClient.newCall(buildProbeRequest(firstSegAbs, source.requestHeaders, "bytes=0-32767")).execute().use { segResp ->
                            val segCode = segResp.code
                            if (segCode !in 200..399) {
                                return@runCatching MirrorProbeResult(Long.MAX_VALUE, segCode, false)
                            }
                            val bytesRead = segResp.body?.byteStream()?.use { stream ->
                                val buf = ByteArray(16384)
                                val n = stream.read(buf)
                                if (n > 0) {
                                    val prefix = String(buf, 0, minOf(n, 64), Charsets.ISO_8859_1).trimStart().lowercase()
                                    if (prefix.startsWith("<!doctype") || prefix.startsWith("<html")) {
                                        return@runCatching MirrorProbeResult(Long.MAX_VALUE, 403, false)
                                    }
                                }
                                n
                            } ?: 0
                            if (bytesRead <= 0) {
                                return@runCatching MirrorProbeResult(Long.MAX_VALUE, 502, false)
                            }
                            val elapsed = ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(1L)
                            return@runCatching MirrorProbeResult(elapsed, manifestCode, true)
                        }
                    }
                }

                val elapsed = ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(1L)
                MirrorProbeResult(elapsed, manifestCode, false)
            } else {
                probeClient.newCall(buildProbeRequest(source.url, source.requestHeaders, "bytes=0-32767")).execute().use { resp ->
                    val code = resp.code
                    if (code in 200..399) {
                        val bytesRead = resp.body?.byteStream()?.use { stream ->
                            val buf = ByteArray(8192)
                            val n = stream.read(buf)
                            if (n > 0) {
                                val prefix = String(buf, 0, minOf(n, 64), Charsets.ISO_8859_1).trimStart().lowercase()
                                if (prefix.startsWith("<!doctype") || prefix.startsWith("<html")) {
                                    return@runCatching MirrorProbeResult(Long.MAX_VALUE, 403, false)
                                }
                            }
                            n
                        } ?: 0
                        if (bytesRead <= 0) return@runCatching MirrorProbeResult(Long.MAX_VALUE, 502, false)
                        val elapsed = ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(1L)
                        MirrorProbeResult(elapsed, code, true)
                    } else {
                        MirrorProbeResult(Long.MAX_VALUE, code, false)
                    }
                }
            }
        }.getOrDefault(MirrorProbeResult(Long.MAX_VALUE, 0, false))
    }

    internal suspend fun rankDirectStreamsBySpeed(sources: List<StreamSource>): List<StreamSource> {
        val directList = sources.filter { it.isDirectVideo }
        if (directList.isEmpty()) return sources
        val toProbe = directList.take(5)
        val probeResults = coroutineScope {
            toProbe.map { src ->
                async(Dispatchers.IO) {
                    val result = withTimeoutOrNull(MIRROR_PROBE_TIMEOUT_MS + 600L) {
                        probeStream(src)
                    } ?: MirrorProbeResult(Long.MAX_VALUE, 0, false)
                    src.url to result
                }
            }.awaitAll().toMap()
        }

        val hasAnyReachable = directList.any { probeResults[it.url]?.isReachable == true }
        val filteredDirect = if (hasAnyReachable) {
            // Drop mirrors confirmed HTTP 403/404/410 so ExoPlayer never cycles into dead links
            directList.filterNot { probeResults[it.url]?.isDefinitivelyDead == true }
        } else {
            // Even when only 1 direct mirror exists, drop it if definitively HTTP 403/404/410 so alternate portals kick in!
            directList.filterNot { probeResults[it.url]?.isDefinitivelyDead == true }
        }

        val rankedDirect = filteredDirect.sortedWith(
            compareBy<StreamSource> { TAMILGUN_PORTAL_PATTERN.containsMatchIn(it.url) }
                .thenBy { probeResults[it.url]?.isReachable != true }
                .thenBy { probeResults[it.url]?.segmentVerified != true }
                .thenBy {
                    val raw = probeResults[it.url]?.latencyMs ?: Long.MAX_VALUE
                    if (raw == Long.MAX_VALUE) {
                        Long.MAX_VALUE
                    } else {
                        val lower = it.url.lowercase()
                        when {
                            // Heavily deprioritize chronically throttled EarnVids/VidHide CDNs (acek-cdn / dramiyos-cdn)
                            lower.contains("acek-cdn.com") || lower.contains("dramiyos-cdn.com") -> raw + 2_500L
                            // Prefer fast, verified direct HLS CDNs (Playallu / VibrantPulseLab / Vimeo / BunnyCDN)
                            lower.contains("playallu.xyz") || lower.contains("vibrantpulselab.com") ||
                                lower.contains("vcdnx.com") || lower.contains("vimeocdn.com") ||
                                lower.contains("b-cdn.net") ->
                                (raw - 300L).coerceAtLeast(1L)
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
            val cleanLabel = src.label.replace(Regex("""\s*\(\d+ms\)$"""), "")
            src.copy(
                role = role,
                label = if (res != null && res.isReachable) "$cleanLabel (${res.latencyMs}ms)" else cleanLabel
            )
        }
        val embedList = sources.filterNot { it.isDirectVideo }
        return rankedDirect + embedList
    }

    /**
     * Full 5-stage deterministic stream resolution with 8-second watchdog.
     */
    suspend fun resolveUniversalStreams(
        targetUrl: String,
        presetStreams: List<StreamSource> = emptyList(),
        onStage: ((StreamExtractionStage) -> Unit)? = null
    ): UniversalStreamResult = withContext(Dispatchers.IO) {
        val cleanUrl = targetUrl.trim()
        val found = mutableListOf<StreamSource>()
        val seenUrls = mutableSetOf<String>()
        val seenCanonicalKeys = mutableSetOf<String>()
        var detectedLive = isLivePlatformUrl(cleanUrl)
        var detectedTitle = ""
        var needsUserTitle = false
        var detectedThumb = ""
        var detectedStage = "stage-1-direct"
        var iptvChannels: List<Episode> = emptyList()

        fun addSource(source: StreamSource) {
            val u = source.url.trim()
            if (!u.startsWith("http://") && !u.startsWith("https://")) return
            val canonical = canonicalStreamKey(u)
            if (seenUrls.add(u) && seenCanonicalKeys.add(canonical)) {
                found.add(source.copy(url = u))
            }
        }

        presetStreams.forEach { addSource(it) }

        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            return@withContext UniversalStreamResult(
                sources = found,
                stage = "invalid-url"
            )
        }

        // ── STAGE 1: Direct Media & IPTV Playlists (.m3u8 / .mpd / .mp4 / .webm / .mkv / .m3u) ──
        if (isDirectMediaUrl(cleanUrl) || Regex("""\.m3u(?:$|[?#])""", RegexOption.IGNORE_CASE).containsMatchIn(cleanUrl)) {
            onStage?.invoke(StreamExtractionStage.RESOLVING_PRIMARY)
            if (isIptvPlaylistUrl(cleanUrl)) {
                val manifestText = withTimeoutOrNull(4_500L) { fetchText(cleanUrl) }
                if (!manifestText.isNullOrBlank()) {
                    val (channels, isHlsMedia, isLiveManifest) = parseM3uPlaylist(manifestText, cleanUrl)
                    if (channels.size >= 2) {
                        iptvChannels = channels
                        detectedLive = true
                        detectedStage = "stage-4-iptv"
                        channels.firstOrNull()?.directStreams?.forEach { addSource(it) }
                        return@withContext UniversalStreamResult(
                            sources = found,
                            stage = detectedStage,
                            isLive = true,
                            title = "Live Channels Pack",
                            needsUserTitle = false,
                            thumbnailUrl = channels.firstOrNull { it.thumbnailUrl.isNotBlank() }?.thumbnailUrl.orEmpty(),
                            iptvChannels = iptvChannels
                        )
                    } else if (isHlsMedia && isLiveManifest) {
                        detectedLive = true
                        detectedStage = "stage-4-live-hls"
                    }
                }
            }

            val lower = cleanUrl.lowercase()
            val quality = when {
                detectedLive -> "LIVE HD"
                lower.contains(".m3u8") -> "HLS HD"
                lower.contains(".mpd") -> "DASH HD"
                lower.contains(".webm") -> "WEBM HD"
                lower.contains(".mkv") -> "MKV HD"
                else -> "MP4 HD"
            }
            val origin = getOriginSafe(cleanUrl)
            addSource(
                StreamSource(
                    label = if (detectedLive) "Live Direct Stream" else "Primary Direct Stream",
                    url = cleanUrl,
                    quality = quality,
                    isDirectVideo = true,
                    requestHeaders = buildMap {
                        put("User-Agent", DESKTOP_USER_AGENT)
                        if (origin.isNotBlank()) {
                            put("Referer", "$origin/")
                            put("Origin", origin)
                        }
                    },
                    role = PlayerEngineRole.PRIMARY_JW,
                    engineLabel = if (detectedLive) "Live HLS" else "Direct Media",
                    isLive = detectedLive,
                    extractionStage = detectedStage
                )
            )
            val (fallbackTitle, needsInput) = deriveFallbackTitle(cleanUrl, 1)
            return@withContext UniversalStreamResult(
                sources = found,
                stage = detectedStage,
                isLive = detectedLive,
                title = fallbackTitle,
                needsUserTitle = needsInput
            )
        }

        // ── STAGE 4 FAST-PATH: Live Platforms (YouTube Live / Twitch / Kick) ──
        if (Regex("""(?:youtube\.com/(?:live/|watch)|youtu\.be/|twitch\.tv/|kick\.com/)""", RegexOption.IGNORE_CASE)
                .containsMatchIn(cleanUrl)
        ) {
            val embedUrl = convertLivePlatformToEmbed(cleanUrl)
            addSource(
                StreamSource(
                    label = "Live Stream Player (${getHostLabel(cleanUrl)})",
                    url = embedUrl,
                    quality = "LIVE",
                    isDirectVideo = false,
                    role = PlayerEngineRole.PRIMARY_JW,
                    engineLabel = "Sandboxed Embed",
                    isLive = true,
                    extractionStage = "stage-4-live-platform"
                )
            )
            val (fallbackTitle, needsInput) = deriveFallbackTitle(cleanUrl, 1)
            return@withContext UniversalStreamResult(
                sources = found,
                stage = "stage-4-live-platform",
                isLive = true,
                title = fallbackTitle,
                needsUserTitle = needsInput
            )
        }

        // ── STAGES 2 & 3 with 8-SECOND WATCHDOG ──
        onStage?.invoke(StreamExtractionStage.FETCHING_PAGE)
        withTimeoutOrNull(EXTRACTION_WATCHDOG_MS) {
            if (isKnownEmbedHost(cleanUrl)) {
                onStage?.invoke(StreamExtractionStage.RESOLVING_PRIMARY)
                val embedRes = extractFromKnownEmbedHost(cleanUrl, referer = getOriginSafe(cleanUrl) + "/")
                embedRes.sources.forEach { addSource(it) }
                if (embedRes.title.isNotBlank()) {
                    detectedTitle = embedRes.title
                    needsUserTitle = embedRes.needsUserTitle
                }
                if (embedRes.thumbnailUrl.isNotBlank()) detectedThumb = embedRes.thumbnailUrl
                if (embedRes.isLive) detectedLive = true
                if (embedRes.sources.any { it.isDirectVideo }) {
                    detectedStage = "stage-2-embed-host"
                }
            } else {
                // Cloaked ?video_id= wrappers (e.g. wellhabitatlas.com) require TamilDhool Referer to inject their player
                val initialReferer = if (isCloakedVideoWrapperUrl(cleanUrl)) {
                    "https://www.tamildhool.tech/"
                } else {
                    getOriginSafe(cleanUrl) + "/"
                }
                var activePageUrl = cleanUrl
                var pageHtml = fetchText(cleanUrl, referer = initialReferer)
                if (pageHtml.isNullOrBlank() || isCloudflareChallenge(pageHtml)) {
                    val altUrl = getTamilDhoolFallbackUrl(cleanUrl)
                    if (!altUrl.isNullOrBlank()) {
                        val altHtml = fetchText(altUrl, referer = getOriginSafe(altUrl) + "/")
                        if (!altHtml.isNullOrBlank() && !isCloudflareChallenge(altHtml)) {
                            pageHtml = altHtml
                            activePageUrl = altUrl
                        }
                    }
                    // If exact slug returned 404 (e.g. .tech day-97 slug vs .online s10ep98 slug),
                    // search tamildhool.online & tamilsiragu.com WP REST API for the matching episode.
                    if ((pageHtml.isNullOrBlank() || isCloudflareChallenge(pageHtml)) &&
                        cleanUrl.contains("tamildhool.", ignoreCase = true)
                    ) {
                        val rawSlug = cleanUrl.substringBefore("?").trimEnd('/').substringAfterLast('/')
                        val searchQuery = rawSlug
                            .replace(Regex("""-\d{2}-\d{2}-\d{4}(?=-|$)"""), "")
                            .replace(Regex("""-(?:vijay|zee|sun|colors|star|kalaignar)-tv-show$""", RegexOption.IGNORE_CASE), "")
                            .replace(Regex("""-(?:watch-online|full-episode|latest-episode|tamil-show)$""", RegexOption.IGNORE_CASE), "")
                            .replace(Regex("""[^a-zA-Z0-9]+"""), " ")
                            .trim()
                        if (searchQuery.length >= 4) {
                            val dayNum = Regex("""\bday[- ]?(\d{1,3})\b""", RegexOption.IGNORE_CASE)
                                .find(rawSlug)?.groupValues?.get(1)
                            val epNum = Regex("""\b(?:s\d+ep|ep(?:isode)?)[- ]?(\d{1,4})\b""", RegexOption.IGNORE_CASE)
                                .find(rawSlug)?.groupValues?.get(1)
                            val encodedQ = java.net.URLEncoder.encode(searchQuery, "UTF-8")
                            for (wpBase in listOf("https://tamildhool.online", "https://tamilsiragu.com")) {
                                val jsonStr = fetchText(
                                    "$wpBase/wp-json/wp/v2/posts?search=$encodedQ&per_page=5",
                                    referer = "$wpBase/",
                                    origin = wpBase
                                ) ?: continue
                                val matchedLink = runCatching {
                                    val arr = org.json.JSONArray(jsonStr)
                                    var best: String? = null
                                    for (i in 0 until arr.length()) {
                                        val obj = arr.optJSONObject(i) ?: continue
                                        val link = obj.optString("link", "").trim()
                                        if (link.isBlank()) continue
                                        val title = obj.optJSONObject("title")?.optString("rendered", "").orEmpty()
                                        val hay = "$title $link"
                                        if (best == null) best = link
                                        if (dayNum != null && Regex("""\bday\s*$dayNum\b""", RegexOption.IGNORE_CASE).containsMatchIn(hay)) {
                                            best = link
                                            break
                                        }
                                        if (epNum != null && Regex("""(?:ep|episode)\s*$epNum\b""", RegexOption.IGNORE_CASE).containsMatchIn(hay)) {
                                            best = link
                                            break
                                        }
                                    }
                                    best
                                }.getOrNull()
                                if (!matchedLink.isNullOrBlank()) {
                                    val postHtml = fetchText(matchedLink, referer = "$wpBase/", origin = wpBase)
                                    if (!postHtml.isNullOrBlank() && !isCloudflareChallenge(postHtml)) {
                                        pageHtml = postHtml
                                        activePageUrl = matchedLink
                                        break
                                    }
                                }
                            }
                        }
                    }
                }
                if (!pageHtml.isNullOrBlank()) {
                    onStage?.invoke(StreamExtractionStage.RESOLVING_PRIMARY)
                    val unpacked = unpackAllPackerBlocks(pageHtml)
                    val meta = extractPageMetadata(pageHtml, activePageUrl, unpacked)
                    detectedTitle = meta.title
                    needsUserTitle = meta.needsUserTitle
                    detectedThumb = meta.thumbnailUrl

                    val stage3Sources = extractFromGenericWebpage(pageHtml, unpacked, activePageUrl, depth = 0)
                    stage3Sources.forEach { addSource(it) }
                    if (stage3Sources.any { it.isDirectVideo }) {
                        detectedStage = "stage-3-webpage"
                    }
                } else if (isCloakedVideoWrapperUrl(cleanUrl)) {
                    // Numeric ?video_id= fallback directly to Vimeo player with wrapper Referer
                    val vidId = Regex("""[?&]video_id=(\d{7,12})""", RegexOption.IGNORE_CASE)
                        .find(cleanUrl)?.groupValues?.get(1)
                    if (!vidId.isNullOrBlank()) {
                        val vimeoUrl = "https://player.vimeo.com/video/$vidId"
                        val vimeoRes = extractFromKnownEmbedHost(vimeoUrl, referer = cleanUrl)
                        vimeoRes.sources.forEach { addSource(it) }
                    }
                }
            }
        }

        // ── STAGE 5: Clean Ad-Blocked Sandboxed Embed Fallback (ONLY for dedicated video player URLs) ──
        if (found.none { it.isDirectVideo }) {
            onStage?.invoke(StreamExtractionStage.SWITCHING_BACKUP)
            detectedStage = "stage-5-sandboxed-embed"
        }

        if (isDedicatedVideoEmbedUrl(cleanUrl)) {
            addSource(
                StreamSource(
                    label = "Sandboxed Embed (${getHostLabel(cleanUrl)})",
                    url = cleanUrl,
                    quality = if (detectedLive) "LIVE WEB" else "EMBED",
                    isDirectVideo = false,
                    requestHeaders = mapOf("User-Agent" to DESKTOP_USER_AGENT),
                    role = PlayerEngineRole.MIRROR,
                    engineLabel = "Sandboxed Embed",
                    isLive = detectedLive,
                    extractionStage = "stage-5-sandboxed-embed"
                )
            )
        }

        val baseOrdered = found.sortedWith(
            compareByDescending<StreamSource> { it.isDirectVideo }
                .thenBy { TAMILGUN_PORTAL_PATTERN.containsMatchIn(it.url) }
                .thenBy {
                    when (it.role) {
                        PlayerEngineRole.PRIMARY_JW -> 0
                        PlayerEngineRole.BACKUP_PLYR -> 1
                        PlayerEngineRole.MIRROR -> 2
                    }
                }
        )
        val ordered = rankDirectStreamsBySpeed(baseOrdered)

        UniversalStreamResult(
            sources = ordered,
            stage = detectedStage,
            isLive = detectedLive || ordered.firstOrNull()?.isLive == true,
            title = detectedTitle,
            needsUserTitle = needsUserTitle,
            thumbnailUrl = detectedThumb,
            iptvChannels = iptvChannels
        )
    }

    private fun extractFromKnownEmbedHost(embedUrl: String, referer: String): UniversalStreamResult {
        val lower = embedUrl.lowercase()
        val hostOrigin = getOriginSafe(embedUrl)
        val effectiveReferer = if (hostOrigin.isNotBlank()) "$hostOrigin/" else referer
        val hostLabel = getHostLabel(embedUrl)
        val found = mutableListOf<StreamSource>()

        // Dailymotion public metadata API
        if (lower.contains("dailymotion.com") || lower.contains("dai.ly")) {
            val dmId = Regex("""(?:video/|video=|dai\.ly/)([a-zA-Z0-9]+)""").find(embedUrl)?.groupValues?.get(1)
            if (!dmId.isNullOrBlank()) {
                val metaJson = fetchText("https://www.dailymotion.com/player/metadata/video/$dmId", referer = embedUrl)
                if (!metaJson.isNullOrBlank()) {
                    val m3u8 = Regex("""https?:\\?/\\?/[^"'\s]+\.m3u8[^"'\s]*""").find(metaJson)?.value
                        ?.replace("\\/", "/")
                    if (!m3u8.isNullOrBlank()) {
                        found.add(
                            StreamSource(
                                label = "Dailymotion HD",
                                url = m3u8,
                                quality = "HLS HD",
                                isDirectVideo = true,
                                requestHeaders = mapOf(
                                    "Referer" to "https://www.dailymotion.com/",
                                    "Origin" to "https://www.dailymotion.com",
                                    "User-Agent" to DESKTOP_USER_AGENT
                                ),
                                role = PlayerEngineRole.PRIMARY_JW,
                                engineLabel = "Dailymotion",
                                extractionStage = "stage-2-embed-host"
                            )
                        )
                        return UniversalStreamResult(found, "stage-2-embed-host")
                    }
                }
            }
        }

        // NamTamil / SpiritualLifeWell playback resolve endpoint
        if (lower.contains("spirituallifewell.com") || lower.contains("namtamil.com")) {
            val vidId = Regex("""/videos/([a-f0-9\-]+)""").find(embedUrl)?.groupValues?.get(1)
            if (!vidId.isNullOrBlank() && hostOrigin.isNotBlank()) {
                val resolveJson = fetchText("$hostOrigin/api/playback/resolve?videoId=$vidId", referer = embedUrl, origin = hostOrigin)
                if (!resolveJson.isNullOrBlank()) {
                    extractStreamUrlsFromText(resolveJson, embedUrl, "Live Mirror", "stage-2-embed-host")
                        .forEach { found.add(it) }
                }
            }
        }

        // Vimeo domain-privacy-aware extraction (TamilDhool & Arivumani; preserves ?h=... privacy hash!)
        if (lower.contains("vimeo.com")) {
            val vimeoId = Regex("""(?:player\.vimeo\.com/video/|vimeo\.com/(?:video/)?)(\d{6,12})""", RegexOption.IGNORE_CASE)
                .find(embedUrl)?.groupValues?.get(1)
            val privacyHash = Regex("""[?&]h=([a-zA-Z0-9]+)""", RegexOption.IGNORE_CASE)
                .find(embedUrl)?.groupValues?.get(1)
            val hashQuery = if (!privacyHash.isNullOrBlank()) "?h=$privacyHash" else ""
            val playerUrl = if (!vimeoId.isNullOrBlank()) "https://player.vimeo.com/video/$vimeoId$hashQuery" else embedUrl
            val wrapperRef = referer.takeIf { it.startsWith("http") } ?: "https://www.tamildhool.tech/"
            val vimeoHtml = fetchText(playerUrl, referer = wrapperRef, origin = getOriginSafe(wrapperRef))
                ?: fetchText(playerUrl, referer = "https://www.tamildhool.tech/", origin = "https://www.tamildhool.tech")
            if (!vimeoHtml.isNullOrBlank()) {
                val unescapedVimeo = vimeoHtml
                    .replace("\\u0026", "&")
                    .replace("\\/", "/")
                val avcUrls = Regex(""""avc_url"\s*:\s*"(https://[^"]+playlist\.m3u8[^"]*)"""")
                    .findAll(unescapedVimeo)
                    .map { it.groupValues[1].replace("sf=fmp4", "sf=ts") }
                    .distinct()
                    .toList()
                val rawPlaylistUrls = if (avcUrls.isNotEmpty()) {
                    avcUrls
                } else {
                    Regex("""https://[^"'\s\\]+playlist\.m3u8[^"'\s\\]*""")
                        .findAll(unescapedVimeo)
                        .map { it.value.replace("sf=fmp4", "sf=ts") }
                        .distinct()
                        .toList()
                }
                val preferred = rawPlaylistUrls.filterNot { it.contains("skyfire.vimeocdn.com", ignoreCase = true) }
                val finalVimeoUrls = (preferred.ifEmpty { rawPlaylistUrls }).take(3)
                finalVimeoUrls.forEachIndexed { idx, u ->
                    if (u.contains(".m3u8") || u.contains(".mp4")) {
                        found.add(
                            StreamSource(
                                label = "TamilDhool Vimeo HD ${idx + 1}",
                                url = u,
                                quality = "1080p",
                                isDirectVideo = true,
                                requestHeaders = mapOf(
                                    "Referer" to "https://player.vimeo.com/",
                                    "Origin" to "https://player.vimeo.com",
                                    "User-Agent" to DESKTOP_USER_AGENT
                                ),
                                role = if (idx == 0) PlayerEngineRole.PRIMARY_JW else PlayerEngineRole.BACKUP_PLYR,
                                engineLabel = "Vimeo HD",
                                extractionStage = "stage-2-embed-host"
                            )
                        )
                    }
                }
            }
            if (found.isEmpty() && !vimeoId.isNullOrBlank()) {
                // Domain-locked Vimeo video -> play cleanly in WebView with preserved ?h= privacy hash & Referer header
                val embedPlayUrl = if (!privacyHash.isNullOrBlank()) {
                    "https://player.vimeo.com/video/$vimeoId?h=$privacyHash&autoplay=1&dnt=1"
                } else {
                    "https://player.vimeo.com/video/$vimeoId?autoplay=1&dnt=1"
                }
                found.add(
                    StreamSource(
                        label = "Vimeo HD Player",
                        url = embedPlayUrl,
                        quality = "1080p",
                        isDirectVideo = false,
                        requestHeaders = mapOf(
                            "Referer" to wrapperRef,
                            "User-Agent" to DESKTOP_USER_AGENT
                        ),
                        role = PlayerEngineRole.PRIMARY_JW,
                        engineLabel = "Vimeo Player",
                        extractionStage = "stage-2-embed-host"
                    )
                )
            }
            return UniversalStreamResult(found, "stage-2-embed-host")
        }

        // Fetch embed HTML with host-matched Referer + desktop User-Agent (fallback to parent referer if needed)
        val embedHtml = fetchText(embedUrl, referer = effectiveReferer, origin = hostOrigin)
            ?: fetchText(embedUrl, referer = referer, origin = getOriginSafe(referer))
            ?: return UniversalStreamResult(found, "stage-2-embed-host")

        // Native Playallu (`play.playallu.xyz/play/v1/...`) direct HLS extraction via signed AES API.
        // Eliminates the dead WebView white Play button and delivers native 720p HD ExoPlayer HLS!
        if (lower.contains("playallu.xyz")) {
            extractPlayalluDirectStream(embedUrl, embedHtml, referer)?.let { directPlayallu ->
                val meta = extractPageMetadata(embedHtml, embedUrl)
                return UniversalStreamResult(
                    sources = listOf(directPlayallu),
                    stage = "stage-2-embed-host",
                    isLive = false,
                    title = meta.title,
                    needsUserTitle = meta.needsUserTitle,
                    thumbnailUrl = meta.thumbnailUrl
                )
            }
        }

        // Pure-Kotlin Dean Edwards P.A.C.K.E.R. unpacking (handles luplaylu.com, lulustream, streamwish, filemoon, vidhide)
        val unpacked = unpackAllPackerBlocks(embedHtml)
        val meta = extractPageMetadata(embedHtml, embedUrl, unpacked)

        // OK.ru HLS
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
                        quality = "HLS HD",
                        isDirectVideo = true,
                        requestHeaders = mapOf(
                            "Referer" to "https://ok.ru/",
                            "Origin" to "https://ok.ru",
                            "User-Agent" to DESKTOP_USER_AGENT
                        ),
                        role = PlayerEngineRole.PRIMARY_JW,
                        engineLabel = "OK.ru",
                        extractionStage = "stage-2-embed-host"
                    )
                )
            }
        }

        // Streamtape token builder
        if (lower.contains("streamtape.")) {
            val tokenMatch = Regex("""getElementById\(['"](?:robotlink|ideoolink)['"]\)\.innerHTML\s*=\s*['"]([^'"]+)['"]\s*\+\s*\(?['"]([^'"]+)['"]\)?\.substring\((\d+)\)""")
                .find(embedHtml)
            if (tokenMatch != null) {
                val part1 = tokenMatch.groupValues[1]
                val part2 = tokenMatch.groupValues[2]
                val cut = tokenMatch.groupValues[3].toIntOrNull() ?: 0
                val built = "https:${part1}${part2.drop(cut)}&stream=1"
                found.add(
                    StreamSource(
                        label = "Streamtape HD",
                        url = built,
                        quality = "MP4 HD",
                        isDirectVideo = true,
                        requestHeaders = mapOf(
                            "Referer" to effectiveReferer,
                            "Origin" to hostOrigin,
                            "User-Agent" to DESKTOP_USER_AGENT
                        ),
                        role = PlayerEngineRole.PRIMARY_JW,
                        engineLabel = "Streamtape",
                        extractionStage = "stage-2-embed-host"
                    )
                )
            }
        }

        // Unpacked P.A.C.K.E.R. stream extraction (primary for luplaylu.com / lulustream / streamwish / filemoon / vidhide)
        if (unpacked.isNotBlank()) {
            extractStreamUrlsFromText(unpacked, effectiveReferer, hostLabel, "stage-2-embed-host")
                .forEach { src -> if (found.none { it.url == src.url }) found.add(src) }
        }

        // Raw embed HTML fallback extraction
        extractStreamUrlsFromText(embedHtml, effectiveReferer, hostLabel, "stage-2-embed-host")
            .forEach { src -> if (found.none { it.url == src.url }) found.add(src) }

        // Probe first HLS stream to detect live manifests (without #EXT-X-ENDLIST)
        var isLive = false
        val firstHls = found.firstOrNull { it.isDirectVideo && it.url.contains(".m3u8", ignoreCase = true) }
        if (firstHls != null && Regex("""live|channel|stream""", RegexOption.IGNORE_CASE).containsMatchIn(embedUrl)) {
            val m3u = fetchText(firstHls.url, referer = effectiveReferer, origin = hostOrigin)
            if (!m3u.isNullOrBlank()) {
                val (_, isHlsMedia, isLiveHls) = parseM3uPlaylist(m3u, firstHls.url)
                if (isHlsMedia && isLiveHls) isLive = true
            }
        }

        return UniversalStreamResult(
            sources = found.map { if (isLive) it.copy(isLive = true, quality = "LIVE HD") else it },
            stage = "stage-2-embed-host",
            isLive = isLive,
            title = meta.title,
            needsUserTitle = meta.needsUserTitle,
            thumbnailUrl = meta.thumbnailUrl
        )
    }

    /**
     * Native direct HLS extractor for `play.playallu.xyz/play/v1/<id>`.
     * Decodes `idfile_enc` and `idUser_enc` (OpenSSL AES-256-CBC), signs the API request to
     * `${DOMAIN_API}/playiframe`, and decrypts the `url-m3u8-encv1` direct HLS playlist so
     * Android TV plays crisp 720p HD natively in ExoPlayer with ZERO WebView or Play button clicks.
     */
    private fun extractPlayalluDirectStream(
        embedUrl: String,
        embedHtml: String,
        referer: String
    ): StreamSource? = runCatching {
        val idFileEnc = Regex("""idfile_enc\s*=\s*["']([0-9a-fA-F]+)["']""").find(embedHtml)?.groupValues?.get(1)
        val idUserEnc = Regex("""idUser_enc\s*=\s*["']([0-9a-fA-F]+)["']""").find(embedHtml)?.groupValues?.get(1)
        val domainApi = Regex("""DOMAIN_API\s*=\s*["'](https?://[^"']+)["']""").find(embedHtml)?.groupValues?.get(1)
            ?.trimEnd('/')
            ?: "https://api-play-151024.playallu.xyz/api/tp1ts"

        val idFile = idFileEnc?.let { opensslAesDecryptHex(it, PLAYALLU_IDFILE_KEY) }
            ?.takeIf { it.isNotBlank() }
            ?: Regex("""/play/v\d+/([a-fA-F0-9]{12,})""").find(embedUrl)?.groupValues?.get(1)
            ?: return@runCatching null
        val idUser = idUserEnc?.let { opensslAesDecryptHex(it, PLAYALLU_IDUSER_KEY) }
            ?.takeIf { it.isNotBlank() }
            ?: return@runCatching null

        val embedOrigin = getOriginSafe(embedUrl).ifBlank { "https://play.playallu.xyz" }
        val domainPlay = getOriginSafe(referer)
            .takeIf { it.isNotBlank() && !it.contains("playallu", ignoreCase = true) }
            ?: "https://arivumani.net"

        fun jsonEscape(v: String): String = v.replace("\\", "\\\\").replace("\"", "\\\"")
        val payloadJson = buildString {
            append("""{"idfile":"""").append(jsonEscape(idFile))
            append("""","iduser":"""").append(jsonEscape(idUser))
            append("""","domain_play":"""").append(jsonEscape(domainPlay))
            append("""","platform":"Win32","hlsSupport":true,"jwplayer":{"Browser":{"chrome":true},"OS":{"android":false}}}""")
        }

        val encHex = opensslAesEncryptHex(payloadJson, PLAYALLU_PAYLOAD_KEY)
        val signature = md5Hex(encHex + PLAYALLU_SIGN_SECRET)
        val formBody = FormBody.Builder()
            .add("data", "$encHex|$signature")
            .build()

        val req = Request.Builder()
            .url("$domainApi/playiframe")
            .post(formBody)
            .header("User-Agent", DESKTOP_USER_AGENT)
            .header("Origin", embedOrigin)
            .header("Referer", "$embedOrigin/")
            .header("Accept", "application/json, text/javascript, */*; q=0.01")
            .build()

        val respBody = fastClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            resp.body?.string().orEmpty()
        }
        if (respBody.isBlank()) return@runCatching null

        val rawData = Regex(""""data"\s*:\s*"([^"]+)"""").find(respBody)?.groupValues?.get(1)
            ?.replace("\\/", "/")?.trim().orEmpty()
        val type = Regex(""""type"\s*:\s*"([^"]+)"""").find(respBody)?.groupValues?.get(1)
            ?.trim()?.lowercase().orEmpty()
        if (rawData.isBlank()) return@runCatching null

        val resolvedUrl = when {
            rawData.startsWith("http://") || rawData.startsWith("https://") -> rawData
            type.contains("enc") && rawData.length > 32 ->
                opensslAesDecryptHex(rawData, PLAYALLU_RESPONSE_KEY)?.trim()
            else -> opensslAesDecryptHex(rawData, PLAYALLU_RESPONSE_KEY)?.trim()
        }?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
            ?: return@runCatching null

        StreamSource(
            label = "Playallu Direct HD",
            url = resolvedUrl,
            quality = "720p HLS",
            isDirectVideo = true,
            requestHeaders = mapOf(
                "Referer" to "$embedOrigin/",
                "Origin" to embedOrigin,
                "User-Agent" to DESKTOP_USER_AGENT
            ),
            role = PlayerEngineRole.PRIMARY_JW,
            engineLabel = "Playallu HLS",
            extractionStage = "stage-2-embed-host"
        )
    }.getOrNull()

    private fun extractFromGenericWebpage(
        html: String,
        unpacked: String,
        baseUrl: String,
        depth: Int
    ): List<StreamSource> {
        val streams = mutableListOf<StreamSource>()
        val seen = mutableSetOf<String>()
        val doc = Jsoup.parse(html, baseUrl)
        val origin = getOriginSafe(baseUrl)

        fun push(source: StreamSource) {
            if (source.url.startsWith("http") && seen.add(source.url)) {
                streams.add(source)
            }
        }

        // 1. TamilDhool BunnyCDN primary HLS
        Regex("""https?://(vz-[a-zA-Z0-9\-]+\.b-cdn\.net)/([a-f0-9\-]{8,})/""").findAll(html).forEachIndexed { idx, match ->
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
                        "User-Agent" to DESKTOP_USER_AGENT
                    ),
                    extractionStage = "stage-3-webpage"
                )
            )
        }

        // 2. VibrantPulseLab & TeamsToday (verified paths + player.vibrantpulselab.com Referer)
        val extraVimeoIds = linkedSetOf<String>()
        Regex("""media\.vibrantpulselab\.com/thumbs/([a-zA-Z0-9_\-]+)\.(?:webp|jpg|png)""").findAll(html).forEach { match ->
            val vid = match.groupValues[1]
            push(
                StreamSource(
                    label = "Alternative Player (VibrantPulse HD)",
                    url = "https://media.vibrantpulselab.com/$vid/playlist.m3u8",
                    quality = "720p HLS",
                    isDirectVideo = true,
                    role = if (streams.none { it.role == PlayerEngineRole.PRIMARY_JW }) PlayerEngineRole.PRIMARY_JW else PlayerEngineRole.BACKUP_PLYR,
                    engineLabel = "Plyr Player",
                    requestHeaders = mapOf(
                        "Referer" to "https://player.vibrantpulselab.com/",
                        "Origin" to "https://player.vibrantpulselab.com",
                        "User-Agent" to DESKTOP_USER_AGENT
                    ),
                    extractionStage = "stage-3-webpage"
                )
            )
        }
        Regex("""teamstoday\.com/\?video=([a-zA-Z0-9_\-]+)(#vimeo)?""", RegexOption.IGNORE_CASE).findAll(html).forEach { match ->
            val vid = match.groupValues[1]
            val isVimeoTag = match.groupValues[2].equals("#vimeo", ignoreCase = true) || Regex("""^\d{7,12}$""").matches(vid)
            when {
                isVimeoTag -> extraVimeoIds.add(vid)
                vid.contains('-') -> {
                    // BunnyCDN UUID (deduplicated against section 1)
                    push(
                        StreamSource(
                            label = "Recommended Player (JW HLS)",
                            url = "https://vz-8cf4325c-bc5.b-cdn.net/$vid/playlist.m3u8",
                            quality = "1080p HLS",
                            isDirectVideo = true,
                            role = if (streams.none { it.role == PlayerEngineRole.PRIMARY_JW }) PlayerEngineRole.PRIMARY_JW else PlayerEngineRole.BACKUP_PLYR,
                            engineLabel = "JW Player",
                            requestHeaders = mapOf(
                                "Referer" to "https://www.tamildhool.tech/",
                                "Origin" to "https://www.tamildhool.tech",
                                "User-Agent" to DESKTOP_USER_AGENT
                            ),
                            extractionStage = "stage-3-webpage"
                        )
                    )
                }
                else -> {
                    // VibrantPulseLab alphanumeric/hex ID
                    push(
                        StreamSource(
                            label = "Alternative Player (VibrantPulse HD)",
                            url = "https://media.vibrantpulselab.com/$vid/playlist.m3u8",
                            quality = "720p HLS",
                            isDirectVideo = true,
                            role = if (streams.none { it.role == PlayerEngineRole.PRIMARY_JW }) PlayerEngineRole.PRIMARY_JW else PlayerEngineRole.BACKUP_PLYR,
                            engineLabel = "Plyr Player",
                            requestHeaders = mapOf(
                                "Referer" to "https://player.vibrantpulselab.com/",
                                "Origin" to "https://player.vibrantpulselab.com",
                                "User-Agent" to DESKTOP_USER_AGENT
                            ),
                            extractionStage = "stage-3-webpage"
                        )
                    )
                }
            }
        }

        // 3. og:video & JSON-LD VideoObject contentUrl/embedUrl
        doc.select("meta[property=og:video], meta[property=og:video:url], meta[property=og:video:secure_url]")
            .forEach { meta ->
                val vUrl = normalizeUrl(meta.attr("content"), baseUrl)
                if (isDirectMediaUrl(vUrl)) {
                    push(
                        StreamSource(
                            label = "Page Video Stream",
                            url = vUrl,
                            quality = "HD",
                            isDirectVideo = true,
                            requestHeaders = mapOf("Referer" to baseUrl, "User-Agent" to DESKTOP_USER_AGENT),
                            role = if (streams.none { it.role == PlayerEngineRole.PRIMARY_JW }) PlayerEngineRole.PRIMARY_JW else PlayerEngineRole.BACKUP_PLYR,
                            engineLabel = "Direct Media",
                            extractionStage = "stage-3-webpage"
                        )
                    )
                }
            }
        Regex(""""contentUrl"\s*:\s*"(https?://[^"]+)"""", RegexOption.IGNORE_CASE).findAll(html).forEach { m ->
            val u = m.groupValues[1].replace("\\/", "/")
            if (isDirectMediaUrl(u)) {
                push(
                    StreamSource(
                        label = "VideoObject Stream",
                        url = u,
                        quality = "HD",
                        isDirectVideo = true,
                        requestHeaders = mapOf("Referer" to baseUrl, "User-Agent" to DESKTOP_USER_AGENT),
                        role = PlayerEngineRole.BACKUP_PLYR,
                        engineLabel = "Direct Media",
                        extractionStage = "stage-3-webpage"
                    )
                )
            }
        }

        // 4. Direct media in unpacked scripts & raw HTML
        if (unpacked.isNotBlank()) {
            extractStreamUrlsFromText(unpacked, baseUrl, "Direct Stream", "stage-3-webpage").forEach { push(it) }
        }
        extractStreamUrlsFromText(html, baseUrl, "Direct Stream", "stage-3-webpage").forEach { push(it) }

        // 5. Recursive <iframe>, cloaked ?video_id= wrapper links, & vtech-fu.site ELM_PLAYER inspection (up to depth 2)
        if (depth < 2) {
            val embedUrls = linkedSetOf<String>()
            doc.select("iframe[src], iframe[data-src], iframe[data-lazy-src]").forEach { iframe ->
                val rawSrc = iframe.attr("src")
                    .ifBlank { iframe.attr("data-src") }
                    .ifBlank { iframe.attr("data-lazy-src") }
                    .replace(Regex("""[\r\n\t]+"""), "")
                    .trim()
                val src = normalizeUrl(rawSrc, baseUrl)
                if (src.startsWith("http") && !src.contains("googletagmanager") && !src.contains("doubleclick")) {
                    embedUrls.add(src)
                }
            }
            doc.select("a[href]").forEach { a ->
                val rawHref = a.attr("href").replace(Regex("""[\r\n\t]+"""), "").trim()
                val href = normalizeUrl(rawHref, baseUrl)
                if (isKnownEmbedHost(href) || isCloakedVideoWrapperUrl(href)) {
                    embedUrls.add(href)
                }
            }
            // Scan raw HTML for cloaked ?video_id= links (e.g. wellhabitatlas.com on TamilDhool)
            Regex("""https?://[^"'\s<>\\]+\?(?:[^"'\s<>\\]*&)?video_id=[a-zA-Z0-9_-]{4,}[^"'\s<>\\]*""", RegexOption.IGNORE_CASE)
                .findAll(html)
                .forEach { m ->
                    val wrapperUrl = m.value.replace("&amp;", "&").trim()
                    if (wrapperUrl != baseUrl) embedUrls.add(wrapperUrl)
                }

            extraVimeoIds.forEach { vidId ->
                embedUrls.add("https://player.vimeo.com/video/$vidId")
            }

            // If current page itself is a ?video_id= wrapper and has no iframe yet, synthesize Vimeo fallback
            if (isCloakedVideoWrapperUrl(baseUrl) && embedUrls.isEmpty()) {
                val vidId = Regex("""[?&]video_id=(\d{7,12})""", RegexOption.IGNORE_CASE)
                    .find(baseUrl)?.groupValues?.get(1)
                if (!vidId.isNullOrBlank()) {
                    embedUrls.add("https://player.vimeo.com/video/$vidId")
                }
            }

            // Multi-server ELM_PLAYER / vtech-fu.site servers.php resolver (Bigg Boss Tamil S10 & TamilSiragu Earnvids 1080p HLS + Abyss)
            val elmEpisodeId = Regex("""data-episode-id=["'](\d+)["']""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.get(1)
            val serversEndpoint = Regex("""serversEndpoint\s*[:=]\s*["'](https?://[^"']+servers\.php[^"']*)["']""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.get(1)?.replace("\\/", "/")
                ?: if (!elmEpisodeId.isNullOrBlank() && baseUrl.contains("vtech-fu.site", ignoreCase = true) && origin.isNotBlank()) {
                    "$origin/servers.php"
                } else null

            if (!elmEpisodeId.isNullOrBlank() && !serversEndpoint.isNullOrBlank()) {
                val srvJson = fetchText("$serversEndpoint?episode_id=$elmEpisodeId", referer = baseUrl, origin = origin)
                if (!srvJson.isNullOrBlank()) {
                    val watchUrls = Regex(""""watch_url"\s*:\s*"(https?:\\?/\\?/[^"]+)"""")
                        .findAll(srvJson)
                        .map { it.groupValues[1].replace("\\/", "/") }
                        .distinct()
                        .take(5)
                        .toList()
                    for (watchUrl in watchUrls) {
                        val watchHtml = fetchText(watchUrl, referer = baseUrl, origin = origin) ?: continue
                        val watchDoc = Jsoup.parse(watchHtml, watchUrl)
                        watchDoc.select("iframe[src], iframe[data-src]").forEach { subIframe ->
                            val subSrc = subIframe.absUrl("src").ifBlank { subIframe.absUrl("data-src") }
                            if (subSrc.startsWith("http")) embedUrls.add(subSrc)
                        }
                    }
                }
            }

            // Demote TamilGun portal links behind primary TamilDhool / TamilSiragu / Earnvids mirrors
            val sortedEmbeds = embedUrls.sortedBy { if (TAMILGUN_PORTAL_PATTERN.containsMatchIn(it)) 1 else 0 }

            sortedEmbeds.take(8).forEachIndexed { idx, embedUrl ->
                val subResult = if (isKnownEmbedHost(embedUrl)) {
                    val res = extractFromKnownEmbedHost(embedUrl, baseUrl)
                    if (res.sources.isEmpty() && isDedicatedVideoEmbedUrl(embedUrl)) {
                        UniversalStreamResult(
                            sources = listOf(
                                StreamSource(
                                    label = "${getHostLabel(embedUrl)} • HD Player",
                                    url = embedUrl,
                                    quality = "EMBED",
                                    isDirectVideo = false,
                                    requestHeaders = mapOf("User-Agent" to DESKTOP_USER_AGENT, "Referer" to baseUrl),
                                    role = PlayerEngineRole.MIRROR,
                                    engineLabel = "Web Embed",
                                    extractionStage = "stage-5-sandboxed-embed"
                                )
                            ),
                            stage = "stage-5-sandboxed-embed"
                        )
                    } else {
                        res
                    }
                } else {
                    val wrapperRef = if (isCloakedVideoWrapperUrl(embedUrl) && !baseUrl.contains("tamildhool", ignoreCase = true)) {
                        "https://www.tamildhool.tech/"
                    } else {
                        baseUrl
                    }
                    val subHtml = fetchText(embedUrl, referer = wrapperRef)
                    if (!subHtml.isNullOrBlank()) {
                        val subUnpacked = unpackAllPackerBlocks(subHtml)
                        val subStreams = extractFromGenericWebpage(subHtml, subUnpacked, embedUrl, depth + 1)
                        UniversalStreamResult(subStreams, "stage-3-webpage")
                    } else if (isCloakedVideoWrapperUrl(embedUrl)) {
                        val vidId = Regex("""[?&]video_id=(\d{7,12})""", RegexOption.IGNORE_CASE)
                            .find(embedUrl)?.groupValues?.get(1)
                        if (!vidId.isNullOrBlank()) {
                            extractFromKnownEmbedHost("https://player.vimeo.com/video/$vidId", embedUrl)
                        } else {
                            UniversalStreamResult(emptyList(), "stage-3-webpage")
                        }
                    } else {
                        UniversalStreamResult(emptyList(), "stage-3-webpage")
                    }
                }
                subResult.sources.forEach { src ->
                    val role = when {
                        src.isDirectVideo && streams.none { it.isDirectVideo && it.role == PlayerEngineRole.PRIMARY_JW } -> PlayerEngineRole.PRIMARY_JW
                        src.isDirectVideo && streams.none { it.isDirectVideo && it.role == PlayerEngineRole.BACKUP_PLYR } -> PlayerEngineRole.BACKUP_PLYR
                        idx == 0 && streams.none { it.role == PlayerEngineRole.PRIMARY_JW } -> PlayerEngineRole.PRIMARY_JW
                        else -> PlayerEngineRole.MIRROR
                    }
                    push(src.copy(role = role))
                }
            }
        }

        return streams
    }

    private fun convertLivePlatformToEmbed(url: String): String {
        val ytMatch = Regex("""(?:youtube\.com/(?:watch\?v=|live/)|youtu\.be/)([a-zA-Z0-9_-]{6,})""").find(url)
        if (ytMatch != null) {
            return "https://www.youtube-nocookie.com/embed/${ytMatch.groupValues[1]}?autoplay=1"
        }
        val twitchMatch = Regex("""twitch\.tv/([a-zA-Z0-9_]+)""", RegexOption.IGNORE_CASE).find(url)
        if (twitchMatch != null) {
            return "https://player.twitch.tv/?channel=${twitchMatch.groupValues[1]}&parent=localhost&autoplay=true"
        }
        val kickMatch = Regex("""kick\.com/([a-zA-Z0-9_-]+)""", RegexOption.IGNORE_CASE).find(url)
        if (kickMatch != null) {
            return "https://player.kick.com/${kickMatch.groupValues[1]}"
        }
        return url
    }

    /**
     * Universal library-item extractor used by "+ Add Show Links" on Android.
     * Supports direct media, IPTV .m3u/.m3u8 packs, luplaylu.com & embed hosts,
     * live platforms, and multi-episode TamilDhool show pages.
     */
    suspend fun extractLibraryItem(
        rawUrl: String,
        fallbackIndex: Int = 1,
        scrapeMultiEpisodePage: (suspend (Document, String, String, String) -> Pair<List<Episode>, String?>)? = null,
        onPhase: ((String) -> Unit)? = null
    ): UniversalLibraryExtraction = withContext(Dispatchers.IO) {
        val cleanUrl = rawUrl.trim()
        require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
            "Invalid URL format"
        }

        val slugId = "custom_" + cleanUrl.lowercase()
            .replace(Regex("""https?://(www\.)?"""), "")
            .replace(Regex("""[^a-z0-9]+"""), "_")
            .trim('_')
            .take(44) + "_" + (cleanUrl.hashCode().toUInt().toString(16).take(6))

        // Fast path: direct media, IPTV playlist, live platform, or known embed host (e.g. luplaylu.com/e/...)
        if (isDirectMediaUrl(cleanUrl) ||
            Regex("""\.m3u(?:$|[?#])""", RegexOption.IGNORE_CASE).containsMatchIn(cleanUrl) ||
            isLivePlatformUrl(cleanUrl) ||
            isKnownEmbedHost(cleanUrl)
        ) {
            onPhase?.invoke("fetching")
            val resolved = resolveUniversalStreams(cleanUrl)
            onPhase?.invoke("parsing")

            // Multi-channel IPTV .m3u pack
            if (resolved.iptvChannels.size >= 2) {
                val (derivedTitle, needsInput) = deriveFallbackTitle(cleanUrl, fallbackIndex)
                val packTitle = if (needsInput) "Live Channels Pack" else derivedTitle
                val show = CustomLibraryShow(
                    id = slugId,
                    title = packTitle,
                    channel = "Live TV",
                    coverArtwork = resolved.thumbnailUrl,
                    sourceUrl = cleanUrl,
                    episodes = resolved.iptvChannels,
                    nextPageUrl = null,
                    updatedAt = System.currentTimeMillis()
                )
                return@withContext UniversalLibraryExtraction(
                    show = show,
                    statusBadge = "Live Stream",
                    needsUserTitle = false,
                    isLive = true,
                    extractionStage = resolved.stage
                )
            }

            val (fallbackTitle, fallbackNeedsTitle) = deriveFallbackTitle(cleanUrl, fallbackIndex)
            val hasReadable = resolved.title.isNotBlank() && isReadableTitle(resolved.title)
            val finalTitle = if (hasReadable) resolved.title else fallbackTitle
            val needsTitle = !hasReadable && fallbackNeedsTitle
            val hasDirect = resolved.sources.any { it.isDirectVideo }
            val badge = when {
                resolved.isLive -> "Live Stream"
                hasDirect -> "Direct HD"
                else -> "Embed Fallback"
            }
            val hostChannel = if (resolved.isLive) "Live TV" else getHostLabel(cleanUrl)

            val episode = Episode(
                id = "ep_${cleanUrl.hashCode()}",
                title = finalTitle,
                url = cleanUrl,
                dateLabel = if (resolved.isLive) "LIVE" else badge,
                thumbnailUrl = resolved.thumbnailUrl,
                showTitle = finalTitle,
                channelBadge = hostChannel,
                isLive = resolved.isLive,
                directStreams = resolved.sources
            )
            val show = CustomLibraryShow(
                id = slugId,
                title = finalTitle,
                channel = hostChannel,
                coverArtwork = resolved.thumbnailUrl,
                sourceUrl = cleanUrl,
                episodes = listOf(episode),
                nextPageUrl = null,
                updatedAt = System.currentTimeMillis()
            )
            return@withContext UniversalLibraryExtraction(
                show = show,
                statusBadge = badge,
                needsUserTitle = needsTitle,
                isLive = resolved.isLive,
                extractionStage = resolved.stage
            )
        }

        // Standard webpage / multi-episode show page (TamilDhool / blogs)
        onPhase?.invoke("fetching")
        val html = fetchText(cleanUrl, referer = getOriginSafe(cleanUrl) + "/")
            ?: throw IllegalStateException("Could not fetch page")
        onPhase?.invoke("parsing")

        val unpacked = unpackAllPackerBlocks(html)
        val meta = extractPageMetadata(html, cleanUrl, unpacked, fallbackIndex)
        val doc = Jsoup.parse(html, cleanUrl)

        val multiResult = scrapeMultiEpisodePage?.invoke(doc, meta.title, getHostLabel(cleanUrl), meta.thumbnailUrl)
        if (multiResult != null && multiResult.first.size >= 2) {
            val eps = multiResult.first
            val cover = meta.thumbnailUrl.ifBlank { eps.firstOrNull { it.thumbnailUrl.isNotBlank() }?.thumbnailUrl.orEmpty() }
            val show = CustomLibraryShow(
                id = slugId,
                title = meta.title,
                channel = eps.firstOrNull()?.channelBadge?.ifBlank { getHostLabel(cleanUrl) } ?: getHostLabel(cleanUrl),
                coverArtwork = cover,
                sourceUrl = cleanUrl,
                episodes = eps,
                nextPageUrl = multiResult.second,
                updatedAt = System.currentTimeMillis()
            )
            return@withContext UniversalLibraryExtraction(
                show = show,
                statusBadge = "Direct HD",
                needsUserTitle = meta.needsUserTitle,
                isLive = false,
                extractionStage = "stage-3-webpage"
            )
        }

        // Single-video webpage
        val resolved = resolveUniversalStreams(cleanUrl)
        val hasDirect = resolved.sources.any { it.isDirectVideo }
        val badge = when {
            resolved.isLive -> "Live Stream"
            hasDirect -> "Direct HD"
            else -> "Embed Fallback"
        }
        val cover = meta.thumbnailUrl.ifBlank { resolved.thumbnailUrl }
        val ep = Episode(
            id = "ep_${cleanUrl.hashCode()}",
            title = meta.title,
            url = cleanUrl,
            dateLabel = if (resolved.isLive) "LIVE" else badge,
            thumbnailUrl = cover,
            showTitle = meta.title,
            channelBadge = if (resolved.isLive) "Live TV" else getHostLabel(cleanUrl),
            isLive = resolved.isLive,
            directStreams = resolved.sources
        )
        val show = CustomLibraryShow(
            id = slugId,
            title = meta.title,
            channel = if (resolved.isLive) "Live TV" else getHostLabel(cleanUrl),
            coverArtwork = cover,
            sourceUrl = cleanUrl,
            episodes = listOf(ep),
            nextPageUrl = null,
            updatedAt = System.currentTimeMillis()
        )
        UniversalLibraryExtraction(
            show = show,
            statusBadge = badge,
            needsUserTitle = meta.needsUserTitle,
            isLive = resolved.isLive,
            extractionStage = resolved.stage
        )
    }
}
