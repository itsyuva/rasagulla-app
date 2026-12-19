package com.example.ui.app

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.model.Episode
import com.example.ui.components.AddShowLinksDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.components.SpriteSheetCache
import com.example.ui.components.tvFocusGlow
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.LibraryRoute
import com.example.ui.navigation.MoviesRoute
import com.example.ui.navigation.PlayerRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.ShowDetailRoute
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MoviesScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.ShowDetailScreen
import com.example.viewmodel.RasagullaViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RasagullaApp(viewModel: RasagullaViewModel = viewModel()) {
    val context = LocalContext.current
    val activity = context as? Activity
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val showAddLinksDialog by viewModel.showAddLinksDialog.collectAsStateWithLifecycle()
    val extractionStatuses by viewModel.extractionStatuses.collectAsStateWithLifecycle()
    val isExtractingLinks by viewModel.isExtractingLinks.collectAsStateWithLifecycle()
    val showSettingsDialog by viewModel.showSettingsDialog.collectAsStateWithLifecycle()
    val otaState by viewModel.otaState.collectAsStateWithLifecycle()
    val isSyncingCustom by viewModel.isSyncingAllCustom.collectAsStateWithLifecycle()
    val settingsToast by viewModel.settingsToast.collectAsStateWithLifecycle()
    val defaultAspectMode by viewModel.defaultAspectMode.collectAsStateWithLifecycle()
    val autoNextEnabled by viewModel.autoNextEnabled.collectAsStateWithLifecycle()
    val showStreamStats by viewModel.showStreamStats.collectAsStateWithLifecycle()
    val tmdbCredential by viewModel.tmdbCredential.collectAsStateWithLifecycle()
    val isTestingTmdb by viewModel.isTestingTmdb.collectAsStateWithLifecycle()
    val tmdbTestResult by viewModel.tmdbTestResult.collectAsStateWithLifecycle()

    val exportBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportLibraryBackupToUri(context, uri)
    }
    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importLibraryBackupFromUri(context, uri)
    }

    LaunchedEffect(Unit) {
        SpriteSheetCache.preloadAll(context, viewModel.clusterNodes.map { it.spriteResId })
    }

    val isHomeDest = currentDest == null || currentDest.hasRoute(HomeRoute::class)
    val isTopLevel = isHomeDest ||
        currentDest.hasRoute(MoviesRoute::class) ||
        currentDest.hasRoute(SearchRoute::class) ||
        currentDest.hasRoute(LibraryRoute::class)

    var lastBackPressMs by remember { mutableLongStateOf(0L) }
    BackHandler(enabled = isHomeDest && !showSettingsDialog && !showAddLinksDialog) {
        val now = System.currentTimeMillis()
        if (now - lastBackPressMs < 2000L) {
            activity?.finish()
        } else {
            lastBackPressMs = now
            Toast.makeText(context, context.getString(R.string.press_back_again_exit), Toast.LENGTH_SHORT).show()
        }
    }

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun playEpisode(episode: Episode, replaceCurrentPlayer: Boolean = false) {
        val target = PlayerRoute(
            title = episode.title,
            episodeUrl = episode.url,
            showTitle = episode.showTitle,
            thumbnailUrl = episode.thumbnailUrl,
            resumePositionMs = viewModel.getSavedPosition(episode.url),
            isLive = episode.isLive
        )
        if (replaceCurrentPlayer) {
            navController.navigate(target) { popUpTo<PlayerRoute> { inclusive = true } }
        } else {
            navController.navigate(target)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTvWide = maxWidth >= 840.dp
        val useNavRail = maxWidth >= 600.dp && !isTvWide
        val tvTopBarFocusRequester = remember { FocusRequester() }
        val homeEnsembleFocusRequester = remember { FocusRequester() }
        val restoreHomeFocus: () -> Unit = {
            if (isTvWide && isHomeDest) runCatching { homeEnsembleFocusRequester.requestFocus() }
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (isTopLevel && !useNavRail && !isTvWide) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, windowInsets = WindowInsets.navigationBars) {
                        topLevelTabs.forEach { tab ->
                            val selected = currentDest?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (isTvWide && isTopLevel) {
                    TvPersistentTopNavBar(
                        currentDest = currentDest,
                        isHomeDest = isHomeDest,
                        tvTopBarFocusRequester = tvTopBarFocusRequester,
                        homeEnsembleFocusRequester = homeEnsembleFocusRequester,
                        onBrandLogoTap = viewModel::onBrandLogoTap,
                        onNavigateTopLevel = ::navigateTopLevel,
                        onOpenAddLinks = viewModel::openAddLinksDialog,
                        onOpenSettings = viewModel::openSettingsDialog
                    )
                }

                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (isTopLevel && useNavRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            topLevelTabs.forEach { tab ->
                                val selected = currentDest?.hasRoute(tab.route::class) == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.tvFocusGlow(shape = RoundedCornerShape(14.dp), focusedScale = 1.04f).testTag(tab.tag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                        enterTransition = { EnterTransition.None },
                        exitTransition = { ExitTransition.None },
                        popEnterTransition = { EnterTransition.None },
                        popExitTransition = { ExitTransition.None },
                        modifier = Modifier.weight(1f).background(Color.Black)
                    ) {
                        composable<HomeRoute> {
                            HomeScreen(
                                viewModel = viewModel,
                                onOpenShow = { navController.navigate(ShowDetailRoute(it.id)) },
                                onPlayEpisode = { playEpisode(it) },
                                onPlayLive = { live -> navController.navigate(PlayerRoute(live.title, live.categoryUrl, live.channel, live.posterUrl, isLive = true)) },
                                onPlayMovie = { movie -> navController.navigate(PlayerRoute(movie.title, movie.categoryUrl, movie.subtitle, movie.posterUrl, viewModel.getSavedPosition(movie.categoryUrl))) },
                                onResumeHistory = { h -> navController.navigate(PlayerRoute(h.title, h.episodeUrl, h.showTitle, h.thumbnailUrl, h.positionMs)) },
                                onOpenSearch = { navigateTopLevel(SearchRoute) },
                                onOpenMovies = { navigateTopLevel(MoviesRoute) },
                                onOpenLibrary = { navigateTopLevel(LibraryRoute) },
                                externalTopBarFocusRequester = if (isTvWide) tvTopBarFocusRequester else null,
                                externalEnsembleFocusRequester = if (isTvWide) homeEnsembleFocusRequester else null
                            )
                        }
                        composable<MoviesRoute> {
                            MoviesScreen(viewModel = viewModel, onPlayMovie = { m -> navController.navigate(PlayerRoute(m.title, m.categoryUrl, m.subtitle, m.posterUrl, viewModel.getSavedPosition(m.categoryUrl))) })
                        }
                        composable<SearchRoute> {
                            SearchScreen(
                                viewModel = viewModel,
                                onOpenShow = { show ->
                                    if (show.isLive) navController.navigate(PlayerRoute(show.title, show.categoryUrl, show.channel, show.posterUrl, isLive = true))
                                    else navController.navigate(ShowDetailRoute(show.id))
                                },
                                onPlayMovie = { m -> navController.navigate(PlayerRoute(m.title, m.categoryUrl, m.subtitle, m.posterUrl, viewModel.getSavedPosition(m.categoryUrl))) },
                                onPlayEpisode = { playEpisode(it) }
                            )
                        }
                        composable<LibraryRoute> {
                            LibraryScreen(
                                viewModel = viewModel,
                                onResumeHistory = { h -> navController.navigate(PlayerRoute(h.title, h.episodeUrl, h.showTitle, h.thumbnailUrl, h.positionMs)) },
                                onOpenWatchlistItem = { item ->
                                    if (item.showId != null) navController.navigate(ShowDetailRoute(item.showId))
                                    else if (item.episodeUrl != null) navController.navigate(PlayerRoute(item.title, item.episodeUrl, item.subtitle, item.thumbnailUrl, viewModel.getSavedPosition(item.episodeUrl)))
                                },
                                onOpenCustomShow = { navController.navigate(ShowDetailRoute(it)) },
                                onPlayEpisode = { playEpisode(it) }
                            )
                        }
                        composable<ShowDetailRoute> { entry ->
                            ShowDetailScreen(showId = entry.toRoute<ShowDetailRoute>().showId, viewModel = viewModel, onBack = { navController.popBackStack() }, onPlayEpisode = { playEpisode(it) })
                        }
                        composable<PlayerRoute> { entry ->
                            val r = entry.toRoute<PlayerRoute>()
                            PlayerScreen(
                                title = r.title, episodeUrl = r.episodeUrl, showTitle = r.showTitle, thumbnailUrl = r.thumbnailUrl,
                                resumePositionMs = r.resumePositionMs, isLive = r.isLive, viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onPlayNextEpisode = { playEpisode(it, replaceCurrentPlayer = true) }
                            )
                        }
                    }
                }
            }
        }

        val pendingRelease = otaState.latestRelease
        val pendingApkUrl = pendingRelease?.apkDownloadUrl
        val isPlayerDest = currentDest?.hasRoute(PlayerRoute::class) == true
        if (pendingRelease != null && pendingRelease.hasUpdate && !pendingApkUrl.isNullOrBlank() &&
            otaState.dismissedVersion != pendingRelease.version && !showSettingsDialog && !showAddLinksDialog && !isPlayerDest
        ) {
            OtaUpdateModal(
                pendingRelease = pendingRelease,
                otaState = otaState,
                onDismiss = { viewModel.dismissOtaBanner(); restoreHomeFocus() },
                onUpdateNow = { viewModel.downloadAndInstallApk(context, pendingApkUrl) }
            )
        }

        if (showAddLinksDialog) {
            AddShowLinksDialog(
                statuses = extractionStatuses,
                isExtracting = isExtractingLinks,
                onDismiss = { viewModel.closeAddLinksDialog(); restoreHomeFocus() },
                onExtract = viewModel::extractCustomShowUrls,
                onUpdateItemTitle = viewModel::updateExtractionItemTitle,
                onCommitLinks = viewModel::commitExtractedLinks
            )
        }

        if (showSettingsDialog) {
            SettingsDialog(
                otaState = otaState,
                isSyncingCustom = isSyncingCustom,
                toastMessage = settingsToast,
                defaultAspectMode = defaultAspectMode,
                autoNextEnabled = autoNextEnabled,
                showStreamStats = showStreamStats,
                tmdbCredential = tmdbCredential,
                isTestingTmdb = isTestingTmdb,
                tmdbTestResult = tmdbTestResult,
                onDismiss = { viewModel.closeSettingsDialog(); restoreHomeFocus() },
                onRepoChange = viewModel::updateOtaRepo,
                onManualUrlChange = viewModel::updateOtaManualUrl,
                onCheckUpdates = { viewModel.checkForOtaUpdates(silent = false, force = true) },
                onDownloadAndInstall = { viewModel.downloadAndInstallApk(context, it) },
                onResetOtaSource = viewModel::resetOtaSource,
                onSyncAllCustom = viewModel::syncAllCustomShows,
                onClearCache = { viewModel.clearThumbnailAndScraperCache(context) },
                onCycleDefaultAspect = viewModel::cycleDefaultAspectMode,
                onToggleAutoNext = viewModel::toggleAutoNext,
                onToggleShowStreamStats = viewModel::toggleShowStreamStats,
                onTmdbCredentialChange = viewModel::updateTmdbCredential,
                onTestTmdbConnection = viewModel::testTmdbConnection,
                onExportBackup = {
                    val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date())
                    exportBackupLauncher.launch("Rasagulla_Library_Backup_$stamp.json")
                },
                onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
            )
        }
    }
}
