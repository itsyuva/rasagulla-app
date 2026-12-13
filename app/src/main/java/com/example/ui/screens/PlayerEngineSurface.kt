package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.model.StreamSource
import com.example.model.VideoAspectMode
import com.example.repository.RasagullaRepository
import com.example.repository.UniversalExtractor
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import java.io.ByteArrayInputStream
import java.util.concurrent.TimeUnit

private val AD_HOST_KEYWORDS = listOf(
    "doubleclick", "googlesyndication", "adservice", "popads", "popcash",
    "propellerads", "exoclick", "juicyads", "clickadu", "adsterra",
    "hilltopads", "trafficjunky", "monetag", "adnxs", "taboola", "outbrain",
    "mgid", "revcontent", "tsyndicate", "acscdn", "onclickalgo"
)

private val TRUSTED_EMBED_HOSTS = listOf(
    "playallu.xyz", "vnstream.net", "abyssplayer.com",
    "abysscdn.com", "vimeo.com", "vimeocdn.com"
)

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

    val resizeMode = when (aspectMode) {
        VideoAspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        VideoAspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        VideoAspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    }

    // Derive a single reusable streaming OkHttpClient (shares connection pool & dispatcher)
    val streamingClient = remember(httpClient) {
        httpClient.newBuilder()
            .retryOnConnectionFailure(true)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    var isCurrentlyBuffering by remember(source.url) { mutableStateOf(true) }
    var hasStartedPlaybackState by remember(source.url) { mutableStateOf(false) }
    var lastSeekTimestampMs by remember(source.url) { mutableLongStateOf(0L) }

    val exoPlayer = remember(source.url) {
        val headers = LinkedHashMap<String, String>(source.requestHeaders.size + 1).apply {
            put("User-Agent", RasagullaRepository.USER_AGENT)
            putAll(source.requestHeaders)
        }

        val okHttpFactory = OkHttpDataSource.Factory(streamingClient)
            .setDefaultRequestProperties(headers)
        val dataSourceFactory = DefaultDataSource.Factory(context, okHttpFactory)
        val errorPolicy = DefaultLoadErrorHandlingPolicy(4)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
            .setLoadErrorHandlingPolicy(errorPolicy)

        // Adaptive Bitrate (ABR) track selection: starts fast and adapts smoothly instead of stalling on a locked max variant
        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setAllowVideoMixedMimeTypeAdaptiveness(true)
                    .setAllowVideoNonSeamlessAdaptiveness(true)
                    .clearVideoSizeConstraints()
            )
        }
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000, // minBufferMs (smooth playback without blowing Android TV RAM)
                40_000, // maxBufferMs
                2_000,  // bufferForPlaybackMs (fast start)
                4_000   // bufferForPlaybackAfterRebufferMs (avoids rapid stutter loop)
            )
            .setBackBuffer(8_000, true)
            .setTargetBufferBytes(20 * 1024 * 1024) // 20 MB hard cap prevents TV OOM crashes
            .setPrioritizeTimeOverSizeThresholds(false)
            .build()
        val bandwidthMeter = DefaultBandwidthMeter.Builder(context)
            .setInitialBitrateEstimate(5_000_000L)
            .build()

        val isHlsSource = source.url.contains(".m3u8", ignoreCase = true) ||
            source.url.contains("/hls/", ignoreCase = true) ||
            source.quality.contains("HLS", ignoreCase = true)

        val mediaItemBuilder = MediaItem.Builder().setUri(source.url)
        if (isHlsSource) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }
        val mediaItem = mediaItemBuilder.build()

        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setBandwidthMeter(bandwidthMeter)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
            .apply {
                if (isHlsSource) {
                    val hlsSource = HlsMediaSource.Factory(dataSourceFactory)
                        .setAllowChunklessPreparation(true)
                        .setLoadErrorHandlingPolicy(errorPolicy)
                        .createMediaSource(mediaItem)
                    setMediaSource(hlsSource)
                } else {
                    setMediaItem(mediaItem)
                }
                if (resumePositionMs > 0L) {
                    seekTo(resumePositionMs)
                }
                setPlaybackSpeed(playbackSpeed)
                playWhenReady = true
                prepare()
            }
    }

    LaunchedEffect(exoPlayer, playbackSpeed) {
        runCatching { exoPlayer.setPlaybackSpeed(playbackSpeed) }
    }

    // Real continuous-buffering watchdog: fires if playback stays frozen in STATE_BUFFERING
    // for >= 6.5s (or initial load >= 9.5s), even when ExoPlayer never leaves STATE_BUFFERING.
    LaunchedEffect(exoPlayer, isCurrentlyBuffering, hasStartedPlaybackState) {
        if (!isCurrentlyBuffering) return@LaunchedEffect
        val thresholdMs = if (hasStartedPlaybackState) 6_500L else 9_500L
        delay(thresholdMs)
        val now = System.currentTimeMillis()
        val stillBuffering = runCatching {
            exoPlayer.playWhenReady && exoPlayer.playbackState == Player.STATE_BUFFERING
        }.getOrDefault(false)
        if (isCurrentlyBuffering && stillBuffering && now - lastSeekTimestampMs > 2_500L) {
            onBufferingStall(true)
        }
    }

    // Periodic 500ms ticker for smooth progress scrubber + Live detection + Up Next + 10s persistence
    LaunchedEffect(exoPlayer) {
        onPlayerReady(exoPlayer)
        var halfSecTicks = 0
        while (true) {
            delay(500L)
            runCatching {
                val isMediaLive = exoPlayer.isCurrentMediaItemLive ||
                    (exoPlayer.isPlaying && exoPlayer.duration == C.TIME_UNSET)
                if (isMediaLive) onLiveDetected(true)
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.coerceAtLeast(0L)
                val buffered = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                onPositionTick(pos, dur, buffered)
                halfSecTicks += 1
                if (halfSecTicks >= 20 && exoPlayer.isPlaying && !isMediaLive) {
                    halfSecTicks = 0
                    onProgressSnapshot(pos, dur)
                }
            }
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0) {
                    val label = when {
                        videoSize.height >= 2100 -> "4K UHD"
                        videoSize.height >= 1000 -> "1080p HD"
                        videoSize.height >= 700 -> "720p HD"
                        else -> "${videoSize.height}p"
                    }
                    onResolutionDetected(label)
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                    lastSeekTimestampMs = System.currentTimeMillis()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isCurrentlyBuffering = false
                onPlayingChanged(false)
                onPlaybackError(error.message ?: "Playback error")
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    isCurrentlyBuffering = false
                    hasStartedPlaybackState = true
                    if (exoPlayer.isCurrentMediaItemLive) onLiveDetected(true)
                    if (exoPlayer.playWhenReady) onPlaybackLocked()
                } else if (playbackState == Player.STATE_BUFFERING) {
                    isCurrentlyBuffering = true
                    val now = System.currentTimeMillis()
                    if (hasStartedPlaybackState && exoPlayer.playWhenReady && now - lastSeekTimestampMs > 2_000L) {
                        onBufferingStall(false)
                    }
                } else if (playbackState == Player.STATE_ENDED) {
                    isCurrentlyBuffering = false
                    onPlayingChanged(false)
                    onPlaybackEnded(exoPlayer.duration.coerceAtLeast(0L))
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                onPlayingChanged(isPlaying)
                if (isPlaying) {
                    isCurrentlyBuffering = false
                    hasStartedPlaybackState = true
                    if (exoPlayer.isCurrentMediaItemLive) onLiveDetected(true)
                    onPlaybackLocked()
                } else {
                    runCatching {
                        onProgressSnapshot(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                    }
                }
            }
        }
        exoPlayer.addListener(listener)

        onDispose {
            onPlayerReady(null)
            onPlayingChanged(false)
            runCatching {
                onProgressSnapshot(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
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
                useController = false
                keepScreenOn = false
                this.resizeMode = resizeMode
                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                player = exoPlayer
            }
        },
        update = { view ->
            if (view.player !== exoPlayer) {
                view.player = exoPlayer
            }
            if (view.resizeMode != resizeMode) {
                view.resizeMode = resizeMode
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .testTag("exoplayer_view")
    )
}

/**
 * Stage 5: In-app ad-blocked & popup-blocked full-screen Sandboxed Embed WebView.
 * Blocks popups (setSupportMultipleWindows(false)), off-origin ad redirects, and ad network hosts.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun SandboxedEmbedWebView(
    embedUrl: String,
    referer: String? = null,
    modifier: Modifier = Modifier
) {
    val allowedHost = remember(embedUrl) {
        runCatching { Uri.parse(embedUrl).host.orEmpty().lowercase() }.getOrDefault("")
    }

    AndroidView(
        factory = { ctx ->
            runCatching {
                WebView(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.BLACK)
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        javaScriptCanOpenWindowsAutomatically = false
                        setSupportMultipleWindows(false)
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        allowFileAccess = false
                        allowContentAccess = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        userAgentString = UniversalExtractor.DESKTOP_USER_AGENT
                    }
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val target = request?.url ?: return true
                            val scheme = target.scheme?.lowercase().orEmpty()
                            if (scheme != "http" && scheme != "https") return true
                            val targetHost = target.host?.lowercase().orEmpty()
                            if (AD_HOST_KEYWORDS.any { targetHost.contains(it) }) return true
                            val trustedPlayerHost = TRUSTED_EMBED_HOSTS.any { targetHost.contains(it) }
                            // Block pop-under top-frame redirects away from the embed origin
                            if (request.isForMainFrame && allowedHost.isNotBlank() && !trustedPlayerHost &&
                                !targetHost.endsWith(allowedHost) && !allowedHost.endsWith(targetHost)
                            ) {
                                return true
                            }
                            return false
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val host = request?.url?.host?.lowercase().orEmpty()
                            if (AD_HOST_KEYWORDS.any { host.contains(it) }) {
                                return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                            }
                            return super.shouldInterceptRequest(view, request)
                        }
                    }
                    if (!referer.isNullOrBlank()) {
                        loadUrl(embedUrl, mapOf("Referer" to referer))
                    } else {
                        loadUrl(embedUrl)
                    }
                }
            }.getOrElse {
                // Android TV devices without/updating Android System WebView: fail gracefully without crashing
                FrameLayout(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.BLACK)
                }
            }
        },
        update = { view ->
            val webView = view as? WebView ?: return@AndroidView
            runCatching {
                if (webView.url != embedUrl && embedUrl.startsWith("http")) {
                    if (!referer.isNullOrBlank()) {
                        webView.loadUrl(embedUrl, mapOf("Referer" to referer))
                    } else {
                        webView.loadUrl(embedUrl)
                    }
                }
            }
        },
        onRelease = { view ->
            val webView = view as? WebView ?: return@AndroidView
            runCatching {
                webView.stopLoading()
                webView.onPause()
                webView.loadUrl("about:blank")
                webView.destroy()
            }
        },
        modifier = modifier
    )
}
