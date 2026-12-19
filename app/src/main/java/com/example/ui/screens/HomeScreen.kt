package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import com.example.ui.theme.RasagullaIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ClusterNode
import com.example.model.Episode
import com.example.model.Show
import com.example.model.WatchHistoryItem
import com.example.ui.components.CatchUpEpisodeCard
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.HoldQuickPlayController
import com.example.ui.components.HoldQuickPlayRingOverlay
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.MoviePosterCard
import com.example.ui.components.MoviePosterShimmerCard
import com.example.ui.components.NewEpisodePulseDot
import com.example.ui.components.ShowCard
import com.example.ui.components.SpriteLoop
import com.example.ui.components.SpritePlaybackMode
import com.example.ui.components.holdQuickPlayGesture
import com.example.ui.components.performRasagullaHaptic
import com.example.ui.components.rememberHoldQuickPlayController
import com.example.ui.components.tvFocusGlow
import com.example.ui.components.tvRailCenterOnFocus
import com.example.ui.theme.JuicyGlassBorder
import com.example.ui.theme.JuicyGlassSurface
import com.example.viewmodel.RasagullaViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    viewModel: RasagullaViewModel,
    onOpenShow: (Show) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onPlayLive: (Show) -> Unit,
    onPlayMovie: (Show) -> Unit,
    onResumeHistory: (WatchHistoryItem) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenMovies: () -> Unit,
    onOpenLibrary: () -> Unit,
    externalTopBarFocusRequester: FocusRequester? = null,
    externalEnsembleFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shows by viewModel.shows.collectAsStateWithLifecycle()
    val featuredMovies by viewModel.featuredMovies.collectAsStateWithLifecycle()
    val isLoadingMovies by viewModel.isLoadingMovies.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()
    val focusedClusterIndex by viewModel.focusedClusterIndex.collectAsStateWithLifecycle()
    val showYuvaEasterEgg by viewModel.showYuvaEasterEgg.collectAsStateWithLifecycle()
    val hasCompletedHoldOk by viewModel.hasCompletedHoldOk.collectAsStateWithLifecycle()
    val freshShowIds by viewModel.freshEpisodeShowIds.collectAsStateWithLifecycle()
    val newEpisodeCatchUps by viewModel.newEpisodeCatchUps.collectAsStateWithLifecycle()
    val latestEpisodeByShow by viewModel.latestEpisodeByShow.collectAsStateWithLifecycle()
    val tmdbArtworkMap by viewModel.tmdbArtworkByShow.collectAsStateWithLifecycle()
    val lastHomeFocusKey by viewModel.lastHomeFocusKey.collectAsStateWithLifecycle()

    val savedIds = watchlist.map { it.id }.toSet()
    val liveShow = shows.firstOrNull { it.isLive }
    val regularShows = shows.filterNot { it.isLive }

    val activeNode = viewModel.clusterNodes.getOrElse(focusedClusterIndex) { viewModel.clusterNodes.first() }
    val activeShow = activeNode.targetShowId?.let { id -> shows.firstOrNull { it.id == id } }
    val activeLatestEpisode = activeNode.targetShowId?.let { latestEpisodeByShow[it] }
    val activeResumeItem = remember(watchHistory, activeNode) {
        if (activeNode.isMovieCatalog || activeNode.isCustomLibraryNode) {
            null
        } else {
            watchHistory.firstOrNull { item ->
                !item.isCompleted &&
                    item.positionMs >= 5_000L &&
                    item.showTitle.equals(activeNode.title, ignoreCase = true)
            }
        }
    }
    val activeBackdropUrl = remember(activeNode, activeShow, activeLatestEpisode, tmdbArtworkMap) {
        val tmdbArt = tmdbArtworkMap[viewModel.tmdbCacheKey(activeNode.title)]
        listOfNotNull(
            tmdbArt?.backdropUrl?.takeIf { it.isNotBlank() },
            activeShow?.posterUrl?.takeIf { it.isNotBlank() },
            activeLatestEpisode?.thumbnailUrl?.takeIf { it.isNotBlank() },
            tmdbArt?.posterUrl?.takeIf { it.isNotBlank() }
        ).firstOrNull().orEmpty()
    }

    val holdController = rememberHoldQuickPlayController()
    var pulsingClusterIdx by remember { mutableIntStateOf(-1) }
    var previousFocusedIndex by remember { mutableIntStateOf(focusedClusterIndex) }

    // 10ms tactile micro-haptic pulse + TMDB hero backdrop request + background stream warmup on focus
    LaunchedEffect(focusedClusterIndex) {
        if (focusedClusterIndex != previousFocusedIndex) {
            previousFocusedIndex = focusedClusterIndex
            performRasagullaHaptic(context, 10L)
        }
        val focusedNode = viewModel.clusterNodes.getOrElse(focusedClusterIndex) { viewModel.clusterNodes.first() }
        if (!focusedNode.isCustomLibraryNode && !focusedNode.isMovieCatalog) {
            viewModel.requestTmdbArtworkForShow(focusedNode.title)
            viewModel.warmUpShowStream(focusedNode.targetShowId)
        }
    }

    LaunchedEffect(pulsingClusterIdx) {
        if (pulsingClusterIdx >= 0) {
            delay(320L)
            pulsingClusterIdx = -1
        }
    }

    fun openClusterNormally(node: ClusterNode) {
        viewModel.rememberHomeFocusKey("ensemble")
        when {
            node.isCustomLibraryNode -> onOpenLibrary()
            node.isMovieCatalog -> onOpenMovies()
            else -> {
                val target = node.targetShowId?.let { id -> shows.firstOrNull { it.id == id } }
                if (target != null) onOpenShow(target)
            }
        }
    }

    fun triggerClusterQuickPlay(node: ClusterNode) {
        viewModel.markHoldOkCompleted()
        pulsingClusterIdx = node.index
        viewModel.quickPlayClusterNode(
            node = node,
            onPlayEpisode = onPlayEpisode,
            onPlayMovie = onPlayMovie,
            onFallbackOpen = { openClusterNormally(node) }
        )
    }

    fun isNodeFresh(node: ClusterNode): Boolean {
        val targetId = node.targetShowId ?: if (node.isCustomLibraryNode) "node_rasagulla" else null
        return targetId != null && freshShowIds.contains(targetId)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("home_screen")
    ) {
        val isTvWide = maxWidth >= 840.dp
        val isLandscapeOrTv = isTvWide || maxWidth > maxHeight
        val safeHorizontal: Dp = if (isTvWide) 36.dp else 16.dp
        val viewportWidth = maxWidth
        val viewportHeight = maxHeight
        val verticalScrollState = rememberScrollState()
        val coroutineScope = rememberCoroutineScope()

        // Deterministic Vertical Focus Chain (Top Bar -> Ensemble -> Hero Actions -> Catch-Up -> Continue -> All Shows -> Movies)
        val topBarFocusRequester = externalTopBarFocusRequester ?: remember { FocusRequester() }
        val ensembleFocusRequester = externalEnsembleFocusRequester ?: remember { FocusRequester() }
        val openShowFocusRequester = remember { FocusRequester() }
        val catchUpFocusRequester = remember { FocusRequester() }
        val continueWatchingFocusRequester = remember { FocusRequester() }
        val allShowsFocusRequester = remember { FocusRequester() }
        val moviesFocusRequester = remember { FocusRequester() }
        val showCardFocusRequesters = remember(regularShows) {
            regularShows.associate { it.id to FocusRequester() }
        }
        val catchUpListState = rememberLazyListState()
        val continueListState = rememberLazyListState()
        val allShowsListState = rememberLazyListState()
        val moviesListState = rememberLazyListState()
        val nextBelowHeroRequester = when {
            newEpisodeCatchUps.isNotEmpty() -> catchUpFocusRequester
            watchHistory.isNotEmpty() -> continueWatchingFocusRequester
            else -> allShowsFocusRequester
        }
        var anyHomeChildFocused by remember { mutableStateOf(false) }

        // Restore exact focus to the character or show card when returning from Show Detail or Player
        LaunchedEffect(isTvWide, lastHomeFocusKey) {
            if (isTvWide) {
                delay(60L)
                val key = lastHomeFocusKey
                when {
                    key != null && key.startsWith("show_") -> {
                        val targetShowId = key.removePrefix("show_")
                        runCatching {
                            (showCardFocusRequesters[targetShowId] ?: allShowsFocusRequester).requestFocus()
                        }
                    }
                    key == "ensemble" || key == null -> {
                        runCatching { ensembleFocusRequester.requestFocus() }
                    }
                    else -> {
                        runCatching { openShowFocusRequester.requestFocus() }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (!isTvWide) Modifier.statusBarsPadding() else Modifier)
                .verticalScroll(verticalScrollState)
                .padding(bottom = if (isTvWide) 44.dp else 32.dp)
                .onFocusChanged { anyHomeChildFocused = it.hasFocus }
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val isArrow = keyEvent.key == Key.DirectionUp ||
                        keyEvent.key == Key.DirectionDown ||
                        keyEvent.key == Key.DirectionLeft ||
                        keyEvent.key == Key.DirectionRight
                    if (isArrow && !anyHomeChildFocused) {
                        runCatching { ensembleFocusRequester.requestFocus() }.isSuccess
                    } else {
                        false
                    }
                },
            verticalArrangement = Arrangement.spacedBy(if (isLandscapeOrTv) 16.dp else 20.dp)
        ) {
            // Mobile / Compact Top Bar only (Android TV renders the single persistent fixed Top Nav Bar in MainActivity)
            if (!isTvWide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = safeHorizontal,
                            vertical = if (isLandscapeOrTv) 4.dp else 8.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .tvFocusGlow(shape = RoundedCornerShape(12.dp), focusedScale = 1.03f)
                            .clickable(onClick = { viewModel.onBrandLogoTap() })
                            .testTag("rasagulla_brand_logo")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_rasagulla_icon),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier.size(34.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Pure Tamil TV & Cinema",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isTvWide) {
                            // Top Bar Zone 1 Tabs on Android TV: Home / Movies / Search / My Library
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color.White),
                                modifier = Modifier
                                    .focusRequester(topBarFocusRequester)
                                    .onPreviewKeyEvent { e ->
                                        if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionDown) {
                                            runCatching { ensembleFocusRequester.requestFocus() }.isSuccess
                                        } else false
                                    }
                                    .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                    .clickable { /* Already on Home */ }
                                    .testTag("nav_home")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Home,
                                        contentDescription = stringResource(R.string.tab_home),
                                        tint = Color.Black,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.tab_home),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.Black
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = JuicyGlassSurface,
                                border = BorderStroke(1.dp, JuicyGlassBorder),
                                modifier = Modifier
                                    .onPreviewKeyEvent { e ->
                                        if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionDown) {
                                            runCatching { ensembleFocusRequester.requestFocus() }.isSuccess
                                        } else false
                                    }
                                    .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                    .clickable(onClick = onOpenMovies)
                                    .testTag("nav_movies")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = RasagullaIcons.Movie,
                                        contentDescription = stringResource(R.string.tab_movies),
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.tab_movies),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = JuicyGlassSurface,
                                border = BorderStroke(1.dp, JuicyGlassBorder),
                                modifier = Modifier
                                    .onPreviewKeyEvent { e ->
                                        if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionDown) {
                                            runCatching { ensembleFocusRequester.requestFocus() }.isSuccess
                                        } else false
                                    }
                                    .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                    .clickable(onClick = onOpenSearch)
                                    .testTag("home_search_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = stringResource(R.string.tab_search),
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.tab_search),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = JuicyGlassSurface,
                                border = BorderStroke(1.dp, JuicyGlassBorder),
                                modifier = Modifier
                                    .onPreviewKeyEvent { e ->
                                        if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionDown) {
                                            runCatching { ensembleFocusRequester.requestFocus() }.isSuccess
                                        } else false
                                    }
                                    .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                    .clickable(onClick = onOpenLibrary)
                                    .testTag("nav_library")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = RasagullaIcons.Bookmark,
                                        contentDescription = stringResource(R.string.tab_library),
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.tab_library),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = JuicyGlassSurface,
                            border = BorderStroke(1.dp, JuicyGlassBorder),
                            modifier = Modifier
                                .then(if (!isTvWide) Modifier.focusRequester(topBarFocusRequester) else Modifier)
                                .onPreviewKeyEvent { e ->
                                    if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionDown) {
                                        runCatching { ensembleFocusRequester.requestFocus() }.isSuccess
                                    } else false
                                }
                                .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                .clickable(onClick = { viewModel.openAddLinksDialog() })
                                .testTag("home_add_links_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = RasagullaIcons.AddLink,
                                    contentDescription = stringResource(R.string.add_show_links),
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "+ Add Links",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }

                        if (!isTvWide) {
                            IconButton(
                                onClick = onOpenSearch,
                                modifier = Modifier
                                    .size(48.dp)
                                    .onPreviewKeyEvent { e ->
                                        if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionDown) {
                                            runCatching { ensembleFocusRequester.requestFocus() }.isSuccess
                                        } else false
                                    }
                                    .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                    .testTag("home_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.tab_search),
                                    tint = Color.White
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.openSettingsDialog() },
                            modifier = Modifier
                                .size(48.dp)
                                .onPreviewKeyEvent { e ->
                                    if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionDown) {
                                        runCatching { ensembleFocusRequester.requestFocus() }.isSuccess
                                    } else false
                                }
                                .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                .testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.settings),
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // ZONE 2 & ZONE 3: STAGGERED 2-ROW ENSEMBLE STAGE + DYNAMIC BACKDROP + HERO ACTION ROW
            StaggeredTwoRowEnsembleStage(
                nodes = viewModel.clusterNodes,
                focusedIndex = focusedClusterIndex,
                pulsingIndex = pulsingClusterIdx,
                holdController = holdController,
                liveShow = liveShow,
                activeBackdropUrl = activeBackdropUrl,
                activeLatestEpisode = activeLatestEpisode,
                activeResumeItem = activeResumeItem,
                safeHorizontal = safeHorizontal,
                viewportWidth = viewportWidth,
                viewportHeight = viewportHeight,
                isLandscapeOrTv = isLandscapeOrTv,
                showHoldOkHint = !hasCompletedHoldOk,
                isNodeFresh = ::isNodeFresh,
                topBarFocusRequester = topBarFocusRequester,
                ensembleFocusRequester = ensembleFocusRequester,
                openShowFocusRequester = openShowFocusRequester,
                nextBelowHeroRequester = nextBelowHeroRequester,
                onEnsembleFocused = {
                    coroutineScope.launch { verticalScrollState.animateScrollTo(0) }
                },
                onMoveLeftRight = { dx -> viewModel.moveClusterFocusLeftRight(dx) },
                onFocusNode = { viewModel.selectClusterNode(it) },
                onOpenNode = { openClusterNormally(it) },
                onQuickPlayNode = { triggerClusterQuickPlay(it) },
                onResumeActive = { activeResumeItem?.let(onResumeHistory) },
                onWatchLive = { liveShow?.let(onPlayLive) }
            )

            // ZONE 3.5: New Episodes Catch-Up Horizontal Rail (shows fresh today & unwatched followed shows)
            if (newEpisodeCatchUps.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "New Episodes • Catch Up",
                        modifier = Modifier.padding(horizontal = safeHorizontal)
                    )
                    LazyRow(
                        state = catchUpListState,
                        contentPadding = PaddingValues(horizontal = safeHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(
                            newEpisodeCatchUps,
                            key = { idx, item -> "catchup_${item.episode.url}#$idx" }
                        ) { idx, item ->
                            val tmdbKey = viewModel.tmdbCacheKey(item.show.title)
                            val tmdbArt = tmdbArtworkMap[tmdbKey]
                            val tmdbUrl = tmdbArt?.backdropUrl ?: tmdbArt?.posterUrl ?: ""
                            CatchUpEpisodeCard(
                                item = item,
                                onPlay = { onPlayEpisode(item.episode) },
                                tmdbArtworkUrl = tmdbUrl,
                                onRequestTmdb = { viewModel.requestTmdbArtworkForShow(item.show.title) },
                                modifier = Modifier
                                    .then(if (idx == 0) Modifier.focusRequester(catchUpFocusRequester) else Modifier)
                                    .tvRailCenterOnFocus(
                                        listState = catchUpListState,
                                        index = idx,
                                        onFocused = { viewModel.warmUpEpisodeStream(item.episode) }
                                    )
                            )
                        }
                    }
                }
            }

            // ZONE 4: Continue Watching Horizontal Card Rail (automatically skipped when empty)
            if (watchHistory.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.section_continue_watching),
                        modifier = Modifier.padding(horizontal = safeHorizontal)
                    )
                    LazyRow(
                        state = continueListState,
                        contentPadding = PaddingValues(horizontal = safeHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(watchHistory, key = { idx, item -> "${item.episodeUrl}#$idx" }) { idx, item ->
                            val showName = item.showTitle.ifBlank { item.title }
                            val tmdbKey = viewModel.tmdbCacheKey(showName)
                            val tmdbArt = tmdbArtworkMap[tmdbKey]
                            val tmdbUrl = tmdbArt?.backdropUrl ?: tmdbArt?.posterUrl ?: ""
                            val isFirst = idx == 0
                            ContinueWatchingCard(
                                item = item,
                                onResume = { onResumeHistory(item) },
                                onRemove = { viewModel.removeHistoryItem(item.episodeUrl) },
                                tmdbArtworkUrl = tmdbUrl,
                                onRequestTmdb = { viewModel.requestTmdbArtworkForShow(showName) },
                                modifier = Modifier
                                    .then(if (isFirst) Modifier.focusRequester(continueWatchingFocusRequester) else Modifier)
                                    .tvRailCenterOnFocus(
                                        listState = continueListState,
                                        index = idx,
                                        onFocused = {
                                            viewModel.warmUpEpisodeStream(
                                                Episode(
                                                    id = item.id,
                                                    title = item.title,
                                                    url = item.episodeUrl,
                                                    thumbnailUrl = item.thumbnailUrl,
                                                    showTitle = item.showTitle
                                                )
                                            )
                                        }
                                    )
                            )
                        }
                    }
                }
            }

            // ZONE 5: All Tamil TV Shows (Horizontal Card Rail on TV/Landscape; Responsive Grid on Mobile Portrait)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = stringResource(R.string.section_vijay_tv),
                    modifier = Modifier.padding(horizontal = safeHorizontal)
                )
                if (isLandscapeOrTv) {
                        LazyRow(
                            state = allShowsListState,
                            contentPadding = PaddingValues(horizontal = safeHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            itemsIndexed(regularShows, key = { idx, show -> "${show.id}#$idx" }) { idx, show ->
                                val tmdbKey = viewModel.tmdbCacheKey(show.title)
                                val tmdbArt = tmdbArtworkMap[tmdbKey]
                                val tmdbUrl = tmdbArt?.backdropUrl ?: tmdbArt?.posterUrl ?: ""
                                val isFirst = idx == 0
                                val cardRequester = showCardFocusRequesters[show.id]
                                Box(
                                    modifier = Modifier
                                        .width(248.dp)
                                        .then(if (isFirst) Modifier.focusRequester(allShowsFocusRequester) else Modifier)
                                        .then(if (cardRequester != null) Modifier.focusRequester(cardRequester) else Modifier)
                                        .tvRailCenterOnFocus(
                                            listState = allShowsListState,
                                            index = idx,
                                            onFocused = { viewModel.warmUpShowStream(show.id) }
                                        )
                                        .tvFocusGlow(shape = RoundedCornerShape(16.dp))
                                        .focusable()
                                        .holdQuickPlayGesture(
                                            controller = holdController,
                                            onShortClick = {
                                                viewModel.rememberHomeFocusKey("show_${show.id}")
                                                onOpenShow(show)
                                            },
                                            onQuickPlay = {
                                                viewModel.rememberHomeFocusKey("show_${show.id}")
                                                viewModel.markHoldOkCompleted()
                                                viewModel.quickPlayBuiltInShow(
                                                    show = show,
                                                    onPlayEpisode = onPlayEpisode,
                                                    onFallbackOpen = { onOpenShow(show) }
                                                )
                                            }
                                        )
                                ) {
                                    ShowCard(
                                        show = show,
                                        onClick = {
                                            viewModel.rememberHomeFocusKey("show_${show.id}")
                                            onOpenShow(show)
                                        },
                                        tmdbArtworkUrl = tmdbUrl,
                                        onRequestTmdb = { viewModel.requestTmdbArtworkForShow(show.title) },
                                        enableOwnFocusAndClick = false,
                                        hasNewEpisode = freshShowIds.contains(show.id),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    } else {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = safeHorizontal)
                        ) {
                            val columns = when {
                                maxWidth >= 840.dp -> 3
                                maxWidth >= 560.dp -> 2
                                else -> 1
                            }
                            val rows = regularShows.chunked(columns)
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                rows.forEachIndexed { rowIndex, rowShows ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        rowShows.forEachIndexed { colIndex, show ->
                                            val tmdbKey = viewModel.tmdbCacheKey(show.title)
                                            val tmdbArt = tmdbArtworkMap[tmdbKey]
                                            val tmdbUrl = tmdbArt?.backdropUrl ?: tmdbArt?.posterUrl ?: ""
                                            val isFirst = rowIndex == 0 && colIndex == 0
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .then(if (isFirst) Modifier.focusRequester(allShowsFocusRequester) else Modifier)
                                                    .tvFocusGlow(shape = RoundedCornerShape(16.dp))
                                                    .focusable()
                                                    .holdQuickPlayGesture(
                                                        controller = holdController,
                                                        onShortClick = {
                                                            viewModel.rememberHomeFocusKey("show_${show.id}")
                                                            onOpenShow(show)
                                                        },
                                                        onQuickPlay = {
                                                            viewModel.rememberHomeFocusKey("show_${show.id}")
                                                            viewModel.markHoldOkCompleted()
                                                            viewModel.quickPlayBuiltInShow(
                                                                show = show,
                                                                onPlayEpisode = onPlayEpisode,
                                                                onFallbackOpen = { onOpenShow(show) }
                                                            )
                                                        }
                                                    )
                                            ) {
                                                ShowCard(
                                                    show = show,
                                                    onClick = {
                                                        viewModel.rememberHomeFocusKey("show_${show.id}")
                                                        onOpenShow(show)
                                                    },
                                                    tmdbArtworkUrl = tmdbUrl,
                                                    onRequestTmdb = { viewModel.requestTmdbArtworkForShow(show.title) },
                                                    enableOwnFocusAndClick = false,
                                                    hasNewEpisode = freshShowIds.contains(show.id),
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                        repeat(columns - rowShows.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
            }

            // ZONE 6: Tamil Movie Catalog Carousel
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = safeHorizontal),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SectionHeader(title = stringResource(R.string.section_featured_movies))
                        TextButton(
                            onClick = onOpenMovies,
                            modifier = Modifier
                                .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                .testTag("home_see_all_movies")
                        ) {
                            Text(text = "See All", style = MaterialTheme.typography.labelLarge)
                            Icon(
                                imageVector = RasagullaIcons.ChevronRight,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (isLoadingMovies && featuredMovies.isEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = safeHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(6) {
                                MoviePosterShimmerCard(
                                    modifier = Modifier.width(146.dp)
                                )
                            }
                        }
                    } else {
                        LazyRow(
                            state = moviesListState,
                            contentPadding = PaddingValues(horizontal = safeHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(featuredMovies.take(10), key = { idx, movie -> "${movie.id}#$idx" }) { idx, movie ->
                                val isFirstMovie = idx == 0
                                MoviePosterCard(
                                    movie = movie,
                                    isSaved = savedIds.contains(movie.id),
                                    onPlayClick = { onPlayMovie(movie) },
                                    onToggleSave = { viewModel.toggleWatchlist(movie) },
                                    modifier = Modifier
                                        .width(146.dp)
                                        .then(if (isFirstMovie) Modifier.focusRequester(moviesFocusRequester) else Modifier)
                                        .tvRailCenterOnFocus(
                                            listState = moviesListState,
                                            index = idx
                                        )
                                )
                            }
                        }
                    }
            }
        }

        // Hold-OK 1200ms Circular Juicy Glass Clapperboard Progress Ring Overlay (25ms haptic on snap)
        HoldQuickPlayRingOverlay(
            controller = holdController,
            modifier = Modifier.align(Alignment.Center)
        )

        // 5-Tap Logo "Created by Yuva" Easter Egg Pill
        AnimatedVisibility(
            visible = showYuvaEasterEgg,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xE80A0A12),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                modifier = Modifier.testTag("yuva_easter_egg_pill")
            ) {
                Text(
                    text = "✦ Created by Yuva ✦",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }
}

/**
 * Staggered 2-Row Group Photo Ensemble Stage:
 * - Back Row (z-10, ~88% base scale, standing higher & tucked into shoulder gaps):
 *   Ilaiyaraaja, A.R. Rahman, Suriya, Anirudh Ravichander, Kamal Haasan.
 * - Front Row (z-20, 100% base scale, floor baseline):
 *   Vadivelu, Samantha, Thalapathy Vijay (center), Vijay Sethupathi, Rasagulla.
 * - Selected elevates to z-40, scale 1.10, brightness 1.10, Row 1 9fps + floor glow (+14dp step-forward if back row).
 * - Other 9 glide subtly away (+/-28dp horizontal crowd-parting, dimmed brightness 0.55 & alpha 0.80, 500ms ease-out).
 * - True 2D D-pad navigation & smooth horizontal panning on Mobile Portrait without shrinking characters.
 * - Tight Hero Overlay with bottom black vignette, ambient stage wash, New Episode pulse dots & Quick-Jump dock.
 */
@Composable
private fun StaggeredTwoRowEnsembleStage(
    nodes: List<ClusterNode>,
    focusedIndex: Int,
    pulsingIndex: Int,
    holdController: HoldQuickPlayController,
    liveShow: Show?,
    activeBackdropUrl: String,
    activeLatestEpisode: Episode?,
    activeResumeItem: WatchHistoryItem?,
    safeHorizontal: Dp,
    viewportWidth: Dp,
    viewportHeight: Dp,
    isLandscapeOrTv: Boolean,
    showHoldOkHint: Boolean,
    isNodeFresh: (ClusterNode) -> Boolean,
    topBarFocusRequester: FocusRequester,
    ensembleFocusRequester: FocusRequester,
    openShowFocusRequester: FocusRequester,
    nextBelowHeroRequester: FocusRequester,
    onEnsembleFocused: () -> Unit,
    onMoveLeftRight: (dx: Int) -> Boolean,
    onFocusNode: (Int) -> Unit,
    onOpenNode: (ClusterNode) -> Unit,
    onQuickPlayNode: (ClusterNode) -> Unit,
    onResumeActive: () -> Unit,
    onWatchLive: () -> Unit
) {
    val activeNode = nodes.getOrElse(focusedIndex) { nodes.first() }
    val primaryGlow by animateColorAsState(
        targetValue = Color(activeNode.primaryGlowHex),
        animationSpec = tween(durationMillis = 380),
        label = "ambient_primary_glow"
    )
    val secondaryGlow by animateColorAsState(
        targetValue = Color(activeNode.secondaryGlowHex),
        animationSpec = tween(durationMillis = 380),
        label = "ambient_secondary_glow"
    )

    val eyebrowText = remember(activeNode) {
        if (activeNode.isCustomLibraryNode) {
            "${activeNode.badge} · RASAGULLA"
        } else {
            "${activeNode.badge} · ${activeNode.characterName.uppercase()}"
        }
    }

    val heroHeight: Dp = if (isLandscapeOrTv) {
        (viewportHeight * 0.76f).coerceIn(320.dp, 480.dp)
    } else {
        (viewportHeight * 0.58f).coerceIn(360.dp, 455.dp)
    }

    // Tightly bounded stage container: max 1000dp on landscape/TV, 850dp pannable inner track on portrait
    val stageTrackWidth: Dp = if (isLandscapeOrTv) {
        (viewportWidth - 16.dp).coerceIn(640.dp, 1000.dp)
    } else {
        850.dp
    }

    // Taller characters filling vertical stage cleanly with zero wasted top black space
    val frontRowBottomPad: Dp = if (isLandscapeOrTv) 72.dp else 94.dp
    val availableCharHeight: Dp = (heroHeight - frontRowBottomPad + 24.dp).coerceAtLeast(250.dp)
    val charHeight: Dp = if (isLandscapeOrTv) {
        (availableCharHeight * 0.96f).coerceIn(250.dp, 390.dp)
    } else {
        (availableCharHeight * 0.98f).coerceIn(286.dp, 365.dp)
    }
    val charWidth: Dp = (charHeight * (256f / 329f)).coerceIn(195.dp, 300.dp)
    val backRowElevation: Dp = (heroHeight * 0.05f).coerceIn(18.dp, 26.dp)

    // Natural interleaved percentage-based X coordinates so back-row characters stand in front-row shoulder gaps
    fun slotFractionX(node: ClusterNode): Float = when (node.id) {
        "node_cwc" -> 0.09f          // 1. Vadivelu (Front)
        "node_saregama" -> 0.18f     // 2. Ilaiyaraaja (Back)
        "node_secondlove" -> 0.27f   // 3. Samantha (Front)
        "node_tamilidol" -> 0.36f    // 4. A.R. Rahman (Back)
        "node_movies" -> 0.46f       // 5. Thalapathy Vijay (Front)
        "node_tamizha" -> 0.55f      // 6. Suriya (Back)
        "node_biggboss" -> 0.64f     // 7. Vijay Sethupathi (Front)
        "node_supersinger" -> 0.73f  // 8. Anirudh (Back)
        "node_rasagulla" -> 0.82f    // 9. Rasagulla (Front)
        "node_neeyanaana" -> 0.91f   // 10. Kamal Haasan (Back)
        else -> 0.50f
    }

    val activeFractionX = slotFractionX(activeNode)

    // Smooth horizontal pan offset on Mobile Portrait to keep selected character centered
    val targetPanX: Dp = if (isLandscapeOrTv) {
        0.dp
    } else {
        val desiredCenter = stageTrackWidth * activeFractionX
        val rawShift = (viewportWidth * 0.5f) - desiredCenter
        val minShift = viewportWidth - stageTrackWidth - 8.dp
        val maxShift = 8.dp
        rawShift.coerceIn(minShift, maxShift)
    }
    val animatedPanX by animateDpAsState(
        targetValue = targetPanX,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "portrait_2row_pan"
    )

    var dragAccum by remember { mutableFloatStateOf(0f) }
    var ensembleStageFocused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heroHeight)
            .background(Color.Black)
            .clipToBounds()
            .pointerInput(isLandscapeOrTv) {
                if (!isLandscapeOrTv) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragAccum += dragAmount
                            if (dragAccum > 68f) {
                                dragAccum = 0f
                                onMoveLeftRight(-1)
                            } else if (dragAccum < -68f) {
                                dragAccum = 0f
                                onMoveLeftRight(1)
                            }
                        }
                    )
                }
            }
            .testTag("anime_cluster_row")
    ) {
        // Dynamic Full-Bleed Hero Backdrop (smooth 450ms crossfade + cinematic OLED vignettes)
        Crossfade(
            targetState = activeBackdropUrl,
            animationSpec = tween(durationMillis = 450),
            label = "hero_dynamic_backdrop",
            modifier = Modifier
                .fillMaxSize()
                .testTag("hero_dynamic_backdrop")
        ) { backdropUrl ->
            if (backdropUrl.isNotBlank()) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = backdropUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(if (isLandscapeOrTv) 0.34f else 0.26f)
                    )
                    // Horizontal & vertical OLED vignettes keep ensemble sprites and typography razor-sharp
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.86f),
                                        Color.Black.copy(alpha = 0.35f),
                                        Color.Black.copy(alpha = 0.35f),
                                        Color.Black.copy(alpha = 0.86f)
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.72f),
                                        Color.Black.copy(alpha = 0.24f),
                                        Color.Black.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                }
            }
        }

        // Subtle Ambient OLED Stage Wash (Max 9% opacity so it never bleeds over neighboring characters)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("ensemble_ambient_wash")
        ) {
            val w = size.width
            val h = size.height
            val spotX = if (isLandscapeOrTv) {
                val trackPx = stageTrackWidth.toPx()
                val trackLeft = ((w - trackPx) * 0.5f).coerceAtLeast(0f)
                trackLeft + trackPx * activeFractionX
            } else {
                w * 0.5f
            }
            val spotlightCenter = Offset(spotX, h * 0.56f)
            val spotlightRadius = maxOf(w * 0.34f, h * 0.58f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.09f),
                        secondaryGlow.copy(alpha = 0.03f),
                        Color.Transparent
                    ),
                    center = spotlightCenter,
                    radius = spotlightRadius
                ),
                radius = spotlightRadius,
                center = spotlightCenter
            )

            // Restrained floor rim highlight directly under active character
            val floorY = h - frontRowBottomPad.toPx()
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.14f),
                        secondaryGlow.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(spotX, floorY),
                    radius = w * 0.22f
                ),
                topLeft = Offset(spotX - w * 0.22f, floorY - 10.dp.toPx()),
                size = Size(w * 0.44f, 18.dp.toPx())
            )
        }

        // Single Tightly Bounded Interleaved 10-Character Track
        // Focusable Zone 2 is strictly this sibling track (NOT wrapping HeroActionPills!), preventing Down-key focus traps!
        Box(
            modifier = Modifier
                .width(stageTrackWidth)
                .fillMaxSize()
                .align(if (isLandscapeOrTv) Alignment.BottomCenter else Alignment.BottomStart)
                .offset(x = animatedPanX)
                .focusRequester(ensembleFocusRequester)
                .onFocusChanged { focusState ->
                    ensembleStageFocused = focusState.isFocused
                    if (focusState.isFocused) {
                        onEnsembleFocused()
                    }
                }
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    if (!ensembleStageFocused || keyEvent.type != KeyEventType.KeyDown) {
                        return@onPreviewKeyEvent false
                    }
                    when (keyEvent.key) {
                        Key.DirectionLeft -> {
                            onMoveLeftRight(-1)
                            true
                        }
                        Key.DirectionRight -> {
                            onMoveLeftRight(1)
                            true
                        }
                        Key.DirectionUp -> {
                            runCatching { topBarFocusRequester.requestFocus() }.isSuccess
                        }
                        Key.DirectionDown -> {
                            runCatching { openShowFocusRequester.requestFocus() }.isSuccess
                        }
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                            onOpenNode(activeNode)
                            true
                        }
                        Key.MediaPlay, Key.MediaPlayPause -> {
                            onQuickPlayNode(activeNode)
                            true
                        }
                        else -> false
                    }
                }
        ) {
            nodes.forEach { node ->
                val isSelected = node.index == focusedIndex
                val isBackRow = node.stageRow == 0
                val nodeXFrac = slotFractionX(node)
                val centerX = stageTrackWidth * nodeXFrac
                val leftOffset = centerX - (charWidth / 2f)

                // Gentle crowd-parting (+/-16dp) so the group shifts naturally without breaking formation
                val partOffsetX: Dp = when {
                    isSelected -> 0.dp
                    nodeXFrac < activeFractionX -> (-16).dp
                    nodeXFrac > activeFractionX -> 16.dp
                    else -> 0.dp
                }
                // Gentle back-row step-forward motion when selected (+10dp toward foreground)
                val stepOffsetY: Dp = if (isSelected && isBackRow) 10.dp else 0.dp

                val targetScale = when {
                    isSelected -> 1.05f
                    isBackRow -> 0.90f
                    else -> 1.0f
                }

                val playbackMode = when {
                    isSelected -> SpritePlaybackMode.FOCUSED_9FPS
                    kotlin.math.abs(nodeXFrac - activeFractionX) <= 0.19f ->
                        SpritePlaybackMode.ADJACENT_IDLE_4FPS
                    else -> SpritePlaybackMode.DISTANT_PAUSED_FRAME0
                }

                val zLayer = when {
                    isSelected -> 30f
                    !isBackRow -> 20f
                    else -> 10f
                }

                val bottomMargin = if (isBackRow) frontRowBottomPad + backRowElevation else frontRowBottomPad

                // 1. Visual-only Sprite Layer (NO pointer/tap handlers so transparent margins never steal taps)
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = leftOffset)
                        .padding(bottom = bottomMargin)
                        .width(charWidth)
                        .height(charHeight)
                        .zIndex(zLayer)
                        .testTag("cluster_visual_${node.index}")
                ) {
                    SpriteLoop(
                        spriteResId = node.spriteResId,
                        mode = playbackMode,
                        primaryGlowColor = Color(node.primaryGlowHex),
                        secondaryGlowColor = Color(node.secondaryGlowHex),
                        pulseTrigger = pulsingIndex == node.index,
                        showFloorRimGlow = true,
                        scaleOverride = targetScale,
                        brightnessOverride = if (isSelected) 1.0f else 0.83f,
                        alphaOverride = if (isSelected) 1.0f else 0.90f,
                        offsetXdp = partOffsetX,
                        offsetYdp = stepOffsetY,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // 2. Slim Silhouette-Fitted Body Hitbox (Front: 42%w x 82%h z30; Back: 42%w x 85%h z25)
                val effectiveCenterX = centerX + partOffsetX
                val bodyHitW = charWidth * 0.42f
                val bodyHitH = charHeight * if (isBackRow) 0.85f else 0.82f
                val bodyHitZ = if (isBackRow) 25f else 30f
                val bodyBottom = (bottomMargin - stepOffsetY).coerceAtLeast(0.dp)

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = effectiveCenterX - (bodyHitW / 2f))
                        .padding(bottom = bodyBottom)
                        .width(bodyHitW)
                        .height(bodyHitH)
                        .zIndex(bodyHitZ)
                        .testTag("cluster_node_${node.index}")
                        .holdQuickPlayGesture(
                            controller = holdController,
                            onShortClick = {
                                if (isSelected) onOpenNode(node) else onFocusNode(node.index)
                            },
                            onQuickPlay = {
                                onFocusNode(node.index)
                                onQuickPlayNode(node)
                            }
                        )
                )

                // 3. Dedicated Back-Row Upper-Head Hitbox (38%w x 35%h at top, z35 > front z30)
                // Guarantees tapping a back-row character's face/hair is NEVER blocked by front-row neighbors
                if (isBackRow) {
                    val headHitW = charWidth * 0.38f
                    val headHitH = charHeight * 0.35f
                    val headBottom = bodyBottom + (charHeight * 0.65f)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = effectiveCenterX - (headHitW / 2f))
                            .padding(bottom = headBottom)
                            .width(headHitW)
                            .height(headHitH)
                            .zIndex(35f)
                            .testTag("cluster_head_hitbox_${node.index}")
                            .holdQuickPlayGesture(
                                controller = holdController,
                                onShortClick = {
                                    if (isSelected) onOpenNode(node) else onFocusNode(node.index)
                                },
                                onQuickPlay = {
                                    onFocusNode(node.index)
                                    onQuickPlayNode(node)
                                }
                            )
                    )
                }
            }
        }

        // Bottom Black Vignette grounding the characters and ensuring crisp floating typography
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isLandscapeOrTv) 168.dp else 196.dp)
                .align(Alignment.BottomCenter)
                .zIndex(45f)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.78f),
                            Color.Black.copy(alpha = 0.96f),
                            Color.Black
                        )
                    )
                )
        )

        // Tight Hero Overlay: Merged Eyebrow + Show Title (+ New Episode Pulse Dot) + Pills + Cast Dock
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .zIndex(50f)
                .padding(horizontal = safeHorizontal, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(if (isLandscapeOrTv) 6.dp else 8.dp)
        ) {
            if (isLandscapeOrTv) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = eyebrowText,
                                style = MaterialTheme.typography.labelMedium,
                                color = primaryGlow,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("hero_eyebrow_line")
                            )
                            if (isNodeFresh(activeNode)) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0x2E10B981),
                                    border = BorderStroke(0.75.dp, Color(0x8010B981))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        NewEpisodePulseDot(sizeDp = 6f)
                                        Text(
                                            text = "NEW EPISODE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF34D399)
                                        )
                                    }
                                }
                            }
                            if (activeLatestEpisode != null && activeLatestEpisode.dateLabel.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0x99101320),
                                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f))
                                ) {
                                    Text(
                                        text = "Latest · ${activeLatestEpisode.dateLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.86f),
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (showHoldOkHint) {
                                Text(
                                    text = "· Hold OK 1.2s Quick-Play",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.50f),
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = activeNode.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    HeroActionPills(
                        activeNode = activeNode,
                        liveShow = liveShow,
                        activeResumeItem = activeResumeItem,
                        holdController = holdController,
                        ensembleFocusRequester = ensembleFocusRequester,
                        openShowFocusRequester = openShowFocusRequester,
                        nextBelowHeroRequester = nextBelowHeroRequester,
                        onOpenNode = onOpenNode,
                        onQuickPlayNode = onQuickPlayNode,
                        onResumeActive = onResumeActive,
                        onWatchLive = onWatchLive
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = eyebrowText,
                            style = MaterialTheme.typography.labelMedium,
                            color = primaryGlow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("hero_eyebrow_line")
                        )
                        if (isNodeFresh(activeNode)) {
                            NewEpisodePulseDot(sizeDp = 7f)
                        }
                    }
                    Text(
                        text = activeNode.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    HeroActionPills(
                        activeNode = activeNode,
                        liveShow = liveShow,
                        activeResumeItem = activeResumeItem,
                        holdController = holdController,
                        ensembleFocusRequester = ensembleFocusRequester,
                        openShowFocusRequester = openShowFocusRequester,
                        nextBelowHeroRequester = nextBelowHeroRequester,
                        onOpenNode = onOpenNode,
                        onQuickPlayNode = onQuickPlayNode,
                        onResumeActive = onResumeActive,
                        onWatchLive = onWatchLive
                    )
                }
            }

            // Minimalist Quick-Jump Cast Indicator Dock with New Episode pulse dots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    .testTag("ensemble_quickjump_dock"),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                nodes.forEachIndexed { idx, node ->
                    val isSelected = idx == focusedIndex
                    val hasFresh = isNodeFresh(node)
                    val dotWidth by animateDpAsState(
                        targetValue = if (isSelected) 28.dp else 8.dp,
                        animationSpec = tween(durationMillis = 220),
                        label = "quickjump_dot_width"
                    )
                    val dotColor = if (isSelected) Color(node.primaryGlowHex) else Color.White.copy(alpha = 0.28f)
                    Box(
                        modifier = Modifier
                            .clickable { onFocusNode(idx) }
                            .padding(vertical = 3.dp)
                            .testTag("quickjump_dot_$idx")
                    ) {
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(dotWidth)
                                .clip(RoundedCornerShape(999.dp))
                                .background(dotColor)
                        )
                        if (hasFresh) {
                            NewEpisodePulseDot(
                                sizeDp = 5f,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-3).dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroActionPills(
    activeNode: ClusterNode,
    liveShow: Show?,
    activeResumeItem: WatchHistoryItem?,
    holdController: HoldQuickPlayController,
    ensembleFocusRequester: FocusRequester,
    openShowFocusRequester: FocusRequester,
    nextBelowHeroRequester: FocusRequester,
    onOpenNode: (ClusterNode) -> Unit,
    onQuickPlayNode: (ClusterNode) -> Unit,
    onResumeActive: () -> Unit,
    onWatchLive: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Button(
            onClick = { onOpenNode(activeNode) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ),
            modifier = Modifier
                .height(48.dp)
                .focusRequester(openShowFocusRequester)
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (keyEvent.key) {
                        Key.DirectionUp -> {
                            runCatching { ensembleFocusRequester.requestFocus() }.isSuccess
                        }
                        Key.DirectionDown -> {
                            runCatching { nextBelowHeroRequester.requestFocus() }.isSuccess
                        }
                        else -> false
                    }
                }
                .tvFocusGlow(shape = RoundedCornerShape(14.dp))
                .holdQuickPlayGesture(
                    controller = holdController,
                    onShortClick = { onOpenNode(activeNode) },
                    onQuickPlay = { onQuickPlayNode(activeNode) }
                )
                .testTag("hero_primary_open_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = when {
                    activeNode.isCustomLibraryNode -> "Open Custom Library"
                    activeNode.isMovieCatalog -> "Browse Movies"
                    else -> "Open Show"
                },
                style = MaterialTheme.typography.labelLarge
            )
        }

        if (!activeNode.isCustomLibraryNode && !activeNode.isMovieCatalog) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = JuicyGlassSurface,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                modifier = Modifier
                    .height(48.dp)
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (keyEvent.key) {
                            Key.DirectionUp -> {
                                runCatching { ensembleFocusRequester.requestFocus() }.isSuccess
                            }
                            Key.DirectionDown -> {
                                runCatching { nextBelowHeroRequester.requestFocus() }.isSuccess
                            }
                            else -> false
                        }
                    }
                    .tvFocusGlow(shape = RoundedCornerShape(14.dp))
                    .clickable {
                        if (activeResumeItem != null) {
                            onResumeActive()
                        } else {
                            onQuickPlayNode(activeNode)
                        }
                    }
                    .testTag("hero_instant_play_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (activeResumeItem != null) "Resume" else "Play Latest",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }

        if (liveShow != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = JuicyGlassSurface,
                border = BorderStroke(1.dp, JuicyGlassBorder),
                modifier = Modifier
                    .height(48.dp)
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (keyEvent.key) {
                            Key.DirectionUp -> {
                                runCatching { ensembleFocusRequester.requestFocus() }.isSuccess
                            }
                            Key.DirectionDown -> {
                                runCatching { nextBelowHeroRequester.requestFocus() }.isSuccess
                            }
                            else -> false
                        }
                    }
                    .tvFocusGlow(shape = RoundedCornerShape(14.dp))
                    .clickable(onClick = onWatchLive)
                    .testTag("watch_live_now_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = RasagullaIcons.LiveTv,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    LivePulseBadge(label = "24/7 LIVE")
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(999.dp))
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            textAlign = TextAlign.Start
        )
    }
}
