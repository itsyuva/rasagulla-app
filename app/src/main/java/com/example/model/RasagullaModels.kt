package com.example.model

import androidx.annotation.DrawableRes
import com.example.BuildConfig
import kotlinx.serialization.Serializable

object AppMeta {
    val APP_VERSION: String
        get() = BuildConfig.VERSION_NAME.ifBlank { "2.0.0" }
    const val DEFAULT_OTA_REPO = "itsyuva/rasagulla-app"
}

@Serializable
enum class PlayerEngineRole {
    PRIMARY_JW,
    BACKUP_PLYR,
    MIRROR
}

@Serializable
enum class TvSourceProvider(val id: String, val label: String, val shortLabel: String) {
    TAMILDHOOL("tamildhool", "TamilDhool (Primary)", "TamilDhool"),
    TAMILSIRAGU("tamilsiragu", "TamilSiragu", "TamilSiragu"),
    BACKUP("backup", "Backup", "Backup");

    companion object {
        fun fromId(raw: String?): TvSourceProvider =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: TAMILDHOOL
    }
}

enum class FailoverTelemetryState {
    HIDDEN,
    SWITCHING,
    LOCKED
}

enum class StreamExtractionStage {
    FETCHING_PAGE,
    RESOLVING_PRIMARY,
    SWITCHING_BACKUP
}

enum class VideoAspectMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    ZOOM("Zoom");

    fun next(): VideoAspectMode = when (this) {
        FIT -> FILL
        FILL -> ZOOM
        ZOOM -> FIT
    }
}

enum class SleepTimerMode(val label: String, val durationMs: Long?) {
    OFF("Sleep", null),
    MIN_30("30m", 30 * 60_000L),
    MIN_60("60m", 60 * 60_000L),
    END_OF_EPISODE("End of Ep", -1L);

    fun next(): SleepTimerMode = when (this) {
        OFF -> MIN_30
        MIN_30 -> MIN_60
        MIN_60 -> END_OF_EPISODE
        END_OF_EPISODE -> OFF
    }
}

@Serializable
data class TmdbArtwork(
    val backdropUrl: String? = null,
    val posterUrl: String? = null,
    val found: Boolean = false,
    val cachedAt: Long = System.currentTimeMillis()
)

data class ClusterNode(
    val index: Int,
    val id: String,
    val title: String,
    val characterName: String,
    val subtitle: String,
    val badge: String,
    val channel: String,
    @param:DrawableRes val spriteResId: Int,
    val primaryGlowHex: Long,
    val secondaryGlowHex: Long,
    val targetShowId: String? = null,
    val isMovieCatalog: Boolean = false,
    val isCustomLibraryNode: Boolean = false,
    val stageRow: Int = 1,
    val stageCol: Int = 0
)

@Serializable
data class ShowSeason(
    val id: String,
    val label: String,
    val url: String,
    val sourceLabel: String = "TamilDhool",
    val mirrorUrls: List<String> = emptyList(),
    val sourceUrls: Map<String, String> = emptyMap()
)

@Serializable
data class StreamSource(
    val label: String,
    val url: String,
    val quality: String = "HD",
    val isDirectVideo: Boolean = true,
    val requestHeaders: Map<String, String> = emptyMap(),
    val role: PlayerEngineRole = PlayerEngineRole.MIRROR,
    val engineLabel: String = "Direct",
    val isLive: Boolean = false,
    val extractionStage: String = "",
    val probeLatencyMs: Long? = null
)

@Serializable
data class Show(
    val id: String,
    val title: String,
    val subtitle: String,
    val channel: String,
    val posterUrl: String,
    val categoryUrl: String,
    val badge: String? = null,
    val isLive: Boolean = false,
    val isMovie: Boolean = false,
    val isCustom: Boolean = false,
    val qualityTag: String? = null,
    val seasons: List<ShowSeason> = emptyList(),
    val directStreams: List<StreamSource> = emptyList(),
    val sourceUrls: Map<String, String> = emptyMap()
)

@Serializable
data class Episode(
    val id: String,
    val title: String,
    val url: String,
    val dateLabel: String = "",
    val thumbnailUrl: String = "",
    val showTitle: String = "",
    val channelBadge: String = "",
    val isLive: Boolean = false,
    val directStreams: List<StreamSource> = emptyList()
)

data class EpisodePageResult(
    val episodes: List<Episode>,
    val nextPageUrl: String? = null
)

@Serializable
data class CustomLibraryShow(
    val id: String,
    val title: String,
    val channel: String,
    val coverArtwork: String,
    val sourceUrl: String,
    val episodes: List<Episode> = emptyList(),
    val nextPageUrl: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toShow(): Show {
        val hasLive = episodes.any { it.isLive }
        val countLabel = if (hasLive && episodes.size > 1) {
            "${episodes.size} live channels"
        } else if (hasLive) {
            "Live Stream"
        } else {
            "${episodes.size} extracted ${if (episodes.size == 1) "video" else "episodes"}"
        }
        return Show(
            id = id,
            title = title,
            subtitle = "$channel • $countLabel",
            channel = channel,
            posterUrl = coverArtwork,
            categoryUrl = sourceUrl,
            badge = if (hasLive) "LIVE" else "CUSTOM",
            isLive = hasLive && episodes.size == 1,
            isCustom = true,
            directStreams = if (episodes.size == 1) episodes.first().directStreams else emptyList(),
            seasons = listOf(ShowSeason("${id}_main", "Extracted Feed", sourceUrl, channel))
        )
    }
}

enum class ExtractionPhase {
    FETCHING,
    PARSING,
    READY,
    ADDED,
    ERROR
}

data class ExtractionStatusItem(
    val url: String,
    val title: String,
    val phase: ExtractionPhase,
    val episodeCount: Int = 0,
    val errorMessage: String? = null,
    val statusBadge: String = "",
    val needsUserTitle: Boolean = false,
    val thumbnailUrl: String = "",
    val isLive: Boolean = false,
    val editableTitle: String = title,
    val extractedShow: CustomLibraryShow? = null
)

@Serializable
data class WatchHistoryItem(
    val id: String,
    val title: String,
    val episodeUrl: String,
    val showTitle: String,
    val thumbnailUrl: String,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isWatched: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val isCompleted: Boolean
        get() = isWatched || progressFraction >= 0.90f

    val remainingMs: Long
        get() = (durationMs - positionMs).coerceAtLeast(0L)
}

@Serializable
data class WatchlistItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String,
    val showId: String? = null,
    val episodeUrl: String? = null,
    val isMovie: Boolean = false,
    val addedAt: Long = System.currentTimeMillis()
)

enum class MovieCategory(val label: String, val url: String) {
    FEATURED("Featured", "https://www.5movierulz.green/category/tamil-featured"),
    YEAR_2026("2026 Releases", "https://www.5movierulz.green/category/tamil-movies-2026"),
    YEAR_2025("2025 Releases", "https://www.5movierulz.green/category/tamil-movies-2025")
}

sealed interface StreamResolveState {
    data object Idle : StreamResolveState
    data object Loading : StreamResolveState
    data class Ready(val streams: List<StreamSource>) : StreamResolveState
    data class Error(val message: String) : StreamResolveState
}

data class OtaReleaseInfo(
    val version: String,
    val hasUpdate: Boolean,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val publishedAtIso: String = "",
    val publishedAtFormatted: String = ""
) {
    val displayLabel: String
        get() = buildString {
            val cleanVer = version.removePrefix("v").removePrefix("V")
            append("v")
            append(cleanVer)
            if (publishedAtFormatted.isNotBlank()) {
                append(" • ")
                append(publishedAtFormatted)
            }
        }
}

data class OtaUiState(
    val repo: String = AppMeta.DEFAULT_OTA_REPO,
    val manualUrl: String = "",
    val checking: Boolean = false,
    val downloading: Boolean = false,
    val downloadProgress: Int = 0,
    val statusMessage: String = "Current version v${AppMeta.APP_VERSION}",
    val latestRelease: OtaReleaseInfo? = null,
    val dismissedVersion: String = ""
)
