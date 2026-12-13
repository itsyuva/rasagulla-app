package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import com.example.ui.theme.RasagullaIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.MainActivity
import com.example.R
import com.example.model.ClusterNode
import com.example.model.Episode
import com.example.model.FailoverTelemetryState
import com.example.model.PlaybackUxHelpers
import com.example.model.SleepTimerMode
import com.example.model.StreamExtractionStage
import com.example.model.StreamResolveState
import com.example.model.StreamSource
import com.example.model.TvSourceProvider
import com.example.model.VideoAspectMode
import com.example.repository.RasagullaRepository
import com.example.repository.UniversalExtractor
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.RasagullaThumbnail
import com.example.ui.components.SpriteLoop
import com.example.ui.components.SpritePlaybackMode
import com.example.ui.components.StreamSourceRow
import com.example.ui.components.WatchedEmeraldDot
import com.example.ui.components.tvFocusGlow
import com.example.ui.components.tvRailCenterOnFocus
import com.example.ui.theme.FailoverAmber
import com.example.ui.theme.JuicyGlassBorder
import com.example.ui.theme.JuicyGlassSurface
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.TabularNumTextStyle
import com.example.viewmodel.RasagullaViewModel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class QuickDrawerTab {
    EPISODES,
    SOURCES
}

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
    val playerShowEpisodes by viewModel.playerShowEpisodes.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val watchedUrls by viewModel.watchedEpisodeUrls.collectAsStateWithLifecycle()
    val tmdbArtworkMap by viewModel.tmdbArtworkByShow.collectAsStateWithLifecycle()

    val progressByUrl = remember(watchHistory) {
        watchHistory.associate { h ->
            val ratio = if (h.durationMs > 0L) (h.positionMs.toFloat() / h.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
            h.episodeUrl to ratio
        }
    }

    var selectedIndex by remember { mutableIntStateOf(0) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var showServerSheet by remember { mutableStateOf(false) }
    var showQuickDrawer by remember { mutableStateOf(false) }
    var quickDrawerTab by remember { mutableStateOf(QuickDrawerTab.EPISODES) }
    var isLandscape by remember { mutableStateOf(false) }
    var failoverState by remember { mutableStateOf(FailoverTelemetryState.HIDDEN) }
    var preservedSeekMs by remember(episodeUrl) { mutableLongStateOf(resumePositionMs) }
    var isSwitchingProvider by remember(episodeUrl) { mutableStateOf(false) }
    val recentStallTimestamps = remember(episodeUrl, selectedIndex) { mutableListOf<Long>() }
    val failedStreamUrls = remember(episodeUrl) { mutableSetOf<String>() }
    val failedCanonicalKeys = remember(episodeUrl) { mutableSetOf<String>() }
    val failedHosts = remember(episodeUrl) { mutableSetOf<String>() }
    val attemptedProviders = remember(episodeUrl) { mutableSetOf<TvSourceProvider>() }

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
    val backButtonFocusRequester = remember { FocusRequester() }
    val playerSourceRowFocusRequester = remember { FocusRequester() }
    val quickDrawerPrimaryFocusRequester = remember { FocusRequester() }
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
    val hasQuickSwitchRow = !effectiveIsLive && ((isMovieStream && streams.size > 1) || !isMovieStream)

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
        runCatching {
            val dur = player.duration.coerceAtLeast(0L)
            val raw = (player.currentPosition + deltaMs).coerceAtLeast(0L)
            val target = if (dur > 0L) raw.coerceAtMost(dur) else raw
            player.seekTo(target)
            currentPosMs = target
            gestureFeedbackText = if (deltaMs < 0L) "⏪ -10s" else "⏩ +10s"
        }
    }

    fun togglePlayPause() {
        val player = activeExoPlayer ?: return
        runCatching {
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
    }

    fun openQuickDrawer(preferredTab: QuickDrawerTab? = null) {
        val hasEpisodesTab = playerShowEpisodes.isNotEmpty() && !effectiveIsLive && !isMovieStream
        quickDrawerTab = when {
            preferredTab == QuickDrawerTab.EPISODES && hasEpisodesTab -> QuickDrawerTab.EPISODES
            preferredTab == QuickDrawerTab.SOURCES -> QuickDrawerTab.SOURCES
            hasEpisodesTab -> QuickDrawerTab.EPISODES
            else -> QuickDrawerTab.SOURCES
        }
        showQuickDrawer = true
        hudVisible = false
        isPausedBurnInDimmed = false
    }

    // Hardware/TV Back & Escape handler:
    // Dismisses Quick Drawer, Server Sheet, or Up Next card if open, otherwise IMMEDIATELY exits
    // the player cleanly back to the Show screen on every single press (no focus traps).
    fun handleBackOrEscape() {
        if (showQuickDrawer) {
            showQuickDrawer = false
            bumpHudActivity(reveal = true)
        } else if (showServerSheet) {
            showServerSheet = false
            bumpHudActivity(reveal = true)
        } else if (showUpNextCard) {
            upNextDismissed = true
            bumpHudActivity(reveal = true)
        } else {
            onBack()
        }
    }

    val latestHandleBackOrEscape by rememberUpdatedState(::handleBackOrEscape)

    // Register global Activity-level dispatchKeyEvent Back interceptor BEFORE WebView or child views
    // can swallow KEYCODE_BACK / KEYCODE_ESCAPE / KEYCODE_BUTTON_B on Android TV remotes!
    DisposableEffect(activity) {
        val mainAct = activity as? MainActivity
        mainAct?.playerBackKeyHandler = {
            latestHandleBackOrEscape()
            true
        }
        onDispose {
            mainAct?.playerBackKeyHandler = null
        }
    }

    BackHandler(enabled = !showServerSheet) {
        handleBackOrEscape()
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

    // Focus bottom scrubber (for direct streams) or top source bar (for embeds) whenever HUD is revealed
    LaunchedEffect(hudVisible, currentSource?.isDirectVideo, currentSource?.url, playbackError) {
        if (showQuickDrawer) {
            delay(60L)
            runCatching { quickDrawerPrimaryFocusRequester.requestFocus() }
        } else if (hudVisible && !showServerSheet && playbackError == null) {
            delay(50L)
            if (currentSource?.isDirectVideo == true) {
                if (!isTopBarFocused) {
                    runCatching { scrubberFocusRequester.requestFocus() }
                }
            } else if (currentSource != null) {
                if (!isTopBarFocused) {
                    val focusedSource = runCatching {
                        if (hasQuickSwitchRow) {
                            playerSourceRowFocusRequester.requestFocus()
                            true
                        } else false
                    }.getOrDefault(false)
                    if (!focusedSource) {
                        runCatching { backButtonFocusRequester.requestFocus() }
                    }
                }
            }
        } else if (!hudVisible) {
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(showQuickDrawer) {
        if (showQuickDrawer) {
            delay(70L)
            runCatching { quickDrawerPrimaryFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(episodeUrl) {
        selectedIndex = 0
        playbackError = null
        showQuickDrawer = false
        failoverState = FailoverTelemetryState.HIDDEN
        playbackEnded = false
        upNextDismissed = false
        upNextCountdown = 10
        prefetchedNextUrl = null
        isPausedBurnInDimmed = false
        failedStreamUrls.clear()
        failedCanonicalKeys.clear()
        failedHosts.clear()
        attemptedProviders.clear()
        attemptedProviders.add(selectedTvSource)
        bumpHudActivity(reveal = true)
        if (!isLive) {
            viewModel.loadPlayerEpisodesForShow(showTitle, episodeUrl)
        }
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
    LaunchedEffect(hudVisible, isActivelyPlaying, hudInteractionTick, showServerSheet, showQuickDrawer, playbackError) {
        if (hudVisible && isActivelyPlaying && !showServerSheet && !showQuickDrawer && playbackError == null) {
            delay(5_000L)
            hudVisible = false
        }
    }

    // 10-second radial countdown for Auto-Next Binge Engine
    LaunchedEffect(showUpNextCard, nextEpisode?.url) {
        if (showUpNextCard) {
            val targetNext = nextEpisode ?: return@LaunchedEffect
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
            runCatching { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
            runCatching {
                activity?.window?.let { win ->
                    win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    val lp = win.attributes
                    lp.screenBrightness = -1f // restore system brightness
                    win.attributes = lp
                }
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

                // Global Hardware TV Remote Media Keys & Escape (work regardless of HUD visibility)
                when (keyEvent.key) {
                    Key.Escape -> {
                        handleBackOrEscape()
                        return@onPreviewKeyEvent true
                    }
                    Key.MediaPlayPause -> {
                        if (activeExoPlayer != null) {
                            togglePlayPause()
                            return@onPreviewKeyEvent true
                        }
                    }
                    Key.MediaPlay -> {
                        val player = activeExoPlayer
                        if (player != null) {
                            runCatching { player.play() }
                            gestureFeedbackText = "▶ Playing"
                            bumpHudActivity(reveal = true)
                            return@onPreviewKeyEvent true
                        }
                    }
                    Key.MediaPause -> {
                        val player = activeExoPlayer
                        if (player != null) {
                            runCatching { player.pause() }
                            gestureFeedbackText = "❚❚ Paused"
                            bumpHudActivity(reveal = true)
                            return@onPreviewKeyEvent true
                        }
                    }
                    Key.MediaFastForward, Key.MediaSkipForward -> {
                        if (activeExoPlayer != null && !effectiveIsLive) {
                            seekRelative(10_000L)
                            bumpHudActivity(reveal = true)
                            return@onPreviewKeyEvent true
                        }
                    }
                    Key.MediaRewind, Key.MediaSkipBackward -> {
                        if (activeExoPlayer != null && !effectiveIsLive) {
                            seekRelative(-10_000L)
                            bumpHudActivity(reveal = true)
                            return@onPreviewKeyEvent true
                        }
                    }
                    Key.MediaNext -> {
                        val next = nextEpisode
                        if (next != null && !effectiveIsLive) {
                            onPlayNextEpisode(next)
                            return@onPreviewKeyEvent true
                        }
                    }
                    else -> Unit
                }

                // When Quick Drawer is OPEN: let drawer children handle D-Pad natively (Escape/Back handled above)
                if (showQuickDrawer) {
                    return@onPreviewKeyEvent false
                }

                // When HUD is HIDDEN: handle remote seek, play/pause + reveal, Up -> HUD, Down -> Quick Drawer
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
                        Key.DirectionUp -> {
                            bumpHudActivity(reveal = true)
                            true
                        }
                        Key.DirectionDown -> {
                            if (playbackError == null && (streams.isNotEmpty() || playerShowEpisodes.isNotEmpty())) {
                                openQuickDrawer()
                            } else {
                                bumpHudActivity(reveal = true)
                            }
                            true
                        }
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.Spacebar -> {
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
                        if (!isTopBarFocused && !isScrubberFocused) {
                            if (currentSource?.isDirectVideo == true && playbackError == null) {
                                runCatching { scrubberFocusRequester.requestFocus() }.isSuccess
                            } else if (hasQuickSwitchRow) {
                                runCatching { playerSourceRowFocusRequester.requestFocus() }.isSuccess
                            } else {
                                runCatching { backButtonFocusRequester.requestFocus() }.isSuccess
                            }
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
                                failedStreamUrls.clear()
                                failedCanonicalKeys.clear()
                                failedHosts.clear()
                                attemptedProviders.clear()
                                attemptedProviders.add(selectedTvSource)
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
                            Icon(RasagullaIcons.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.open_in_browser))
                        }
                    }
                }
            }

            is StreamResolveState.Ready -> {
                if (currentSource != null && currentSource.isDirectVideo) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        key(currentSource.url) {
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
                                    // Silent Up Next preload at 85% completion (or final 2 min) for zero-wait launch
                                    val upcoming = nextEpisode
                                    if (
                                        !effectiveIsLive &&
                                        upcoming != null &&
                                        PlaybackUxHelpers.shouldPreloadNextEpisode(pos, dur) &&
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
                                    recentStallTimestamps.removeAll { now - it > 25_000L }
                                    recentStallTimestamps.add(now)
                                    if (immediateFailover || recentStallTimestamps.size >= 2) {
                                        recentStallTimestamps.clear()
                                        val failedUrl = currentSource.url
                                        val failedKey = UniversalExtractor.canonicalStreamKey(failedUrl)
                                        val failedHost = UniversalExtractor.normalizedBaseHost(failedUrl)
                                        failedStreamUrls.add(failedUrl)
                                        failedCanonicalKeys.add(failedKey)
                                        if (failedHost.isNotBlank()) failedHosts.add(failedHost)
                                        attemptedProviders.add(selectedTvSource)

                                        val keepPos = currentPosMs.coerceAtLeast(preservedSeekMs)
                                        fun isDistinctUntested(src: StreamSource): Boolean {
                                            val k = UniversalExtractor.canonicalStreamKey(src.url)
                                            val h = UniversalExtractor.normalizedBaseHost(src.url)
                                            return src.url !in failedStreamUrls &&
                                                k !in failedCanonicalKeys &&
                                                (h.isBlank() || h !in failedHosts)
                                        }

                                        // 1. Prefer next untested direct stream on a GENUINELY DIFFERENT host
                                        val nextDistinctDirectIdx = streams.indices.firstOrNull { idx ->
                                            idx != selectedIndex &&
                                                streams[idx].isDirectVideo &&
                                                isDistinctUntested(streams[idx])
                                        }
                                        // 2. Last-resort untested in-app embed mirror (only after all direct providers tried)
                                        val nextEmbedIdx = streams.indices.firstOrNull { idx ->
                                            idx != selectedIndex &&
                                                !streams[idx].isDirectVideo &&
                                                isDistinctUntested(streams[idx])
                                        }

                                        fun cascadeProviders(remaining: List<TvSourceProvider>) {
                                            val nextProv = remaining.firstOrNull()
                                            if (nextProv == null) {
                                                isSwitchingProvider = false
                                                if (nextEmbedIdx != null) {
                                                    preservedSeekMs = keepPos
                                                    failoverState = FailoverTelemetryState.SWITCHING
                                                    gestureFeedbackText = "Trying backup HD feed…"
                                                    selectedIndex = nextEmbedIdx
                                                } else {
                                                    failoverState = FailoverTelemetryState.HIDDEN
                                                    playbackError = "Stream paused — press ▼ to pick another server."
                                                }
                                                return
                                            }
                                            isSwitchingProvider = true
                                            attemptedProviders.add(nextProv)
                                            failoverState = FailoverTelemetryState.SWITCHING
                                            gestureFeedbackText = "Switching to ${nextProv.shortLabel}…"
                                            viewModel.switchPlayerTvSource(
                                                showTitle = showTitle,
                                                episodeTitle = title,
                                                provider = nextProv,
                                                excludedCanonicalKeys = failedCanonicalKeys.toSet(),
                                                excludedHosts = failedHosts.toSet()
                                            ) { ok, msg ->
                                                if (ok) {
                                                    isSwitchingProvider = false
                                                    selectedIndex = 0
                                                    playbackError = null
                                                    gestureFeedbackText = PlaybackUxHelpers.sanitizePlayerStatusMessage(msg)
                                                } else {
                                                    // Provider had no distinct working stream (e.g. duplicate dead host) -> skip immediately!
                                                    cascadeProviders(remaining.drop(1))
                                                }
                                            }
                                        }

                                        if (nextDistinctDirectIdx != null) {
                                            preservedSeekMs = keepPos
                                            failoverState = FailoverTelemetryState.SWITCHING
                                            gestureFeedbackText = "Switching to faster HD server…"
                                            selectedIndex = nextDistinctDirectIdx
                                        } else if (!isMovieStream && !effectiveIsLive && !isSwitchingProvider) {
                                            preservedSeekMs = keepPos
                                            val isThrottledHost = UniversalExtractor.isThrottledOrUnreliableCdn(failedUrl)
                                            val preferredOrder = if (isThrottledHost) {
                                                listOf(TvSourceProvider.BACKUP, TvSourceProvider.TAMILSIRAGU, TvSourceProvider.TAMILDHOOL)
                                            } else {
                                                listOf(TvSourceProvider.TAMILDHOOL, TvSourceProvider.TAMILSIRAGU, TvSourceProvider.BACKUP)
                                            }
                                            val untestedProviders = preferredOrder.filter { it != selectedTvSource && it !in attemptedProviders }
                                            cascadeProviders(untestedProviders)
                                        } else if (nextEmbedIdx != null) {
                                            preservedSeekMs = keepPos
                                            failoverState = FailoverTelemetryState.SWITCHING
                                            gestureFeedbackText = "Trying backup HD feed…"
                                            selectedIndex = nextEmbedIdx
                                        } else {
                                            failoverState = FailoverTelemetryState.HIDDEN
                                            playbackError = "Stream paused — press ▼ to pick another server."
                                        }
                                    }
                                },
                                onPlaybackError = { errMsg ->
                                    val failedUrl = currentSource.url
                                    val failedKey = UniversalExtractor.canonicalStreamKey(failedUrl)
                                    val failedHost = UniversalExtractor.normalizedBaseHost(failedUrl)
                                    failedStreamUrls.add(failedUrl)
                                    failedCanonicalKeys.add(failedKey)
                                    if (failedHost.isNotBlank()) failedHosts.add(failedHost)
                                    attemptedProviders.add(selectedTvSource)

                                    val keepPos = currentPosMs.coerceAtLeast(preservedSeekMs)
                                    fun isDistinctUntested(src: StreamSource): Boolean {
                                        val k = UniversalExtractor.canonicalStreamKey(src.url)
                                        val h = UniversalExtractor.normalizedBaseHost(src.url)
                                        return src.url !in failedStreamUrls &&
                                            k !in failedCanonicalKeys &&
                                            (h.isBlank() || h !in failedHosts)
                                    }

                                    val nextDirectIdx = streams.indices.firstOrNull { idx ->
                                        idx != selectedIndex &&
                                            streams[idx].isDirectVideo &&
                                            isDistinctUntested(streams[idx])
                                    }
                                    val nextEmbedIdx = streams.indices.firstOrNull { idx ->
                                        idx != selectedIndex &&
                                            !streams[idx].isDirectVideo &&
                                            isDistinctUntested(streams[idx])
                                    }

                                    fun cascadeProvidersOnError(remaining: List<TvSourceProvider>) {
                                        val nextProv = remaining.firstOrNull()
                                        if (nextProv == null) {
                                            isSwitchingProvider = false
                                            if (nextEmbedIdx != null) {
                                                preservedSeekMs = keepPos
                                                failoverState = FailoverTelemetryState.SWITCHING
                                                gestureFeedbackText = "Trying backup HD feed…"
                                                selectedIndex = nextEmbedIdx
                                            } else {
                                                failoverState = FailoverTelemetryState.HIDDEN
                                                playbackError = PlaybackUxHelpers.sanitizePlayerStatusMessage(errMsg)
                                            }
                                            return
                                        }
                                        isSwitchingProvider = true
                                        attemptedProviders.add(nextProv)
                                        failoverState = FailoverTelemetryState.SWITCHING
                                        gestureFeedbackText = "Switching to ${nextProv.shortLabel}…"
                                        viewModel.switchPlayerTvSource(
                                            showTitle = showTitle,
                                            episodeTitle = title,
                                            provider = nextProv,
                                            excludedCanonicalKeys = failedCanonicalKeys.toSet(),
                                            excludedHosts = failedHosts.toSet()
                                        ) { ok, msg ->
                                            if (ok) {
                                                isSwitchingProvider = false
                                                selectedIndex = 0
                                                playbackError = null
                                                gestureFeedbackText = PlaybackUxHelpers.sanitizePlayerStatusMessage(msg)
                                            } else {
                                                cascadeProvidersOnError(remaining.drop(1))
                                            }
                                        }
                                    }

                                    if (nextDirectIdx != null) {
                                        preservedSeekMs = keepPos
                                        failoverState = FailoverTelemetryState.SWITCHING
                                        gestureFeedbackText = "Switching to faster HD server…"
                                        selectedIndex = nextDirectIdx
                                    } else if (!isMovieStream && !effectiveIsLive && !isSwitchingProvider) {
                                        preservedSeekMs = keepPos
                                        val preferredOrder = listOf(
                                            TvSourceProvider.BACKUP,
                                            TvSourceProvider.TAMILSIRAGU,
                                            TvSourceProvider.TAMILDHOOL
                                        )
                                        val untestedProviders = preferredOrder.filter { it != selectedTvSource && it !in attemptedProviders }
                                        cascadeProvidersOnError(untestedProviders)
                                    } else if (nextEmbedIdx != null) {
                                        preservedSeekMs = keepPos
                                        failoverState = FailoverTelemetryState.SWITCHING
                                        gestureFeedbackText = "Trying backup HD feed…"
                                        selectedIndex = nextEmbedIdx
                                    } else {
                                        failoverState = FailoverTelemetryState.HIDDEN
                                        playbackError = PlaybackUxHelpers.sanitizePlayerStatusMessage(errMsg)
                                    }
                                }
                            )
                        }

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
                                                runCatching {
                                                    activity?.window?.let { win ->
                                                        val lp = win.attributes
                                                        lp.screenBrightness = nextBright
                                                        win.attributes = lp
                                                    }
                                                }
                                                gestureFeedbackText = "☀ Brightness ${(nextBright * 100f).roundToInt()}%"
                                            } else if (audioManager != null) {
                                                runCatching {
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
                                        }
                                    )
                                }
                                .testTag("player_gesture_layer")
                        )
                    }
                } else if (currentSource != null) {
                    // Stage 5 (Absolute Last Resort): Zero-click autoplaying WebView with strict 5s frame check
                    key(currentSource.url) {
                        SandboxedEmbedWebView(
                            embedUrl = currentSource.url,
                            referer = currentSource.requestHeaders["Referer"],
                            onPageReady = {
                                if (failoverState == FailoverTelemetryState.SWITCHING) {
                                    failoverState = FailoverTelemetryState.LOCKED
                                }
                            },
                            onEmbedFailed = { errMsg ->
                                val failedUrl = currentSource.url
                                val failedKey = UniversalExtractor.canonicalStreamKey(failedUrl)
                                val failedHost = UniversalExtractor.normalizedBaseHost(failedUrl)
                                failedStreamUrls.add(failedUrl)
                                failedCanonicalKeys.add(failedKey)
                                if (failedHost.isNotBlank()) failedHosts.add(failedHost)
                                attemptedProviders.add(selectedTvSource)

                                val nextUntestedIdx = streams.indices.firstOrNull { idx ->
                                    val cand = streams[idx]
                                    val k = UniversalExtractor.canonicalStreamKey(cand.url)
                                    val h = UniversalExtractor.normalizedBaseHost(cand.url)
                                    idx != selectedIndex &&
                                        cand.url !in failedStreamUrls &&
                                        k !in failedCanonicalKeys &&
                                        (h.isBlank() || h !in failedHosts)
                                }
                                if (nextUntestedIdx != null) {
                                    failoverState = FailoverTelemetryState.SWITCHING
                                    gestureFeedbackText = "Embed failed — trying next source..."
                                    selectedIndex = nextUntestedIdx
                                } else if (!isMovieStream && !effectiveIsLive && !isSwitchingProvider) {
                                    val nextProv = listOf(
                                        TvSourceProvider.BACKUP,
                                        TvSourceProvider.TAMILSIRAGU,
                                        TvSourceProvider.TAMILDHOOL
                                    ).firstOrNull { it != selectedTvSource && it !in attemptedProviders }
                                    if (nextProv != null) {
                                        isSwitchingProvider = true
                                        attemptedProviders.add(nextProv)
                                        failoverState = FailoverTelemetryState.SWITCHING
                                        gestureFeedbackText = "Embed failed — switching to ${nextProv.shortLabel}..."
                                        viewModel.switchPlayerTvSource(
                                            showTitle = showTitle,
                                            episodeTitle = title,
                                            provider = nextProv,
                                            excludedCanonicalKeys = failedCanonicalKeys.toSet(),
                                            excludedHosts = failedHosts.toSet()
                                        ) { ok, msg ->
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
                                } else {
                                    failoverState = FailoverTelemetryState.HIDDEN
                                    playbackError = errMsg
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("player_sandboxed_embed_webview")
                        )
                    }
                }

                if (playbackError != null) {
                    val switchServerErrorFocus = remember { FocusRequester() }
                    LaunchedEffect(playbackError) {
                        delay(60L)
                        runCatching { switchServerErrorFocus.requestFocus() }
                    }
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
                                    modifier = Modifier
                                        .height(48.dp)
                                        .focusRequester(switchServerErrorFocus)
                                        .tvFocusGlow(shape = RoundedCornerShape(12.dp))
                                        .testTag("player_error_switch_server")
                                ) {
                                    Text(stringResource(R.string.player_switch_server))
                                }
                                OutlinedButton(
                                    onClick = { openExternal(episodeUrl) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .tvFocusGlow(shape = RoundedCornerShape(12.dp))
                                        .testTag("player_error_open_browser")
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
            val scrubberActive = currentSource?.isDirectVideo == true && playbackError == null
            val row1DownTarget = when {
                hasQuickSwitchRow -> playerSourceRowFocusRequester
                scrubberActive -> scrubberFocusRequester
                else -> null
            }
            val row2UpTarget = if (currentSource?.isDirectVideo == true) {
                topBarPrimaryFocusRequester
            } else {
                backButtonFocusRequester
            }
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
                    .onFocusChanged { isTopBarFocused = it.hasFocus },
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
                        .focusRequester(backButtonFocusRequester)
                        .safeDpadNav(down = row1DownTarget)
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
                            .safeDpadNav(down = row1DownTarget)
                            .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                            .clickable {
                                runCatching {
                                    activeExoPlayer?.seekToDefaultPosition()
                                    activeExoPlayer?.play()
                                }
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
                            .safeDpadNav(down = row1DownTarget)
                            .tvFocusGlow(shape = RoundedCornerShape(999.dp))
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
                                imageVector = RasagullaIcons.Speed,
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
                            .safeDpadNav(down = row1DownTarget)
                            .tvFocusGlow(shape = RoundedCornerShape(999.dp))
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
                                imageVector = RasagullaIcons.Bedtime,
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
                            .safeDpadNav(down = row1DownTarget)
                            .tvFocusGlow(shape = RoundedCornerShape(999.dp))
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
                                imageVector = RasagullaIcons.AspectRatio,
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
                        runCatching {
                            activity?.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            }
                        }
                        bumpHudActivity(reveal = true)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .safeDpadNav(down = row1DownTarget)
                        .tvFocusGlow(shape = CircleShape)
                        .testTag("player_rotate_button")
                ) {
                    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.14f)) {
                        Icon(
                            imageVector = RasagullaIcons.ScreenRotation,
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
                            .safeDpadNav(down = row1DownTarget)
                            .tvFocusGlow(shape = CircleShape)
                            .testTag("player_servers_button")
                    ) {
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.14f)) {
                            Icon(
                                imageVector = RasagullaIcons.Dns,
                                contentDescription = stringResource(R.string.player_switch_server),
                                tint = Color.White,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
                }

                // Inline Quick-Switch Pill Row: Manual Movie Mirror Switcher OR TV Multi-Source Switcher
                if (hasQuickSwitchRow) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 52.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isMovieStream && streams.size > 1) {
                            val clampedSelected = selectedIndex.coerceIn(0, (streams.size.coerceAtMost(4) - 1).coerceAtLeast(0))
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
                                        .then(
                                            if (idx == clampedSelected) Modifier.focusRequester(playerSourceRowFocusRequester)
                                            else Modifier
                                        )
                                        .safeDpadNav(
                                            up = row2UpTarget,
                                            down = if (scrubberActive) scrubberFocusRequester else null
                                        )
                                        .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                        .clickable {
                                            if (idx != selectedIndex) {
                                                failedStreamUrls.remove(streams[idx].url)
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
                                        .then(
                                            if (isActive) Modifier.focusRequester(playerSourceRowFocusRequester)
                                            else Modifier
                                        )
                                        .safeDpadNav(
                                            up = row2UpTarget,
                                            down = if (scrubberActive) scrubberFocusRequester else null
                                        )
                                        .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                        .clickable {
                                            if (!isSwitchingProvider && provider != selectedTvSource) {
                                                failedStreamUrls.clear()
                                                failedCanonicalKeys.clear()
                                                failedHosts.clear()
                                                attemptedProviders.clear()
                                                attemptedProviders.add(provider)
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
                                imageVector = if (isActivelyPlaying) RasagullaIcons.Pause else Icons.Rounded.PlayArrow,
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
                                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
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
                                            val targetUp = if (hasQuickSwitchRow) playerSourceRowFocusRequester else topBarPrimaryFocusRequester
                                            runCatching { targetUp.requestFocus() }.isSuccess
                                        }
                                        Key.DirectionDown -> {
                                            openQuickDrawer()
                                            true
                                        }
                                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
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

                // Helpful 10-foot remote hint strip + Quick Drawer touch pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (effectiveIsLive) {
                            "OK Play/Pause • ▲ Controls • ▼ Sources"
                        } else {
                            "◀ ▶ Seek ±10s • OK Play/Pause • ▲ Controls • ▼ Episodes & Sources"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.68f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (activeResolutionLabel.isNotBlank()) {
                            Text(
                                text = activeResolutionLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = LiveEmerald
                            )
                        }
                        if (streams.isNotEmpty() || playerShowEpisodes.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = JuicyGlassSurface,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                modifier = Modifier
                                    .clickable { openQuickDrawer() }
                                    .testTag("player_open_quick_drawer_pill")
                            ) {
                                Text(
                                    text = if (playerShowEpisodes.isNotEmpty() && !effectiveIsLive && !isMovieStream) {
                                        "▼ Episodes & Sources"
                                    } else {
                                        "▼ Sources"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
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
        // IN-PLAYER QUICK DRAWER (D-Pad Down — Non-blocking overlay so video keeps playing!)
        AnimatedVisibility(
            visible = showQuickDrawer && playbackError == null,
            enter = slideInVertically(animationSpec = tween(220)) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(animationSpec = tween(180)) { it } + fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            val showTmdbArt = tmdbArtworkMap[viewModel.tmdbCacheKey(showTitle)]
            val showTmdbUrl = showTmdbArt?.backdropUrl ?: showTmdbArt?.posterUrl ?: ""
            InPlayerQuickDrawer(
                activeTab = quickDrawerTab,
                episodes = if (!effectiveIsLive && !isMovieStream) playerShowEpisodes else emptyList(),
                currentEpisodeUrl = episodeUrl,
                showTitle = showTitle,
                showTmdbUrl = showTmdbUrl,
                fallbackPosterUrl = thumbnailUrl,
                watchedUrls = watchedUrls,
                progressByUrl = progressByUrl,
                streams = streams,
                selectedStreamIndex = selectedIndex,
                selectedTvSource = selectedTvSource,
                showProviderSwitcher = !effectiveIsLive && !isMovieStream,
                showTechnicalDetails = showStreamStats,
                primaryTabFocusRequester = quickDrawerPrimaryFocusRequester,
                onSelectTab = { quickDrawerTab = it },
                onClose = {
                    showQuickDrawer = false
                    bumpHudActivity(reveal = true)
                },
                onFocusEpisode = { ep -> viewModel.warmUpEpisodeStream(ep) },
                onSelectEpisode = { ep ->
                    showQuickDrawer = false
                    if (ep.url != episodeUrl) {
                        onPlayNextEpisode(ep)
                    } else {
                        bumpHudActivity(reveal = true)
                    }
                },
                onSelectStream = { index, source ->
                    showQuickDrawer = false
                    playbackError = null
                    failedStreamUrls.remove(source.url)
                    failedCanonicalKeys.remove(UniversalExtractor.canonicalStreamKey(source.url))
                    failedHosts.remove(UniversalExtractor.normalizedBaseHost(source.url))
                    preservedSeekMs = currentPosMs.coerceAtLeast(preservedSeekMs)
                    bumpHudActivity(reveal = true)
                    failoverState = FailoverTelemetryState.SWITCHING
                    selectedIndex = index
                },
                onSelectProvider = { provider ->
                    if (provider != selectedTvSource && !isSwitchingProvider) {
                        showQuickDrawer = false
                        isSwitchingProvider = true
                        preservedSeekMs = currentPosMs.coerceAtLeast(preservedSeekMs)
                        failoverState = FailoverTelemetryState.SWITCHING
                        gestureFeedbackText = "Switching to ${provider.shortLabel}…"
                        viewModel.switchPlayerTvSource(
                            showTitle = showTitle,
                            episodeTitle = title,
                            provider = provider
                        ) { ok, msg ->
                            isSwitchingProvider = false
                            if (ok) {
                                selectedIndex = 0
                                playbackError = null
                            }
                            gestureFeedbackText = PlaybackUxHelpers.sanitizePlayerStatusMessage(msg)
                        }
                    }
                }
            )
        }
    }

    if (showServerSheet && streams.isNotEmpty()) {
        val activeServerRowFocus = remember(selectedIndex) { FocusRequester() }
        LaunchedEffect(showServerSheet) {
            delay(80L)
            runCatching { activeServerRowFocus.requestFocus() }
        }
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
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.Escape) {
                            showServerSheet = false
                            bumpHudActivity(reveal = true)
                            true
                        } else false
                    }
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
                    itemsIndexed(streams, key = { idx, src -> "${src.url}#$idx" }) { index, source ->
                        StreamSourceRow(
                            source = source,
                            index = index,
                            showTechnicalDetails = showStreamStats,
                            isSelected = index == selectedIndex,
                            onClick = {
                                showServerSheet = false
                                playbackError = null
                                failedStreamUrls.remove(source.url)
                                failedCanonicalKeys.remove(UniversalExtractor.canonicalStreamKey(source.url))
                                failedHosts.remove(UniversalExtractor.normalizedBaseHost(source.url))
                                preservedSeekMs = currentPosMs.coerceAtLeast(preservedSeekMs)
                                bumpHudActivity(reveal = true)
                                failoverState = FailoverTelemetryState.SWITCHING
                                selectedIndex = index
                            },
                            modifier = Modifier
                                .then(if (index == selectedIndex) Modifier.focusRequester(activeServerRowFocus) else Modifier)
                                .testTag("stream_option_$index")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun InPlayerQuickDrawer(
    activeTab: QuickDrawerTab,
    episodes: List<Episode>,
    currentEpisodeUrl: String,
    showTitle: String,
    showTmdbUrl: String,
    fallbackPosterUrl: String,
    watchedUrls: Set<String>,
    progressByUrl: Map<String, Float>,
    streams: List<StreamSource>,
    selectedStreamIndex: Int,
    selectedTvSource: TvSourceProvider,
    showProviderSwitcher: Boolean,
    showTechnicalDetails: Boolean,
    primaryTabFocusRequester: FocusRequester,
    onSelectTab: (QuickDrawerTab) -> Unit,
    onClose: () -> Unit,
    onFocusEpisode: (Episode) -> Unit,
    onSelectEpisode: (Episode) -> Unit,
    onSelectStream: (Int, StreamSource) -> Unit,
    onSelectProvider: (TvSourceProvider) -> Unit,
    modifier: Modifier = Modifier
) {
    val episodeStripState = rememberLazyListState()
    val hasEpisodes = episodes.isNotEmpty()
    val effectiveTab = if (activeTab == QuickDrawerTab.EPISODES && !hasEpisodes) {
        QuickDrawerTab.SOURCES
    } else {
        activeTab
    }

    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = Color(0xEB090B14),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("player_quick_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Drawer Header Tabs + Close Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasEpisodes) {
                        val selected = effectiveTab == QuickDrawerTab.EPISODES
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) Color.White else JuicyGlassSurface,
                            border = BorderStroke(1.dp, if (selected) Color.White else JuicyGlassBorder),
                            modifier = Modifier
                                .focusRequester(primaryTabFocusRequester)
                                .onPreviewKeyEvent { e ->
                                    if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionUp) {
                                        onClose()
                                        true
                                    } else false
                                }
                                .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                .clickable { onSelectTab(QuickDrawerTab.EPISODES) }
                                .testTag("quick_drawer_tab_episodes")
                        ) {
                            Text(
                                text = "Episodes (${episodes.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color.Black else Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }

                    val sourcesSelected = effectiveTab == QuickDrawerTab.SOURCES
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (sourcesSelected) Color.White else JuicyGlassSurface,
                        border = BorderStroke(1.dp, if (sourcesSelected) Color.White else JuicyGlassBorder),
                        modifier = Modifier
                            .then(if (!hasEpisodes) Modifier.focusRequester(primaryTabFocusRequester) else Modifier)
                            .onPreviewKeyEvent { e ->
                                if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionUp) {
                                    onClose()
                                    true
                                } else false
                            }
                            .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                            .clickable { onSelectTab(QuickDrawerTab.SOURCES) }
                            .testTag("quick_drawer_tab_sources")
                    ) {
                        Text(
                            text = "Sources & Quality (${streams.size})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (sourcesSelected) Color.Black else Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = JuicyGlassSurface,
                    border = BorderStroke(1.dp, JuicyGlassBorder),
                    modifier = Modifier
                        .onPreviewKeyEvent { e ->
                            if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionUp) {
                                onClose()
                                true
                            } else false
                        }
                        .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                        .clickable(onClick = onClose)
                        .testTag("quick_drawer_close_button")
                ) {
                    Text(
                        text = "▲ Hide",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            if (effectiveTab == QuickDrawerTab.EPISODES && hasEpisodes) {
                LazyRow(
                    state = episodeStripState,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    itemsIndexed(episodes, key = { idx, ep -> "drawer_ep_${ep.url}#$idx" }) { idx, ep ->
                        val isPlaying = ep.url == currentEpisodeUrl
                        val isWatched = watchedUrls.contains(ep.url)
                        val progress = progressByUrl[ep.url] ?: 0f
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isPlaying) Color(0xFF1A1F33) else Color(0xFF10131F)
                            ),
                            border = BorderStroke(
                                width = if (isPlaying) 1.5.dp else 1.dp,
                                color = if (isPlaying) LiveEmerald else JuicyGlassBorder
                            ),
                            modifier = Modifier
                                .width(204.dp)
                                .tvRailCenterOnFocus(
                                    listState = episodeStripState,
                                    index = idx,
                                    onFocused = { onFocusEpisode(ep) }
                                )
                                .tvFocusGlow(shape = RoundedCornerShape(12.dp), focusedScale = 1.04f)
                                .clickable { onSelectEpisode(ep) }
                                .testTag("quick_drawer_episode_$idx")
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .background(Color(0xFF0A0C14))
                                ) {
                                    RasagullaThumbnail(
                                        primaryUrl = ep.thumbnailUrl,
                                        tmdbArtworkUrl = showTmdbUrl,
                                        fallbackPosterUrl = fallbackPosterUrl,
                                        title = ep.showTitle.ifBlank { showTitle },
                                        channel = ep.channelBadge,
                                        episodeDateBadge = ep.dateLabel,
                                        contentDescription = ep.title,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                                )
                                            )
                                    )
                                    if (isPlaying) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = LiveEmerald,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(7.dp)
                                        ) {
                                            Text(
                                                text = "PLAYING",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.Black,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else if (isWatched) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.Black.copy(alpha = 0.72f),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(7.dp)
                                        ) {
                                            WatchedEmeraldDot(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    if (ep.dateLabel.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color.Black.copy(alpha = 0.75f),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
                                        ) {
                                            Text(
                                                text = ep.dateLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (progress > 0.02f) {
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            color = if (isPlaying) LiveEmerald else MaterialTheme.colorScheme.primary,
                                            trackColor = Color.White.copy(alpha = 0.22f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(3.dp)
                                                .align(Alignment.BottomCenter)
                                        )
                                    }
                                }
                                Text(
                                    text = ep.title,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (showProviderSwitcher) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Provider",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                            TvSourceProvider.entries.forEach { provider ->
                                val isActiveProvider = provider == selectedTvSource
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isActiveProvider) LiveEmerald.copy(alpha = 0.24f) else JuicyGlassSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isActiveProvider) LiveEmerald else JuicyGlassBorder
                                    ),
                                    modifier = Modifier
                                        .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                        .clickable { onSelectProvider(provider) }
                                        .testTag("quick_drawer_provider_${provider.id}")
                                ) {
                                    Text(
                                        text = provider.shortLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isActiveProvider) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 175.dp)
                    ) {
                        itemsIndexed(streams, key = { idx, src -> "drawer_src_${src.url}#$idx" }) { idx, source ->
                            StreamSourceRow(
                                source = source,
                                index = idx,
                                showTechnicalDetails = showTechnicalDetails,
                                isSelected = idx == selectedStreamIndex,
                                onClick = { onSelectStream(idx, source) },
                                modifier = Modifier.testTag("quick_drawer_stream_$idx")
                            )
                        }
                    }
                }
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
                        Icon(RasagullaIcons.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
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
                        Icon(RasagullaIcons.OpenInBrowser, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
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
    val playNowFocusRequester = remember(nextEpisode.url) { FocusRequester() }

    LaunchedEffect(nextEpisode.url) {
        delay(80L)
        runCatching { playNowFocusRequester.requestFocus() }
    }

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
                            .height(44.dp)
                            .focusRequester(playNowFocusRequester)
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
                            .height(44.dp)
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

private fun Modifier.safeDpadNav(
    up: FocusRequester? = null,
    down: FocusRequester? = null
): Modifier = this.onPreviewKeyEvent { keyEvent ->
    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
    when (keyEvent.key) {
        Key.DirectionUp -> up != null && runCatching { up.requestFocus() }.isSuccess
        Key.DirectionDown -> down != null && runCatching { down.requestFocus() }.isSuccess
        else -> false
    }
}
