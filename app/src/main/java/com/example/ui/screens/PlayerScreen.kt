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
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.MainActivity
import com.example.R
import com.example.model.Episode
import com.example.model.FailoverTelemetryState
import com.example.model.PlaybackUxHelpers
import com.example.model.SleepTimerMode
import com.example.model.StreamResolveState
import com.example.model.StreamSource
import com.example.model.TvSourceProvider
import com.example.ui.components.tvFocusGlow
import com.example.ui.theme.RasagullaIcons
import com.example.ui.theme.TabularNumTextStyle
import com.example.viewmodel.RasagullaViewModel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Refactored video player screen orchestrating [PlayerFailoverController], [DirectExoPlayerSurface],
 * [SandboxedEmbedWebView] (with native media capture promotion), [PlayerTopBar], [PlayerScrubberBar],
 * [ServerPickerSheet], [InPlayerQuickDrawer], and HUD overlays.
 */
@OptIn(UnstableApi::class)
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
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }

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
            h.episodeUrl to if (h.durationMs > 0L) (h.positionMs.toFloat() / h.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
        }
    }

    val failover = remember(episodeUrl) { PlayerFailoverController() }
    var promotedStreams by remember(episodeUrl) { mutableStateOf<List<StreamSource>>(emptyList()) }
    var selectedIndex by remember(episodeUrl) { mutableIntStateOf(0) }
    var retryNonce by remember(episodeUrl) { mutableIntStateOf(0) }
    var isManualProviderSwitching by remember(episodeUrl) { mutableStateOf(false) }
    var playbackError by remember(episodeUrl) { mutableStateOf<String?>(null) }
    var showServerSheet by remember { mutableStateOf(false) }
    var showQuickDrawer by remember { mutableStateOf(false) }
    var quickDrawerTab by remember { mutableStateOf(QuickDrawerTab.EPISODES) }
    var isLandscape by remember { mutableStateOf(false) }
    var failoverState by remember(episodeUrl) { mutableStateOf(FailoverTelemetryState.HIDDEN) }
    var activePlayerProvider by remember(episodeUrl) { mutableStateOf(selectedTvSource) }
    var preservedSeekMs by remember(episodeUrl) { mutableLongStateOf(resumePositionMs) }

    var aspectMode by remember(defaultAspectMode) { mutableStateOf(defaultAspectMode) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var sleepTimerMode by remember { mutableStateOf(SleepTimerMode.OFF) }
    var sleepRemainingMs by remember { mutableLongStateOf(0L) }
    var hudVisible by remember { mutableStateOf(true) }
    var hudInteractionTick by remember { mutableIntStateOf(0) }
    var isActivelyPlaying by remember { mutableStateOf(false) }
    var isPausedBurnInDimmed by remember { mutableStateOf(false) }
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

    val baseStreams: List<StreamSource> = (resolveState as? StreamResolveState.Ready)?.streams.orEmpty()
    val streams: List<StreamSource> = remember(promotedStreams, baseStreams) {
        if (promotedStreams.isEmpty()) baseStreams else promotedStreams + baseStreams
    }
    val safeSelectedIndex = if (streams.isEmpty()) 0 else selectedIndex.coerceIn(0, streams.lastIndex)
    val currentSource = streams.getOrNull(safeSelectedIndex)
    var activeResolutionLabel by remember(episodeUrl, safeSelectedIndex, currentSource?.url) { mutableStateOf("") }
    var exoDetectedLive by remember(episodeUrl, safeSelectedIndex, currentSource?.url) { mutableStateOf(false) }
    val effectiveIsLive = isLive || currentSource?.isLive == true || exoDetectedLive
    val isMovieStream = remember(episodeUrl, showTitle) {
        episodeUrl.contains("movierulz", ignoreCase = true) || showTitle.contains("Tamil Cinema", ignoreCase = true)
    }
    val hasQuickSwitchRow = !effectiveIsLive && ((isMovieStream && streams.size > 1) || !isMovieStream)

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

    val showUpNextCard = autoNextEnabled &&
        !effectiveIsLive &&
        sleepTimerMode != SleepTimerMode.END_OF_EPISODE &&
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
            val target = (player.currentPosition + deltaMs).coerceAtLeast(0L).let { if (dur > 0L) it.coerceAtMost(dur) else it }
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
            } else {
                player.play()
                gestureFeedbackText = "▶ Playing"
            }
            bumpHudActivity(reveal = true)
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

    fun handleBackOrEscape() {
        when {
            showQuickDrawer -> { showQuickDrawer = false; bumpHudActivity(reveal = true) }
            showServerSheet -> { showServerSheet = false; bumpHudActivity(reveal = true) }
            showUpNextCard -> { upNextDismissed = true; bumpHudActivity(reveal = true) }
            else -> onBack()
        }
    }

    fun captureSeekPosition(): Long = if (currentPosMs > 2_000L) currentPosMs else preservedSeekMs

    // Single unified failover execution shared by stalls, ExoPlayer errors, and WebView failures
    fun cascadeProviders(remaining: List<TvSourceProvider>, fallbackErrorMsg: String) {
        val nextProv = remaining.firstOrNull()
        if (nextProv == null) {
            failover.isSwitchingProvider = false
            failoverState = FailoverTelemetryState.HIDDEN
            playbackError = fallbackErrorMsg
            return
        }
        failover.isSwitchingProvider = true
        failover.markProviderAttempted(nextProv)
        failoverState = FailoverTelemetryState.SWITCHING
        gestureFeedbackText = "Switching to ${nextProv.shortLabel}…"
        viewModel.switchPlayerTvSource(
            showTitle = showTitle,
            episodeTitle = title,
            provider = nextProv,
            excludedCanonicalKeys = failover.excludedCanonicalKeys(),
            excludedHosts = failover.excludedHosts(),
            persistSelection = false
        ) { ok, msg ->
            if (ok) {
                failover.isSwitchingProvider = false
                activePlayerProvider = nextProv
                promotedStreams = emptyList()
                selectedIndex = 0
                retryNonce += 1
                playbackError = null
                gestureFeedbackText = PlaybackUxHelpers.sanitizePlayerStatusMessage(msg)
            } else {
                cascadeProviders(remaining.drop(1), fallbackErrorMsg)
            }
        }
    }

    fun triggerFailover(failedUrl: String, fallbackErrorMsg: String) {
        preservedSeekMs = captureSeekPosition()
        when (val action = failover.onSourceFailed(failedUrl, safeSelectedIndex, streams, activePlayerProvider, isMovieStream, effectiveIsLive, fallbackErrorMsg)) {
            is PlayerFailoverController.FailoverAction.SwitchStream -> {
                failoverState = FailoverTelemetryState.SWITCHING
                gestureFeedbackText = action.message
                selectedIndex = action.index
            }
            is PlayerFailoverController.FailoverAction.CascadeProviders -> {
                cascadeProviders(action.providers, fallbackErrorMsg)
            }
            is PlayerFailoverController.FailoverAction.FatalError -> {
                failoverState = FailoverTelemetryState.HIDDEN
                playbackError = PlaybackUxHelpers.sanitizePlayerStatusMessage(action.message)
            }
        }
    }

    val latestHandleBackOrEscape by rememberUpdatedState(::handleBackOrEscape)
    DisposableEffect(activity) {
        val mainAct = activity as? MainActivity
        mainAct?.playerBackKeyHandler = { latestHandleBackOrEscape(); true }
        onDispose { mainAct?.playerBackKeyHandler = null }
    }
    BackHandler(enabled = !showServerSheet) { handleBackOrEscape() }

    LaunchedEffect(effectiveIsLive) {
        if (effectiveIsLive && sleepTimerMode == SleepTimerMode.END_OF_EPISODE) sleepTimerMode = SleepTimerMode.OFF
    }

    LaunchedEffect(isActivelyPlaying, hudInteractionTick) {
        val win = activity?.window
        win?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (!isActivelyPlaying) {
            delay(10 * 60 * 1000L)
            if (!isActivelyPlaying) {
                win?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                isPausedBurnInDimmed = true
                hudVisible = false
            }
        }
    }

    LaunchedEffect(selectedTvSource) {
        activePlayerProvider = selectedTvSource
    }

    LaunchedEffect(showQuickDrawer, hudVisible, currentSource?.isDirectVideo, currentSource?.url, playbackError) {
        if (showQuickDrawer) {
            delay(60L)
            runCatching { quickDrawerPrimaryFocusRequester.requestFocus() }
        } else if (hudVisible && !showServerSheet && playbackError == null) {
            delay(50L)
            if (!isTopBarFocused) {
                if (currentSource?.isDirectVideo == true) {
                    runCatching { scrubberFocusRequester.requestFocus() }
                } else if (currentSource != null) {
                    val focused = hasQuickSwitchRow && runCatching { playerSourceRowFocusRequester.requestFocus() }.isSuccess
                    if (!focused) runCatching { backButtonFocusRequester.requestFocus() }
                }
            }
        } else if (!hudVisible) {
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(episodeUrl) {
        failover.resetForEpisode(selectedTvSource)
        activePlayerProvider = selectedTvSource
        promotedStreams = emptyList()
        bumpHudActivity(reveal = true)
        if (!isLive) viewModel.loadPlayerEpisodesForShow(showTitle, episodeUrl)
        viewModel.resolveStreamsFor(episodeUrl, title, viewModel.getPresetStreamsForUrl(episodeUrl))
        runCatching { rootFocusRequester.requestFocus() }
    }

    LaunchedEffect(sleepTimerMode) {
        val dur = sleepTimerMode.durationMs
        if (dur != null && dur > 0L) {
            sleepRemainingMs = dur
            while (sleepRemainingMs > 0L) { delay(1000L); sleepRemainingMs = (sleepRemainingMs - 1000L).coerceAtLeast(0L) }
            activeExoPlayer?.pause()
            sleepTimerMode = SleepTimerMode.OFF
            hudVisible = true
            gestureFeedbackText = "🌙 Sleep Timer paused playback"
        } else sleepRemainingMs = 0L
    }

    LaunchedEffect(hudVisible, isActivelyPlaying, hudInteractionTick, showServerSheet, showQuickDrawer, playbackError) {
        if (hudVisible && isActivelyPlaying && !showServerSheet && !showQuickDrawer && playbackError == null) {
            delay(5_000L); hudVisible = false
        }
    }

    // Automatically fade out the "Stream locked" pill after 1.5s, and time out "Switching backup feed" after 12s
    LaunchedEffect(failoverState) {
        when (failoverState) {
            FailoverTelemetryState.LOCKED -> {
                delay(1_500L)
                failoverState = FailoverTelemetryState.HIDDEN
            }
            FailoverTelemetryState.SWITCHING -> {
                delay(12_000L)
                if (failoverState == FailoverTelemetryState.SWITCHING) {
                    failoverState = FailoverTelemetryState.HIDDEN
                }
            }
            FailoverTelemetryState.HIDDEN -> Unit
        }
    }

    LaunchedEffect(gestureFeedbackText) {
        if (gestureFeedbackText != null) { delay(1_600L); gestureFeedbackText = null }
    }

    LaunchedEffect(showUpNextCard, nextEpisode?.url) {
        val targetNext = nextEpisode
        if (showUpNextCard && targetNext != null) {
            upNextCountdown = 10
            while (upNextCountdown > 0) { delay(1000L); upNextCountdown -= 1 }
            onPlayNextEpisode(targetNext)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                activity?.window?.let { win ->
                    win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    win.attributes = win.attributes.apply { screenBrightness = -1f }
                }
            }
            viewModel.clearStreamState()
        }
    }

    val openExternal: (String) -> Unit = { targetUrl ->
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown || showServerSheet) return@onPreviewKeyEvent false
                if (isPausedBurnInDimmed) { isPausedBurnInDimmed = false; bumpHudActivity(reveal = true); return@onPreviewKeyEvent true }
                if (hudVisible) hudInteractionTick += 1

                when (keyEvent.key) {
                    Key.Escape -> { handleBackOrEscape(); return@onPreviewKeyEvent true }
                    Key.MediaPlayPause -> if (activeExoPlayer != null) { togglePlayPause(); return@onPreviewKeyEvent true }
                    Key.MediaPlay -> activeExoPlayer?.let { runCatching { it.play() }; gestureFeedbackText = "▶ Playing"; bumpHudActivity(true); return@onPreviewKeyEvent true }
                    Key.MediaPause -> activeExoPlayer?.let { runCatching { it.pause() }; gestureFeedbackText = "❚❚ Paused"; bumpHudActivity(true); return@onPreviewKeyEvent true }
                    Key.MediaFastForward, Key.MediaSkipForward -> if (activeExoPlayer != null && !effectiveIsLive) { seekRelative(10_000L); bumpHudActivity(true); return@onPreviewKeyEvent true }
                    Key.MediaRewind, Key.MediaSkipBackward -> if (activeExoPlayer != null && !effectiveIsLive) { seekRelative(-10_000L); bumpHudActivity(true); return@onPreviewKeyEvent true }
                    Key.MediaNext -> if (!effectiveIsLive && nextEpisode != null) { onPlayNextEpisode(nextEpisode); return@onPreviewKeyEvent true }
                    else -> Unit
                }
                if (showQuickDrawer) return@onPreviewKeyEvent false
                if (!hudVisible) {
                    return@onPreviewKeyEvent when (keyEvent.key) {
                        Key.DirectionLeft -> { seekRelative(-10_000L); hudInteractionTick += 1; true }
                        Key.DirectionRight -> { seekRelative(10_000L); hudInteractionTick += 1; true }
                        Key.DirectionUp -> { bumpHudActivity(reveal = true); true }
                        Key.DirectionDown -> {
                            if (playbackError == null && (streams.isNotEmpty() || playerShowEpisodes.isNotEmpty())) openQuickDrawer() else bumpHudActivity(true)
                            true
                        }
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.Spacebar -> {
                            if (activeExoPlayer != null && !showUpNextCard) togglePlayPause() else bumpHudActivity(true)
                            true
                        }
                        else -> false
                    }
                }
                when (keyEvent.key) {
                    Key.Spacebar -> if (activeExoPlayer != null) { togglePlayPause(); true } else false
                    Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight -> {
                        if (!isTopBarFocused && !isScrubberFocused) {
                            if (currentSource?.isDirectVideo == true && playbackError == null) runCatching { scrubberFocusRequester.requestFocus() }.isSuccess
                            else if (hasQuickSwitchRow) runCatching { playerSourceRowFocusRequester.requestFocus() }.isSuccess
                            else runCatching { backButtonFocusRequester.requestFocus() }.isSuccess
                        } else false
                    }
                    else -> false
                }
            }
            .testTag("player_screen")
    ) {
        when (val state = resolveState) {
            is StreamResolveState.Idle, is StreamResolveState.Loading -> StagedExtractionHud(
                title = title,
                stage = extractionStage,
                isStalled = extractionStalled,
                onTryBackup = { viewModel.tryBackupStreamSource(episodeUrl, isLive) },
                onOpenBrowser = { openExternal(episodeUrl) },
                modifier = Modifier.align(Alignment.Center)
            )
            is StreamResolveState.Error -> Column(
                modifier = Modifier.align(Alignment.Center).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(state.message, style = MaterialTheme.typography.titleMedium, color = Color.White, textAlign = TextAlign.Center)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            failover.resetForEpisode(selectedTvSource)
                            promotedStreams = emptyList()
                            viewModel.resolveStreamsFor(episodeUrl, title, viewModel.getPresetStreamsForUrl(episodeUrl))
                        },
                        modifier = Modifier.tvFocusGlow(shape = RoundedCornerShape(12.dp)).testTag("player_retry_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.retry))
                    }
                    OutlinedButton(onClick = { openExternal(episodeUrl) }, modifier = Modifier.tvFocusGlow(shape = RoundedCornerShape(12.dp)).testTag("player_browser_fallback_button")) {
                        Icon(RasagullaIcons.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.open_in_browser))
                    }
                }
            }
            is StreamResolveState.Ready -> {
                if (currentSource != null && currentSource.isDirectVideo) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        key(currentSource.url, retryNonce) {
                            DirectExoPlayerSurface(
                                source = currentSource,
                                aspectMode = aspectMode,
                                playbackSpeed = if (effectiveIsLive) 1f else playbackSpeed,
                                resumePositionMs = if (effectiveIsLive) 0L else preservedSeekMs,
                                httpClient = viewModel.repository.httpClient,
                                retryNonce = retryNonce,
                                onPlayerReady = { activeExoPlayer = it },
                                onPlayingChanged = { playing -> isActivelyPlaying = playing; if (playing) bumpHudActivity(reveal = false) },
                                onLiveDetected = { if (it) exoDetectedLive = true },
                                onResolutionDetected = { activeResolutionLabel = it },
                                onPositionTick = { pos, dur, buffered ->
                                    currentPosMs = pos; totalDurMs = dur; bufferedPosMs = buffered
                                    val upcoming = nextEpisode
                                    if (!effectiveIsLive && upcoming != null && com.example.model.PlaybackUxHelpers.shouldPreloadNextEpisode(pos, dur) && prefetchedNextUrl != upcoming.url) {
                                        prefetchedNextUrl = upcoming.url
                                        viewModel.prefetchNextEpisodeStreams(upcoming)
                                    }
                                },
                                onProgressSnapshot = { pos, dur ->
                                    if (!effectiveIsLive && pos > 2_000L) viewModel.saveWatchProgress(title, episodeUrl, showTitle, thumbnailUrl, pos, dur)
                                },
                                onPlaybackEnded = { dur ->
                                    playbackEnded = true; isActivelyPlaying = false; hudVisible = true
                                    if (!effectiveIsLive && sleepTimerMode == SleepTimerMode.END_OF_EPISODE) {
                                        sleepTimerMode = SleepTimerMode.OFF
                                        gestureFeedbackText = "🌙 Paused at end of episode"
                                    }
                                    if (!effectiveIsLive && dur > 0L) viewModel.saveWatchProgress(title, episodeUrl, showTitle, thumbnailUrl, dur, dur)
                                },
                                onPlaybackLocked = { if (failoverState == FailoverTelemetryState.SWITCHING) failoverState = FailoverTelemetryState.LOCKED },
                                onBufferingStall = { immediate ->
                                    if (failover.recordStallAndShouldFailover(System.currentTimeMillis(), immediate)) {
                                        triggerFailover(currentSource.url, "Stream paused — press ▼ to pick another server.")
                                    }
                                },
                                onPlaybackError = { errMsg -> triggerFailover(currentSource.url, errMsg) }
                            )
                        }
                        // Touch gesture overlay
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 72.dp, bottom = 84.dp)
                                .pointerInput(activeExoPlayer, effectiveIsLive) {
                                    detectTapGestures(
                                        onTap = { if (hudVisible) hudVisible = false else bumpHudActivity(true) },
                                        onDoubleTap = { offset ->
                                            val player = activeExoPlayer ?: return@detectTapGestures
                                            if (effectiveIsLive) return@detectTapGestures
                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                            when {
                                                offset.x < w * 0.42f -> { seekRelative(-10_000L); bumpHudActivity(false) }
                                                offset.x > w * 0.58f -> { seekRelative(10_000L); bumpHudActivity(false) }
                                                else -> togglePlayPause()
                                            }
                                        }
                                    )
                                }
                                .pointerInput(activity, audioManager) {
                                    var isLeftSide = true
                                    var volumeAccum = 0f
                                    detectVerticalDragGestures(
                                        onDragStart = { start -> isLeftSide = start.x < size.width * 0.5f; volumeAccum = 0f },
                                        onVerticalDrag = { _, dragAmount ->
                                            val delta = -dragAmount / size.height.toFloat().coerceAtLeast(1f)
                                            if (isLeftSide) {
                                                val nextBright = (currentBrightness + delta * 1.4f).coerceIn(0.05f, 1.0f)
                                                currentBrightness = nextBright
                                                runCatching { activity?.window?.let { it.attributes = it.attributes.apply { screenBrightness = nextBright } } }
                                                gestureFeedbackText = "☀ Brightness ${(nextBright * 100f).roundToInt()}%"
                                            } else if (audioManager != null) {
                                                runCatching {
                                                    val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                                    val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                                    volumeAccum += delta * maxVol * 1.35f
                                                    val step = volumeAccum.toInt()
                                                    val nextVol = if (step != 0) { volumeAccum -= step; (curVol + step).coerceIn(0, maxVol).also { audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, it, 0) } } else curVol
                                                    gestureFeedbackText = "🔊 Volume ${((nextVol.toFloat() / maxVol.toFloat()) * 100f).roundToInt()}%"
                                                }
                                            }
                                        }
                                    )
                                }
                                .testTag("player_gesture_layer")
                        )
                    }
                } else if (currentSource != null) {
                    key(currentSource.url) {
                        SandboxedEmbedWebView(
                            embedUrl = currentSource.url,
                            referer = currentSource.requestHeaders["Referer"],
                            onPageReady = { if (failoverState == FailoverTelemetryState.SWITCHING) failoverState = FailoverTelemetryState.LOCKED },
                            onNativeMediaCaptured = { capturedUrl, headers ->
                                val promoted = failover.buildPromotedNativeStream(capturedUrl, headers, streams)
                                if (promoted != null) {
                                    promotedStreams = listOf(promoted) + promotedStreams
                                    selectedIndex = 0
                                    playbackError = null
                                    failoverState = FailoverTelemetryState.SWITCHING
                                    gestureFeedbackText = "Promoted to Native HD Player"
                                }
                            },
                            onEmbedFailed = { errMsg -> triggerFailover(currentSource.url, errMsg) },
                            modifier = Modifier.fillMaxSize().testTag("player_sandboxed_embed_webview")
                        )
                    }
                }

                if (playbackError != null) {
                    val switchServerErrorFocus = remember { FocusRequester() }
                    LaunchedEffect(playbackError) { delay(60L); runCatching { switchServerErrorFocus.requestFocus() } }
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.85f)), contentAlignment = Alignment.Center) {
                        Column(modifier = Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.player_error_title), style = MaterialTheme.typography.titleLarge, color = Color.White, textAlign = TextAlign.Center)
                            Text(stringResource(R.string.player_error_hint), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.78f), textAlign = TextAlign.Center)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        failover.clearFailureForManualPick(currentSource?.url.orEmpty())
                                        playbackError = null
                                        preservedSeekMs = captureSeekPosition()
                                        failoverState = FailoverTelemetryState.SWITCHING
                                        retryNonce += 1
                                        bumpHudActivity(true)
                                    },
                                    modifier = Modifier.height(48.dp).focusRequester(switchServerErrorFocus).tvFocusGlow(shape = RoundedCornerShape(12.dp)).testTag("player_error_retry")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.retry))
                                }
                                OutlinedButton(onClick = { showServerSheet = true }, modifier = Modifier.height(48.dp).tvFocusGlow(shape = RoundedCornerShape(12.dp)).testTag("player_error_switch_server")) {
                                    Text(stringResource(R.string.player_switch_server))
                                }
                                OutlinedButton(onClick = { openExternal(episodeUrl) }, modifier = Modifier.height(48.dp).tvFocusGlow(shape = RoundedCornerShape(12.dp)).testTag("player_error_open_browser")) {
                                    Text(stringResource(R.string.open_in_browser))
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = hudVisible, enter = fadeIn(tween(180)), exit = fadeOut(tween(220)), modifier = Modifier.align(Alignment.TopCenter)) {
            PlayerTopBar(
                title = title, showTitle = showTitle, currentSource = currentSource, activeResolutionLabel = activeResolutionLabel,
                effectiveIsLive = effectiveIsLive, isMovieStream = isMovieStream, hasQuickSwitchRow = hasQuickSwitchRow,
                scrubberActive = currentSource?.isDirectVideo == true && playbackError == null,
                streams = streams, selectedIndex = safeSelectedIndex, selectedTvSource = activePlayerProvider,
                showTechnicalDetails = showStreamStats,
                playbackSpeed = playbackSpeed, sleepTimerMode = sleepTimerMode, sleepRemainingMs = sleepRemainingMs, aspectMode = aspectMode,
                backButtonFocusRequester = backButtonFocusRequester, topBarPrimaryFocusRequester = topBarPrimaryFocusRequester,
                playerSourceRowFocusRequester = playerSourceRowFocusRequester, scrubberFocusRequester = scrubberFocusRequester,
                onFocusChanged = { isTopBarFocused = it }, onBack = onBack,
                onJumpToLive = { runCatching { activeExoPlayer?.seekToDefaultPosition(); activeExoPlayer?.play() }; gestureFeedbackText = "● Jumped to Live"; bumpHudActivity(true) },
                onCycleSpeed = {
                    playbackSpeed = when (playbackSpeed) { 1f -> 1.25f; 1.25f -> 1.5f; else -> 1f }
                    gestureFeedbackText = "Speed: ${when (playbackSpeed) { 1.25f -> "1.25x"; 1.5f -> "1.5x"; else -> "1x" }}"
                    bumpHudActivity(true)
                },
                onCycleSleepTimer = {
                    val next = if (effectiveIsLive && sleepTimerMode == SleepTimerMode.MIN_60) SleepTimerMode.OFF else sleepTimerMode.next()
                    sleepTimerMode = next
                    gestureFeedbackText = when (next) { SleepTimerMode.OFF -> "Sleep Timer: Off"; SleepTimerMode.MIN_30 -> "🌙 Sleep Timer: 30m"; SleepTimerMode.MIN_60 -> "🌙 Sleep Timer: 60m"; SleepTimerMode.END_OF_EPISODE -> "🌙 Sleep: End of Episode" }
                    bumpHudActivity(true)
                },
                onCycleAspectMode = { aspectMode = aspectMode.next(); gestureFeedbackText = "Aspect: ${aspectMode.label}"; bumpHudActivity(true) },
                onToggleOrientation = {
                    isLandscape = !isLandscape
                    runCatching { activity?.requestedOrientation = if (isLandscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
                    bumpHudActivity(true)
                },
                onOpenServerSheet = { bumpHudActivity(true); showServerSheet = true },
                onSelectMovieServer = { idx ->
                    if (idx != safeSelectedIndex || playbackError != null) {
                        streams.getOrNull(idx)?.url?.let { failover.clearFailureForManualPick(it) }
                        preservedSeekMs = captureSeekPosition(); playbackError = null
                        failoverState = FailoverTelemetryState.SWITCHING; gestureFeedbackText = "Switched to Server ${idx + 1}"
                        if (idx == safeSelectedIndex) retryNonce += 1 else selectedIndex = idx
                        bumpHudActivity(true)
                    }
                },
                onSelectTvProvider = { provider ->
                    if (!isManualProviderSwitching && !failover.isSwitchingProvider && provider != activePlayerProvider) {
                        isManualProviderSwitching = true
                        preservedSeekMs = captureSeekPosition()
                        failoverState = FailoverTelemetryState.SWITCHING; gestureFeedbackText = "Switching to ${provider.shortLabel}..."; bumpHudActivity(true)
                        viewModel.switchPlayerTvSource(showTitle, title, provider, persistSelection = true) { ok, msg ->
                            isManualProviderSwitching = false
                            if (ok) {
                                failover.resetForManualProviderSwitch(provider)
                                failover.isSwitchingProvider = false
                                activePlayerProvider = provider
                                promotedStreams = emptyList()
                                selectedIndex = 0
                                retryNonce += 1
                                playbackError = null
                            } else {
                                failoverState = FailoverTelemetryState.HIDDEN
                            }
                            gestureFeedbackText = PlaybackUxHelpers.sanitizePlayerStatusMessage(msg)
                        }
                    }
                }
            )
        }

        AnimatedVisibility(visible = hudVisible && currentSource?.isDirectVideo == true && playbackError == null, enter = fadeIn(tween(180)), exit = fadeOut(tween(220)), modifier = Modifier.align(Alignment.BottomCenter)) {
            PlayerScrubberBar(
                isActivelyPlaying = isActivelyPlaying, effectiveIsLive = effectiveIsLive, isMovieStream = isMovieStream,
                isScrubberFocused = isScrubberFocused, hasQuickSwitchRow = hasQuickSwitchRow,
                hasQuickDrawerContent = streams.isNotEmpty() || playerShowEpisodes.isNotEmpty(),
                hasEpisodesForDrawer = playerShowEpisodes.isNotEmpty(), activeResolutionLabel = activeResolutionLabel,
                currentPosMs = currentPosMs, bufferedPosMs = bufferedPosMs, totalDurMs = totalDurMs, activeExoPlayer = activeExoPlayer,
                scrubberFocusRequester = scrubberFocusRequester, topBarPrimaryFocusRequester = topBarPrimaryFocusRequester, playerSourceRowFocusRequester = playerSourceRowFocusRequester,
                onScrubberFocusChanged = { isScrubberFocused = it }, onTogglePlayPause = ::togglePlayPause,
                onSeekRelative = ::seekRelative,
                onSeekAbsolute = { target -> runCatching { activeExoPlayer?.seekTo(target); currentPosMs = target } },
                onRevealHud = { bumpHudActivity(true) }, onOpenQuickDrawer = { openQuickDrawer() }
            )
        }

        if (isPausedBurnInDimmed) BurnInDimOverlay { isPausedBurnInDimmed = false; bumpHudActivity(true) }

        AnimatedVisibility(visible = gestureFeedbackText != null, enter = fadeIn(tween(120)), exit = fadeOut(tween(220)), modifier = Modifier.align(Alignment.Center)) {
            Surface(shape = RoundedCornerShape(999.dp), color = Color(0xD40A0B14), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)), modifier = Modifier.testTag("player_gesture_feedback_pill")) {
                Text(gestureFeedbackText.orEmpty(), style = MaterialTheme.typography.titleMedium.merge(TabularNumTextStyle), color = Color.White, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
            }
        }

        FailoverTelemetryPill(state = failoverState, modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 104.dp, end = 14.dp))

        if (showStreamStats && currentSource != null) {
            StreamStatsOverlay(currentSource, activeResolutionLabel, currentPosMs, bufferedPosMs, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 146.dp, end = 14.dp))
        }

        val upcomingEpisode = nextEpisode
        AnimatedVisibility(
            visible = showUpNextCard,
            enter = fadeIn(tween(240)) + slideInHorizontally { it / 2 },
            exit = fadeOut(tween(200)) + slideOutHorizontally { it / 2 },
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 18.dp, bottom = 74.dp)
        ) {
            if (upcomingEpisode != null) UpNextBingeCard(upcomingEpisode, nextCameoNode, upNextCountdown, { onPlayNextEpisode(upcomingEpisode) }, { upNextDismissed = true })
        }

        AnimatedVisibility(
            visible = showQuickDrawer && playbackError == null,
            enter = slideInVertically(tween(220)) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
        ) {
            val showTmdbArt = tmdbArtworkMap[viewModel.tmdbCacheKey(showTitle)]
            InPlayerQuickDrawer(
                activeTab = quickDrawerTab,
                episodes = if (!effectiveIsLive && !isMovieStream) playerShowEpisodes else emptyList(),
                currentEpisodeUrl = episodeUrl, showTitle = showTitle,
                showTmdbUrl = showTmdbArt?.backdropUrl ?: showTmdbArt?.posterUrl ?: "", fallbackPosterUrl = thumbnailUrl,
                watchedUrls = watchedUrls, progressByUrl = progressByUrl, streams = streams, selectedStreamIndex = safeSelectedIndex,
                selectedTvSource = activePlayerProvider, showProviderSwitcher = !effectiveIsLive && !isMovieStream, showTechnicalDetails = showStreamStats,
                primaryTabFocusRequester = quickDrawerPrimaryFocusRequester, onSelectTab = { quickDrawerTab = it },
                onClose = { showQuickDrawer = false; bumpHudActivity(true) },
                onFocusEpisode = { viewModel.warmUpEpisodeStream(it) },
                onSelectEpisode = { ep -> showQuickDrawer = false; if (ep.url != episodeUrl) onPlayNextEpisode(ep) else bumpHudActivity(true) },
                onSelectStream = { index, _ ->
                    showQuickDrawer = false
                    if (index != safeSelectedIndex || playbackError != null) {
                        streams.getOrNull(index)?.url?.let { failover.clearFailureForManualPick(it) }
                        playbackError = null; preservedSeekMs = captureSeekPosition()
                        failoverState = FailoverTelemetryState.SWITCHING
                        if (index == safeSelectedIndex) retryNonce += 1 else selectedIndex = index
                    }
                    bumpHudActivity(true)
                },
                onSelectProvider = { provider ->
                    if (provider != activePlayerProvider && !isManualProviderSwitching && !failover.isSwitchingProvider) {
                        showQuickDrawer = false
                        isManualProviderSwitching = true
                        preservedSeekMs = captureSeekPosition()
                        failoverState = FailoverTelemetryState.SWITCHING; gestureFeedbackText = "Switching to ${provider.shortLabel}…"
                        viewModel.switchPlayerTvSource(showTitle, title, provider, persistSelection = true) { ok, msg ->
                            isManualProviderSwitching = false
                            if (ok) {
                                failover.resetForManualProviderSwitch(provider)
                                failover.isSwitchingProvider = false
                                activePlayerProvider = provider
                                promotedStreams = emptyList()
                                selectedIndex = 0
                                retryNonce += 1
                                playbackError = null
                            } else {
                                failoverState = FailoverTelemetryState.HIDDEN
                            }
                            gestureFeedbackText = PlaybackUxHelpers.sanitizePlayerStatusMessage(msg)
                        }
                    }
                }
            )
        }
    }

    if (showServerSheet && streams.isNotEmpty()) {
        ServerPickerSheet(
            streams = streams, selectedIndex = safeSelectedIndex, showTechnicalDetails = showStreamStats,
            onDismiss = { showServerSheet = false; bumpHudActivity(true) },
            onSelectStream = { index, _ ->
                showServerSheet = false
                if (index != safeSelectedIndex || playbackError != null) {
                    streams.getOrNull(index)?.url?.let { failover.clearFailureForManualPick(it) }
                    playbackError = null; preservedSeekMs = captureSeekPosition()
                    failoverState = FailoverTelemetryState.SWITCHING
                    if (index == safeSelectedIndex) retryNonce += 1 else selectedIndex = index
                }
                bumpHudActivity(true)
            }
        )
    }
}
