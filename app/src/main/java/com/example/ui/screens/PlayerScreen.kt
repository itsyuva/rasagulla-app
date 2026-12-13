package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import java.io.ByteArrayInputStream
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import java.util.concurrent.TimeUnit
import com.example.R
import com.example.model.ClusterNode
import com.example.model.Episode
import com.example.model.FailoverTelemetryState
import com.example.model.SleepTimerMode
import com.example.model.StreamExtractionStage
import com.example.model.StreamResolveState
import com.example.model.StreamSource
import com.example.model.TvSourceProvider
import com.example.model.VideoAspectMode
import com.example.repository.RasagullaRepository
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.SpriteLoop
import com.example.ui.components.SpritePlaybackMode
import com.example.ui.components.StreamSourceRow
import com.example.ui.components.tvFocusGlow
import com.example.ui.theme.FailoverAmber
import com.example.ui.theme.JuicyGlassBorder
import com.example.ui.theme.JuicyGlassSurface
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.TabularNumTextStyle
import com.example.viewmodel.RasagullaViewModel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    title: String,
    episodeUrl: String,
    showTitle: String,
    thumbnailUrl: String,
    resumePositionMs: Long,
    isLive: Boolean,
    viewModel: RasagullaViewModel,
    onBack: () -> Unit,
    onPlayNextEpisode: (Episode) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    val resolveState by viewModel.streamResolveState.collectAsStateWithLifecycle()
    val extractionStage by viewModel.extractionStage.collectAsStateWithLifecycle()
    val extractionStalled by viewModel.extractionStalled.collectAsStateWithLifecycle()
    val autoNextEnabled by viewModel.autoNextEnabled.collectAsStateWithLifecycle()
    val defaultAspectMode by viewModel.defaultAspectMode.collectAsStateWithLifecycle()
    val showStreamStats by viewModel.showStreamStats.collectAsStateWithLifecycle()
    val selectedTvSource by viewModel.selectedTvSource.collectAsStateWithLifecycle()

    var selectedIndex by remember { mutableIntStateOf(0) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var showServerSheet by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var failoverState by remember { mutableStateOf(FailoverTelemetryState.HIDDEN) }
    var preservedSeekMs by remember(episodeUrl) { mutableLongStateOf(resumePositionMs) }
    var isSwitchingProvider by remember(episodeUrl) { mutableStateOf(false) }
    val recentStallTimestamps = remember(episodeUrl, selectedIndex) { mutableListOf<Long>() }

    // Aspect Ratio, Playback Speed, Sleep Timer, 5s HUD Auto-Hide & 10-Min Pause Burn-In Guard
    var aspectMode by remember(defaultAspectMode) { mutableStateOf(defaultAspectMode) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var sleepTimerMode by remember { mutableStateOf(SleepTimerMode.OFF) }
    var sleepRemainingMs by remember { mutableLongStateOf(0L) }
    var hudVisible by remember { mutableStateOf(true) }
    var hudInteractionTick by remember { mutableIntStateOf(0) }
    var isActivelyPlaying by remember { mutableStateOf(false) }
    var isPausedBurnInDimmed by remember { mutableStateOf(false) }
    var activeResolutionLabel by remember(episodeUrl, selectedIndex) { mutableStateOf("") }

    // Mobile Touch Gesture & 2-Zone TV D-Pad Focus State
    var gestureFeedbackText by remember { mutableStateOf<String?>(null) }
    var currentBrightness by remember {
        val initial = activity?.window?.attributes?.screenBrightness
        mutableFloatStateOf(if (initial != null && initial > 0f) initial else 0.72f)
    }
    var activeExoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    val rootFocusRequester = remember { FocusRequester() }
    val scrubberFocusRequester = remember { FocusRequester() }
    val topBarPrimaryFocusRequester = remember { FocusRequester() }
    var isScrubberFocused by remember { mutableStateOf(false) }
    var isTopBarFocused by remember { mutableStateOf(false) }

    val streams: List<StreamSource> = (resolveState as? StreamResolveState.Ready)?.streams.orEmpty()
    val currentSource = streams.getOrNull(selectedIndex)
    var exoDetectedLive by remember(episodeUrl, selectedIndex) { mutableStateOf(false) }
    val effectiveIsLive = isLive || currentSource?.isLive == true || exoDetectedLive
    val isMovieStream = remember(episodeUrl, showTitle) {
        episodeUrl.contains("movierulz", ignoreCase = true) ||
            showTitle.contains("Tamil Cinema", ignoreCase = true)
    }

    // Auto-Next Binge Engine + Silent 2-Minute Pre-Fetch state
    val nextEpisode = remember(episodeUrl, showTitle, effectiveIsLive) {
        if (effectiveIsLive) null else viewModel.findNextSequentialEpisode(episodeUrl, showTitle)
    }
    val nextCameoNode = remember(nextEpisode, showTitle) {
        viewModel.findClusterNodeForShow(nextEpisode?.showTitle?.ifBlank { showTitle } ?: showTitle)
    }
    var currentPosMs by remember(episodeUrl) { mutableLongStateOf(0L) }
    var bufferedPosMs by remember(episodeUrl) { mutableLongStateOf(0L) }
    var totalDurMs by remember(episodeUrl) { mutableLongStateOf(0L) }
    var playbackEnded by remember(episodeUrl) { mutableStateOf(false) }
    var upNextDismissed by remember(episodeUrl) { mutableStateOf(false) }
    var upNextCountdown by remember(episodeUrl) { mutableIntStateOf(10) }
    var prefetchedNextUrl by remember(episodeUrl) { mutableStateOf<String?>(null) }

    LaunchedEffect(effectiveIsLive) {
        if (effectiveIsLive && sleepTimerMode == SleepTimerMode.END_OF_EPISODE) {
            sleepTimerMode = SleepTimerMode.OFF
        }
    }

    val sleepSuppressesUpNext = sleepTimerMode == SleepTimerMode.END_OF_EPISODE
    val showUpNextCard = autoNextEnabled &&
        !effectiveIsLive &&
        !sleepSuppressesUpNext &&
        nextEpisode != null &&
        !upNextDismissed &&
        (playbackEnded || (totalDurMs > 60_000L && (totalDurMs - currentPosMs) in 1L..30_000L))

    fun bumpHudActivity(reveal: Boolean = true) {
        isPausedBurnInDimmed = false
        if (reveal) hudVisible = true
        hudInteractionTick += 1
    }

    fun seekRelative(deltaMs: Long) {
        val player = activeExoPlayer ?: return
        if (effectiveIsLive) return
        val dur = player.duration.coerceAtLeast(0L)
        val raw = (player.currentPosition + deltaMs).coerceAtLeast(0L)
        val target = if (dur > 0L) raw.coerceAtMost(dur) else raw
        player.seekTo(target)
        currentPosMs = target
        gestureFeedbackText = if (deltaMs < 0L) "⏪ -10s" else "⏩ +10s"
    }

    fun togglePlayPause() {
        val player = activeExoPlayer ?: return
        if (player.isPlaying) {
            player.pause()
            gestureFeedbackText = "❚❚ Paused"
            bumpHudActivity(reveal = true)
        } else {
            player.play()
            gestureFeedbackText = "▶ Playing"
            bumpHudActivity(reveal = true)
        }
    }

    // Hardware/TV Back button: hides HUD first if visible during active playback; otherwise exits player cleanly
    BackHandler(enabled = !showServerSheet) {
        if (isPausedBurnInDimmed) {
            isPausedBurnInDimmed = false
            bumpHudActivity(reveal = true)
        } else if (hudVisible && isActivelyPlaying && playbackError == null && currentSource?.isDirectVideo == true) {
            hudVisible = false
            runCatching { rootFocusRequester.requestFocus() }
        } else {
            onBack()
        }
    }

    // Smart Wake-Lock & 10-Minute Pause Burn-In Guard:
    // Keep screen awake ONLY while actively playing; when paused for 10 minutes with no remote input,
    // clear FLAG_KEEP_SCREEN_ON so Android TV screensaver/timeout kicks in and dim the OLED overlay.
    LaunchedEffect(isActivelyPlaying, hudInteractionTick) {
        val win = activity?.window
        if (isActivelyPlaying) {
            isPausedBurnInDimmed = false
            win?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            // Keep awake briefly while user interacts with paused HUD, then release after 10 min idle
            win?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            delay(10 * 60 * 1000L)
            if (!isActivelyPlaying) {
                win?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                isPausedBurnInDimmed = true
                hudVisible = false
            }
        }
    }

    // Focus the bottom progress bar cleanly whenever HUD is revealed on a direct stream
    LaunchedEffect(hudVisible, currentSource?.isDirectVideo) {
        if (hudVisible && currentSource?.isDirectVideo == true && !showServerSheet) {
            delay(50L)
            if (!isTopBarFocused) {
                runCatching { scrubberFocusRequester.requestFocus() }
            }
        } else if (!hudVisible) {
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(episodeUrl) {
        selectedIndex = 0
        playbackError = null
        failoverState = FailoverTelemetryState.HIDDEN
        playbackEnded = false
        upNextDismissed = false
        upNextCountdown = 10
        prefetchedNextUrl = null
        isPausedBurnInDimmed = false
        bumpHudActivity(reveal = true)
        val presets = viewModel.getPresetStreamsForUrl(episodeUrl)
        viewModel.resolveStreamsFor(
            pageUrl = episodeUrl,
            episodeTitle = title,
            presetStreams = presets
        )
        runCatching { rootFocusRequester.requestFocus() }
    }

    // Sleep Timer Countdown Ticker (30m / 60m -> pauses cleanly on expiry)
    LaunchedEffect(sleepTimerMode) {
        val dur = sleepTimerMode.durationMs
        if (dur != null && dur > 0L) {
            sleepRemainingMs = dur
            while (sleepRemainingMs > 0L) {
                delay(1000L)
                sleepRemainingMs = (sleepRemainingMs - 1000L).coerceAtLeast(0L)
            }
            activeExoPlayer?.pause()
            sleepTimerMode = SleepTimerMode.OFF
            hudVisible = true
            gestureFeedbackText = "🌙 Sleep Timer paused playback"
        } else {
            sleepRemainingMs = 0L
        }
    }

    // 5-Second Inactivity Auto-Hide for Player Overlay Controls during active playback (reset on any key press)
    LaunchedEffect(hudVisible, isActivelyPlaying, hudInteractionTick, showServerSheet, playbackError) {
        if (hudVisible && isActivelyPlaying && !showServerSheet && playbackError == null) {
            delay(5_000L)
            hudVisible = false
        }
    }

    // 10-second radial countdown for Auto-Next Binge Engine
    LaunchedEffect(showUpNextCard, nextEpisode?.url) {
        val targetNext = nextEpisode
        if (showUpNextCard && targetNext != null) {
            upNextCountdown = 10
            while (upNextCountdown > 0) {
                delay(1000L)
                upNextCountdown -= 1
            }
            onPlayNextEpisode(targetNext)
        }
    }

    // Automatically fade out the "Stream locked" emerald pill after 1.5s
    LaunchedEffect(failoverState) {
        if (failoverState == FailoverTelemetryState.LOCKED) {
            delay(1500L)
            failoverState = FailoverTelemetryState.HIDDEN
        }
    }

    // Transient D-pad / Gesture Feedback Pill auto-dismiss
    LaunchedEffect(gestureFeedbackText) {
        if (gestureFeedbackText != null) {
            delay(1100L)
            gestureFeedbackText = null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            activity?.window?.let { win ->
                win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val lp = win.attributes
                lp.screenBrightness = -1f // restore system brightness
                win.attributes = lp
            }
            viewModel.clearStreamState()
        }
    }

    val openExternal: (String) -> Unit = { targetUrl ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
            context.startActivity(intent)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown || showServerSheet) return@onPreviewKeyEvent false

                // Wake immediately from 10-minute pause burn-in dim on any key press
                if (isPausedBurnInDimmed) {
                    isPausedBurnInDimmed = false
                    bumpHudActivity(reveal = true)
                    return@onPreviewKeyEvent true
                }

                // Reset 5-second HUD auto-hide timer on ANY key press while HUD is visible
                if (hudVisible) {
                    hudInteractionTick += 1
                }

                // When HUD is HIDDEN: handle remote seek, play/pause + reveal, and Up/Down reveal directly
                if (!hudVisible) {
                    return@onPreviewKeyEvent when (keyEvent.key) {
                        Key.DirectionLeft -> {
                            seekRelative(-10_000L)
                            hudInteractionTick += 1
                            true
                        }
                        Key.DirectionRight -> {
                            seekRelative(10_000L)
                            hudInteractionTick += 1
                            true
                        }
                        Key.DirectionUp, Key.DirectionDown -> {
                            bumpHudActivity(reveal = true)
                            true
                        }
                        Key.DirectionCenter, Key.Enter, Key.Spacebar -> {
                            if (activeExoPlayer != null && !showUpNextCard) {
                                togglePlayPause()
                                true
                            } else {
                                bumpHudActivity(reveal = true)
                                true
                            }
                        }
                        else -> false
                    }
                }

                // When HUD is VISIBLE: let focused Top Zone buttons & Bottom Scrubber handle keys natively!
                // Only handle Spacebar play/pause globally and recover focus if nothing in HUD is focused.
                when (keyEvent.key) {
                    Key.Spacebar -> {
                        if (activeExoPlayer != null) {
                            togglePlayPause()
                            true
                        } else false
                    }
                    Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight -> {
                        if (!isTopBarFocused && !isScrubberFocused && currentSource?.isDirectVideo == true) {
                            runCatching { scrubberFocusRequester.requestFocus() }.isSuccess
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            }
            .testTag("player_screen")
    ) {
        when (val state = resolveState) {
            is StreamResolveState.Idle,
            is StreamResolveState.Loading -> {
                StagedExtractionHud(
                    title = title,
                    stage = extractionStage,
                    isStalled = extractionStalled,
                    onTryBackup = { viewModel.tryBackupStreamSource(episodeUrl, isLive) },
                    onOpenBrowser = { openExternal(episodeUrl) },
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            is StreamResolveState.Error -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val presets = viewModel.getPresetStreamsForUrl(episodeUrl)
                                viewModel.resolveStreamsFor(episodeUrl, title, presets)
                            },
                            modifier = Modifier
                                .tvFocusGlow(shape = RoundedCornerShape(12.dp))
                                .testTag("player_retry_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.retry))
                        }
                        OutlinedButton(
                            onClick = { openExternal(episodeUrl) },
                            modifier = Modifier
                                .tvFocusGlow(shape = RoundedCornerShape(12.dp))
                                .testTag("player_browser_fallback_button")
                        ) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.open_in_browser))
                        }
                    }
                }
            }

            is StreamResolveState.Ready -> {
                if (currentSource != null && currentSource.isDirectVideo) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        DirectExoPlayerSurface(
                            source = currentSource,
                            aspectMode = aspectMode,
                            playbackSpeed = if (effectiveIsLive) 1f else playbackSpeed,
                            resumePositionMs = if (effectiveIsLive) 0L else preservedSeekMs,
                            httpClient = viewModel.repository.httpClient,
                            onPlayerReady = { activeExoPlayer = it },
                            onPlayingChanged = { playing ->
                                isActivelyPlaying = playing
                                if (playing) bumpHudActivity(reveal = false)
                            },
                            onLiveDetected = { detected ->
                                if (detected) exoDetectedLive = true
                            },
                            onResolutionDetected = { resLabel ->
                                activeResolutionLabel = resLabel
                            },
                            onPositionTick = { pos, dur, buffered ->
                                currentPosMs = pos
                                totalDurMs = dur
                                bufferedPosMs = buffered
                                // Silent Up Next pre-fetch during the final 2 minutes for zero-wait launch
                                val upcoming = nextEpisode
                                if (
                                    !effectiveIsLive &&
                                    upcoming != null &&
                                    dur > 120_000L &&
                                    (dur - pos) in 1L..120_000L &&
                                    prefetchedNextUrl != upcoming.url
                                ) {
                                    prefetchedNextUrl = upcoming.url
                                    viewModel.prefetchNextEpisodeStreams(upcoming)
                                }
                            },
                            onProgressSnapshot = { pos, dur ->
                                if (!effectiveIsLive && pos > 2_000L) {
                                    viewModel.saveWatchProgress(
                                        title = title,
                                        episodeUrl = episodeUrl,
                                        showTitle = showTitle,
                                        thumbnailUrl = thumbnailUrl,
                                        positionMs = pos,
                                        durationMs = dur
                                    )
                                }
                            },
                            onPlaybackEnded = { dur ->
                                playbackEnded = true
                                isActivelyPlaying = false
                                hudVisible = true
                                if (!effectiveIsLive && sleepTimerMode == SleepTimerMode.END_OF_EPISODE) {
                                    sleepTimerMode = SleepTimerMode.OFF
                                    gestureFeedbackText = "🌙 Paused at end of episode"
                                }
                                if (!effectiveIsLive && dur > 0L) {
                                    viewModel.saveWatchProgress(
                                        title = title,
                                        episodeUrl = episodeUrl,
                                        showTitle = showTitle,
                                        thumbnailUrl = thumbnailUrl,
                                        positionMs = dur,
                                        durationMs = dur
                                    )
                                }
                            },
                            onPlaybackLocked = {
                                if (failoverState == FailoverTelemetryState.SWITCHING) {
                                    failoverState = FailoverTelemetryState.LOCKED
                                }
                            },
                            onBufferingStall = { immediateFailover ->
                                val now = System.currentTimeMillis()
                                recentStallTimestamps.removeAll { now - it > 20_000L }
                                recentStallTimestamps.add(now)
                                if (immediateFailover || recentStallTimestamps.size >= 2) {
                                    recentStallTimestamps.clear()
                                    val keepPos = currentPosMs.coerceAtLeast(preservedSeekMs)
                                    val isSlowDramiyos = currentSource.url.contains("dramiyos-cdn.com", ignoreCase = true)
                                    // 1. Prefer next direct stream on a DIFFERENT host (never hop dramiyos -> dramiyos)
                                    val nextDistinctDirectIdx = streams.indices.firstOrNull { idx ->
                                        idx != selectedIndex &&
                                            idx > selectedIndex &&
                                            streams[idx].isDirectVideo &&
                                            (!isSlowDramiyos || !streams[idx].url.contains("dramiyos-cdn.com", ignoreCase = true))
                                    }
                                    // 2. Otherwise use a fast in-app embed mirror (e.g. Abyss / Playallu / Vimeo)
                                    val nextEmbedIdx = streams.indices.firstOrNull { idx ->
                                        idx != selectedIndex && !streams[idx].isDirectVideo
                                    }
                                    if (nextDistinctDirectIdx != null) {
                                        preservedSeekMs = keepPos
                                        failoverState = FailoverTelemetryState.SWITCHING
                                        gestureFeedbackText = "Switching to faster mirror..."
                                        selectedIndex = nextDistinctDirectIdx
                                    } else if (!isMovieStream && !effectiveIsLive && !isSwitchingProvider) {
                                        // Both TamilDhool.online and TamilSiragu share vtech-fu -> dramiyos-cdn;
                                        // when dramiyos stalls, jump directly to Backup (Arivumani / Playallu / Vimeo)
                                        // instead of switching to the same throttled dramiyos-cdn stream!
                                        val nextProvider = when {
                                            isSlowDramiyos && selectedTvSource != TvSourceProvider.BACKUP -> TvSourceProvider.BACKUP
                                            selectedTvSource == TvSourceProvider.TAMILDHOOL -> TvSourceProvider.TAMILSIRAGU
                                            selectedTvSource == TvSourceProvider.TAMILSIRAGU -> TvSourceProvider.BACKUP
                                            else -> null
                                        }
                                        if (nextProvider != null) {
                                            preservedSeekMs = keepPos
                                            isSwitchingProvider = true
                                            failoverState = FailoverTelemetryState.SWITCHING
                                            gestureFeedbackText = "Stream slow — switching to ${nextProvider.shortLabel}..."
                                            viewModel.switchPlayerTvSource(showTitle, title, nextProvider) { ok, msg ->
                                                isSwitchingProvider = false
                                                if (ok) {
                                                    selectedIndex = 0
                                                    gestureFeedbackText = msg
                                                } else if (nextEmbedIdx != null) {
                                                    selectedIndex = nextEmbedIdx
                                                    gestureFeedbackText = "Switching to backup player..."
                                                } else {
                                                    failoverState = FailoverTelemetryState.HIDDEN
                                                }
                                            }
                                        } else if (nextEmbedIdx != null) {
                                            preservedSeekMs = keepPos
                                            failoverState = FailoverTelemetryState.SWITCHING
                                            gestureFeedbackText = "Switching to backup player..."
                                            selectedIndex = nextEmbedIdx
                                        }
                                    } else if (nextEmbedIdx != null) {
                                        preservedSeekMs = keepPos
                                        failoverState = FailoverTelemetryState.SWITCHING
                                        gestureFeedbackText = "Switching to backup player..."
                                        selectedIndex = nextEmbedIdx
                                    }
                                }
                            },
                            onPlaybackError = { errMsg ->
                                val keepPos = currentPosMs.coerceAtLeast(preservedSeekMs)
                                val nextDirectIdx = streams.indices.firstOrNull { idx ->
                                    idx > selectedIndex && streams[idx].isDirectVideo
                                }
                                val nextEmbedIdx = streams.indices.firstOrNull { idx ->
                                    idx > selectedIndex && !streams[idx].isDirectVideo
                                }
                                if (nextDirectIdx != null) {
                                    preservedSeekMs = keepPos
                                    failoverState = FailoverTelemetryState.SWITCHING
                                    gestureFeedbackText = "Switching to faster mirror..."
                                    selectedIndex = nextDirectIdx
                                } else if (nextEmbedIdx != null) {
                                    // Stage 5: seamless failover into in-app sandboxed embed player
                                    preservedSeekMs = keepPos
                                    failoverState = FailoverTelemetryState.SWITCHING
                                    selectedIndex = nextEmbedIdx
                                } else if (!isMovieStream && !effectiveIsLive && selectedTvSource == TvSourceProvider.TAMILDHOOL && !isSwitchingProvider) {
                                    preservedSeekMs = keepPos
                                    isSwitchingProvider = true
                                    failoverState = FailoverTelemetryState.SWITCHING
                                    gestureFeedbackText = "Switching to TamilSiragu..."
                                    viewModel.switchPlayerTvSource(showTitle, title, TvSourceProvider.TAMILSIRAGU) { ok, msg ->
                                        isSwitchingProvider = false
                                        if (ok) {
                                            selectedIndex = 0
                                            playbackError = null
                                            gestureFeedbackText = msg
                                        } else {
                                            failoverState = FailoverTelemetryState.HIDDEN
                                            playbackError = errMsg
                                        }
                                    }
                                } else {
                                    failoverState = FailoverTelemetryState.HIDDEN
                                    playbackError = errMsg
                                }
                            }
                        )

                        // Native-Feel Mobile Touch Gesture Overlay (center video region; leaves top bar & bottom seekbar free)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 72.dp, bottom = 84.dp)
                                .pointerInput(activeExoPlayer, effectiveIsLive) {
                                    detectTapGestures(
                                        onTap = {
                                            if (hudVisible) {
                                                hudVisible = false
                                            } else {
                                                bumpHudActivity(reveal = true)
                                            }
                                        },
                                        onDoubleTap = { offset ->
                                            val player = activeExoPlayer ?: return@detectTapGestures
                                            if (effectiveIsLive) return@detectTapGestures
                                            val width = size.width.toFloat().coerceAtLeast(1f)
                                            if (offset.x < width * 0.42f) {
                                                val target = (player.currentPosition - 10_000L).coerceAtLeast(0L)
                                                player.seekTo(target)
                                                gestureFeedbackText = "⏪ -10s"
                                                bumpHudActivity(reveal = false)
                                            } else if (offset.x > width * 0.58f) {
                                                val dur = player.duration.coerceAtLeast(0L)
                                                val target = (player.currentPosition + 10_000L)
                                                    .let { if (dur > 0L) it.coerceAtMost(dur) else it }
                                                player.seekTo(target)
                                                gestureFeedbackText = "⏩ +10s"
                                                bumpHudActivity(reveal = false)
                                            } else {
                                                if (player.isPlaying) {
                                                    player.pause()
                                                    gestureFeedbackText = "❚❚ Paused"
                                                    bumpHudActivity(reveal = true)
                                                } else {
                                                    player.play()
                                                    gestureFeedbackText = "▶ Playing"
                                                    bumpHudActivity(reveal = false)
                                                }
                                            }
                                        }
                                    )
                                }
                                .pointerInput(activity, audioManager) {
                                    var isLeftSide = true
                                    var volumeAccum = 0f
                                    detectVerticalDragGestures(
                                        onDragStart = { startOffset ->
                                            isLeftSide = startOffset.x < size.width * 0.5f
                                            volumeAccum = 0f
                                        },
                                        onVerticalDrag = { _, dragAmount ->
                                            val h = size.height.toFloat().coerceAtLeast(1f)
                                            val delta = -dragAmount / h
                                            if (isLeftSide) {
                                                val nextBright = (currentBrightness + delta * 1.4f).coerceIn(0.05f, 1.0f)
                                                currentBrightness = nextBright
                                                activity?.window?.let { win ->
                                                    val lp = win.attributes
                                                    lp.screenBrightness = nextBright
                                                    win.attributes = lp
                                                }
                                                gestureFeedbackText = "☀ Brightness ${(nextBright * 100f).roundToInt()}%"
                                            } else if (audioManager != null) {
                                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                                val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                                volumeAccum += delta * maxVol * 1.35f
                                                val step = volumeAccum.toInt()
                                                if (step != 0) {
                                                    volumeAccum -= step
                                                    val nextVol = (curVol + step).coerceIn(0, maxVol)
                                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                                    val pct = ((nextVol.toFloat() / maxVol.toFloat()) * 100f).roundToInt()
                                                    gestureFeedbackText = "🔊 Volume $pct%"
                                                } else {
                                                    val pct = ((curVol.toFloat() / maxVol.toFloat()) * 100f).roundToInt()
                                                    gestureFeedbackText = "🔊 Volume $pct%"
                                                }
                                            }
                                        }
                                    )
                                }
                                .testTag("player_gesture_layer")
                        )
                    }
                } else if (currentSource != null) {
                    // Stage 5: In-app ad-blocked & popup-blocked full-screen sandboxed WebView embed fallback
                    SandboxedEmbedWebView(
                        embedUrl = currentSource.url,
                        referer = currentSource.requestHeaders["Referer"],
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("player_sandboxed_embed_webview")
                    )
                }

                if (playbackError != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.player_error_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.player_error_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.78f),
                                textAlign = TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { showServerSheet = true },
                                    modifier = Modifier.testTag("player_error_switch_server")
                                ) {
                                    Text(stringResource(R.string.player_switch_server))
                                }
                                OutlinedButton(
                                    onClick = { openExternal(episodeUrl) },
                                    modifier = Modifier.testTag("player_error_open_browser")
                                ) {
                                    Text(stringResource(R.string.open_in_browser))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top Overlay Bar (Top Zone: 5-second inactivity auto-hide; Down returns focus cleanly to Bottom Progress Bar)
        AnimatedVisibility(
            visible = hudVisible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.86f), Color.Black.copy(alpha = 0.35f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .onFocusChanged { isTopBarFocused = it.hasFocus }
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        if (keyEvent.key == Key.DirectionDown && currentSource?.isDirectVideo == true) {
                            bumpHudActivity(reveal = true)
                            runCatching { scrubberFocusRequester.requestFocus() }.isSuccess
                        } else false
                    },
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .focusProperties {
                            if (currentSource?.isDirectVideo == true) down = scrubberFocusRequester
                        }
                        .tvFocusGlow(shape = CircleShape)
                        .testTag("player_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = Color.White
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (effectiveIsLive) {
                            LivePulseBadge(label = "LIVE")
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val resSuffix = if (activeResolutionLabel.isNotBlank()) " • $activeResolutionLabel" else ""
                    val sub = currentSource?.let { "${it.label} • ${it.engineLabel}$resSuffix" } ?: showTitle
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Jump to Live Pill (Live Mode only)
                if (effectiveIsLive && currentSource?.isDirectVideo == true) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xCCEF4444),
                        border = BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.7f)),
                        modifier = Modifier
                            .height(38.dp)
                            .focusRequester(topBarPrimaryFocusRequester)
                            .focusProperties { down = scrubberFocusRequester }
                            .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                            .focusable()
                            .clickable {
                                activeExoPlayer?.seekToDefaultPosition()
                                activeExoPlayer?.play()
                                gestureFeedbackText = "● Jumped to Live"
                                bumpHudActivity(reveal = true)
                            }
                            .testTag("player_jump_to_live_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = "Jump to Live",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }

                // Playback Speed Pill (1x / 1.25x / 1.5x)
                if (currentSource?.isDirectVideo == true && !effectiveIsLive) {
                    val speedLabel = when (playbackSpeed) {
                        1.25f -> "1.25x"
                        1.5f -> "1.5x"
                        else -> "1x"
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (playbackSpeed > 1f) MaterialTheme.colorScheme.primary.copy(alpha = 0.30f) else JuicyGlassSurface,
                        border = BorderStroke(
                            1.dp,
                            if (playbackSpeed > 1f) MaterialTheme.colorScheme.primary.copy(alpha = 0.72f) else JuicyGlassBorder
                        ),
                        modifier = Modifier
                            .height(38.dp)
                            .focusRequester(topBarPrimaryFocusRequester)
                            .focusProperties { down = scrubberFocusRequester }
                            .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                            .focusable()
                            .clickable {
                                playbackSpeed = when (playbackSpeed) {
                                    1f -> 1.25f
                                    1.25f -> 1.5f
                                    else -> 1f
                                }
                                val nextLabel = when (playbackSpeed) {
                                    1.25f -> "1.25x"
                                    1.5f -> "1.5x"
                                    else -> "1x"
                                }
                                gestureFeedbackText = "Speed: $nextLabel"
                                bumpHudActivity(reveal = true)
                            }
                            .testTag("player_speed_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = "Cycle Playback Speed",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = speedLabel,
                                style = MaterialTheme.typography.labelMedium.merge(TabularNumTextStyle),
                                color = Color.White
                            )
                        }
                    }
                }

                // Sleep Timer Pill (Off -> 30m -> 60m -> End of Ep)
                if (currentSource?.isDirectVideo == true) {
                    val sleepActive = sleepTimerMode != SleepTimerMode.OFF
                    val sleepText = when {
                        sleepTimerMode == SleepTimerMode.OFF -> "Sleep"
                        sleepTimerMode == SleepTimerMode.END_OF_EPISODE -> "End Ep"
                        else -> formatSleepCountdown(sleepRemainingMs)
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (sleepActive) LiveEmerald.copy(alpha = 0.22f) else JuicyGlassSurface,
                        border = BorderStroke(
                            1.dp,
                            if (sleepActive) LiveEmerald.copy(alpha = 0.65f) else JuicyGlassBorder
                        ),
                        modifier = Modifier
                            .height(38.dp)
                            .focusProperties { down = scrubberFocusRequester }
                            .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                            .focusable()
                            .clickable {
                                val nextMode = if (effectiveIsLive && sleepTimerMode == SleepTimerMode.MIN_60) {
                                    SleepTimerMode.OFF
                                } else {
                                    sleepTimerMode.next()
                                }
                                sleepTimerMode = nextMode
                                gestureFeedbackText = when (nextMode) {
                                    SleepTimerMode.OFF -> "Sleep Timer: Off"
                                    SleepTimerMode.MIN_30 -> "🌙 Sleep Timer: 30m"
                                    SleepTimerMode.MIN_60 -> "🌙 Sleep Timer: 60m"
                                    SleepTimerMode.END_OF_EPISODE -> "🌙 Sleep: End of Episode"
                                }
                                bumpHudActivity(reveal = true)
                            }
                            .testTag("player_sleep_timer_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = "Cycle Sleep Timer",
                                tint = if (sleepActive) LiveEmerald else Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = sleepText,
                                style = MaterialTheme.typography.labelMedium.merge(TabularNumTextStyle),
                                color = if (sleepActive) LiveEmerald else Color.White
                            )
                        }
                    }
                }

                // Aspect Ratio Toggle Pill (Fit / Fill / Zoom)
                if (currentSource?.isDirectVideo == true) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = JuicyGlassSurface,
                        border = BorderStroke(1.dp, JuicyGlassBorder),
                        modifier = Modifier
                            .height(38.dp)
                            .focusProperties { down = scrubberFocusRequester }
                            .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                            .focusable()
                            .clickable {
                                aspectMode = aspectMode.next()
                                gestureFeedbackText = "Aspect: ${aspectMode.label}"
                                bumpHudActivity(reveal = true)
                            }
                            .testTag("player_aspect_ratio_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AspectRatio,
                                contentDescription = "Cycle Aspect Ratio",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = aspectMode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        isLandscape = !isLandscape
                        activity?.requestedOrientation = if (isLandscape) {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        }
                        bumpHudActivity(reveal = true)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .focusProperties {
                            if (currentSource?.isDirectVideo == true) down = scrubberFocusRequester
                        }
                        .tvFocusGlow(shape = CircleShape)
                        .testTag("player_rotate_button")
                ) {
                    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.14f)) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = "Toggle orientation",
                            tint = Color.White,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                if (streams.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            bumpHudActivity(reveal = true)
                            showServerSheet = true
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .focusProperties {
                                if (currentSource?.isDirectVideo == true) down = scrubberFocusRequester
                            }
                            .tvFocusGlow(shape = CircleShape)
                            .testTag("player_servers_button")
                    ) {
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.14f)) {
                            Icon(
                                imageVector = Icons.Rounded.Dns,
                                contentDescription = stringResource(R.string.player_switch_server),
                                tint = Color.White,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
                }

                // Inline Quick-Switch Pill Row: Manual Movie Mirror Switcher OR TV Multi-Source Switcher
                if (!effectiveIsLive) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 52.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isMovieStream && streams.size > 1) {
                            streams.take(4).forEachIndexed { idx, _ ->
                                val isActive = idx == selectedIndex
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isActive) LiveEmerald.copy(alpha = 0.28f) else JuicyGlassSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isActive) LiveEmerald.copy(alpha = 0.72f) else JuicyGlassBorder
                                    ),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .focusProperties {
                                            if (currentSource?.isDirectVideo == true) down = scrubberFocusRequester
                                        }
                                        .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                        .focusable()
                                        .clickable {
                                            if (idx != selectedIndex) {
                                                preservedSeekMs = currentPosMs.coerceAtLeast(preservedSeekMs)
                                                playbackError = null
                                                failoverState = FailoverTelemetryState.SWITCHING
                                                gestureFeedbackText = "Switched to Server ${idx + 1}"
                                                selectedIndex = idx
                                                bumpHudActivity(reveal = true)
                                            }
                                        }
                                        .testTag("player_movie_server_${idx + 1}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = "Server ${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isActive) Color.White else Color.White.copy(alpha = 0.76f)
                                        )
                                    }
                                }
                            }
                        } else if (!isMovieStream) {
                            TvSourceProvider.entries.forEach { provider ->
                                val isActive = provider == selectedTvSource
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isActive) LiveEmerald.copy(alpha = 0.28f) else JuicyGlassSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isActive) LiveEmerald.copy(alpha = 0.72f) else JuicyGlassBorder
                                    ),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .focusProperties {
                                            if (currentSource?.isDirectVideo == true) down = scrubberFocusRequester
                                        }
                                        .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                        .focusable()
                                        .clickable(enabled = !isSwitchingProvider) {
                                            if (provider != selectedTvSource) {
                                                preservedSeekMs = currentPosMs.coerceAtLeast(preservedSeekMs)
                                                isSwitchingProvider = true
                                                failoverState = FailoverTelemetryState.SWITCHING
                                                gestureFeedbackText = "Switching to ${provider.shortLabel}..."
                                                bumpHudActivity(reveal = true)
                                                viewModel.switchPlayerTvSource(showTitle, title, provider) { ok, msg ->
                                                    isSwitchingProvider = false
                                                    if (ok) {
                                                        selectedIndex = 0
                                                        playbackError = null
                                                        gestureFeedbackText = msg
                                                    } else {
                                                        failoverState = FailoverTelemetryState.HIDDEN
                                                        gestureFeedbackText = msg
                                                    }
                                                }
                                            }
                                        }
                                        .testTag("player_tv_source_${provider.id}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = provider.shortLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isActive) Color.White else Color.White.copy(alpha = 0.76f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Zone: High-Contrast Focusable Video Progress Bar & Scrubber (Left/Right -10s/+10s, OK Play/Pause, Up -> Top Bar)
        AnimatedVisibility(
            visible = hudVisible && currentSource?.isDirectVideo == true && playbackError == null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Play/Pause status badge (also clickable on touch)
                    Surface(
                        shape = CircleShape,
                        color = if (isScrubberFocused) Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(40.dp)
                            .clickable { togglePlayPause() }
                            .testTag("player_play_pause_badge")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isActivelyPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isActivelyPlaying) "Pause" else "Play",
                                tint = if (isScrubberFocused) Color.Black else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    if (effectiveIsLive) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .focusRequester(scrubberFocusRequester)
                                .focusProperties { up = topBarPrimaryFocusRequester }
                                .onFocusChanged { isScrubberFocused = it.isFocused }
                                .tvFocusGlow(shape = RoundedCornerShape(10.dp), focusedScale = 1.02f)
                                .focusable()
                                .onPreviewKeyEvent { keyEvent ->
                                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                    when (keyEvent.key) {
                                        Key.DirectionUp -> {
                                            bumpHudActivity(reveal = true)
                                            runCatching { topBarPrimaryFocusRequester.requestFocus() }.isSuccess
                                        }
                                        Key.DirectionCenter, Key.Enter -> {
                                            togglePlayPause()
                                            true
                                        }
                                        else -> false
                                    }
                                }
                                .padding(horizontal = 14.dp)
                                .testTag("player_live_progress_bar"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LivePulseBadge(label = "LIVE")
                                Text(
                                    text = if (activeResolutionLabel.isNotBlank()) "Live Broadcast • $activeResolutionLabel" else "Live HD Broadcast",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "Press ▲ for Controls",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        }
                    } else {
                        val safeDuration = totalDurMs.coerceAtLeast(1L)
                        val playedFraction = (currentPosMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                        val bufferedFraction = (bufferedPosMs.toFloat() / safeDuration.toFloat()).coerceIn(playedFraction, 1f)
                        val accentColor = MaterialTheme.colorScheme.primary

                        Text(
                            text = formatPlayerTime(currentPosMs),
                            style = MaterialTheme.typography.labelMedium.merge(TabularNumTextStyle),
                            color = Color.White,
                            modifier = Modifier.testTag("player_current_time")
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .focusRequester(scrubberFocusRequester)
                                .focusProperties { up = topBarPrimaryFocusRequester }
                                .onFocusChanged { isScrubberFocused = it.isFocused }
                                .tvFocusGlow(shape = RoundedCornerShape(12.dp), focusedScale = 1.015f)
                                .focusable()
                                .onPreviewKeyEvent { keyEvent ->
                                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                    when (keyEvent.key) {
                                        Key.DirectionLeft -> {
                                            seekRelative(-10_000L)
                                            bumpHudActivity(reveal = true)
                                            true
                                        }
                                        Key.DirectionRight -> {
                                            seekRelative(10_000L)
                                            bumpHudActivity(reveal = true)
                                            true
                                        }
                                        Key.DirectionUp -> {
                                            bumpHudActivity(reveal = true)
                                            runCatching { topBarPrimaryFocusRequester.requestFocus() }.isSuccess
                                        }
                                        Key.DirectionCenter, Key.Enter -> {
                                            togglePlayPause()
                                            true
                                        }
                                        else -> false
                                    }
                                }
                                .pointerInput(activeExoPlayer, totalDurMs) {
                                    detectTapGestures { offset ->
                                        val player = activeExoPlayer ?: return@detectTapGestures
                                        if (totalDurMs > 0L && size.width > 0) {
                                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                            val target = (totalDurMs * frac).toLong()
                                            player.seekTo(target)
                                            currentPosMs = target
                                            bumpHudActivity(reveal = true)
                                        }
                                    }
                                }
                                .pointerInput(activeExoPlayer, totalDurMs) {
                                    detectHorizontalDragGestures { change, _ ->
                                        val player = activeExoPlayer ?: return@detectHorizontalDragGestures
                                        if (totalDurMs > 0L && size.width > 0) {
                                            val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                            val target = (totalDurMs * frac).toLong()
                                            player.seekTo(target)
                                            currentPosMs = target
                                            bumpHudActivity(reveal = true)
                                        }
                                    }
                                }
                                .padding(horizontal = 8.dp)
                                .testTag("player_progress_scrubber"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val trackHeight = if (isScrubberFocused) 7.dp.toPx() else 5.dp.toPx()
                                val centerY = size.height / 2f
                                val trackTop = centerY - trackHeight / 2f
                                val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

                                // Background track
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.24f),
                                    topLeft = Offset(0f, trackTop),
                                    size = Size(size.width, trackHeight),
                                    cornerRadius = corner
                                )
                                // Buffered track
                                if (bufferedFraction > 0f) {
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = 0.48f),
                                        topLeft = Offset(0f, trackTop),
                                        size = Size(size.width * bufferedFraction, trackHeight),
                                        cornerRadius = corner
                                    )
                                }
                                // Played progress track
                                val playedWidth = (size.width * playedFraction).coerceAtLeast(0f)
                                if (playedWidth > 0f) {
                                    drawRoundRect(
                                        color = accentColor,
                                        topLeft = Offset(0f, trackTop),
                                        size = Size(playedWidth, trackHeight),
                                        cornerRadius = corner
                                    )
                                }
                                // High-contrast focusable scrubber thumb
                                val thumbRadius = if (isScrubberFocused) 10.dp.toPx() else 7.dp.toPx()
                                val thumbX = playedWidth.coerceIn(thumbRadius, (size.width - thumbRadius).coerceAtLeast(thumbRadius))
                                if (isScrubberFocused) {
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.32f),
                                        radius = thumbRadius + 5.dp.toPx(),
                                        center = Offset(thumbX, centerY)
                                    )
                                }
                                drawCircle(
                                    color = Color.White,
                                    radius = thumbRadius,
                                    center = Offset(thumbX, centerY)
                                )
                            }
                        }

                        Text(
                            text = formatPlayerTime(totalDurMs),
                            style = MaterialTheme.typography.labelMedium.merge(TabularNumTextStyle),
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.testTag("player_total_duration")
                        )
                    }
                }

                // Helpful 10-foot remote hint strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (effectiveIsLive) "OK Play/Pause • ▲ Top Controls" else "◀ ▶ Seek ±10s • OK Play/Pause • ▲ Speed / Sleep / Aspect",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.62f)
                    )
                    if (activeResolutionLabel.isNotBlank()) {
                        Text(
                            text = activeResolutionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = LiveEmerald
                        )
                    }
                }
            }
        }

        // OLED Burn-In Protection Dim Overlay after 10 minutes paused with no remote input
        if (isPausedBurnInDimmed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f))
                    .clickable {
                        isPausedBurnInDimmed = false
                        bumpHudActivity(reveal = true)
                    }
                    .testTag("player_burnin_dim_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCC0A0B14),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Text(
                        text = "Paused • Screen dimmed to protect display • Press any key to wake",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.82f),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Transient D-Pad & Touch Gesture Feedback Pill (Seek / Brightness / Volume / Aspect)
        AnimatedVisibility(
            visible = gestureFeedbackText != null,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xD40A0B14),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                modifier = Modifier.testTag("player_gesture_feedback_pill")
            ) {
                Text(
                    text = gestureFeedbackText.orEmpty(),
                    style = MaterialTheme.typography.titleMedium.merge(TabularNumTextStyle),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }

        // TOP-RIGHT JUICY GLASS FAILOVER TELEMETRY PILL
        FailoverTelemetryPill(
            state = failoverState,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 104.dp, end = 14.dp)
        )

        // DIAGNOSTIC STREAM STATS OVERLAY HUD (Settings > Playback & Metadata > Show Stream Stats Overlay)
        if (showStreamStats && currentSource != null) {
            val bufferAheadSec = ((bufferedPosMs - currentPosMs).coerceAtLeast(0L) / 1000f)
            val bufferColor = if (bufferAheadSec >= 6f) LiveEmerald else FailoverAmber
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xD4070B14),
                border = BorderStroke(1.dp, Color(0x5238BDF8)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 146.dp, end = 14.dp)
                    .widthIn(min = 210.dp, max = 290.dp)
                    .testTag("player_stream_stats_overlay")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "STREAM STATS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF38BDF8)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Source", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                        Text(
                            text = currentSource.label.take(24),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Resolution", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                        Text(
                            text = activeResolutionLabel.ifBlank { currentSource.quality },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Buffer", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                        Text(
                            text = String.format(java.util.Locale.US, "%.1fs ahead", bufferAheadSec),
                            style = MaterialTheme.typography.labelSmall.merge(TabularNumTextStyle),
                            color = bufferColor
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Transport", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                        Text(
                            text = if (currentSource.isDirectVideo) "Direct Native CDN" else "Sandboxed Embed",
                            style = MaterialTheme.typography.labelSmall,
                            color = LiveEmerald
                        )
                    }
                }
            }
        }

        // ANIMATED CHARACTER "UP NEXT" BINGE ENGINE COUNTDOWN CARD (Bottom-Right)
        val upcomingEpisode = nextEpisode
        AnimatedVisibility(
            visible = showUpNextCard,
            enter = fadeIn(tween(240)) + slideInHorizontally { it / 2 },
            exit = fadeOut(tween(200)) + slideOutHorizontally { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 74.dp)
        ) {
            if (upcomingEpisode != null) {
                UpNextBingeCard(
                    nextEpisode = upcomingEpisode,
                    cameoNode = nextCameoNode,
                    countdownSeconds = upNextCountdown,
                    onPlayNow = { onPlayNextEpisode(upcomingEpisode) },
                    onDismiss = { upNextDismissed = true }
                )
            }
        }
    }

    if (showServerSheet && streams.isNotEmpty()) {
        ModalBottomSheet(
            onDismissRequest = {
                showServerSheet = false
                bumpHudActivity(reveal = true)
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF0C0C14),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.select_stream_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(streams) { index, source ->
                        StreamSourceRow(
                            source = source,
                            isSelected = index == selectedIndex,
                            onClick = {
                                showServerSheet = false
                                playbackError = null
                                preservedSeekMs = currentPosMs.coerceAtLeast(preservedSeekMs)
                                bumpHudActivity(reveal = true)
                                failoverState = FailoverTelemetryState.SWITCHING
                                selectedIndex = index
                            },
                            modifier = Modifier.testTag("stream_option_$index")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun StagedExtractionHud(
    title: String,
    stage: StreamExtractionStage,
    isStalled: Boolean,
    onTryBackup: () -> Unit,
    onOpenBrowser: () -> Unit,
    modifier: Modifier = Modifier
) {
    val steps = listOf(
        StreamExtractionStage.FETCHING_PAGE to "Fetching episode page",
        StreamExtractionStage.RESOLVING_PRIMARY to "Resolving primary HD stream",
        StreamExtractionStage.SWITCHING_BACKUP to "Switching to backup player"
    )
    val activeIdx = steps.indexOfFirst { it.first == stage }.coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xE60B0C16),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier
            .padding(horizontal = 24.dp)
            .widthIn(min = 280.dp, max = 420.dp)
            .testTag("staged_extraction_hud")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (isStalled) "Primary stream is taking longer than expected" else "Preparing HD Stream",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                steps.forEachIndexed { idx, (_, label) ->
                    val isDone = idx < activeIdx
                    val isCurrent = idx == activeIdx
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when {
                            isDone -> {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = LiveEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            isCurrent -> {
                                CircularProgressIndicator(
                                    color = if (isStalled) FailoverAmber else MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .padding(5.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.24f))
                                )
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = when {
                                isDone -> LiveEmerald
                                isCurrent -> Color.White
                                else -> Color.White.copy(alpha = 0.42f)
                            }
                        )
                    }
                }
            }

            if (isStalled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onTryBackup,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FailoverAmber,
                            contentColor = Color(0xFF1A1000)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .tvFocusGlow(shape = RoundedCornerShape(12.dp))
                            .testTag("player_try_backup_source_button")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Try Backup Source", style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = onOpenBrowser,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, JuicyGlassBorder),
                        modifier = Modifier
                            .height(44.dp)
                            .tvFocusGlow(shape = RoundedCornerShape(12.dp))
                            .testTag("player_stalled_browser_button")
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun UpNextBingeCard(
    nextEpisode: Episode,
    cameoNode: ClusterNode,
    countdownSeconds: Int,
    onPlayNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val primaryGlow = Color(cameoNode.primaryGlowHex)
    val secondaryGlow = Color(cameoNode.secondaryGlowHex)
    val sweepFraction = (countdownSeconds / 10f).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xEB0A0B14),
        border = BorderStroke(1.dp, primaryGlow.copy(alpha = 0.55f)),
        modifier = Modifier
            .widthIn(min = 290.dp, max = 360.dp)
            .testTag("up_next_binge_card")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(width = 70.dp, height = 92.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                SpriteLoop(
                    spriteResId = cameoNode.spriteResId,
                    mode = SpritePlaybackMode.FOCUSED_9FPS,
                    primaryGlowColor = primaryGlow,
                    secondaryGlowColor = secondaryGlow,
                    compactCameo = true,
                    showFloorRimGlow = true,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.up_next_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = primaryGlow
                    )

                    Box(
                        modifier = Modifier.size(30.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = Color.White.copy(alpha = 0.16f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 3.dp.toPx())
                            )
                            drawArc(
                                color = primaryGlow,
                                startAngle = -90f,
                                sweepAngle = 360f * sweepFraction,
                                useCenter = false,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "${countdownSeconds}s",
                            style = MaterialTheme.typography.labelSmall.merge(TabularNumTextStyle),
                            color = Color.White
                        )
                    }
                }

                Text(
                    text = nextEpisode.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onPlayNow,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .tvFocusGlow(shape = RoundedCornerShape(10.dp))
                            .testTag("up_next_play_now_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.play_now),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, JuicyGlassBorder),
                        modifier = Modifier
                            .height(40.dp)
                            .tvFocusGlow(shape = RoundedCornerShape(10.dp))
                            .testTag("up_next_dismiss_button")
                    ) {
                        Text(
                            text = stringResource(R.string.dismiss),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FailoverTelemetryPill(
    state: FailoverTelemetryState,
    modifier: Modifier = Modifier
) {
    val visible = state != FailoverTelemetryState.HIDDEN
    val isLocked = state == FailoverTelemetryState.LOCKED

    val pulseTransition = rememberInfiniteTransition(label = "failover_amber_pulse")
    val amberAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "amber_dot_alpha"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(320)),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xCC0A0A12),
            border = BorderStroke(
                width = 1.dp,
                color = if (isLocked) LiveEmerald.copy(alpha = 0.45f) else FailoverAmber.copy(alpha = 0.45f)
            ),
            modifier = Modifier.testTag("failover_telemetry_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (isLocked) LiveEmerald else FailoverAmber.copy(alpha = amberAlpha)
                        )
                )
                Text(
                    text = if (isLocked) "Stream locked" else "Switching backup feed",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }
        }
    }
}

private fun formatSleepCountdown(remainingMs: Long): String {
    val totalSecs = (remainingMs / 1000L).coerceAtLeast(0L)
    val mins = totalSecs / 60L
    val secs = totalSecs % 60L
    return "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
}

private fun formatPlayerTime(ms: Long): String {
    val totalSecs = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSecs / 3600L
    val mins = (totalSecs % 3600L) / 60L
    val secs = totalSecs % 60L
    return if (hours > 0L) {
        "${hours}:${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
    } else {
        "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun DirectExoPlayerSurface(
    source: StreamSource,
    aspectMode: VideoAspectMode,
    playbackSpeed: Float,
    resumePositionMs: Long,
    httpClient: okhttp3.OkHttpClient,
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

    var isCurrentlyBuffering by remember(source.url) { mutableStateOf(true) }
    var hasStartedPlaybackState by remember(source.url) { mutableStateOf(false) }
    var lastSeekTimestampMs by remember(source.url) { mutableLongStateOf(0L) }

    val exoPlayer = remember(source.url) {
        val headers = mutableMapOf("User-Agent" to RasagullaRepository.USER_AGENT)
        headers.putAll(source.requestHeaders)

        val streamingClient = httpClient.newBuilder()
            .retryOnConnectionFailure(true)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()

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
                30_000, // minBufferMs (deep smooth buffer)
                90_000, // maxBufferMs
                2_500,  // bufferForPlaybackMs (fast start)
                5_000   // bufferForPlaybackAfterRebufferMs (avoids rapid stutter loop)
            )
            .setBackBuffer(20_000, true)
            .setPrioritizeTimeOverSizeThresholds(true)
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
        exoPlayer.setPlaybackSpeed(playbackSpeed)
    }

    // Real continuous-buffering watchdog: fires if playback stays frozen in STATE_BUFFERING
    // for >= 6.5s (or initial load >= 9.5s), even when ExoPlayer never leaves STATE_BUFFERING!
    LaunchedEffect(exoPlayer, isCurrentlyBuffering, hasStartedPlaybackState) {
        if (!isCurrentlyBuffering) return@LaunchedEffect
        val thresholdMs = if (hasStartedPlaybackState) 6_500L else 9_500L
        delay(thresholdMs)
        val now = System.currentTimeMillis()
        if (
            isCurrentlyBuffering &&
            exoPlayer.playWhenReady &&
            exoPlayer.playbackState == Player.STATE_BUFFERING &&
            now - lastSeekTimestampMs > 2_500L
        ) {
            onBufferingStall(true)
        }
    }

    // Periodic 500ms ticker for smooth progress scrubber + Live detection + Up Next + 10s persistence
    LaunchedEffect(exoPlayer) {
        onPlayerReady(exoPlayer)
        var halfSecTicks = 0
        while (true) {
            delay(500L)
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
                    onProgressSnapshot(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                }
            }
        }
        exoPlayer.addListener(listener)

        onDispose {
            onPlayerReady(null)
            onPlayingChanged(false)
            onProgressSnapshot(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                // Custom high-contrast Compose TV HUD & focusable progress bar replaces XML controller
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
private fun SandboxedEmbedWebView(
    embedUrl: String,
    referer: String? = null,
    modifier: Modifier = Modifier
) {
    val allowedHost = remember(embedUrl) {
        runCatching { Uri.parse(embedUrl).host.orEmpty().lowercase() }.getOrDefault("")
    }
    val adHostKeywords = remember {
        listOf(
            "doubleclick", "googlesyndication", "adservice", "popads", "popcash",
            "propellerads", "exoclick", "juicyads", "clickadu", "adsterra",
            "hilltopads", "trafficjunky", "monetag", "adnxs", "taboola", "outbrain",
            "mgid", "revcontent", "tsyndicate", "acscdn", "onclickalgo"
        )
    }

    AndroidView(
        factory = { ctx ->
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
                    userAgentString = com.example.repository.UniversalExtractor.DESKTOP_USER_AGENT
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
                        if (adHostKeywords.any { targetHost.contains(it) }) return true
                        val trustedPlayerHost = targetHost.contains("playallu.xyz") ||
                            targetHost.contains("vnstream.net") ||
                            targetHost.contains("abyssplayer.com") ||
                            targetHost.contains("abysscdn.com") ||
                            targetHost.contains("vimeo.com") ||
                            targetHost.contains("vimeocdn.com")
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
                        if (adHostKeywords.any { host.contains(it) }) {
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
        },
        update = { webView ->
            if (webView.url != embedUrl && embedUrl.startsWith("http")) {
                if (!referer.isNullOrBlank()) {
                    webView.loadUrl(embedUrl, mapOf("Referer" to referer))
                } else {
                    webView.loadUrl(embedUrl)
                }
            }
        },
        onRelease = { webView ->
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.destroy()
        },
        modifier = modifier
    )
}
