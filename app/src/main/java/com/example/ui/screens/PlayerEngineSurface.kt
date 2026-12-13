package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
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
import java.io.ByteArrayInputStream
import java.util.concurrent.TimeUnit

private val AD_HOST_KEYWORDS = listOf(
    "doubleclick", "googlesyndication", "adservice", "popads", "popcash",
    "propellerads", "exoclick", "juicyads", "clickadu", "adsterra",
    "hilltopads", "trafficjunky", "monetag", "adnxs", "taboola", "outbrain",
    "mgid", "revcontent", "tsyndicate", "acscdn", "onclickalgo"
)

private val TRUSTED_EMBED_HOSTS = listOf(
    "playallu", "vnstream", "abyssplayer", "abysscdn", "hydrax", "short.icu",
    "vimeo.com", "vimeocdn.com", "dailymotion.com", "ok.ru", "vk.com",
    "vidhide", "streamwish", "filemoon", "lulustream", "earnvids", "dood",
    "vibrantpulselab", "b-cdn.net", "bunnycdn", "vcdnx"
)

private val DISGUISED_MPEGTS_SEGMENT_EXTENSIONS = setOf(
    "dts", "jpg", "jpeg", "png", "webp", "gif", "bmp", "ico",
    "html", "htm", "txt", "js", "css", "woff", "woff2", "bin", "dat"
)

/**
 * Maps disguised HLS MPEG-TS segment URIs (such as BunnyCDN's `video0.dts` or `.jpg`/`.png`
 * anti-leech masks) to `.ts` so Media3's [DefaultHlsExtractorFactory] uses [TsExtractor]
 * instead of misclassifying `.dts` as raw DTS audio and crashing right at playback start.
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
        return delegate.createExtractor(
            effectiveUri,
            format,
            muxedCaptionFormats,
            timestampAdjuster,
            responseHeaders,
            sniffingExtractorInput,
            playerId
        )
    }

    override fun setSubtitleParserFactory(subtitleParserFactory: SubtitleParser.Factory): HlsExtractorFactory {
        delegate.setSubtitleParserFactory(subtitleParserFactory)
        return this
    }

    override fun experimentalParseSubtitlesDuringExtraction(parseSubtitlesDuringExtraction: Boolean): HlsExtractorFactory {
        delegate.experimentalParseSubtitlesDuringExtraction(parseSubtitlesDuringExtraction)
        return this
    }

    override fun getOutputTextFormat(sourceTextFormat: Format): Format {
        return delegate.getOutputTextFormat(sourceTextFormat)
    }

    companion object {
        internal fun rewriteDisguisedTsPath(path: String?): String? {
            if (path.isNullOrBlank()) return path
            val dotIdx = path.lastIndexOf('.')
            val slashIdx = path.lastIndexOf('/')
            if (dotIdx <= slashIdx || dotIdx >= path.lastIndex) return path
            val ext = path.substring(dotIdx + 1).lowercase()
            return if (ext in DISGUISED_MPEGTS_SEGMENT_EXTENSIONS) {
                path.substring(0, dotIdx) + ".ts"
            } else {
                path
            }
        }

        internal fun normalizeDisguisedTsUri(uri: Uri): Uri {
            val originalPath = uri.path ?: return uri
            val rewrittenPath = rewriteDisguisedTsPath(originalPath)
            return if (rewrittenPath != null && rewrittenPath != originalPath) {
                uri.buildUpon().path(rewrittenPath).build()
            } else {
                uri
            }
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

    // Keep latest callbacks without restarting ExoPlayer or capturing stale closures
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

    // Derive a single reusable streaming OkHttpClient (shares connection pool & dispatcher)
    val streamingClient = remember(httpClient) {
        httpClient.newBuilder()
            .retryOnConnectionFailure(true)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    var isCurrentlyBuffering by remember(source.url) { mutableStateOf(true) }
    var hasRenderedFirstFrame by remember(source.url) { mutableStateOf(false) }
    var hasStartedPlaybackState by remember(source.url) { mutableStateOf(false) }
    var lastSeekTimestampMs by remember(source.url) { mutableLongStateOf(0L) }
    var startupWatchdogFired by remember(source.url) { mutableStateOf(false) }

    val exoPlayer = remember(source.url) {
        val headers = LinkedHashMap<String, String>(source.requestHeaders.size + 1).apply {
            put("User-Agent", UniversalExtractor.DESKTOP_USER_AGENT)
            putAll(source.requestHeaders)
        }

        val okHttpFactory = OkHttpDataSource.Factory(streamingClient)
            .setDefaultRequestProperties(headers)
        val dataSourceFactory = DefaultDataSource.Factory(context, okHttpFactory)
        val errorPolicy = DefaultLoadErrorHandlingPolicy(3)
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
                1_500,  // bufferForPlaybackMs (fast first frame)
                3_500   // bufferForPlaybackAfterRebufferMs (avoids rapid stutter loop)
            )
            .setBackBuffer(8_000, true)
            .setTargetBufferBytes(20 * 1024 * 1024) // 20 MB hard cap prevents TV OOM crashes
            .setPrioritizeTimeOverSizeThresholds(false)
            .build()
        val bandwidthMeter = DefaultBandwidthMeter.Builder(context)
            .setInitialBitrateEstimate(3_000_000L)
            .build()

        val isHlsSource = UniversalExtractor.isHlsStreamUrl(source.url) ||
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

    // Strict 7-second First-Frame Decode Watchdog:
    // If playback does NOT genuinely decode frames and advance past start within 7 seconds,
    // immediately fail fast so PlayerScreen switches to a genuinely different working source/provider
    // instead of hanging at 00:00 with an infinite spinner.
    LaunchedEffect(exoPlayer, source.url) {
        val baselinePos = resumePositionMs.coerceAtLeast(0L)
        delay(7_000L)
        val snapshot = runCatching {
            Triple(
                exoPlayer.playWhenReady,
                exoPlayer.currentPosition.coerceAtLeast(0L),
                exoPlayer.playbackState
            )
        }.getOrNull() ?: return@LaunchedEffect

        val wantsToPlay = snapshot.first
        val curPos = snapshot.second
        val state = snapshot.third
        val genuinelyAdvanced = hasRenderedFirstFrame && (curPos > baselinePos + 250L || (exoPlayer.isCurrentMediaItemLive && state == Player.STATE_READY))
        if (wantsToPlay && !genuinelyAdvanced && !startupWatchdogFired) {
            startupWatchdogFired = true
            latestOnBufferingStall(true)
        }
    }

    // Strict 7-second Mid-Stream Stall Watchdog:
    // After playback has started, if ExoPlayer stays frozen in STATE_BUFFERING for 7 seconds
    // without advancing playback position, fail over fast.
    LaunchedEffect(exoPlayer, isCurrentlyBuffering, hasStartedPlaybackState) {
        if (!isCurrentlyBuffering || !hasStartedPlaybackState) return@LaunchedEffect
        val startPos = runCatching { exoPlayer.currentPosition }.getOrDefault(0L)
        delay(7_000L)
        val now = System.currentTimeMillis()
        val endState = runCatching {
            Triple(
                exoPlayer.playWhenReady && exoPlayer.playbackState == Player.STATE_BUFFERING,
                exoPlayer.currentPosition,
                exoPlayer.bufferedPosition
            )
        }.getOrNull() ?: return@LaunchedEffect

        val stillBuffering = endState.first
        val posAdvanced = (endState.second - startPos) >= 300L
        val hasBufferAhead = (endState.third - endState.second) >= 2_000L

        if (isCurrentlyBuffering && stillBuffering && !posAdvanced && !hasBufferAhead && now - lastSeekTimestampMs > 3_500L) {
            latestOnBufferingStall(true)
        }
    }

    // Periodic 500ms ticker for smooth progress scrubber + Live detection + Up Next + 10s persistence
    LaunchedEffect(exoPlayer) {
        latestOnPlayerReady(exoPlayer)
        var halfSecTicks = 0
        while (true) {
            delay(500L)
            runCatching {
                val isMediaLive = exoPlayer.isCurrentMediaItemLive ||
                    (exoPlayer.isPlaying && exoPlayer.duration == C.TIME_UNSET)
                if (isMediaLive) latestOnLiveDetected(true)
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.coerceAtLeast(0L)
                val buffered = exoPlayer.bufferedPosition.coerceAtLeast(0L)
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
                isCurrentlyBuffering = false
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
                latestOnPlayingChanged(false)
                latestOnPlaybackError(error.message ?: "Playback error")
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    isCurrentlyBuffering = false
                    hasStartedPlaybackState = true
                    if (exoPlayer.isCurrentMediaItemLive) latestOnLiveDetected(true)
                    if (exoPlayer.playWhenReady) latestOnPlaybackLocked()
                } else if (playbackState == Player.STATE_BUFFERING) {
                    // Do NOT trigger instant failover on entering STATE_BUFFERING — brief
                    // buffering during HLS startup or ABR adaptation is completely normal.
                    isCurrentlyBuffering = true
                } else if (playbackState == Player.STATE_ENDED) {
                    isCurrentlyBuffering = false
                    latestOnPlayingChanged(false)
                    latestOnPlaybackEnded(exoPlayer.duration.coerceAtLeast(0L))
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                latestOnPlayingChanged(isPlaying)
                if (isPlaying) {
                    isCurrentlyBuffering = false
                    hasStartedPlaybackState = true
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

private const val EMBED_AUTOPLAY_VERIFIER_JS = """
(function() {
  if (window.__rasagullaAutoplayInstalled) return;
  window.__rasagullaAutoplayInstalled = true;
  var confirmed = false;
  var attempts = 0;
  function tryPlayDoc(doc) {
    if (!doc) return false;
    try {
      if (window.jwplayer && typeof window.jwplayer === 'function') {
        var jw = window.jwplayer();
        if (jw) {
          if (typeof jw.getPosition === 'function' && jw.getPosition() > 0.25 &&
              typeof jw.getState === 'function' && jw.getState() === 'playing') {
            return true;
          }
          if (typeof jw.play === 'function') {
            try { jw.play(true); } catch (e) {}
          }
        }
      }
    } catch (e) {}
    try {
      var selectors = [
        '.jw-display-icon-display',
        '.jw-icon-playback',
        '.plyr__control--overlaid',
        '.vjs-big-play-button',
        'button[aria-label*="play" i]',
        '.play-button',
        '#over'
      ];
      for (var i = 0; i < selectors.length; i++) {
        var el = doc.querySelector(selectors[i]);
        if (el && el.offsetParent !== null) {
          try { el.click(); } catch (e) {}
        }
      }
      var vids = doc.querySelectorAll('video');
      for (var j = 0; j < vids.length; j++) {
        var v = vids[j];
        if (!v) continue;
        if (v.currentTime > 0.25 && !v.paused && v.readyState >= 2) {
          return true;
        }
        try {
          var p = v.play();
          if (p && typeof p.catch === 'function') {
            p.catch(function() {
              try {
                v.muted = true;
                v.play();
              } catch (e2) {}
            });
          }
        } catch (e) {}
      }
      var iframes = doc.querySelectorAll('iframe');
      for (var k = 0; k < iframes.length; k++) {
        try {
          if (iframes[k].contentDocument && tryPlayDoc(iframes[k].contentDocument)) {
            return true;
          }
        } catch (e) {}
      }
    } catch (e) {}
    return false;
  }
  var timer = setInterval(function() {
    attempts++;
    var playing = tryPlayDoc(document);
    if (playing && !confirmed) {
      confirmed = true;
      clearInterval(timer);
      try {
        if (window.RasagullaEmbedBridge && window.RasagullaEmbedBridge.onVideoPlaying) {
          window.RasagullaEmbedBridge.onVideoPlaying(1.0);
        }
      } catch (e) {}
    } else if (attempts >= 16) {
      clearInterval(timer);
    }
  }, 350);
  tryPlayDoc(document);
})();
"""

/**
 * Stage 5 (Absolute Last Resort): In-app ad-blocked, non-focus-trapping Sandboxed Embed WebView.
 * - Never steals Android TV D-pad or hardware Back focus (`isFocusable = false`).
 * - Programmatically triggers zero-click autoplay (`jwplayer().play(true)`, `<video>.play()`, overlay clicks).
 * - Enforces a strict 5-second playback verification timeout: ONLY calls `onPageReady` when real video
 *   frames advance past `0.25s`; otherwise fires `onEmbedFailed` so PlayerScreen discards the dead embed
 *   instead of freezing on an unclickable Play triangle.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun SandboxedEmbedWebView(
    embedUrl: String,
    referer: String? = null,
    onPageReady: () -> Unit = {},
    onEmbedFailed: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val latestOnPageReady by rememberUpdatedState(onPageReady)
    val latestOnEmbedFailed by rememberUpdatedState(onEmbedFailed)
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var playbackConfirmed by remember(embedUrl) { mutableStateOf(false) }
    var embedFailureFired by remember(embedUrl) { mutableStateOf(false) }

    val allowedHost = remember(embedUrl) {
        runCatching { Uri.parse(embedUrl).host.orEmpty().lowercase() }.getOrDefault("")
    }

    // Strict 5-second autoplay verification watchdog:
    // If actual video frames do NOT start advancing within 5 seconds, discard this embed as dead!
    LaunchedEffect(embedUrl) {
        delay(5_000L)
        if (!playbackConfirmed && !embedFailureFired) {
            embedFailureFired = true
            latestOnEmbedFailed("Web embed did not start playback within 5s")
        }
    }

    AndroidView(
        factory = { ctx ->
            runCatching {
                WebView(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    // CRITICAL for Android TV: NEVER steal hardware Back / D-pad focus from Compose/Activity!
                    isFocusable = false
                    isFocusableInTouchMode = false
                    descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    setBackgroundColor(android.graphics.Color.BLACK)
                    runCatching {
                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, true)
                    }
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
                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onVideoPlaying(@Suppress("UNUSED_PARAMETER") currentTimeSec: Double) {
                                mainHandler.post {
                                    if (!playbackConfirmed) {
                                        playbackConfirmed = true
                                        latestOnPageReady()
                                    }
                                }
                            }
                        },
                        "RasagullaEmbedBridge"
                    )
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            runCatching {
                                view?.evaluateJavascript(EMBED_AUTOPLAY_VERIFIER_JS, null)
                            }
                        }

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
                    tag = embedUrl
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
                if (webView.tag != embedUrl && embedUrl.startsWith("http")) {
                    webView.tag = embedUrl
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
                webView.removeJavascriptInterface("RasagullaEmbedBridge")
                webView.stopLoading()
                webView.onPause()
                webView.loadUrl("about:blank")
                webView.destroy()
            }
        },
        modifier = modifier
    )
}
