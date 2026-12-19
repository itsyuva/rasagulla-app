package com.example.repository

import com.example.model.CustomLibraryShow
import com.example.model.Episode
import com.example.model.PlayerEngineRole
import com.example.model.StreamExtractionStage
import com.example.model.StreamSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.jsoup.nodes.Document
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Facade coordinating the 5-stage Rasagulla stream extraction pipeline by delegating to
 * [StreamIdentity], [HlsHealthProber], [PackerUnpacker], [PlayalluResolver],
 * [PageMetadataExtractor], [EmbedHostExtractor], [WebpageStreamScraper], and [LibraryItemExtractor].
 */
class UniversalExtractor(
    httpClient: OkHttpClient
) {
    companion object {
        const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
        const val EXTRACTION_WATCHDOG_MS = 8_000L

        fun isHlsStreamUrl(url: String): Boolean = StreamIdentity.isHlsStreamUrl(url)
        fun isThrottledOrUnreliableCdn(url: String): Boolean = StreamIdentity.isThrottledOrUnreliableCdn(url)
        fun normalizedBaseHost(url: String): String = StreamIdentity.normalizedBaseHost(url)
        fun hostFamilyKey(url: String): String = StreamIdentity.hostFamilyKey(url)
        fun canonicalStreamKey(url: String): String = StreamIdentity.canonicalStreamKey(url)

        internal fun hexToBytes(hex: String): ByteArray = PlayalluResolver.hexToBytes(hex)
        internal fun bytesToHex(bytes: ByteArray): String = PlayalluResolver.bytesToHex(bytes)
        internal fun md5Hex(input: String): String = PlayalluResolver.md5Hex(input)
        internal fun opensslAesDecryptHex(cipherHex: String, passphrase: String): String? =
            PlayalluResolver.opensslAesDecryptHex(cipherHex, passphrase)
        internal fun opensslAesEncryptHex(plaintext: String, passphrase: String): String =
            PlayalluResolver.opensslAesEncryptHex(plaintext, passphrase)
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
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    internal val healthProber: HlsHealthProber = HlsHealthProber(httpClient)
    private val embedHostExtractor = EmbedHostExtractor(fastClient, ::fetchText)
    private val webpageScraper = WebpageStreamScraper(embedHostExtractor, ::fetchText)
    private val libraryItemExtractor = LibraryItemExtractor(::fetchText) { resolveUniversalStreams(it) }

    fun isDirectMediaUrl(url: String): Boolean = StreamIdentity.isDirectMediaUrl(url)
    fun isIptvPlaylistUrl(url: String): Boolean = StreamIdentity.isIptvPlaylistUrl(url)
    fun isLivePlatformUrl(url: String): Boolean = StreamIdentity.isLivePlatformUrl(url)
    fun isKnownEmbedHost(url: String): Boolean = StreamIdentity.isKnownEmbedHost(url)
    fun isCloakedVideoWrapperUrl(url: String): Boolean = StreamIdentity.isCloakedVideoWrapperUrl(url)
    fun isSourceWebpagePortal(url: String): Boolean = StreamIdentity.isSourceWebpagePortal(url)
    fun isDedicatedVideoEmbedUrl(url: String): Boolean = StreamIdentity.isDedicatedVideoEmbedUrl(url)
    fun getOriginSafe(targetUrl: String): String = PageMetadataExtractor.getOriginSafe(targetUrl)
    fun getHostLabel(targetUrl: String): String = PageMetadataExtractor.getHostLabel(targetUrl)
    fun stripTitleSuffixes(raw: String): String = PageMetadataExtractor.stripTitleSuffixes(raw)
    fun isReadableTitle(candidate: String): Boolean = PageMetadataExtractor.isReadableTitle(candidate)
    fun deriveFallbackTitle(targetUrl: String, fallbackIndex: Int = 1): Pair<String, Boolean> =
        PageMetadataExtractor.deriveFallbackTitle(targetUrl, fallbackIndex)
    fun extractPageMetadata(html: String, targetUrl: String, unpackedText: String = "", fallbackIndex: Int = 1): PageMetadata =
        PageMetadataExtractor.extractPageMetadata(html, targetUrl, unpackedText, fallbackIndex)
    fun unpackAllPackerBlocks(html: String): String = PackerUnpacker.unpackAllPackerBlocks(html)
    fun extractStreamUrlsFromText(text: String, embedReferer: String, labelPrefix: String, stageName: String): List<StreamSource> =
        PackerUnpacker.extractStreamUrlsFromText(text, embedReferer, labelPrefix, stageName)
    fun parseM3uPlaylist(body: String, sourceUrl: String): Triple<List<Episode>, Boolean, Boolean> =
        PackerUnpacker.parseM3uPlaylist(body, sourceUrl)

    internal suspend fun rankDirectStreamsBySpeed(sources: List<StreamSource>): List<StreamSource> =
        healthProber.rankDirectStreamsBySpeed(sources)

    private fun fetchText(url: String, referer: String? = null, origin: String? = null): String? = runCatching {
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
            return@withContext UniversalStreamResult(sources = found, stage = "invalid-url")
        }

        // Stage 1: Direct Media & IPTV Playlists
        if (isDirectMediaUrl(cleanUrl) || StreamIdentity.isM3uPlaylistUrl(cleanUrl)) {
            onStage?.invoke(StreamExtractionStage.RESOLVING_PRIMARY)
            if (isIptvPlaylistUrl(cleanUrl)) {
                val manifestText = withTimeoutOrNull(4_500L) { fetchText(cleanUrl) }
                if (!manifestText.isNullOrBlank()) {
                    val (channels, isHlsMedia, isLiveManifest) = parseM3uPlaylist(manifestText, cleanUrl)
                    if (channels.size >= 2) {
                        channels.firstOrNull()?.directStreams?.forEach { addSource(it) }
                        return@withContext UniversalStreamResult(
                            sources = found,
                            stage = "stage-4-iptv",
                            isLive = true,
                            title = "Live Channels Pack",
                            needsUserTitle = false,
                            thumbnailUrl = channels.firstOrNull { it.thumbnailUrl.isNotBlank() }?.thumbnailUrl.orEmpty(),
                            iptvChannels = channels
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
            return@withContext UniversalStreamResult(found, detectedStage, detectedLive, fallbackTitle, needsInput)
        }

        // Stage 4 Fast-Path: Live Platforms (YouTube Live / Twitch / Kick)
        if (Regex("""(?:youtube\.com/(?:live/|watch)|youtu\.be/|twitch\.tv/|kick\.com/)""", RegexOption.IGNORE_CASE)
                .containsMatchIn(cleanUrl)
        ) {
            val embedUrl = PageMetadataExtractor.convertLivePlatformToEmbed(cleanUrl)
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
            return@withContext UniversalStreamResult(found, "stage-4-live-platform", true, fallbackTitle, needsInput)
        }

        // Stages 2 & 3 with 8s extraction watchdog
        onStage?.invoke(StreamExtractionStage.FETCHING_PAGE)
        withTimeoutOrNull(EXTRACTION_WATCHDOG_MS) {
            if (isKnownEmbedHost(cleanUrl)) {
                onStage?.invoke(StreamExtractionStage.RESOLVING_PRIMARY)
                val embedRes = embedHostExtractor.extract(cleanUrl, referer = getOriginSafe(cleanUrl) + "/")
                embedRes.sources.forEach { addSource(it) }
                if (embedRes.title.isNotBlank()) {
                    detectedTitle = embedRes.title
                    needsUserTitle = embedRes.needsUserTitle
                }
                if (embedRes.thumbnailUrl.isNotBlank()) detectedThumb = embedRes.thumbnailUrl
                if (embedRes.isLive) detectedLive = true
                if (embedRes.sources.any { it.isDirectVideo }) detectedStage = "stage-2-embed-host"
            } else {
                val initialReferer = if (isCloakedVideoWrapperUrl(cleanUrl)) {
                    "https://www.tamildhool.tech/"
                } else {
                    getOriginSafe(cleanUrl) + "/"
                }
                var activePageUrl = cleanUrl
                var pageHtml = fetchText(cleanUrl, referer = initialReferer)
                if (pageHtml.isNullOrBlank() || PageMetadataExtractor.isCloudflareChallenge(pageHtml)) {
                    val (altHtml, altUrl) = resolveAlternatePageHtml(cleanUrl)
                    if (!altHtml.isNullOrBlank()) {
                        pageHtml = altHtml
                        activePageUrl = altUrl
                    }
                }
                if (!pageHtml.isNullOrBlank()) {
                    onStage?.invoke(StreamExtractionStage.RESOLVING_PRIMARY)
                    val unpacked = unpackAllPackerBlocks(pageHtml)
                    val meta = extractPageMetadata(pageHtml, activePageUrl, unpacked)
                    detectedTitle = meta.title
                    needsUserTitle = meta.needsUserTitle
                    detectedThumb = meta.thumbnailUrl
                    val stage3Sources = webpageScraper.scrape(pageHtml, unpacked, activePageUrl, depth = 0)
                    stage3Sources.forEach { addSource(it) }
                    if (stage3Sources.any { it.isDirectVideo }) detectedStage = "stage-3-webpage"
                } else if (isCloakedVideoWrapperUrl(cleanUrl)) {
                    Regex("""[?&]video_id=(\d{7,12})""", RegexOption.IGNORE_CASE)
                        .find(cleanUrl)?.groupValues?.get(1)?.let { vidId ->
                            embedHostExtractor.extract("https://player.vimeo.com/video/$vidId", cleanUrl)
                                .sources.forEach { addSource(it) }
                        }
                }
            }
        }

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
                .thenBy { StreamIdentity.isTamilgunPortal(it.url) }
                .thenBy { StreamIdentity.isThrottledOrUnreliableCdn(it.url) }
                .thenBy {
                    when (it.role) {
                        PlayerEngineRole.PRIMARY_JW -> 0
                        PlayerEngineRole.BACKUP_PLYR -> 1
                        PlayerEngineRole.MIRROR -> 2
                    }
                }
        )
        val ordered = rankDirectStreamsBySpeed(baseOrdered)
        val failedHosts = found.filter { it.isDirectVideo }
            .map { normalizedBaseHost(it.url) }
            .filter { host ->
                host.isNotBlank() && ordered.none { it.isDirectVideo && normalizedBaseHost(it.url) == host }
            }
            .distinct()

        UniversalStreamResult(
            sources = ordered,
            stage = detectedStage,
            isLive = detectedLive || ordered.firstOrNull()?.isLive == true,
            title = detectedTitle,
            needsUserTitle = needsUserTitle,
            thumbnailUrl = detectedThumb,
            iptvChannels = iptvChannels,
            failedHosts = failedHosts
        )
    }

    private fun resolveAlternatePageHtml(cleanUrl: String): Pair<String?, String> {
        val altUrl = PageMetadataExtractor.getTamilDhoolFallbackUrl(cleanUrl)
        if (!altUrl.isNullOrBlank()) {
            val altHtml = fetchText(altUrl, referer = getOriginSafe(altUrl) + "/")
            if (!altHtml.isNullOrBlank() && !PageMetadataExtractor.isCloudflareChallenge(altHtml)) {
                return altHtml to altUrl
            }
        }
        if (!cleanUrl.contains("tamildhool.", ignoreCase = true)) return null to cleanUrl
        val rawSlug = cleanUrl.substringBefore("?").trimEnd('/').substringAfterLast('/')
        val searchQuery = rawSlug
            .replace(Regex("""-\d{2}-\d{2}-\d{4}(?=-|$)"""), "")
            .replace(Regex("""-(?:vijay|zee|sun|colors|star|kalaignar)-tv-show$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""-(?:watch-online|full-episode|latest-episode|tamil-show)$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""[^a-zA-Z0-9]+"""), " ")
            .trim()
        if (searchQuery.length < 4) return null to cleanUrl

        val dayNum = Regex("""\bday[- ]?(\d{1,3})\b""", RegexOption.IGNORE_CASE).find(rawSlug)?.groupValues?.get(1)
        val epNum = Regex("""\b(?:s\d+ep|ep(?:isode)?)[- ]?(\d{1,4})\b""", RegexOption.IGNORE_CASE).find(rawSlug)?.groupValues?.get(1)
        val encodedQ = URLEncoder.encode(searchQuery, "UTF-8")

        for (wpBase in listOf("https://tamildhool.online", "https://tamilsiragu.com")) {
            val jsonStr = fetchText("$wpBase/wp-json/wp/v2/posts?search=$encodedQ&per_page=5", "$wpBase/", wpBase) ?: continue
            val matchedLink = runCatching {
                val arr = JSONArray(jsonStr)
                var fallback: String? = null
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val link = obj.optString("link", "").trim()
                    if (link.isBlank()) continue
                    val title = obj.optJSONObject("title")?.optString("rendered", "").orEmpty()
                    val hay = "$title $link"
                    if (dayNum != null && Regex("""\bday\s*[-_]?0*$dayNum\b""", RegexOption.IGNORE_CASE).containsMatchIn(hay)) {
                        return@runCatching link
                    }
                    if (epNum != null && Regex("""(?:ep|episode)\s*[-_]?0*$epNum\b""", RegexOption.IGNORE_CASE).containsMatchIn(hay)) {
                        return@runCatching link
                    }
                    if (dayNum == null && epNum == null && fallback == null) {
                        fallback = link
                    }
                }
                fallback
            }.getOrNull()
            if (!matchedLink.isNullOrBlank()) {
                val postHtml = fetchText(matchedLink, "$wpBase/", wpBase)
                if (!postHtml.isNullOrBlank() && !PageMetadataExtractor.isCloudflareChallenge(postHtml)) {
                    return postHtml to matchedLink
                }
            }
        }
        return null to cleanUrl
    }

    suspend fun extractLibraryItem(
        rawUrl: String,
        fallbackIndex: Int = 1,
        scrapeMultiEpisodePage: (suspend (Document, String, String, String) -> Pair<List<Episode>, String?>)? = null,
        onPhase: ((String) -> Unit)? = null
    ): UniversalLibraryExtraction = libraryItemExtractor.extract(rawUrl, fallbackIndex, scrapeMultiEpisodePage, onPhase)
}
