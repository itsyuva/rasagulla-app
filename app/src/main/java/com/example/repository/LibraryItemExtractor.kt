package com.example.repository

import com.example.model.CustomLibraryShow
import com.example.model.Episode
import com.example.model.StreamSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

/**
 * Custom library-item extractor used by "+ Add Show Links" (supports direct media,
 * IPTV .m3u/.m3u8 packs, known embed hosts, live platforms, and multi-episode pages).
 */
internal class LibraryItemExtractor(
    private val fetchText: (url: String, referer: String?, origin: String?) -> String?,
    private val resolveStreams: suspend (String) -> UniversalExtractor.UniversalStreamResult
) {
    suspend fun extract(
        rawUrl: String,
        fallbackIndex: Int = 1,
        scrapeMultiEpisodePage: (suspend (Document, String, String, String) -> Pair<List<Episode>, String?>)? = null,
        onPhase: ((String) -> Unit)? = null
    ): UniversalExtractor.UniversalLibraryExtraction = withContext(Dispatchers.IO) {
        val cleanUrl = rawUrl.trim()
        require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
            "Invalid URL format"
        }

        val slugId = "custom_" + cleanUrl.lowercase()
            .replace(Regex("""https?://(www\.)?"""), "")
            .replace(Regex("""[^a-z0-9]+"""), "_")
            .trim('_')
            .take(44) + "_" + (cleanUrl.hashCode().toUInt().toString(16).take(6))

        if (StreamIdentity.isDirectMediaUrl(cleanUrl) ||
            StreamIdentity.isM3uPlaylistUrl(cleanUrl) ||
            StreamIdentity.isLivePlatformUrl(cleanUrl) ||
            StreamIdentity.isKnownEmbedHost(cleanUrl)
        ) {
            onPhase?.invoke("fetching")
            val resolved = resolveStreams(cleanUrl)
            onPhase?.invoke("parsing")

            if (resolved.iptvChannels.size >= 2) {
                val (derivedTitle, needsInput) = PageMetadataExtractor.deriveFallbackTitle(cleanUrl, fallbackIndex)
                val packTitle = if (needsInput) "Live Channels Pack" else derivedTitle
                return@withContext UniversalExtractor.UniversalLibraryExtraction(
                    show = CustomLibraryShow(
                        id = slugId,
                        title = packTitle,
                        channel = "Live TV",
                        coverArtwork = resolved.thumbnailUrl,
                        sourceUrl = cleanUrl,
                        episodes = resolved.iptvChannels,
                        nextPageUrl = null,
                        updatedAt = System.currentTimeMillis()
                    ),
                    statusBadge = "Live Stream",
                    needsUserTitle = false,
                    isLive = true,
                    extractionStage = resolved.stage
                )
            }

            val (fallbackTitle, fallbackNeedsTitle) = PageMetadataExtractor.deriveFallbackTitle(cleanUrl, fallbackIndex)
            val hasReadable = resolved.title.isNotBlank() && PageMetadataExtractor.isReadableTitle(resolved.title)
            val finalTitle = if (hasReadable) resolved.title else fallbackTitle
            val needsTitle = !hasReadable && fallbackNeedsTitle
            val hostChannel = if (resolved.isLive) "Live TV" else PageMetadataExtractor.getHostLabel(cleanUrl)
            val badge = badgeFor(resolved.isLive, resolved.sources)

            return@withContext singleEpisodeExtraction(
                slugId = slugId,
                title = finalTitle,
                channel = hostChannel,
                cover = resolved.thumbnailUrl,
                url = cleanUrl,
                badge = badge,
                isLive = resolved.isLive,
                needsTitle = needsTitle,
                stage = resolved.stage,
                sources = resolved.sources
            )
        }

        onPhase?.invoke("fetching")
        val html = fetchText(cleanUrl, PageMetadataExtractor.getOriginSafe(cleanUrl) + "/", null)
            ?: throw IllegalStateException("Could not fetch page")
        onPhase?.invoke("parsing")

        val unpacked = PackerUnpacker.unpackAllPackerBlocks(html)
        val meta = PageMetadataExtractor.extractPageMetadata(html, cleanUrl, unpacked, fallbackIndex)
        val doc = Jsoup.parse(html, cleanUrl)

        val multiResult = scrapeMultiEpisodePage?.invoke(doc, meta.title, PageMetadataExtractor.getHostLabel(cleanUrl), meta.thumbnailUrl)
        if (multiResult != null && multiResult.first.size >= 2) {
            val eps = multiResult.first
            val hostLabel = PageMetadataExtractor.getHostLabel(cleanUrl)
            val cover = meta.thumbnailUrl.ifBlank { eps.firstOrNull { it.thumbnailUrl.isNotBlank() }?.thumbnailUrl.orEmpty() }
            return@withContext UniversalExtractor.UniversalLibraryExtraction(
                show = CustomLibraryShow(
                    id = slugId,
                    title = meta.title,
                    channel = eps.firstOrNull()?.channelBadge?.ifBlank { hostLabel } ?: hostLabel,
                    coverArtwork = cover,
                    sourceUrl = cleanUrl,
                    episodes = eps,
                    nextPageUrl = multiResult.second,
                    updatedAt = System.currentTimeMillis()
                ),
                statusBadge = "Direct HD",
                needsUserTitle = meta.needsUserTitle,
                isLive = false,
                extractionStage = "stage-3-webpage"
            )
        }

        val resolved = resolveStreams(cleanUrl)
        val hostChannel = if (resolved.isLive) "Live TV" else PageMetadataExtractor.getHostLabel(cleanUrl)
        singleEpisodeExtraction(
            slugId = slugId,
            title = meta.title,
            channel = hostChannel,
            cover = meta.thumbnailUrl.ifBlank { resolved.thumbnailUrl },
            url = cleanUrl,
            badge = badgeFor(resolved.isLive, resolved.sources),
            isLive = resolved.isLive,
            needsTitle = meta.needsUserTitle,
            stage = resolved.stage,
            sources = resolved.sources
        )
    }

    private fun badgeFor(isLive: Boolean, sources: List<StreamSource>): String = when {
        isLive -> "Live Stream"
        sources.any { it.isDirectVideo } -> "Direct HD"
        else -> "Embed Fallback"
    }

    private fun singleEpisodeExtraction(
        slugId: String,
        title: String,
        channel: String,
        cover: String,
        url: String,
        badge: String,
        isLive: Boolean,
        needsTitle: Boolean,
        stage: String,
        sources: List<StreamSource>
    ): UniversalExtractor.UniversalLibraryExtraction {
        val ep = Episode(
            id = "ep_${url.hashCode()}",
            title = title,
            url = url,
            dateLabel = if (isLive) "LIVE" else badge,
            thumbnailUrl = cover,
            showTitle = title,
            channelBadge = channel,
            isLive = isLive,
            directStreams = sources
        )
        return UniversalExtractor.UniversalLibraryExtraction(
            show = CustomLibraryShow(
                id = slugId,
                title = title,
                channel = channel,
                coverArtwork = cover,
                sourceUrl = url,
                episodes = listOf(ep),
                nextPageUrl = null,
                updatedAt = System.currentTimeMillis()
            ),
            statusBadge = badge,
            needsUserTitle = needsTitle,
            isLive = isLive,
            extractionStage = stage
        )
    }
}
