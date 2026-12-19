package com.example.repository

import com.example.model.PlayerEngineRole
import com.example.model.StreamSource
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

/**
 * Stage-3 generic webpage scraper: BunnyCDN, VibrantPulseLab, TeamsToday, og:video,
 * JSON-LD VideoObject, vtech-fu servers.php, and recursive iframe inspection (depth <= 2).
 */
internal class WebpageStreamScraper(
    private val embedHostExtractor: EmbedHostExtractor,
    private val fetchText: (url: String, referer: String?, origin: String?) -> String?
) {
    fun scrape(html: String, unpacked: String, baseUrl: String, depth: Int): List<StreamSource> {
        val streams = mutableListOf<StreamSource>()
        val seen = mutableSetOf<String>()
        val doc = Jsoup.parse(html, baseUrl)
        val origin = PageMetadataExtractor.getOriginSafe(baseUrl)

        fun push(source: StreamSource) {
            if (source.url.startsWith("http") && seen.add(source.url)) {
                streams.add(source)
            }
        }

        // 1. TamilDhool BunnyCDN primary HLS
        Regex("""https?://(vz-[a-zA-Z0-9\-]+\.b-cdn\.net)/([a-f0-9\-]{8,})/""").findAll(html).forEachIndexed { idx, match ->
            val host = match.groupValues[1]
            val uuid = match.groupValues[2]
            push(bunnyStream("https://$host/$uuid/playlist.m3u8", idx))
        }

        // 2. VibrantPulseLab & TeamsToday
        val extraVimeoIds = linkedSetOf<String>()
        Regex("""media\.vibrantpulselab\.com/thumbs/([a-zA-Z0-9_\-]+)\.(?:webp|jpg|png)""").findAll(html).forEach { match ->
            val vid = match.groupValues[1]
            push(vibrantStream(vid, hasPrimary = streams.any { it.role == PlayerEngineRole.PRIMARY_JW }))
        }
        Regex("""teamstoday\.com/\?video=([a-zA-Z0-9_\-]+)(#vimeo)?""", RegexOption.IGNORE_CASE).findAll(html).forEach { match ->
            val vid = match.groupValues[1]
            val isVimeoTag = match.groupValues[2].equals("#vimeo", ignoreCase = true) || Regex("""^\d{7,12}$""").matches(vid)
            when {
                isVimeoTag -> extraVimeoIds.add(vid)
                vid.contains('-') -> push(
                    bunnyStream(
                        url = "https://vz-8cf4325c-bc5.b-cdn.net/$vid/playlist.m3u8",
                        idx = if (streams.none { it.role == PlayerEngineRole.PRIMARY_JW }) 0 else 1
                    )
                )
                else -> push(vibrantStream(vid, hasPrimary = streams.any { it.role == PlayerEngineRole.PRIMARY_JW }))
            }
        }

        // 3. og:video & JSON-LD VideoObject
        extractStructuredMetadataStreams(doc, html, baseUrl, streams.any { it.role == PlayerEngineRole.PRIMARY_JW })
            .forEach { push(it) }

        // 4. Direct media in unpacked scripts & raw HTML
        if (unpacked.isNotBlank()) {
            PackerUnpacker.extractStreamUrlsFromText(unpacked, baseUrl, "Direct Stream", "stage-3-webpage").forEach { push(it) }
        }
        PackerUnpacker.extractStreamUrlsFromText(html, baseUrl, "Direct Stream", "stage-3-webpage").forEach { push(it) }

        // 5. Recursive iframes, cloaked ?video_id= links, & vtech-fu servers.php (depth < 2)
        if (depth < 2) {
            val embedUrls = collectEmbedUrls(doc, html, baseUrl, origin, extraVimeoIds)
            // Prioritize fast reliable hosts (playallu, vimeo, vibrantpulselab) ahead of throttled tamilgun mirrors
            val sortedEmbeds = embedUrls.sortedBy { embedPriority(it) }

            sortedEmbeds.take(8).forEachIndexed { idx, embedUrl ->
                val subResult = resolveChildEmbed(embedUrl, baseUrl, depth)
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

    private fun embedPriority(url: String): Int {
        val lower = url.lowercase()
        return when {
            lower.contains("playallu.xyz") || lower.contains("vimeo.com") || lower.contains("vibrantpulselab.com") -> 0
            StreamIdentity.isTamilgunPortal(url) || StreamIdentity.isThrottledOrUnreliableCdn(url) -> 2
            else -> 1
        }
    }

    private fun collectEmbedUrls(
        doc: Document,
        html: String,
        baseUrl: String,
        origin: String,
        extraVimeoIds: Set<String>
    ): LinkedHashSet<String> {
        val embedUrls = linkedSetOf<String>()
        doc.select("iframe[src], iframe[data-src], iframe[data-lazy-src]").forEach { iframe ->
            val rawSrc = iframe.attr("src")
                .ifBlank { iframe.attr("data-src") }
                .ifBlank { iframe.attr("data-lazy-src") }
                .replace(Regex("""[\r\n\t]+"""), "")
                .trim()
            val src = PageMetadataExtractor.normalizeUrl(rawSrc, baseUrl)
            if (src.startsWith("http") && !src.contains("googletagmanager") && !src.contains("doubleclick")) {
                embedUrls.add(src)
            }
        }
        doc.select("a[href]").forEach { a ->
            val rawHref = a.attr("href").replace(Regex("""[\r\n\t]+"""), "").trim()
            val href = PageMetadataExtractor.normalizeUrl(rawHref, baseUrl)
            if (StreamIdentity.isKnownEmbedHost(href) || StreamIdentity.isCloakedVideoWrapperUrl(href)) {
                embedUrls.add(href)
            }
        }
        Regex("""https?://[^"'\s<>\\]+\?(?:[^"'\s<>\\]*&)?video_id=[a-zA-Z0-9_-]{4,}[^"'\s<>\\]*""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .forEach { m ->
                val wrapperUrl = m.value.replace("&amp;", "&").trim()
                if (wrapperUrl != baseUrl) embedUrls.add(wrapperUrl)
            }

        extraVimeoIds.forEach { vidId -> embedUrls.add("https://player.vimeo.com/video/$vidId") }

        if (StreamIdentity.isCloakedVideoWrapperUrl(baseUrl) && embedUrls.isEmpty()) {
            Regex("""[?&]video_id=(\d{7,12})""", RegexOption.IGNORE_CASE)
                .find(baseUrl)?.groupValues?.get(1)?.let { vidId ->
                    embedUrls.add("https://player.vimeo.com/video/$vidId")
                }
        }

        val elmEpisodeId = Regex("""data-episode-id=["'](\d+)["']""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)
        val serversEndpoint = Regex("""serversEndpoint\s*[:=]\s*["'](https?://[^"']+servers\.php[^"']*)["']""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.replace("\\/", "/")
            ?: if (!elmEpisodeId.isNullOrBlank() && baseUrl.contains("vtech-fu.site", ignoreCase = true) && origin.isNotBlank()) {
                "$origin/servers.php"
            } else null

        if (!elmEpisodeId.isNullOrBlank() && !serversEndpoint.isNullOrBlank()) {
            val srvJson = fetchText("$serversEndpoint?episode_id=$elmEpisodeId", baseUrl, origin)
            if (!srvJson.isNullOrBlank()) {
                val watchUrls = Regex(""""watch_url"\s*:\s*"(https?:\\?/\\?/[^"]+)"""")
                    .findAll(srvJson)
                    .map { it.groupValues[1].replace("\\/", "/") }
                    .distinct()
                    .take(5)
                    .toList()
                for (watchUrl in watchUrls) {
                    val watchHtml = fetchText(watchUrl, baseUrl, origin) ?: continue
                    val watchDoc = Jsoup.parse(watchHtml, watchUrl)
                    watchDoc.select("iframe[src], iframe[data-src]").forEach { subIframe ->
                        val subSrc = subIframe.absUrl("src").ifBlank { subIframe.absUrl("data-src") }
                        if (subSrc.startsWith("http")) embedUrls.add(subSrc)
                    }
                }
            }
        }
        return embedUrls
    }

    private fun resolveChildEmbed(
        embedUrl: String,
        baseUrl: String,
        depth: Int
    ): UniversalExtractor.UniversalStreamResult {
        if (StreamIdentity.isKnownEmbedHost(embedUrl)) {
            val res = embedHostExtractor.extract(embedUrl, baseUrl)
            if (res.sources.isEmpty() && StreamIdentity.isDedicatedVideoEmbedUrl(embedUrl)) {
                return UniversalExtractor.UniversalStreamResult(
                    sources = listOf(
                        StreamSource(
                            label = "${PageMetadataExtractor.getHostLabel(embedUrl)} • HD Player",
                            url = embedUrl,
                            quality = "EMBED",
                            isDirectVideo = false,
                            requestHeaders = mapOf("User-Agent" to UniversalExtractor.DESKTOP_USER_AGENT, "Referer" to baseUrl),
                            role = PlayerEngineRole.MIRROR,
                            engineLabel = "Web Embed",
                            extractionStage = "stage-5-sandboxed-embed"
                        )
                    ),
                    stage = "stage-5-sandboxed-embed"
                )
            }
            return res
        }

        val wrapperRef = if (StreamIdentity.isCloakedVideoWrapperUrl(embedUrl) && !baseUrl.contains("tamildhool", ignoreCase = true)) {
            "https://www.tamildhool.tech/"
        } else {
            baseUrl
        }
        val subHtml = fetchText(embedUrl, wrapperRef, null)
        if (!subHtml.isNullOrBlank()) {
            val subUnpacked = PackerUnpacker.unpackAllPackerBlocks(subHtml)
            val subStreams = scrape(subHtml, subUnpacked, embedUrl, depth + 1)
            return UniversalExtractor.UniversalStreamResult(subStreams, "stage-3-webpage")
        }
        if (StreamIdentity.isCloakedVideoWrapperUrl(embedUrl)) {
            val vidId = Regex("""[?&]video_id=(\d{7,12})""", RegexOption.IGNORE_CASE)
                .find(embedUrl)?.groupValues?.get(1)
            if (!vidId.isNullOrBlank()) {
                return embedHostExtractor.extract("https://player.vimeo.com/video/$vidId", embedUrl)
            }
        }
        return UniversalExtractor.UniversalStreamResult(emptyList(), "stage-3-webpage")
    }

    private fun extractStructuredMetadataStreams(
        doc: Document,
        html: String,
        baseUrl: String,
        hasPrimary: Boolean
    ): List<StreamSource> {
        val out = mutableListOf<StreamSource>()
        doc.select("meta[property=og:video], meta[property=og:video:url], meta[property=og:video:secure_url]")
            .forEach { meta ->
                val vUrl = PageMetadataExtractor.normalizeUrl(meta.attr("content"), baseUrl)
                if (StreamIdentity.isDirectMediaUrl(vUrl)) {
                    out.add(
                        StreamSource(
                            label = "Page Video Stream",
                            url = vUrl,
                            quality = "HD",
                            isDirectVideo = true,
                            requestHeaders = mapOf("Referer" to baseUrl, "User-Agent" to UniversalExtractor.DESKTOP_USER_AGENT),
                            role = if (!hasPrimary && out.isEmpty()) PlayerEngineRole.PRIMARY_JW else PlayerEngineRole.BACKUP_PLYR,
                            engineLabel = "Direct Media",
                            extractionStage = "stage-3-webpage"
                        )
                    )
                }
            }
        Regex(""""contentUrl"\s*:\s*"(https?://[^"]+)"""", RegexOption.IGNORE_CASE).findAll(html).forEach { m ->
            val u = m.groupValues[1].replace("\\/", "/")
            if (StreamIdentity.isDirectMediaUrl(u)) {
                out.add(
                    StreamSource(
                        label = "VideoObject Stream",
                        url = u,
                        quality = "HD",
                        isDirectVideo = true,
                        requestHeaders = mapOf("Referer" to baseUrl, "User-Agent" to UniversalExtractor.DESKTOP_USER_AGENT),
                        role = PlayerEngineRole.BACKUP_PLYR,
                        engineLabel = "Direct Media",
                        extractionStage = "stage-3-webpage"
                    )
                )
            }
        }
        return out
    }

    private fun bunnyStream(url: String, idx: Int): StreamSource = StreamSource(
        label = if (idx == 0) "Recommended Player (JW HLS)" else "Alternative Player ${idx + 1} (Plyr HLS)",
        url = url,
        quality = "1080p HLS",
        isDirectVideo = true,
        role = if (idx == 0) PlayerEngineRole.PRIMARY_JW else PlayerEngineRole.BACKUP_PLYR,
        engineLabel = if (idx == 0) "JW Player" else "Plyr Player",
        requestHeaders = mapOf(
            "Referer" to "https://www.tamildhool.tech/",
            "Origin" to "https://www.tamildhool.tech",
            "User-Agent" to UniversalExtractor.DESKTOP_USER_AGENT
        ),
        extractionStage = "stage-3-webpage"
    )

    private fun vibrantStream(vid: String, hasPrimary: Boolean): StreamSource = StreamSource(
        label = "Alternative Player (VibrantPulse HD)",
        url = "https://media.vibrantpulselab.com/$vid/playlist.m3u8",
        quality = "720p HLS",
        isDirectVideo = true,
        role = if (!hasPrimary) PlayerEngineRole.PRIMARY_JW else PlayerEngineRole.BACKUP_PLYR,
        engineLabel = "Plyr Player",
        requestHeaders = mapOf(
            "Referer" to "https://player.vibrantpulselab.com/",
            "Origin" to "https://player.vibrantpulselab.com",
            "User-Agent" to UniversalExtractor.DESKTOP_USER_AGENT
        ),
        extractionStage = "stage-3-webpage"
    )
}
