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

internal const val STARTUP_COLD_WATCHDOG_MS = 8_000L
internal const val STARTUP_SEEK_WATCHDOG_MS = 12_000L
internal const val MID_STREAM_STALL_WATCHDOG_MS = 9_000L
internal const val MIN_POSITION_ADVANCE_MS = 250L
internal const val SEEK_GRACE_MS = 4_000L

/**
 * Pure-Kotlin watchdog state machine for ExoPlayer playback health.
 *
 * Key properties:
 *  - Measures real forward playback progress (`totalAdvancedMs`) rather than comparing against
 *    `resumePositionMs`, so HLS keyframe snap-back or shorter alternate streams never false-trigger.
 *  - Only accumulates startup/stall elapsed time while `wantsToPlay && !isEnded`, so pausing for
 *    any duration and resuming never triggers a spurious failover.
 *  - Resets mid-stream stall accumulation on seek, forward progress, pause, or active playing+ready.
 */
internal class PlaybackWatchdogTracker(
    private val resumePositionMs: Long,
    initialNowMs: Long = 0L
) {
    val startupTimeoutMs: Long =
        if (resumePositionMs > 2_000L) STARTUP_SEEK_WATCHDOG_MS else STARTUP_COLD_WATCHDOG_MS

    var hasProvenPlayback: Boolean = false
        private set
    var totalAdvancedMs: Long = 0L
        private set
    var startupPlayingElapsedMs: Long = 0L
        private set
    var midStreamStallElapsedMs: Long = 0L
        private set
    var watchdogFired: Boolean = false
        private set

    private var prevPosMs: Long = -1L
    private var lastSeekWallMs: Long = initialNowMs - SEEK_GRACE_MS - 1L

    fun onSeek(nowMs: Long, newPosMs: Long) {
        lastSeekWallMs = nowMs
        midStreamStallElapsedMs = 0L
        prevPosMs = newPosMs.coerceAtLeast(0L)
    }

    fun onPlayWhenReadyChanged(playWhenReady: Boolean, nowMs: Long) {
        if (playWhenReady) {
            midStreamStallElapsedMs = 0L
            lastSeekWallMs = maxOf(lastSeekWallMs, nowMs - SEEK_GRACE_MS) // small settle grace
        }
    }

    fun onFirstFrameRendered() {
        midStreamStallElapsedMs = 0L
    }

    fun tick(
        deltaMs: Long,
        posMs: Long,
        wantsToPlay: Boolean,
        isPlaying: Boolean,
        isReady: Boolean,
        isEnded: Boolean,
        isMediaLive: Boolean,
        hasRenderedFirstFrame: Boolean,
        nowMs: Long
    ): Boolean {
        val pos = posMs.coerceAtLeast(0L)
        val safeDelta = deltaMs.coerceAtLeast(0L)

        if (prevPosMs < 0L) {
            prevPosMs = pos
        } else if (pos > prevPosMs) {
            val step = pos - prevPosMs
            if (step in 1L..5_000L) {
                totalAdvancedMs += step
            }
            if (step >= 50L) {
                midStreamStallElapsedMs = 0L
            }
            prevPosMs = pos
        } else if (pos < prevPosMs) {
            // Backward seek or live window wrap
            prevPosMs = pos
            midStreamStallElapsedMs = 0L
        }

        if (!hasProvenPlayback) {
            if ((hasRenderedFirstFrame && (totalAdvancedMs >= MIN_POSITION_ADVANCE_MS || (isMediaLive && isReady))) ||
                (isPlaying && totalAdvancedMs >= 1_000L)
            ) {
                hasProvenPlayback = true
                midStreamStallElapsedMs = 0L
            }
        }

        if (watchdogFired || !wantsToPlay || isEnded) {
            if (!wantsToPlay) {
                midStreamStallElapsedMs = 0L
            }
            return false
        }

        if (!hasProvenPlayback) {
            startupPlayingElapsedMs += safeDelta
            if (startupPlayingElapsedMs >= startupTimeoutMs) {
                watchdogFired = true
                return true
            }
        } else {
            val withinSeekGrace = (nowMs - lastSeekWallMs) <= SEEK_GRACE_MS
            if (withinSeekGrace || (isPlaying && isReady)) {
                midStreamStallElapsedMs = 0L
            } else {
                midStreamStallElapsedMs += safeDelta
                if (midStreamStallElapsedMs >= MID_STREAM_STALL_WATCHDOG_MS) {
                    watchdogFired = true
                    return true
                }
            }
        }
        return false
    }
}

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
    retryNonce: Int = 0,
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

    var hasRenderedFirstFrame by remember(source.url, retryNonce) { mutableStateOf(false) }
    var lockedReported by remember(source.url, retryNonce) { mutableStateOf(false) }
    val watchdog = remember(source.url, retryNonce) {
        PlaybackWatchdogTracker(resumePositionMs, System.currentTimeMillis())
    }

    val exoPlayer = remember(source.url, retryNonce) {
        val headers = LinkedHashMap<String, String>(source.requestHeaders.size + 1).apply {
            put("User-Agent", UniversalExtractor.DESKTOP_USER_AGENT)
            putAll(source.requestHeaders)
        }
        val okHttpFactory = OkHttpDataSource.Factory(streamingClient).setDefaultRequestProperties(headers)
        val dataSourceFactory = DefaultDataSource.Factory(context, okHttpFactory)
        val errorPolicy = DefaultLoadErrorHandlingPolicy(3)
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
                    val useChunklessPrep = !source.url.contains("b-cdn.net", ignoreCase = true) &&
                        !source.url.contains("tamils.click", ignoreCase = true)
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
            }
    }

    LaunchedEffect(exoPlayer, playbackSpeed) {
        runCatching { exoPlayer.setPlaybackSpeed(playbackSpeed) }
    }

    LaunchedEffect(exoPlayer, source.url, retryNonce) {
        latestOnPlayerReady(exoPlayer)
        var lastTickWallMs = System.currentTimeMillis()
        var halfSecTicks = 0
        while (true) {
            delay(500L)
            runCatching {
                val now = System.currentTimeMillis()
                val delta = (now - lastTickWallMs).coerceIn(0L, 2_000L)
                lastTickWallMs = now

                val isMediaLive = exoPlayer.isCurrentMediaItemLive ||
                    (exoPlayer.isPlaying && exoPlayer.duration == C.TIME_UNSET)
                if (isMediaLive) latestOnLiveDetected(true)

                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.coerceAtLeast(0L)
                val buffered = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                val wantsToPlay = exoPlayer.playWhenReady
                val state = exoPlayer.playbackState

                val shouldFailover = watchdog.tick(
                    deltaMs = delta,
                    posMs = pos,
                    wantsToPlay = wantsToPlay,
                    isPlaying = exoPlayer.isPlaying,
                    isReady = state == Player.STATE_READY,
                    isEnded = state == Player.STATE_ENDED,
                    isMediaLive = isMediaLive,
                    hasRenderedFirstFrame = hasRenderedFirstFrame,
                    nowMs = now
                )
                if (watchdog.hasProvenPlayback && !lockedReported) {
                    lockedReported = true
                    latestOnPlaybackLocked()
                }
                if (shouldFailover) {
                    latestOnBufferingStall(true)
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
                watchdog.onFirstFrameRendered()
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
                    watchdog.onSeek(System.currentTimeMillis(), newPosition.positionMs)
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                watchdog.onPlayWhenReadyChanged(playWhenReady, System.currentTimeMillis())
            }

            override fun onPlayerError(error: PlaybackException) {
                latestOnPlayingChanged(false)
                latestOnPlaybackError(error.message ?: "Playback error")
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> {
                        if (exoPlayer.isCurrentMediaItemLive) latestOnLiveDetected(true)
                        if (exoPlayer.playWhenReady && !lockedReported) {
                            lockedReported = true
                            latestOnPlaybackLocked()
                        }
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
                    if (exoPlayer.isCurrentMediaItemLive) latestOnLiveDetected(true)
                    if (!lockedReported) {
                        lockedReported = true
                        latestOnPlaybackLocked()
                    }
                } else {
                    runCatching {
                        latestOnProgressSnapshot(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                    }
                }
            }
        }
        // Attach listener BEFORE prepare() so cached/fast switches never miss early state callbacks
        exoPlayer.addListener(listener)
        exoPlayer.prepare()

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
