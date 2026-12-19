package com.example.repository

import java.net.URI

/**
 * Canonical URL normalization, CDN host-family grouping, and media classification helpers
 * used across stream extraction, health probing, and cross-provider failover deduplication.
 */
object StreamIdentity {

    val KNOWN_EMBED_HOST_PATTERNS: List<Regex> = listOf(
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

    val SOURCE_WEBPAGE_PORTAL_PATTERNS: List<Regex> = listOf(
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

    val TAMILGUN_PORTAL_PATTERN =
        Regex("""tamilgun\.(?:now|tv|org|com|net|in)""", RegexOption.IGNORE_CASE)

    private val MULTI_PART_TLDS = setOf("co.uk", "co.in", "com.au", "com.br", "org.uk", "net.in")
    private val STABLE_QUERY_KEYS = setOf("v", "id", "video_id", "vid", "video", "h")
    private val RX_DIRECT_MEDIA =
        Regex("""(?:\.(?:m3u8|mpd|mp4|webm|mkv)(?:$|[?#&])|/(?:hls|m3u8)/[a-zA-Z0-9_=\-!+/]{8,})""", RegexOption.IGNORE_CASE)
    private val RX_IPTV_PLAYLIST = Regex("""\.m3u8?(?:$|[?#&])""", RegexOption.IGNORE_CASE)
    private val RX_M3U_PLAYLIST = Regex("""\.m3u(?:$|[?#])""", RegexOption.IGNORE_CASE)
    private val RX_LIVE_PLATFORM =
        Regex("""(?:youtube\.com/(?:live/|watch\?.*live|@[^/]+/live)|youtu\.be/|twitch\.tv/[a-zA-Z0-9_]+|kick\.com/[a-zA-Z0-9_-]+|live\d*channel|watch-live-stream)""", RegexOption.IGNORE_CASE)
    private val RX_CLOAKED_WRAPPER =
        Regex("""[?&](?:video_id|vid|video|v_id|player_id)=[a-zA-Z0-9_-]{4,}""", RegexOption.IGNORE_CASE)
    private val RX_DEDICATED_EMBED_PATH =
        Regex("""/(?:embed|play|player|e|v|videoplayer)/""", RegexOption.IGNORE_CASE)
    private val RX_PLAYALLU_PATH = Regex("""^/m3u8/[^/]+/([a-f0-9]+)/([a-f0-9]+)""")
    private val RX_BUNNY_PATH = Regex("""^/([a-f0-9]{8}-[a-f0-9-]{20,})(?:/.*)?$""")
    private val RX_VIBRANT_PATH = Regex("""^/([a-z0-9_-]{8,})(?:/playlist\.m3u8|/[^/]+)?$""")

    private val THROTTLED_CDN_FAMILIES = mapOf(
        "acek-cdn.com" to "family:tamilgun-acek-dramiyos",
        "dramiyos-cdn.com" to "family:tamilgun-acek-dramiyos",
        "tamilgun.space" to "family:tamilgun-acek-dramiyos",
        "earnvids.com" to "family:tamilgun-acek-dramiyos",
        "vidhidepro.com" to "family:tamilgun-acek-dramiyos",
        "vidhidevip.com" to "family:tamilgun-acek-dramiyos"
    )

    private val FAST_PREFERRED_HOST_KEYWORDS = listOf(
        "playallu.xyz",
        "vibrantpulselab.com",
        "vcdnx.com",
        "vimeocdn.com",
        "b-cdn.net"
    )

    fun isHlsStreamUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.contains(".m3u8") || lower.contains("/m3u8/") || lower.contains("/hls/")
    }

    fun isDirectMediaUrl(url: String): Boolean = RX_DIRECT_MEDIA.containsMatchIn(url.trim())

    fun isIptvPlaylistUrl(url: String): Boolean = RX_IPTV_PLAYLIST.containsMatchIn(url.trim())

    fun isM3uPlaylistUrl(url: String): Boolean = RX_M3U_PLAYLIST.containsMatchIn(url.trim())

    fun isLivePlatformUrl(url: String): Boolean = RX_LIVE_PLATFORM.containsMatchIn(url.trim())

    fun isKnownEmbedHost(url: String): Boolean = KNOWN_EMBED_HOST_PATTERNS.any { it.containsMatchIn(url) }

    fun isTamilgunPortal(url: String): Boolean = TAMILGUN_PORTAL_PATTERN.containsMatchIn(url)

    fun isCloakedVideoWrapperUrl(url: String): Boolean {
        val s = url.trim()
        if (!s.startsWith("http://") && !s.startsWith("https://")) return false
        return RX_CLOAKED_WRAPPER.containsMatchIn(s)
    }

    fun isSourceWebpagePortal(url: String): Boolean =
        SOURCE_WEBPAGE_PORTAL_PATTERNS.any { it.containsMatchIn(url) } || isCloakedVideoWrapperUrl(url)

    fun isDedicatedVideoEmbedUrl(url: String): Boolean {
        val s = url.trim()
        if (!s.startsWith("http://") && !s.startsWith("https://")) return false
        if (isSourceWebpagePortal(s)) return false
        return isKnownEmbedHost(s) || RX_DEDICATED_EMBED_PATH.containsMatchIn(s)
    }

    fun isThrottledOrUnreliableCdn(url: String): Boolean {
        val family = hostFamilyKey(url)
        if (family == "family:tamilgun-acek-dramiyos") return true
        val lower = url.trim().lowercase()
        return lower.contains("acek-cdn.com") ||
            lower.contains("dramiyos-cdn.com") ||
            lower.contains("tamilgun.space")
    }

    fun isFastPreferredCdn(url: String): Boolean {
        val lower = url.trim().lowercase()
        return FAST_PREFERRED_HOST_KEYWORDS.any { lower.contains(it) }
    }

    /**
     * Normalizes randomized CDN edge subdomains (e.g. `hgc0uswxhnn8.acek-cdn.com` -> `acek-cdn.com`,
     * `m3u8-play-151024.playallu.xyz` -> `playallu.xyz`) to their root domain.
     */
    fun normalizedBaseHost(url: String): String {
        val rawHost = runCatching { URI(url.trim()).host?.lowercase()?.removePrefix("www.") }
            .getOrNull()
            .orEmpty()
        if (rawHost.isBlank()) return ""
        val parts = rawHost.split('.').filter { it.isNotBlank() }
        if (parts.size <= 2) return rawHost
        val lastTwo = parts.takeLast(2).joinToString(".")
        return if (lastTwo in MULTI_PART_TLDS && parts.size >= 3) {
            parts.takeLast(3).joinToString(".")
        } else {
            lastTwo
        }
    }

    /**
     * Maps mirror CDN hostnames belonging to the same backend operator into a shared host-family key
     * so failing on `acek-cdn.com` immediately excludes `dramiyos-cdn.com` and `tamilgun.space`
     * during resolution and cross-provider failover.
     */
    fun hostFamilyKey(url: String): String {
        val baseHost = normalizedBaseHost(url)
        if (baseHost.isBlank()) return ""
        THROTTLED_CDN_FAMILIES[baseHost]?.let { return it }
        return when {
            baseHost.endsWith("acek-cdn.com") || baseHost.endsWith("dramiyos-cdn.com") || baseHost == "tamilgun.space" ->
                "family:tamilgun-acek-dramiyos"
            baseHost == "b-cdn.net" || baseHost == "vibrantpulselab.com" || baseHost == "playallu.xyz" -> {
                // Keep family scoped to specific video asset so another healthy video on the same CDN isn't blocked
                canonicalStreamKey(url)
            }
            else -> baseHost
        }
    }

    /**
     * Computes a canonical identity key stripping ephemeral tokens and randomized edge subdomains
     * so duplicate mirrors across providers collapse to one identity.
     */
    fun canonicalStreamKey(url: String): String {
        val trimmed = url.trim()
        return runCatching {
            val uri = URI(trimmed)
            val baseHost = normalizedBaseHost(trimmed).ifBlank { uri.host?.lowercase().orEmpty() }
            val rawPath = uri.path.orEmpty().lowercase().trimEnd('/')

            // Playallu: /m3u8/tp1-tsv1/<userId>/<fileId>/<enc>/<exp>/<sig>
            RX_PLAYALLU_PATH.find(rawPath)?.let { m ->
                return@runCatching "$baseHost/playallu/${m.groupValues[1]}/${m.groupValues[2]}"
            }
            // BunnyCDN: vz-*.b-cdn.net/<uuid>/playlist.m3u8 (or variant/segment)
            if (baseHost == "b-cdn.net") {
                RX_BUNNY_PATH.find(rawPath)?.let { m ->
                    return@runCatching "b-cdn.net/${m.groupValues[1]}"
                }
            }
            // VibrantPulseLab: media.vibrantpulselab.com/<id>/playlist.m3u8
            if (baseHost == "vibrantpulselab.com") {
                RX_VIBRANT_PATH.find(rawPath)?.let { m ->
                    return@runCatching "vibrantpulselab.com/${m.groupValues[1]}"
                }
            }

            val query = uri.rawQuery.orEmpty()
            val stableParams = query.split('&')
                .filter { part -> part.substringBefore('=').lowercase() in STABLE_QUERY_KEYS }
                .sorted()
                .joinToString("&")
            if (stableParams.isNotBlank()) "$baseHost$rawPath?$stableParams" else "$baseHost$rawPath"
        }.getOrDefault(trimmed.substringBefore('?').lowercase())
    }
}

/**
 * Tracks dead/stalled stream URLs, canonical keys, root hosts, and CDN host families across
 * failover retries so the player never loops back to the same broken backend host.
 */
class FailedSourceRegistry {
    private val failedUrls = mutableSetOf<String>()
    private val failedCanonicalKeys = mutableSetOf<String>()
    private val failedHosts = mutableSetOf<String>()
    private val failedFamilies = mutableSetOf<String>()

    fun recordFailure(url: String) {
        val clean = url.trim()
        if (clean.isBlank()) return
        failedUrls.add(clean)
        val key = StreamIdentity.canonicalStreamKey(clean)
        if (key.isNotBlank()) failedCanonicalKeys.add(key)
        val host = StreamIdentity.normalizedBaseHost(clean)
        if (host.isNotBlank()) failedHosts.add(host)
        val family = StreamIdentity.hostFamilyKey(clean)
        if (family.isNotBlank()) failedFamilies.add(family)
    }

    fun isExcluded(url: String): Boolean {
        val clean = url.trim()
        if (clean in failedUrls) return true
        val key = StreamIdentity.canonicalStreamKey(clean)
        if (key.isNotBlank() && key in failedCanonicalKeys) return true
        val family = StreamIdentity.hostFamilyKey(clean)
        if (family.isNotBlank() && family in failedFamilies) return true
        val host = StreamIdentity.normalizedBaseHost(clean)
        // For shared multi-video CDNs (playallu, b-cdn, vibrantpulselab, vimeocdn), exclude by canonical key/family rather than blocking unrelated videos
        val isSharedHealthyCdn = host in SHARED_MULTI_VIDEO_CDNS
        if (!isSharedHealthyCdn && host.isNotBlank() && host in failedHosts) return true
        return false
    }

    fun excludedCanonicalKeys(): Set<String> = failedCanonicalKeys.toSet()

    fun excludedHosts(): Set<String> = buildSet {
        failedHosts.filterNot { it in SHARED_MULTI_VIDEO_CDNS }.forEach { add(it) }
        addAll(failedFamilies)
    }

    fun clear() {
        failedUrls.clear()
        failedCanonicalKeys.clear()
        failedHosts.clear()
        failedFamilies.clear()
    }

    companion object {
        private val SHARED_MULTI_VIDEO_CDNS = setOf(
            "playallu.xyz",
            "b-cdn.net",
            "vibrantpulselab.com",
            "vimeocdn.com",
            "vimeo.com"
        )
    }
}
