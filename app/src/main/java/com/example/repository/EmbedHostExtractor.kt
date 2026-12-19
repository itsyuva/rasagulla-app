package com.example.repository

import com.example.model.PlayerEngineRole
import com.example.model.StreamSource
import okhttp3.OkHttpClient

/**
 * Extracts direct playable streams from known embed hosts (Dailymotion, NamTamil, Vimeo,
 * Playallu, OK.ru, Streamtape, and P.A.C.K.E.R.-packed JWPlayer/Clappr embeds).
 */
internal class EmbedHostExtractor(
    private val fastClient: OkHttpClient,
    private val fetchText: (url: String, referer: String?, origin: String?) -> String?
) {
    fun extract(embedUrl: String, referer: String): UniversalExtractor.UniversalStreamResult {
        val lower = embedUrl.lowercase()
        val hostOrigin = PageMetadataExtractor.getOriginSafe(embedUrl)
        val effectiveReferer = if (hostOrigin.isNotBlank()) "$hostOrigin/" else referer
        val hostLabel = PageMetadataExtractor.getHostLabel(embedUrl)
        val found = mutableListOf<StreamSource>()

        if (lower.contains("dailymotion.com") || lower.contains("dai.ly")) {
            extractDailymotion(embedUrl)?.let { return UniversalExtractor.UniversalStreamResult(listOf(it), "stage-2-embed-host") }
        }

        if (lower.contains("spirituallifewell.com") || lower.contains("namtamil.com")) {
            val vidId = Regex("""/videos/([a-f0-9\-]+)""").find(embedUrl)?.groupValues?.get(1)
            if (!vidId.isNullOrBlank() && hostOrigin.isNotBlank()) {
                val resolveJson = fetchText("$hostOrigin/api/playback/resolve?videoId=$vidId", embedUrl, hostOrigin)
                if (!resolveJson.isNullOrBlank()) {
                    PackerUnpacker.extractStreamUrlsFromText(resolveJson, embedUrl, "Live Mirror", "stage-2-embed-host")
                        .forEach { found.add(it) }
                }
            }
        }

        if (lower.contains("vimeo.com")) {
            return extractVimeo(embedUrl, referer)
        }

        val embedHtml = fetchText(embedUrl, effectiveReferer, hostOrigin)
            ?: fetchText(embedUrl, referer, PageMetadataExtractor.getOriginSafe(referer))
            ?: return UniversalExtractor.UniversalStreamResult(found, "stage-2-embed-host")

        // Native Playallu (`play.playallu.xyz/play/v1/...`) signed-API direct HLS extractor
        if (lower.contains("playallu.xyz")) {
            PlayalluResolver.extractDirectStream(fastClient, embedUrl, embedHtml, referer)?.let { directPlayallu ->
                val meta = PageMetadataExtractor.extractPageMetadata(embedHtml, embedUrl)
                return UniversalExtractor.UniversalStreamResult(
                    sources = listOf(directPlayallu),
                    stage = "stage-2-embed-host",
                    isLive = false,
                    title = meta.title,
                    needsUserTitle = meta.needsUserTitle,
                    thumbnailUrl = meta.thumbnailUrl
                )
            }
        }

        val unpacked = PackerUnpacker.unpackAllPackerBlocks(embedHtml)
        val meta = PageMetadataExtractor.extractPageMetadata(embedHtml, embedUrl, unpacked)

        if (lower.contains("ok.ru")) {
            extractOkRu(embedHtml)?.let { found.add(it) }
        }

        if (lower.contains("streamtape.")) {
            extractStreamtape(embedHtml, effectiveReferer, hostOrigin)?.let { found.add(it) }
        }

        if (unpacked.isNotBlank()) {
            PackerUnpacker.extractStreamUrlsFromText(unpacked, effectiveReferer, hostLabel, "stage-2-embed-host")
                .forEach { src -> if (found.none { it.url == src.url }) found.add(src) }
        }

        PackerUnpacker.extractStreamUrlsFromText(embedHtml, effectiveReferer, hostLabel, "stage-2-embed-host")
            .forEach { src -> if (found.none { it.url == src.url }) found.add(src) }

        var isLive = false
        val firstHls = found.firstOrNull { it.isDirectVideo && it.url.contains(".m3u8", ignoreCase = true) }
        if (firstHls != null && Regex("""live|channel|stream""", RegexOption.IGNORE_CASE).containsMatchIn(embedUrl)) {
            val m3u = fetchText(firstHls.url, effectiveReferer, hostOrigin)
            if (!m3u.isNullOrBlank()) {
                val (_, isHlsMedia, isLiveHls) = PackerUnpacker.parseM3uPlaylist(m3u, firstHls.url)
                if (isHlsMedia && isLiveHls) isLive = true
            }
        }

        return UniversalExtractor.UniversalStreamResult(
            sources = found.map { if (isLive) it.copy(isLive = true, quality = "LIVE HD") else it },
            stage = "stage-2-embed-host",
            isLive = isLive,
            title = meta.title,
            needsUserTitle = meta.needsUserTitle,
            thumbnailUrl = meta.thumbnailUrl
        )
    }

    private fun extractDailymotion(embedUrl: String): StreamSource? {
        val dmId = Regex("""(?:video/|video=|dai\.ly/)([a-zA-Z0-9]+)""").find(embedUrl)?.groupValues?.get(1) ?: return null
        val metaJson = fetchText("https://www.dailymotion.com/player/metadata/video/$dmId", embedUrl, null) ?: return null
        val m3u8 = Regex("""https?:\\?/\\?/[^"'\s]+\.m3u8[^"'\s]*""").find(metaJson)?.value
            ?.replace("\\/", "/") ?: return null
        return StreamSource(
            label = "Dailymotion HD",
            url = m3u8,
            quality = "HLS HD",
            isDirectVideo = true,
            requestHeaders = mapOf(
                "Referer" to "https://www.dailymotion.com/",
                "Origin" to "https://www.dailymotion.com",
                "User-Agent" to UniversalExtractor.DESKTOP_USER_AGENT
            ),
            role = PlayerEngineRole.PRIMARY_JW,
            engineLabel = "Dailymotion",
            extractionStage = "stage-2-embed-host"
        )
    }

    private fun extractVimeo(embedUrl: String, referer: String): UniversalExtractor.UniversalStreamResult {
        val found = mutableListOf<StreamSource>()
        val vimeoId = Regex("""(?:player\.vimeo\.com/video/|vimeo\.com/(?:video/)?)(\d{6,12})""", RegexOption.IGNORE_CASE)
            .find(embedUrl)?.groupValues?.get(1)
        val privacyHash = Regex("""[?&]h=([a-zA-Z0-9]+)""", RegexOption.IGNORE_CASE)
            .find(embedUrl)?.groupValues?.get(1)
        val hashQuery = if (!privacyHash.isNullOrBlank()) "?h=$privacyHash" else ""
        val playerUrl = if (!vimeoId.isNullOrBlank()) "https://player.vimeo.com/video/$vimeoId$hashQuery" else embedUrl
        val wrapperRef = referer.takeIf { it.startsWith("http") } ?: "https://www.tamildhool.tech/"
        val vimeoHtml = fetchText(playerUrl, wrapperRef, PageMetadataExtractor.getOriginSafe(wrapperRef))
            ?: fetchText(playerUrl, "https://www.tamildhool.tech/", "https://www.tamildhool.tech")

        if (!vimeoHtml.isNullOrBlank()) {
            val unescaped = vimeoHtml.replace("\\u0026", "&").replace("\\/", "/")
            val avcUrls = Regex(""""avc_url"\s*:\s*"(https://[^"]+playlist\.m3u8[^"]*)"""")
                .findAll(unescaped)
                .map { it.groupValues[1].replace("sf=fmp4", "sf=ts") }
                .distinct()
                .toList()
            val rawUrls = if (avcUrls.isNotEmpty()) {
                avcUrls
            } else {
                Regex("""https://[^"'\s\\]+playlist\.m3u8[^"'\s\\]*""")
                    .findAll(unescaped)
                    .map { it.value.replace("sf=fmp4", "sf=ts") }
                    .distinct()
                    .toList()
            }
            val preferred = rawUrls.filterNot { it.contains("skyfire.vimeocdn.com", ignoreCase = true) }
            (preferred.ifEmpty { rawUrls }).take(3).forEachIndexed { idx, u ->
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
                                "User-Agent" to UniversalExtractor.DESKTOP_USER_AGENT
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
                        "User-Agent" to UniversalExtractor.DESKTOP_USER_AGENT
                    ),
                    role = PlayerEngineRole.PRIMARY_JW,
                    engineLabel = "Vimeo Player",
                    extractionStage = "stage-2-embed-host"
                )
            )
        }
        return UniversalExtractor.UniversalStreamResult(found, "stage-2-embed-host")
    }

    private fun extractOkRu(embedHtml: String): StreamSource? {
        val unescaped = embedHtml
            .replace("&quot;", "\"")
            .replace("\\u0026", "&")
            .replace("\\/", "/")
            .replace("\\\\", "\\")
        val m = Regex("""hlsManifestUrl\\?"?:\\?"?(https?://[^"'\s\\]+)""").find(unescaped) ?: return null
        return StreamSource(
            label = "OK.ru Direct HLS",
            url = m.groupValues[1],
            quality = "HLS HD",
            isDirectVideo = true,
            requestHeaders = mapOf(
                "Referer" to "https://ok.ru/",
                "Origin" to "https://ok.ru",
                "User-Agent" to UniversalExtractor.DESKTOP_USER_AGENT
            ),
            role = PlayerEngineRole.PRIMARY_JW,
            engineLabel = "OK.ru",
            extractionStage = "stage-2-embed-host"
        )
    }

    private fun extractStreamtape(embedHtml: String, effectiveReferer: String, hostOrigin: String): StreamSource? {
        val tokenMatch = Regex(
            """getElementById\(['"](?:robotlink|ideoolink)['"]\)\.innerHTML\s*=\s*['"]([^'"]+)['"]\s*\+\s*\(?['"]([^'"]+)['"]\)?\.substring\((\d+)\)"""
        ).find(embedHtml) ?: return null
        val part1 = tokenMatch.groupValues[1]
        val part2 = tokenMatch.groupValues[2]
        val cut = tokenMatch.groupValues[3].toIntOrNull() ?: 0
        val built = "https:${part1}${part2.drop(cut)}&stream=1"
        return StreamSource(
            label = "Streamtape HD",
            url = built,
            quality = "MP4 HD",
            isDirectVideo = true,
            requestHeaders = mapOf(
                "Referer" to effectiveReferer,
                "Origin" to hostOrigin,
                "User-Agent" to UniversalExtractor.DESKTOP_USER_AGENT
            ),
            role = PlayerEngineRole.PRIMARY_JW,
            engineLabel = "Streamtape",
            extractionStage = "stage-2-embed-host"
        )
    }
}
