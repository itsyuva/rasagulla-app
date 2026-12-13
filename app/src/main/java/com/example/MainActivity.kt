package com.example

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import android.app.ActivityManager
import android.content.ComponentCallbacks2
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import com.example.ui.theme.RasagullaIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.model.AppMeta
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import com.example.model.Episode
import com.example.repository.RasagullaRepository
import com.example.ui.components.AddShowLinksDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.components.SpriteSheetCache
import com.example.ui.components.tvFocusGlow
import com.example.ui.theme.JuicyGlassBorder
import com.example.ui.theme.JuicyGlassSurface
import com.example.ui.theme.LiveEmerald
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
import com.example.ui.theme.RasagullaTheme
import com.example.viewmodel.RasagullaViewModel
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    companion object {
        private val coilInitialized = AtomicBoolean(false)
        internal val RELEASE_NOTE_MARKDOWN_REGEX = Regex("""[#*_`>~]+""")
        internal val RELEASE_NOTE_NEWLINES_REGEX = Regex("""\n{3,}""")

        private fun ensureCoilInitialized(appContext: android.content.Context) {
            if (!coilInitialized.compareAndSet(false, true)) return
            val coilClient = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(18, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .addInterceptor { chain ->
                    val original = chain.request()
                    val host = original.url.host.lowercase()
                    val isTmdbHost = host.contains("tmdb.org") || host.contains("themoviedb.org")
                    val builder = original.newBuilder()
                        .header("User-Agent", RasagullaRepository.USER_AGENT)
                        .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
                    if (!isTmdbHost) {
                        val referer = when {
                            host.contains("tamildhool") -> "https://www.tamildhool.tech/"
                            host.contains("tamilsiragu") -> "https://tamilsiragu.com/"
                            host.contains("1tamilcrow") || host.contains("tamilcrow") -> "https://www.1tamilcrow.net/"
                            host.contains("movierulz") -> "https://www.5movierulz.mortgage/"
                            host.contains("arivumani") -> "https://arivumani.net/"
                            host.contains("tamilgun") -> "https://tamilgun.now/"
                            else -> "${original.url.scheme}://${original.url.host}/"
                        }
                        builder.header("Referer", referer)
                    }
                    chain.proceed(builder.build())
                }
                .build()

            val am = appContext.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? ActivityManager
            val memPercent = if (am?.isLowRamDevice == true || Runtime.getRuntime().maxMemory() <= 256L * 1024L * 1024L) {
                0.10
            } else {
                0.14
            }

            Coil.setImageLoader(
                ImageLoader.Builder(appContext)
                    .okHttpClient(coilClient)
                    .memoryCache {
                        MemoryCache.Builder(appContext)
                            .maxSizePercent(memPercent)
                            .build()
                    }
                    .diskCache {
                        DiskCache.Builder()
                            .directory(File(appContext.cacheDir, "image_cache"))
                            .maxSizeBytes(48L * 1024L * 1024L)
                            .build()
                    }
                    .respectCacheHeaders(false)
                    .crossfade(180)
                    .build()
            )
        }

        internal fun isPlayerBackKeyCode(keyCode: Int): Boolean =
            keyCode == android.view.KeyEvent.KEYCODE_BACK ||
                keyCode == android.view.KeyEvent.KEYCODE_ESCAPE ||
                keyCode == android.view.KeyEvent.KEYCODE_BUTTON_B

        /**
         * Pure state-machine for Android TV hardware Back interception before WebView/child dispatch.
         * Returns Pair(consumedEvent, nextConsumedDownState).
         */
        internal fun handlePlayerBackDispatch(
            keyCode: Int,
            action: Int,
            repeatCount: Int,
            consumedDown: Boolean,
            handler: (() -> Boolean)?
        ): Pair<Boolean, Boolean> {
            if (!isPlayerBackKeyCode(keyCode) || handler == null) {
                return false to consumedDown
            }
            return when (action) {
                android.view.KeyEvent.ACTION_DOWN -> {
                    if (repeatCount == 0 && handler.invoke()) {
                        true to true
                    } else if (consumedDown) {
                        true to true
                    } else {
                        false to false
                    }
                }
                android.view.KeyEvent.ACTION_UP -> {
                    if (consumedDown) {
                        true to false
                    } else {
                        false to false
                    }
                }
                else -> false to consumedDown
            }
        }
    }

    internal var playerBackKeyHandler: (() -> Boolean)? = null
    private var consumedPlayerBackDown: Boolean = false

    @android.annotation.SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        val (consumed, nextDown) = handlePlayerBackDispatch(
            keyCode = event.keyCode,
            action = event.action,
            repeatCount = event.repeatCount,
            consumedDown = consumedPlayerBackDown,
            handler = playerBackKeyHandler
        )
        consumedPlayerBackDown = nextDown
        if (consumed) return true
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        ensureCoilInitialized(applicationContext)

        setContent {
            RasagullaTheme {
                RasagullaApp()
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            runCatching { Coil.imageLoader(applicationContext).memoryCache?.clear() }
        }
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL || level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE) {
            SpriteSheetCache.clearCache()
        }
    }
}

private data class TopLevelTab(
    val route: Any,
    val labelRes: Int,
    val icon: ImageVector,
    val tag: String
)

private val topLevelTabs = listOf(
    TopLevelTab(HomeRoute, R.string.tab_home, Icons.Rounded.Home, "nav_home"),
    TopLevelTab(MoviesRoute, R.string.tab_movies, RasagullaIcons.Movie, "nav_movies"),
    TopLevelTab(SearchRoute, R.string.tab_search, Icons.Rounded.Search, "nav_search"),
    TopLevelTab(LibraryRoute, R.string.tab_library, RasagullaIcons.Bookmark, "nav_library")
)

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

    val exportBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportLibraryBackupToUri(context, uri)
        }
    }

    val importBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importLibraryBackupFromUri(context, uri)
        }
    }

    // Preload all 10 transparent 2x6 anime sprite sheets at app boot so TV focus never flickers
    LaunchedEffect(Unit) {
        SpriteSheetCache.preloadAll(
            context = context,
            resIds = viewModel.clusterNodes.map { it.spriteResId }
        )
    }

    val isHomeDest = currentDest == null || currentDest.hasRoute(HomeRoute::class)
    val isTopLevel = isHomeDest ||
        currentDest.hasRoute(MoviesRoute::class) ||
        currentDest.hasRoute(SearchRoute::class) ||
        currentDest.hasRoute(LibraryRoute::class)

    // Android TV & Mobile double-Back exit guard on Home screen
    var lastBackPressMs by remember { mutableLongStateOf(0L) }
    BackHandler(enabled = isHomeDest && !showSettingsDialog && !showAddLinksDialog) {
        val now = System.currentTimeMillis()
        if (now - lastBackPressMs < 2000L) {
            activity?.finish()
        } else {
            lastBackPressMs = now
            Toast.makeText(
                context,
                context.getString(R.string.press_back_again_exit),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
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
            navController.navigate(target) {
                popUpTo<PlayerRoute> { inclusive = true }
            }
        } else {
            navController.navigate(target)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTvWide = maxWidth >= 840.dp
        val useNavRail = maxWidth >= 600.dp && !isTvWide
        val tvTopBarFocusRequester = remember { FocusRequester() }
        val homeEnsembleFocusRequester = remember { FocusRequester() }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (isTopLevel && !useNavRail && !isTvWide) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        topLevelTabs.forEach { tab ->
                            val selected = currentDest?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(text = stringResource(tab.labelRes)) },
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Single Persistent Fixed-Position Android TV Top Nav Bar shared across ALL top-level tabs
                // Zero layout shift: brand locked left, Home/Movies/Search/My Library/+Add Links/Settings locked right
                if (isTvWide && isTopLevel) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(androidx.compose.ui.graphics.Color.Black)
                            .statusBarsPadding()
                            .height(62.dp)
                            .padding(horizontal = 36.dp)
                            .testTag("tv_persistent_top_nav"),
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
                                    color = androidx.compose.ui.graphics.Color.White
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
                            topLevelTabs.forEachIndexed { tabIdx, tab ->
                                val selected = if (tab.route == HomeRoute) {
                                    isHomeDest
                                } else {
                                    currentDest?.hasRoute(tab.route::class) == true
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) androidx.compose.ui.graphics.Color.White else JuicyGlassSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) androidx.compose.ui.graphics.Color.White else JuicyGlassBorder
                                    ),
                                    modifier = Modifier
                                        .then(if (tabIdx == 0) Modifier.focusRequester(tvTopBarFocusRequester) else Modifier)
                                        .onPreviewKeyEvent { keyEvent ->
                                            if (isHomeDest && keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.DirectionDown) {
                                                runCatching { homeEnsembleFocusRequester.requestFocus() }.isSuccess
                                            } else false
                                        }
                                        .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                        .clickable { navigateTopLevel(tab.route) }
                                        .testTag(tab.tag)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = stringResource(tab.labelRes),
                                            tint = if (selected) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = JuicyGlassSurface,
                                border = BorderStroke(1.dp, JuicyGlassBorder),
                                modifier = Modifier
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (isHomeDest && keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.DirectionDown) {
                                            runCatching { homeEnsembleFocusRequester.requestFocus() }.isSuccess
                                        } else false
                                    }
                                    .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                    .clickable { viewModel.openAddLinksDialog() }
                                    .testTag("tv_top_add_links")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = RasagullaIcons.AddLink,
                                        contentDescription = stringResource(R.string.add_show_links),
                                        tint = androidx.compose.ui.graphics.Color(0xFF38BDF8),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "+ Add Links",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = androidx.compose.ui.graphics.Color.White
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = JuicyGlassSurface,
                                border = BorderStroke(1.dp, JuicyGlassBorder),
                                modifier = Modifier
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (isHomeDest && keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.DirectionDown) {
                                            runCatching { homeEnsembleFocusRequester.requestFocus() }.isSuccess
                                        } else false
                                    }
                                    .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                    .clickable { viewModel.openSettingsDialog() }
                                    .testTag("tv_top_settings")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.settings),
                                    tint = androidx.compose.ui.graphics.Color.White,
                                    modifier = Modifier.padding(9.dp).size(18.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (isTopLevel && useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            topLevelTabs.forEach { tab ->
                                val selected = currentDest?.hasRoute(tab.route::class) == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(text = stringResource(tab.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier
                                        .tvFocusGlow(shape = RoundedCornerShape(14.dp), focusedScale = 1.04f)
                                        .testTag(tab.tag)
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
                        modifier = Modifier
                            .weight(1f)
                            .background(androidx.compose.ui.graphics.Color.Black)
                    ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            viewModel = viewModel,
                            onOpenShow = { show ->
                                navController.navigate(ShowDetailRoute(show.id))
                            },
                            onPlayEpisode = { ep -> playEpisode(ep) },
                            onPlayLive = { liveShow ->
                                navController.navigate(
                                    PlayerRoute(
                                        title = liveShow.title,
                                        episodeUrl = liveShow.categoryUrl,
                                        showTitle = liveShow.channel,
                                        thumbnailUrl = liveShow.posterUrl,
                                        isLive = true
                                    )
                                )
                            },
                            onPlayMovie = { movie ->
                                navController.navigate(
                                    PlayerRoute(
                                        title = movie.title,
                                        episodeUrl = movie.categoryUrl,
                                        showTitle = movie.subtitle,
                                        thumbnailUrl = movie.posterUrl,
                                        resumePositionMs = viewModel.getSavedPosition(movie.categoryUrl)
                                    )
                                )
                            },
                            onResumeHistory = { history ->
                                navController.navigate(
                                    PlayerRoute(
                                        title = history.title,
                                        episodeUrl = history.episodeUrl,
                                        showTitle = history.showTitle,
                                        thumbnailUrl = history.thumbnailUrl,
                                        resumePositionMs = history.positionMs
                                    )
                                )
                            },
                            onOpenSearch = { navigateTopLevel(SearchRoute) },
                            onOpenMovies = { navigateTopLevel(MoviesRoute) },
                            onOpenLibrary = { navigateTopLevel(LibraryRoute) },
                            externalTopBarFocusRequester = if (isTvWide) tvTopBarFocusRequester else null,
                            externalEnsembleFocusRequester = if (isTvWide) homeEnsembleFocusRequester else null
                        )
                    }

                    composable<MoviesRoute> {
                        MoviesScreen(
                            viewModel = viewModel,
                            onPlayMovie = { movie ->
                                navController.navigate(
                                    PlayerRoute(
                                        title = movie.title,
                                        episodeUrl = movie.categoryUrl,
                                        showTitle = movie.subtitle,
                                        thumbnailUrl = movie.posterUrl,
                                        resumePositionMs = viewModel.getSavedPosition(movie.categoryUrl)
                                    )
                                )
                            }
                        )
                    }

                    composable<SearchRoute> {
                        SearchScreen(
                            viewModel = viewModel,
                            onOpenShow = { show ->
                                if (show.isLive) {
                                    navController.navigate(
                                        PlayerRoute(
                                            title = show.title,
                                            episodeUrl = show.categoryUrl,
                                            showTitle = show.channel,
                                            thumbnailUrl = show.posterUrl,
                                            isLive = true
                                        )
                                    )
                                } else {
                                    navController.navigate(ShowDetailRoute(show.id))
                                }
                            },
                            onPlayMovie = { movie ->
                                navController.navigate(
                                    PlayerRoute(
                                        title = movie.title,
                                        episodeUrl = movie.categoryUrl,
                                        showTitle = movie.subtitle,
                                        thumbnailUrl = movie.posterUrl,
                                        resumePositionMs = viewModel.getSavedPosition(movie.categoryUrl)
                                    )
                                )
                            },
                            onPlayEpisode = { ep -> playEpisode(ep) }
                        )
                    }

                    composable<LibraryRoute> {
                        LibraryScreen(
                            viewModel = viewModel,
                            onResumeHistory = { history ->
                                navController.navigate(
                                    PlayerRoute(
                                        title = history.title,
                                        episodeUrl = history.episodeUrl,
                                        showTitle = history.showTitle,
                                        thumbnailUrl = history.thumbnailUrl,
                                        resumePositionMs = history.positionMs
                                    )
                                )
                            },
                            onOpenWatchlistItem = { item ->
                                if (item.showId != null) {
                                    navController.navigate(ShowDetailRoute(item.showId))
                                } else if (item.episodeUrl != null) {
                                    navController.navigate(
                                        PlayerRoute(
                                            title = item.title,
                                            episodeUrl = item.episodeUrl,
                                            showTitle = item.subtitle,
                                            thumbnailUrl = item.thumbnailUrl,
                                            resumePositionMs = viewModel.getSavedPosition(item.episodeUrl)
                                        )
                                    )
                                }
                            },
                            onOpenCustomShow = { customShowId ->
                                navController.navigate(ShowDetailRoute(customShowId))
                            },
                            onPlayEpisode = { ep -> playEpisode(ep) }
                        )
                    }

                    composable<ShowDetailRoute> { entry ->
                        val route = entry.toRoute<ShowDetailRoute>()
                        ShowDetailScreen(
                            showId = route.showId,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onPlayEpisode = { ep -> playEpisode(ep) }
                        )
                    }

                    composable<PlayerRoute> { entry ->
                        val route = entry.toRoute<PlayerRoute>()
                        PlayerScreen(
                            title = route.title,
                            episodeUrl = route.episodeUrl,
                            showTitle = route.showTitle,
                            thumbnailUrl = route.thumbnailUrl,
                            resumePositionMs = route.resumePositionMs,
                            isLive = route.isLive,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onPlayNextEpisode = { nextEp ->
                                playEpisode(nextEp, replaceCurrentPlayer = true)
                            }
                        )
                    }
                    }
                }
            }
        }

        val pendingRelease = otaState.latestRelease
        val pendingApkUrl = pendingRelease?.apkDownloadUrl
        val isPlayerDest = currentDest?.hasRoute(PlayerRoute::class) == true
        val showUpdateModal = pendingRelease != null &&
            pendingRelease.hasUpdate &&
            !pendingApkUrl.isNullOrBlank() &&
            otaState.dismissedVersion != pendingRelease.version &&
            !showSettingsDialog &&
            !showAddLinksDialog &&
            !isPlayerDest

        if (showUpdateModal) {
            val updateNowFocusRequester = remember(pendingRelease.version) { FocusRequester() }
            val cleanNewVer = pendingRelease.version.removePrefix("v").removePrefix("V")
            val cleanCurrentVer = AppMeta.APP_VERSION.removePrefix("v").removePrefix("V")
            val conciseNotes = remember(pendingRelease.releaseNotes) {
                pendingRelease.releaseNotes
                    .replace(MainActivity.RELEASE_NOTE_MARKDOWN_REGEX, "")
                    .replace(MainActivity.RELEASE_NOTE_NEWLINES_REGEX, "\n\n")
                    .trim()
                    .take(360)
                    .ifBlank { "Improved streaming speed, TamilDhool & TamilSiragu playback, and Android TV stability." }
            }

            LaunchedEffect(pendingRelease.version) {
                kotlinx.coroutines.delay(80L)
                runCatching { updateNowFocusRequester.requestFocus() }
            }

            Dialog(
                onDismissRequest = {
                    viewModel.dismissOtaBanner()
                    if (isTvWide && isHomeDest) {
                        runCatching { homeEnsembleFocusRequester.requestFocus() }
                    }
                },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = androidx.compose.ui.graphics.Color(0xF50B0F1A),
                    border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0x5738BDF8)),
                    shadowElevation = 24.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .widthIn(max = 500.dp)
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.Escape) {
                                viewModel.dismissOtaBanner()
                                if (isTvWide && isHomeDest) {
                                    runCatching { homeEnsembleFocusRequester.requestFocus() }
                                }
                                true
                            } else false
                        }
                        .testTag("ota_update_modal")
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(LiveEmerald, CircleShape)
                            )
                            Text(
                                text = "NEW RELEASE READY",
                                style = MaterialTheme.typography.labelMedium,
                                color = androidx.compose.ui.graphics.Color(0xFF38BDF8)
                            )
                        }

                        Text(
                            text = "Update Available — v$cleanNewVer",
                            style = MaterialTheme.typography.headlineSmall,
                            color = androidx.compose.ui.graphics.Color.White
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = JuicyGlassSurface,
                            border = BorderStroke(1.dp, JuicyGlassBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Current: v$cleanCurrentVer",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f)
                                )
                                Text(
                                    text = "→",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.5f)
                                )
                                Text(
                                    text = "New: v$cleanNewVer",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = LiveEmerald
                                )
                            }
                        }

                        Text(
                            text = conciseNotes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.84f),
                            maxLines = 6
                        )

                        if (otaState.downloading) {
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { (otaState.downloadProgress / 100f).coerceIn(0f, 1f) },
                                color = LiveEmerald,
                                trackColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.dismissOtaBanner()
                                    if (isTvWide && isHomeDest) {
                                        runCatching { homeEnsembleFocusRequester.requestFocus() }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, JuicyGlassBorder),
                                modifier = Modifier
                                    .height(48.dp)
                                    .tvFocusGlow(shape = RoundedCornerShape(14.dp))
                                    .testTag("ota_banner_dismiss_button")
                            ) {
                                Text(
                                    text = "Later",
                                    color = androidx.compose.ui.graphics.Color.White
                                )
                            }

                            Button(
                                onClick = { viewModel.downloadAndInstallApk(context, pendingApkUrl) },
                                enabled = !otaState.downloading,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LiveEmerald,
                                    contentColor = androidx.compose.ui.graphics.Color(0xFF001F12)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .focusRequester(updateNowFocusRequester)
                                    .tvFocusGlow(shape = RoundedCornerShape(14.dp))
                                    .testTag("ota_banner_update_now_button")
                            ) {
                                Icon(
                                    imageVector = RasagullaIcons.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (otaState.downloading) {
                                        "Downloading ${otaState.downloadProgress}%…"
                                    } else {
                                        "Update Now"
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showAddLinksDialog) {
            AddShowLinksDialog(
                statuses = extractionStatuses,
                isExtracting = isExtractingLinks,
                onDismiss = {
                    viewModel.closeAddLinksDialog()
                    if (isTvWide && isHomeDest) {
                        runCatching { homeEnsembleFocusRequester.requestFocus() }
                    }
                },
                onExtract = { rawText -> viewModel.extractCustomShowUrls(rawText) },
                onUpdateItemTitle = { url, title -> viewModel.updateExtractionItemTitle(url, title) },
                onCommitLinks = { group, title -> viewModel.commitExtractedLinks(group, title) }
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
                onDismiss = {
                    viewModel.closeSettingsDialog()
                    if (isTvWide && isHomeDest) {
                        runCatching { homeEnsembleFocusRequester.requestFocus() }
                    }
                },
                onRepoChange = { viewModel.updateOtaRepo(it) },
                onManualUrlChange = { viewModel.updateOtaManualUrl(it) },
                onCheckUpdates = { viewModel.checkForOtaUpdates(silent = false, force = true) },
                onDownloadAndInstall = { url -> viewModel.downloadAndInstallApk(context, url) },
                onResetOtaSource = { viewModel.resetOtaSource() },
                onSyncAllCustom = { viewModel.syncAllCustomShows() },
                onClearCache = { viewModel.clearThumbnailAndScraperCache(context) },
                onCycleDefaultAspect = { viewModel.cycleDefaultAspectMode() },
                onToggleAutoNext = { viewModel.toggleAutoNext() },
                onToggleShowStreamStats = { viewModel.toggleShowStreamStats() },
                onTmdbCredentialChange = { viewModel.updateTmdbCredential(it) },
                onTestTmdbConnection = { viewModel.testTmdbConnection(it) },
                onExportBackup = {
                    val stamp = java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm", java.util.Locale.US)
                        .format(java.util.Date())
                    exportBackupLauncher.launch("Rasagulla_Library_Backup_$stamp.json")
                },
                onImportBackup = {
                    importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
            )
        }
    }
}
