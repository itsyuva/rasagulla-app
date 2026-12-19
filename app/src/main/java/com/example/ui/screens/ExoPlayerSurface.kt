package com.example.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.TimestampAdjuster
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.PlayerId
import androidx.media3.exoplayer.hls.DefaultHlsExtractorFactory
import androidx.media3.exoplayer.hls.HlsExtractorFactory
import androidx.media3.exoplayer.hls.HlsMediaChunkExtractor
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.text.SubtitleParser
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.model.StreamSource
import com.example.model.VideoAspectMode
import com.example.repository.UniversalExtractor
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

private val DISGUISED_MPEGTS_SEGMENT_EXTENSIONS = setOf(
    "dts", "jpg", "jpeg", "png", "webp", "gif", "bmp", "ico",
    "html", "htm", "txt", "js", "css", "woff", "woff2", "bin", "dat"
)

private const val STARTUP_FRAME_WATCHDOG_MS = 7_000L
private const val MID_STREAM_STALL_WATCHDOG_MS = 7_000L
private const val MIN_POSITION_ADVANCE_MS = 250L

/**
 * Maps disguised HLS MPEG-TS segment URIs (such as BunnyCDN's `video0.dts` or `.jpg`/`.png`
 * anti-leech masks) to `.ts` so Media3 uses [TsExtractor] instead of misclassifying them.
 */
@OptIn(UnstableApi::class)
internal class MpegTsMaskingHlsExtractorFactory(
    private val delegate: DefaultHlsExtractorFactory = DefaultHlsExtractorFactory()
) : HlsExtractorFactory {

    override fun createExtractor(
        uri: Uri,
        format: Format,
        muxedCaptionFormats: MutableList<Format>?,
        timestampAdjuster: TimestampAdjuster,
        responseHeaders: MutableMap<String, MutableList<String>>,
        sniffingExtractorInput: ExtractorInput,
        playerId: PlayerId
    ): HlsMediaChunkExtractor {
        val effectiveUri = normalizeDisguisedTsUri(uri)
        return delegate.createExtractor(effectiveUri, format, muxedCaptionFormats, timestampAdjuster, responseHeaders, sniffingExtractorInput, playerId)
    }

    override fun setSubtitleParserFactory(subtitleParserFactory: SubtitleParser.Factory): HlsExtractorFactory {
        delegate.setSubtitleParserFactory(subtitleParserFactory)
        return this
    }

    override fun experimentalParseSubtitlesDuringExtraction(parseSubtitlesDuringExtraction: Boolean): HlsExtractorFactory {
        delegate.experimentalParseSubtitlesDuringExtraction(parseSubtitlesDuringExtraction)
        return this
    }

    override fun getOutputTextFormat(sourceTextFormat: Format): Format = delegate.getOutputTextFormat(sourceTextFormat)

    companion object {
        internal fun rewriteDisguisedTsPath(path: String?): String? {
            if (path.isNullOrBlank()) return path
            val dotIdx = path.lastIndexOf('.')
            val slashIdx = path.lastIndexOf('/')
            if (dotIdx <= slashIdx || dotIdx >= path.lastIndex) return path
            val ext = path.substring(dotIdx + 1).lowercase()
            return if (ext in DISGUISED_MPEGTS_SEGMENT_EXTENSIONS) path.substring(0, dotIdx) + ".ts" else path
        }

        internal fun normalizeDisguisedTsUri(uri: Uri): Uri {
            val originalPath = uri.path ?: return uri
            val rewrittenPath = rewriteDisguisedTsPath(originalPath)
            return if (rewrittenPath != null && rewrittenPath != originalPath) uri.buildUpon().path(rewrittenPath).build() else uri
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
internal fun DirectExoPlayerSurface(
    source: StreamSource,
    aspectMode: VideoAspectMode,
    playbackSpeed: Float,
    resumePositionMs: Long,
    httpClient: OkHttpClient,
    onPlayerReady: (ExoPlayer?) -> Unit,
    onPlayingChanged: (Boolean) -> Unit,
    onLiveDetected: (Boolean) -> Unit,
    onResolutionDetected: (String) -> Unit,
    onPositionTick: (positionMs: Long, durationMs: Long, bufferedMs: Long) -> Unit,
    onProgressSnapshot: (positionMs: Long, durationMs: Long) -> Unit,
    onPlaybackEnded: (durationMs: Long) -> Unit,
    onPlaybackLocked: () -> Unit,
    onBufferingStall: (immediateFailover: Boolean) -> Unit,
    onPlaybackError: (String) -> Unit
) {
    val context = LocalContext.current

    val latestOnPlayerReady by rememberUpdatedState(onPlayerReady)
    val latestOnPlayingChanged by rememberUpdatedState(onPlayingChanged)
    val latestOnLiveDetected by rememberUpdatedState(onLiveDetected)
    val latestOnResolutionDetected by rememberUpdatedState(onResolutionDetected)
    val latestOnPositionTick by rememberUpdatedState(onPositionTick)
    val latestOnProgressSnapshot by rememberUpdatedState(onProgressSnapshot)
    val latestOnPlaybackEnded by rememberUpdatedState(onPlaybackEnded)
    val latestOnPlaybackLocked by rememberUpdatedState(onPlaybackLocked)
    val latestOnBufferingStall by rememberUpdatedState(onBufferingStall)
    val latestOnPlaybackError by rememberUpdatedState(onPlaybackError)

    val resizeMode = when (aspectMode) {
        VideoAspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        VideoAspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        VideoAspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    }

    val streamingClient = remember(httpClient) {
        httpClient.newBuilder()
            .retryOnConnectionFailure(true)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    var hasRenderedFirstFrame by remember(source.url) { mutableStateOf(false) }
    var hasStartedPlaybackState by remember(source.url) { mutableStateOf(false) }
    var lastSeekTimestampMs by remember(source.url) { mutableLongStateOf(0L) }
    var lastAdvancedPosMs by remember(source.url) { mutableLongStateOf(resumePositionMs.coerceAtLeast(0L)) }
    var lastAdvanceWallMs by remember(source.url) { mutableLongStateOf(System.currentTimeMillis()) }
    var watchdogFired by remember(source.url) { mutableStateOf(false) }

    val exoPlayer = remember(source.url) {
        val headers = LinkedHashMap<String, String>(source.requestHeaders.size + 1).apply {
            put("User-Agent", UniversalExtractor.DESKTOP_USER_AGENT)
            putAll(source.requestHeaders)
        }
        val okHttpFactory = OkHttpDataSource.Factory(streamingClient).setDefaultRequestProperties(headers)
        val dataSourceFactory = DefaultDataSource.Factory(context, okHttpFactory)
        val errorPolicy = DefaultLoadErrorHandlingPolicy(2)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory).setLoadErrorHandlingPolicy(errorPolicy)

        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setAllowVideoMixedMimeTypeAdaptiveness(true)
                    .setAllowVideoNonSeamlessAdaptiveness(true)
                    .clearVideoSizeConstraints()
            )
        }
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 40_000, 1_500, 3_500)
            .setBackBuffer(8_000, true)
            .setTargetBufferBytes(20 * 1024 * 1024)
            .setPrioritizeTimeOverSizeThresholds(false)
            .build()
        val bandwidthMeter = DefaultBandwidthMeter.Builder(context).setInitialBitrateEstimate(3_000_000L).build()
        val isHlsSource = UniversalExtractor.isHlsStreamUrl(source.url) || source.quality.contains("HLS", ignoreCase = true)
        val mediaItem = MediaItem.Builder()
            .setUri(source.url)
            .apply { if (isHlsSource) setMimeType(MimeTypes.APPLICATION_M3U8) }
            .build()

        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setBandwidthMeter(bandwidthMeter)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
            .apply {
                if (isHlsSource) {
                    val useChunklessPrep = !source.url.contains("b-cdn.net", ignoreCase = true)
                    val hlsSource = HlsMediaSource.Factory(dataSourceFactory)
                        .setExtractorFactory(MpegTsMaskingHlsExtractorFactory())
                        .setAllowChunklessPreparation(useChunklessPrep)
                        .setLoadErrorHandlingPolicy(errorPolicy)
                        .createMediaSource(mediaItem)
                    setMediaSource(hlsSource)
                } else {
                    setMediaItem(mediaItem)
                }
                if (resumePositionMs > 0L) seekTo(resumePositionMs)
                setPlaybackSpeed(playbackSpeed)
                playWhenReady = true
                prepare()
            }
    }

    LaunchedEffect(exoPlayer, playbackSpeed) {
        runCatching { exoPlayer.setPlaybackSpeed(playbackSpeed) }
    }

    // Strict Frame-Advancement Watchdog:
    //  - Startup: fail fast after 7s if frames haven't rendered AND position hasn't passed baseline + 250ms.
    //  - Mid-playback: fail fast if position stops advancing for 7s while playWhenReady is true (outside seeks).
    LaunchedEffect(exoPlayer, source.url) {
        val baselinePos = resumePositionMs.coerceAtLeast(0L)
        val startWallMs = System.currentTimeMillis()
        latestOnPlayerReady(exoPlayer)
        var halfSecTicks = 0
        while (true) {
            delay(500L)
            runCatching {
                val now = System.currentTimeMillis()
                val isMediaLive = exoPlayer.isCurrentMediaItemLive ||
                    (exoPlayer.isPlaying && exoPlayer.duration == C.TIME_UNSET)
                if (isMediaLive) latestOnLiveDetected(true)

                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.coerceAtLeast(0L)
                val buffered = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                val wantsToPlay = exoPlayer.playWhenReady
                val state = exoPlayer.playbackState

                if (pos >= lastAdvancedPosMs + 120L || pos < lastAdvancedPosMs) {
                    lastAdvancedPosMs = pos
                    lastAdvanceWallMs = now
                }

                val advancedFromStart = hasRenderedFirstFrame && (
                    pos > baselinePos + MIN_POSITION_ADVANCE_MS ||
                        (isMediaLive && state == Player.STATE_READY)
                    )
                if (!watchdogFired && wantsToPlay && state != Player.STATE_ENDED) {
                    if (!advancedFromStart && (now - startWallMs) >= STARTUP_FRAME_WATCHDOG_MS) {
                        watchdogFired = true
                        latestOnBufferingStall(true)
                    } else if (hasStartedPlaybackState &&
                        advancedFromStart &&
                        (now - lastSeekTimestampMs) > 3_500L &&
                        (now - lastAdvanceWallMs) >= MID_STREAM_STALL_WATCHDOG_MS
                    ) {
                        watchdogFired = true
                        latestOnBufferingStall(true)
                    }
                }

                latestOnPositionTick(pos, dur, buffered)
                halfSecTicks += 1
                if (halfSecTicks >= 20 && exoPlayer.isPlaying && !isMediaLive) {
                    halfSecTicks = 0
                    latestOnProgressSnapshot(pos, dur)
                }
            }
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
                hasStartedPlaybackState = true
                lastAdvanceWallMs = System.currentTimeMillis()
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0) {
                    val label = when {
                        videoSize.height >= 2100 -> "4K UHD"
                        videoSize.height >= 1000 -> "1080p HD"
                        videoSize.height >= 700 -> "720p HD"
                        else -> "${videoSize.height}p"
                    }
                    latestOnResolutionDetected(label)
                }
            }

            override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                    lastSeekTimestampMs = System.currentTimeMillis()
                    lastAdvanceWallMs = lastSeekTimestampMs
                    lastAdvancedPosMs = newPosition.positionMs.coerceAtLeast(0L)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                latestOnPlayingChanged(false)
                latestOnPlaybackError(error.message ?: "Playback error")
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> {
                        hasStartedPlaybackState = true
                        if (exoPlayer.isCurrentMediaItemLive) latestOnLiveDetected(true)
                        if (exoPlayer.playWhenReady) latestOnPlaybackLocked()
                    }
                    Player.STATE_ENDED -> {
                        latestOnPlayingChanged(false)
                        latestOnPlaybackEnded(exoPlayer.duration.coerceAtLeast(0L))
                    }
                    else -> Unit
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                latestOnPlayingChanged(isPlaying)
                if (isPlaying) {
                    hasStartedPlaybackState = true
                    lastAdvanceWallMs = System.currentTimeMillis()
                    if (exoPlayer.isCurrentMediaItemLive) latestOnLiveDetected(true)
                    latestOnPlaybackLocked()
                } else {
                    runCatching {
                        latestOnProgressSnapshot(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                    }
                }
            }
        }
        exoPlayer.addListener(listener)

        onDispose {
            latestOnPlayerReady(null)
            latestOnPlayingChanged(false)
            runCatching {
                latestOnProgressSnapshot(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            }
            runCatching { exoPlayer.removeListener(listener) }
            runCatching { exoPlayer.release() }
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                // Prevent PlayerView from trapping Android TV D-pad or hardware Back focus
                isFocusable = false
                isFocusableInTouchMode = false
                descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                useController = false
                keepScreenOn = false
                this.resizeMode = resizeMode
                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                player = exoPlayer
            }
        },
        update = { view ->
            if (view.player !== exoPlayer) view.player = exoPlayer
            if (view.resizeMode != resizeMode) view.resizeMode = resizeMode
        },
        modifier = Modifier
            .fillMaxSize()
            .testTag("exoplayer_view")
    )
}
