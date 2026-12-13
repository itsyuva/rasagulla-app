package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.example.R
import com.example.model.AppMeta
import com.example.model.CatchUpEpisodeItem
import com.example.model.ClusterNode
import com.example.model.CustomLibraryShow
import com.example.model.Episode
import com.example.model.ExtractionPhase
import com.example.model.ExtractionStatusItem
import com.example.model.MovieCategory
import com.example.model.OtaUiState
import com.example.model.PlayerEngineRole
import com.example.model.Show
import com.example.model.ShowSeason
import com.example.model.StreamExtractionStage
import com.example.model.StreamResolveState
import com.example.model.StreamSource
import com.example.model.TmdbArtwork
import com.example.model.TvSourceProvider
import com.example.model.VideoAspectMode
import com.example.model.WatchHistoryItem
import com.example.model.WatchlistItem
import com.example.repository.LocalLibraryStore
import com.example.repository.RasagullaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class RasagullaViewModel(application: Application) : AndroidViewModel(application) {

    val repository = RasagullaRepository()
    private val libraryStore = LocalLibraryStore(application)

    // Staggered 2-Row Group Photo Formation:
    // Back Row (stageRow = 0, cols 0..4): Ilaiyaraaja, A.R. Rahman, Suriya, Anirudh, Kamal Haasan
    // Front Row (stageRow = 1, cols 0..4): Vadivelu, Samantha, Thalapathy Vijay (center), Vijay Sethupathi, Rasagulla
    val clusterNodes: List<ClusterNode> = listOf(
        ClusterNode(
            index = 0,
            id = "node_saregama",
            title = "SaReGaMaPa Seniors",
            characterName = "Ilaiyaraaja",
            subtitle = "Soulful live Tamil musical battles",
            badge = "ZEE TAMIL",
            channel = "Zee Tamil",
            spriteResId = R.drawable.sprite_saregama,
            primaryGlowHex = 0xFFFFB300,
            secondaryGlowHex = 0xFFFF6F00,
            targetShowId = "saregamapa_seniors",
            stageRow = 0,
            stageCol = 0
        ),
        ClusterNode(
            index = 1,
            id = "node_tamilidol",
            title = "Tamil Idol",
            characterName = "A.R. Rahman",
            subtitle = "Sony Vizha next-gen music stage",
            badge = "SONY VIZHA",
            channel = "Sony Vizha",
            spriteResId = R.drawable.sprite_tamilidol,
            primaryGlowHex = 0xFFA855F7,
            secondaryGlowHex = 0xFF22D3EE,
            targetShowId = "tamil_idol",
            stageRow = 0,
            stageCol = 1
        ),
        ClusterNode(
            index = 2,
            id = "node_tamizha",
            title = "Tamizha Tamizha S3",
            characterName = "Suriya",
            subtitle = "Fearless debates & social voices",
            badge = "SEASON 3",
            channel = "Zee Tamil",
            spriteResId = R.drawable.sprite_tamizha,
            primaryGlowHex = 0xFF2979FF,
            secondaryGlowHex = 0xFFE3F2FD,
            targetShowId = "tamizha_tamizha_s3",
            stageRow = 0,
            stageCol = 2
        ),
        ClusterNode(
            index = 3,
            id = "node_supersinger",
            title = "Super Singer Season 12",
            characterName = "Anirudh Ravichander",
            subtitle = "Electric Tamil singing showdowns",
            badge = "SEASON 12",
            channel = "Vijay TV",
            spriteResId = R.drawable.sprite_supersinger,
            primaryGlowHex = 0xFF00E5FF,
            secondaryGlowHex = 0xFFFF2E93,
            targetShowId = "super_singer_s12",
            stageRow = 0,
            stageCol = 3
        ),
        ClusterNode(
            index = 4,
            id = "node_neeyanaana",
            title = "Neeya Naana",
            characterName = "Kamal Haasan",
            subtitle = "Iconic weekly Tamil discourse",
            badge = "TALK SHOW",
            channel = "Vijay TV",
            spriteResId = R.drawable.sprite_neeyanaana,
            primaryGlowHex = 0xFF448AFF,
            secondaryGlowHex = 0xFFE8F5FE,
            targetShowId = "neeya_naana",
            stageRow = 0,
            stageCol = 4
        ),
        ClusterNode(
            index = 5,
            id = "node_cwc",
            title = "Cooku with Comali",
            characterName = "Vadivelu",
            subtitle = "Non-stop comedy cooking chaos",
            badge = "SEASON 7",
            channel = "Vijay TV",
            spriteResId = R.drawable.sprite_cwc,
            primaryGlowHex = 0xFFFF6D00,
            secondaryGlowHex = 0xFFFFEA00,
            targetShowId = "cooku_with_comali",
            stageRow = 1,
            stageCol = 0
        ),
        ClusterNode(
            index = 6,
            id = "node_secondlove",
            title = "Second Love",
            characterName = "Samantha",
            subtitle = "Vijay TV romance & heartfelt stories",
            badge = "VIJAY TV",
            channel = "Vijay TV",
            spriteResId = R.drawable.sprite_secondlove,
            primaryGlowHex = 0xFFFF4D9E,
            secondaryGlowHex = 0xFFF5B7B1,
            targetShowId = "second_love",
            stageRow = 1,
            stageCol = 1
        ),
        ClusterNode(
            index = 7,
            id = "node_movies",
            title = "Movie Catalog",
            characterName = "Thalapathy Vijay",
            subtitle = "Latest Tamil blockbusters in 1080p HD",
            badge = "CINEMA HD",
            channel = "Tamil Cinema",
            spriteResId = R.drawable.sprite_movies,
            primaryGlowHex = 0xFFFFC107,
            secondaryGlowHex = 0xFF00E5FF,
            targetShowId = null,
            isMovieCatalog = true,
            stageRow = 1,
            stageCol = 2
        ),
        ClusterNode(
            index = 8,
            id = "node_biggboss",
            title = "Bigg Boss Tamil",
            characterName = "Vijay Sethupathi",
            subtitle = "Season 10 episodes & 24/7 live drama",
            badge = "VIJAY TV",
            channel = "Vijay TV",
            spriteResId = R.drawable.sprite_biggboss,
            primaryGlowHex = 0xFFFF4500,
            secondaryGlowHex = 0xFFFFB020,
            targetShowId = "bigg_boss_tamil",
            stageRow = 1,
            stageCol = 3
        ),
        ClusterNode(
            index = 9,
            id = "node_rasagulla",
            title = "Rasagulla",
            characterName = "Rasagulla",
            subtitle = "Your Custom Library & extracted Tamil shows",
            badge = "CUSTOM LIBRARY",
            channel = "Custom Library",
            spriteResId = R.drawable.sprite_rasagulla,
            primaryGlowHex = 0xFF10B981,
            secondaryGlowHex = 0xFF38BDF8,
            targetShowId = null,
            isCustomLibraryNode = true,
            stageRow = 1,
            stageCol = 4
        )
    )

    // Default focus on Thalapathy Vijay (Front Row Center, index 7)
    private val _focusedClusterIndex = MutableStateFlow(7)
    val focusedClusterIndex: StateFlow<Int> = _focusedClusterIndex.asStateFlow()

    val shows: StateFlow<List<Show>> = MutableStateFlow(repository.getCatalogShows()).asStateFlow()

    val watchHistory: StateFlow<List<WatchHistoryItem>> = libraryStore.watchHistory
    val watchlist: StateFlow<List<WatchlistItem>> = libraryStore.watchlist
    val customLibrary: StateFlow<List<CustomLibraryShow>> = libraryStore.customLibrary
    val hasCompletedHoldOk: StateFlow<Boolean> = libraryStore.hasCompletedHoldOk
    val autoNextEnabled: StateFlow<Boolean> = libraryStore.autoNextEnabled
    val defaultAspectMode: StateFlow<VideoAspectMode> = libraryStore.defaultAspectMode
    val showStreamStats: StateFlow<Boolean> = libraryStore.showStreamStats
    val selectedTvSource: StateFlow<TvSourceProvider> = libraryStore.selectedTvSource
    val tmdbCredential: StateFlow<String> = libraryStore.tmdbCredential
    val tmdbArtworkByShow: StateFlow<Map<String, TmdbArtwork>> = libraryStore.tmdbCache

    private data class PrefetchedEntry(val streams: List<StreamSource>, val savedAtMs: Long)
    private val inFlightTmdbKeys = ConcurrentHashMap.newKeySet<String>()
    private val prefetchedStreams = ConcurrentHashMap<String, PrefetchedEntry>()
    private val inFlightPrefetchUrls = ConcurrentHashMap.newKeySet<String>()

    private val _freshEpisodeShowIds = MutableStateFlow<Set<String>>(emptySet())
    private val _latestEpisodeByShow = MutableStateFlow<Map<String, Episode>>(emptyMap())
    val latestEpisodeByShow: StateFlow<Map<String, Episode>> = _latestEpisodeByShow.asStateFlow()

    val newEpisodeCatchUps: StateFlow<List<CatchUpEpisodeItem>> = combine(
        _latestEpisodeByShow,
        customLibrary,
        watchHistory
    ) { latestMap, customShows, history ->
        val watchedUrls = history.filter { it.isCompleted }.map { it.episodeUrl }.toSet()
        val watchedShowTitles = history
            .map { it.showTitle.trim().lowercase() }
            .filter { it.isNotBlank() }
            .toSet()

        val items = mutableListOf<CatchUpEpisodeItem>()
        val catalogById = shows.value.associateBy { it.id }

        latestMap.forEach { (showId, newest) ->
            if (newest.url in watchedUrls) return@forEach
            val show = catalogById[showId] ?: return@forEach
            if (show.isLive || show.isMovie) return@forEach
            val isToday = repository.isEpisodeFromToday(newest.dateLabel)
            val userFollowsShow = show.title.trim().lowercase() in watchedShowTitles
            if (isToday || userFollowsShow) {
                items += CatchUpEpisodeItem(
                    show = show,
                    episode = newest,
                    isFromToday = isToday,
                    reasonLabel = if (isToday) "NEW TODAY" else "NEW EPISODE"
                )
            }
        }

        customShows.forEach { custom ->
            val newest = custom.episodes.firstOrNull() ?: return@forEach
            if (newest.isLive || newest.url in watchedUrls) return@forEach
            val isToday = repository.isEpisodeFromToday(newest.dateLabel)
            val userFollowsShow = custom.title.trim().lowercase() in watchedShowTitles
            if (isToday || userFollowsShow) {
                items += CatchUpEpisodeItem(
                    show = custom.toShow(),
                    episode = newest,
                    isFromToday = isToday,
                    reasonLabel = if (isToday) "NEW TODAY" else "NEW EPISODE"
                )
            }
        }

        items
            .distinctBy { it.episode.url }
            .sortedWith(
                compareByDescending<CatchUpEpisodeItem> { it.isFromToday }
                    .thenByDescending { it.show.title.trim().lowercase() in watchedShowTitles }
                    .thenBy { it.show.title }
            )
            .take(10)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val freshEpisodeShowIds: StateFlow<Set<String>> = combine(
        _freshEpisodeShowIds,
        newEpisodeCatchUps
    ) { explicitFresh, catchUps ->
        val fromCatchUps = catchUps.map { item ->
            if (item.show.isCustom) "node_rasagulla" else item.show.id
        }.toSet()
        explicitFresh + fromCatchUps
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val latestUnfinishedHistory: StateFlow<WatchHistoryItem?> = watchHistory
        .map { list ->
            list.firstOrNull { !it.isCompleted && it.positionMs >= 5_000L }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val watchedEpisodeUrls: StateFlow<Set<String>> = watchHistory
        .map { list ->
            list.filter { it.isCompleted }.map { it.episodeUrl }.toSet()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    // 5-Tap Logo "Created by Yuva" Easter Egg
    private var logoTapCount = 0
    private var lastLogoTapMs = 0L
    private val _showYuvaEasterEgg = MutableStateFlow(false)
    val showYuvaEasterEgg: StateFlow<Boolean> = _showYuvaEasterEgg.asStateFlow()

    // Settings & Native Android OTA Update Drawer State
    private val _showSettingsDialog = MutableStateFlow(false)
    val showSettingsDialog: StateFlow<Boolean> = _showSettingsDialog.asStateFlow()

    private val _otaState = MutableStateFlow(
        OtaUiState(
            repo = libraryStore.getOtaGithubRepo(),
            manualUrl = libraryStore.getOtaManualUrl(),
            dismissedVersion = libraryStore.getOtaDismissedVersion()
        )
    )
    val otaState: StateFlow<OtaUiState> = _otaState.asStateFlow()

    private val _settingsToast = MutableStateFlow<String?>(null)
    val settingsToast: StateFlow<String?> = _settingsToast.asStateFlow()

    private val _isTestingTmdb = MutableStateFlow(false)
    val isTestingTmdb: StateFlow<Boolean> = _isTestingTmdb.asStateFlow()

    private val _tmdbTestResult = MutableStateFlow<Pair<Boolean, String>?>(null)
    val tmdbTestResult: StateFlow<Pair<Boolean, String>?> = _tmdbTestResult.asStateFlow()

    // Add Show Links Modal State
    private val _showAddLinksDialog = MutableStateFlow(false)
    val showAddLinksDialog: StateFlow<Boolean> = _showAddLinksDialog.asStateFlow()

    private val _extractionStatuses = MutableStateFlow<List<ExtractionStatusItem>>(emptyList())
    val extractionStatuses: StateFlow<List<ExtractionStatusItem>> = _extractionStatuses.asStateFlow()

    private val _isExtractingLinks = MutableStateFlow(false)
    val isExtractingLinks: StateFlow<Boolean> = _isExtractingLinks.asStateFlow()

    private val _isSyncingAllCustom = MutableStateFlow(false)
    val isSyncingAllCustom: StateFlow<Boolean> = _isSyncingAllCustom.asStateFlow()

    private val _syncingCustomIds = MutableStateFlow<Set<String>>(emptySet())
    val syncingCustomIds: StateFlow<Set<String>> = _syncingCustomIds.asStateFlow()

    private val _selectedMovieCategory = MutableStateFlow(MovieCategory.FEATURED)
    val selectedMovieCategory: StateFlow<MovieCategory> = _selectedMovieCategory.asStateFlow()

    private val _moviesByCategory = MutableStateFlow<Map<MovieCategory, List<Show>>>(emptyMap())
    val movies: StateFlow<List<Show>> = combine(_moviesByCategory, _selectedMovieCategory) { map, cat ->
        map[cat].orEmpty()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val featuredMovies: StateFlow<List<Show>> = _moviesByCategory.combine(_selectedMovieCategory) { map, _ ->
        map[MovieCategory.FEATURED].orEmpty()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLoadingMovies = MutableStateFlow(false)
    val isLoadingMovies: StateFlow<Boolean> = _isLoadingMovies.asStateFlow()

    private val _selectedShow = MutableStateFlow<Show?>(null)
    val selectedShow: StateFlow<Show?> = _selectedShow.asStateFlow()

    private val _selectedSeason = MutableStateFlow<ShowSeason?>(null)
    val selectedSeason: StateFlow<ShowSeason?> = _selectedSeason.asStateFlow()

    private val _episodes = MutableStateFlow<List<Episode>>(emptyList())
    val episodes: StateFlow<List<Episode>> = _episodes.asStateFlow()

    private val _nextPageUrl = MutableStateFlow<String?>(null)
    val nextPageUrl: StateFlow<String?> = _nextPageUrl.asStateFlow()

    private val _isLoadingEpisodes = MutableStateFlow(false)
    val isLoadingEpisodes: StateFlow<Boolean> = _isLoadingEpisodes.asStateFlow()

    private val _isLoadingOlderEpisodes = MutableStateFlow(false)
    val isLoadingOlderEpisodes: StateFlow<Boolean> = _isLoadingOlderEpisodes.asStateFlow()

    private val _episodesError = MutableStateFlow<String?>(null)
    val episodesError: StateFlow<String?> = _episodesError.asStateFlow()

    private val _emptySeasonIds = MutableStateFlow<Set<String>>(emptySet())
    val emptySeasonIds: StateFlow<Set<String>> = _emptySeasonIds.asStateFlow()

    private var episodesLoadJob: Job? = null
    private var loadOlderJob: Job? = null

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<Show>> = combine(
        shows,
        customLibrary,
        _moviesByCategory,
        _searchQuery
    ) { allShows, customShows, movieMap, query ->
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            emptyList()
        } else {
            val allMovies = movieMap.values.flatten().distinctBy { it.id }
            val customAsShows = customShows.map { it.toShow() }
            (allShows + customAsShows + allMovies).filter { item ->
                item.title.contains(trimmed, ignoreCase = true) ||
                    item.subtitle.contains(trimmed, ignoreCase = true) ||
                    item.channel.contains(trimmed, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchEpisodeResults: StateFlow<List<Episode>> = combine(
        _episodes,
        customLibrary,
        _searchQuery
    ) { loadedEps, customShows, query ->
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            emptyList()
        } else {
            val allEps = (customShows.flatMap { it.episodes } + loadedEps).distinctBy { it.url }
            allEps.filter { ep ->
                ep.title.contains(trimmed, ignoreCase = true) ||
                    ep.showTitle.contains(trimmed, ignoreCase = true) ||
                    ep.dateLabel.contains(trimmed, ignoreCase = true)
            }.take(24)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _streamResolveState = MutableStateFlow<StreamResolveState>(StreamResolveState.Idle)
    val streamResolveState: StateFlow<StreamResolveState> = _streamResolveState.asStateFlow()

    private val _extractionStage = MutableStateFlow(StreamExtractionStage.FETCHING_PAGE)
    val extractionStage: StateFlow<StreamExtractionStage> = _extractionStage.asStateFlow()

    private val _extractionStalled = MutableStateFlow(false)
    val extractionStalled: StateFlow<Boolean> = _extractionStalled.asStateFlow()

    private val _lastHomeFocusKey = MutableStateFlow<String?>(null)
    val lastHomeFocusKey: StateFlow<String?> = _lastHomeFocusKey.asStateFlow()

    // Exact visual left-to-right order across the staggered 2-row ensemble (9% -> 91%)
    private val visualEnsembleOrder = listOf(5, 0, 6, 1, 7, 2, 8, 3, 9, 4)

    private val _playerShowEpisodes = MutableStateFlow<List<Episode>>(emptyList())
    val playerShowEpisodes: StateFlow<List<Episode>> = _playerShowEpisodes.asStateFlow()

    private var streamResolveJob: Job? = null
    private var extractionWatchdogJob: Job? = null
    private var focusWarmupJob: Job? = null
    private var playerEpisodesLoadJob: Job? = null

    init {
        loadMovies(MovieCategory.FEATURED)
        refreshTodayFreshnessIndicators()
        viewModelScope.launch {
            delay(2_000L)
            checkForOtaUpdates(silent = true, force = true)
        }
    }

    fun selectClusterNode(index: Int) {
        val clamped = ((index % clusterNodes.size) + clusterNodes.size) % clusterNodes.size
        _focusedClusterIndex.value = clamped
    }

    fun rememberHomeFocusKey(key: String?) {
        _lastHomeFocusKey.value = key
    }

    /**
     * Deterministic Netflix-grade left-to-right traversal across all 10 ensemble characters (0..9).
     * Keeps D-pad Left/Right strictly moving along visual X order while Up/Down exits cleanly to
     * Top Bar and Hero Action Row with zero focus traps.
     */
    fun moveClusterFocusLeftRight(delta: Int): Boolean {
        if (delta == 0) return false
        val currentPos = visualEnsembleOrder.indexOf(_focusedClusterIndex.value)
        val safePos = if (currentPos >= 0) currentPos else 4
        val nextPos = ((safePos + if (delta > 0) 1 else -1) % visualEnsembleOrder.size + visualEnsembleOrder.size) % visualEnsembleOrder.size
        _focusedClusterIndex.value = visualEnsembleOrder[nextPos]
        return true
    }

    fun updateTmdbCredential(value: String) {
        libraryStore.setTmdbCredential(value)
        libraryStore.clearNegativeTmdbCache()
        _tmdbTestResult.value = null
    }

    fun testTmdbConnection(overrideInput: String) {
        if (_isTestingTmdb.value) return
        val clean = overrideInput.trim()
        if (clean != libraryStore.tmdbCredential.value) {
            libraryStore.setTmdbCredential(clean)
            libraryStore.clearNegativeTmdbCache()
        }
        viewModelScope.launch {
            _isTestingTmdb.value = true
            _tmdbTestResult.value = null
            try {
                val result = repository.testTmdbConnection(libraryStore.tmdbCredential.value)
                _tmdbTestResult.value = result
                if (result.first) {
                    // Warm Bigg Boss Tamil immediately on success
                    requestTmdbArtworkForShow("Bigg Boss Tamil")
                }
            } finally {
                _isTestingTmdb.value = false
            }
        }
    }

    fun tmdbCacheKey(showTitle: String): String = repository.tmdbCacheKey(showTitle)

    fun requestTmdbArtworkForShow(showTitle: String) {
        val key = repository.tmdbCacheKey(showTitle)
        if (key.length < 2) return
        if (libraryStore.getCachedTmdb(key) != null) return
        if (!inFlightTmdbKeys.add(key)) return

        viewModelScope.launch {
            try {
                val artwork = repository.lookupTmdbArtwork(showTitle, libraryStore.tmdbCredential.value)
                if (artwork != null && artwork.found) {
                    libraryStore.putCachedTmdb(key, artwork)
                    return@launch
                }

                // Fallback: pull first valid episode thumbnail from Custom Library or built-in show's scraped episode list
                val episodeCover = resolveLatestEpisodeCoverFallback(showTitle)
                if (!episodeCover.isNullOrBlank()) {
                    libraryStore.putCachedTmdb(
                        key,
                        TmdbArtwork(
                            backdropUrl = episodeCover,
                            posterUrl = episodeCover,
                            found = true,
                            cachedAt = System.currentTimeMillis()
                        )
                    )
                } else if (artwork != null) {
                    libraryStore.putCachedTmdb(key, artwork)
                }
            } finally {
                inFlightTmdbKeys.remove(key)
            }
        }
    }

    private suspend fun resolveLatestEpisodeCoverFallback(showTitle: String): String? {
        val targetLower = showTitle.trim().lowercase()
        val normTarget = repository.tmdbCacheKey(showTitle)

        // 1. Check Custom Library shows first (zero network latency)
        val matchingCustom = customLibrary.value.firstOrNull {
            it.title.trim().lowercase() == targetLower || repository.tmdbCacheKey(it.title) == normTarget
        }
        if (matchingCustom != null) {
            val existing = matchingCustom.episodes
                .map { it.thumbnailUrl.trim() }
                .firstOrNull { it.startsWith("http://") || it.startsWith("https://") }
            if (!existing.isNullOrBlank()) return existing
        }

        // 2. Check built-in shows' scraped episode list (e.g., Second Love)
        val matchingShow = shows.value.firstOrNull {
            !it.isLive && (it.title.trim().lowercase() == targetLower || repository.tmdbCacheKey(it.title) == normTarget)
        } ?: return null

        val page = runCatching {
            repository.fetchEpisodesPage(matchingShow, matchingShow.seasons.firstOrNull())
        }.getOrNull() ?: return null

        return page.episodes
            .map { it.thumbnailUrl.trim() }
            .firstOrNull { it.startsWith("http://") || it.startsWith("https://") }
    }

    private fun refreshTodayFreshnessIndicators() {
        viewModelScope.launch {
            val fresh = mutableSetOf<String>()
            val watched = watchedEpisodeUrls.value
            val discoveredLatest = _latestEpisodeByShow.value.toMutableMap()

            // Check Custom Library immediately (zero network cost)
            val customHasFresh = customLibrary.value.any { show ->
                val newest = show.episodes.firstOrNull()
                newest != null && repository.isEpisodeFromToday(newest.dateLabel) && newest.url !in watched
            }
            if (customHasFresh) fresh.add("node_rasagulla")

            // Prioritize user's recently watched shows + flagship reality/talk shows
            val watchedShowIds = watchHistory.value
                .mapNotNull { item ->
                    shows.value.firstOrNull {
                        !it.isLive && !it.isMovie && it.title.equals(item.showTitle, ignoreCase = true)
                    }?.id
                }
            val flagshipIds = listOf(
                "bigg_boss_tamil",
                "super_singer_s12",
                "cooku_with_comali",
                "saregamapa_seniors",
                "neeya_naana",
                "tamizha_tamizha_s3",
                "dance_jodi_dance",
                "second_love"
            )
            val probeShowIds = (watchedShowIds + flagshipIds).distinct().take(9)

            for (showId in probeShowIds) {
                val show = repository.getShowById(showId) ?: continue
                runCatching {
                    val page = repository.fetchEpisodesPage(show, show.seasons.firstOrNull())
                    val newest = page.episodes.firstOrNull()
                    if (newest != null) {
                        discoveredLatest[showId] = newest
                        _latestEpisodeByShow.value = discoveredLatest.toMap()
                        if (repository.isEpisodeFromToday(newest.dateLabel) && newest.url !in watched) {
                            fresh.add(showId)
                        }
                    }
                }
            }
            _freshEpisodeShowIds.value = fresh.toSet()
        }
    }

    fun markEpisodeFreshnessFromList(showId: String, episodes: List<Episode>) {
        val newest = episodes.firstOrNull()
        if (newest != null) {
            _latestEpisodeByShow.value = _latestEpisodeByShow.value + (showId to newest)
        }
        val isFresh = newest != null &&
            repository.isEpisodeFromToday(newest.dateLabel) &&
            newest.url !in watchedEpisodeUrls.value
        _freshEpisodeShowIds.value = if (isFresh) {
            _freshEpisodeShowIds.value + showId
        } else {
            _freshEpisodeShowIds.value - showId
        }
    }

    fun warmUpShowStream(showId: String?) {
        if (showId.isNullOrBlank()) return
        val show = repository.getShowById(showId)
            ?: customLibrary.value.firstOrNull { it.id == showId }?.toShow()
            ?: return
        if (show.isMovie) return

        focusWarmupJob?.cancel()
        focusWarmupJob = viewModelScope.launch {
            delay(420L)
            if (show.isLive) {
                val liveEpisode = Episode(
                    id = "${show.id}_live",
                    title = "${show.title} • Live",
                    url = show.categoryUrl,
                    showTitle = show.title,
                    channelBadge = show.channel,
                    isLive = true,
                    directStreams = show.directStreams
                )
                prefetchNextEpisodeStreams(liveEpisode)
                return@launch
            }

            // Prefer resuming an unfinished episode for this show if present in watch history
            val unfinished = watchHistory.value.firstOrNull { item ->
                !item.isCompleted &&
                    item.positionMs >= 5_000L &&
                    item.showTitle.equals(show.title, ignoreCase = true)
            }
            if (unfinished != null) {
                prefetchNextEpisodeStreams(
                    Episode(
                        id = unfinished.id,
                        title = unfinished.title,
                        url = unfinished.episodeUrl,
                        thumbnailUrl = unfinished.thumbnailUrl,
                        showTitle = unfinished.showTitle
                    )
                )
                return@launch
            }

            val cachedNewest = _latestEpisodeByShow.value[show.id]
                ?: customLibrary.value.firstOrNull { it.id == show.id }?.episodes?.firstOrNull()
            val targetEpisode = cachedNewest ?: runCatching {
                val page = repository.fetchEpisodesPage(show, show.seasons.firstOrNull())
                page.episodes.firstOrNull()?.also { ep ->
                    _latestEpisodeByShow.value = _latestEpisodeByShow.value + (show.id to ep)
                }
            }.getOrNull()

            if (targetEpisode != null) {
                prefetchNextEpisodeStreams(targetEpisode)
            }
        }
    }

    fun warmUpEpisodeStream(episode: Episode?) {
        if (episode == null || episode.url.isBlank()) return
        focusWarmupJob?.cancel()
        focusWarmupJob = viewModelScope.launch {
            delay(320L)
            prefetchNextEpisodeStreams(episode)
        }
    }

    fun loadPlayerEpisodesForShow(showTitle: String, currentEpisodeUrl: String) {
        playerEpisodesLoadJob?.cancel()
        val trimmedTitle = showTitle.trim()
        val existing = _episodes.value
        if (existing.isNotEmpty() && (
                existing.any { it.url == currentEpisodeUrl } ||
                    (trimmedTitle.isNotBlank() && existing.first().showTitle.equals(trimmedTitle, ignoreCase = true))
                )
        ) {
            _playerShowEpisodes.value = existing
            return
        }

        val customMatch = customLibrary.value.firstOrNull { custom ->
            custom.episodes.any { it.url == currentEpisodeUrl } ||
                (trimmedTitle.isNotBlank() && custom.title.equals(trimmedTitle, ignoreCase = true))
        }
        if (customMatch != null && customMatch.episodes.isNotEmpty()) {
            _playerShowEpisodes.value = customMatch.episodes
            return
        }

        val matchingShow = shows.value.firstOrNull { show ->
            !show.isMovie && !show.isLive && trimmedTitle.isNotBlank() &&
                (show.title.equals(trimmedTitle, ignoreCase = true) ||
                    trimmedTitle.contains(show.title, ignoreCase = true))
        }
        if (matchingShow == null) {
            _playerShowEpisodes.value = emptyList()
            return
        }

        playerEpisodesLoadJob = viewModelScope.launch {
            runCatching {
                val page = repository.fetchEpisodesPage(matchingShow, matchingShow.seasons.firstOrNull())
                if (page.episodes.isNotEmpty()) {
                    _playerShowEpisodes.value = page.episodes
                    markEpisodeFreshnessFromList(matchingShow.id, page.episodes)
                }
            }
        }
    }

    fun markHoldOkCompleted() {
        libraryStore.markHoldOkCompleted()
    }

    fun setAutoNextEnabled(enabled: Boolean) {
        libraryStore.setAutoNextEnabled(enabled)
    }

    fun toggleAutoNext() {
        libraryStore.setAutoNextEnabled(!autoNextEnabled.value)
    }

    fun setDefaultAspectMode(mode: VideoAspectMode) {
        libraryStore.setDefaultAspectMode(mode)
    }

    fun cycleDefaultAspectMode(): VideoAspectMode {
        val next = defaultAspectMode.value.next()
        libraryStore.setDefaultAspectMode(next)
        return next
    }

    fun toggleShowStreamStats() {
        libraryStore.setShowStreamStats(!showStreamStats.value)
    }

    fun setShowStreamStats(enabled: Boolean) {
        libraryStore.setShowStreamStats(enabled)
    }

    fun selectTvSource(provider: TvSourceProvider) {
        if (selectedTvSource.value == provider) return
        libraryStore.setSelectedTvSource(provider)
        loadOlderJob?.cancel()
        _isLoadingOlderEpisodes.value = false
        val show = _selectedShow.value
        if (show != null && !show.isCustom && !show.isMovie && !show.isLive) {
            _emptySeasonIds.value = emptySet()
            loadEpisodes(show, _selectedSeason.value, forceRefresh = false)
        }
    }

    fun switchPlayerTvSource(
        showTitle: String,
        episodeTitle: String,
        provider: TvSourceProvider,
        excludedCanonicalKeys: Set<String> = emptySet(),
        excludedHosts: Set<String> = emptySet(),
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        libraryStore.setSelectedTvSource(provider)
        streamResolveJob?.cancel()
        extractionWatchdogJob?.cancel()
        _extractionStage.value = StreamExtractionStage.SWITCHING_BACKUP
        _extractionStalled.value = false

        streamResolveJob = viewModelScope.launch {
            try {
                val streams = repository.resolveStreamsForProvider(
                    showTitle = showTitle,
                    episodeTitle = episodeTitle,
                    provider = provider,
                    excludedCanonicalKeys = excludedCanonicalKeys,
                    excludedHosts = excludedHosts
                )
                if (streams.isNotEmpty()) {
                    _streamResolveState.value = StreamResolveState.Ready(streams)
                    onResult?.invoke(true, "Switched to ${provider.shortLabel}")
                } else {
                    onResult?.invoke(false, "No distinct working stream on ${provider.shortLabel}")
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                onResult?.invoke(false, e.message ?: "Unable to switch to ${provider.shortLabel}")
            }
        }
    }

    fun onBrandLogoTap() {
        val now = System.currentTimeMillis()
        if (now - lastLogoTapMs > 2400L) {
            logoTapCount = 0
        }
        lastLogoTapMs = now
        logoTapCount += 1
        if (logoTapCount >= 5) {
            logoTapCount = 0
            viewModelScope.launch {
                _showYuvaEasterEgg.value = true
                delay(3200L)
                _showYuvaEasterEgg.value = false
            }
        }
    }

    fun openSettingsDialog() {
        _showSettingsDialog.value = true
    }

    fun closeSettingsDialog() {
        _showSettingsDialog.value = false
    }

    fun updateOtaRepo(repo: String) {
        libraryStore.setOtaGithubRepo(repo)
        _otaState.value = _otaState.value.copy(repo = repo)
    }

    fun updateOtaManualUrl(url: String) {
        libraryStore.setOtaManualUrl(url)
        _otaState.value = _otaState.value.copy(manualUrl = url)
    }

    fun resetOtaSource() {
        libraryStore.resetOtaSettings()
        _otaState.value = OtaUiState(
            repo = AppMeta.DEFAULT_OTA_REPO,
            manualUrl = "",
            statusMessage = "Reset to default update source"
        )
    }

    fun dismissOtaBanner() {
        val ver = _otaState.value.latestRelease?.version.orEmpty()
        if (ver.isNotBlank()) {
            libraryStore.setOtaDismissedVersion(ver)
            _otaState.value = _otaState.value.copy(dismissedVersion = ver)
        }
    }

    fun checkForOtaUpdates(silent: Boolean = false, force: Boolean = true) {
        val repo = _otaState.value.repo.trim()
        if (repo.isBlank() || _otaState.value.checking) return
        val now = System.currentTimeMillis()
        if (!force && now - libraryStore.getOtaLastCheckMs() < OTA_CHECK_THROTTLE_MS) {
            return
        }
        libraryStore.setOtaGithubRepo(repo)
        libraryStore.setOtaLastCheckMs(now)
        viewModelScope.launch {
            _otaState.value = _otaState.value.copy(
                checking = true,
                statusMessage = if (silent) _otaState.value.statusMessage else "Checking GitHub Releases…"
            )
            try {
                val release = repository.checkGithubLatestRelease(repo)
                val msg = if (release.hasUpdate) {
                    if (!release.apkDownloadUrl.isNullOrBlank()) {
                        "Update Available: ${release.displayLabel}"
                    } else {
                        "Update ${release.displayLabel} found, but no .apk asset was attached."
                    }
                } else {
                    "You're up to date (v${AppMeta.APP_VERSION})"
                }
                _otaState.value = _otaState.value.copy(
                    checking = false,
                    latestRelease = release,
                    statusMessage = msg
                )
            } catch (e: Exception) {
                _otaState.value = _otaState.value.copy(
                    checking = false,
                    statusMessage = if (silent) {
                        _otaState.value.statusMessage
                    } else {
                        e.message ?: "Unable to check updates"
                    }
                )
            }
        }
    }

    companion object {
        private const val OTA_CHECK_THROTTLE_MS = 30L * 60L * 1000L
        private const val PREFETCH_TTL_MS = 10 * 60 * 1000L
        private const val MAX_PREFETCH_ENTRIES = 24
    }

    fun downloadAndInstallApk(context: Context, apkUrl: String) {
        val cleanUrl = apkUrl.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            _otaState.value = _otaState.value.copy(statusMessage = "Enter a valid direct .apk URL")
            return
        }
        if (_otaState.value.downloading) return

        viewModelScope.launch {
            _otaState.value = _otaState.value.copy(
                downloading = true,
                downloadProgress = 0,
                statusMessage = "Downloading APK update…"
            )
            try {
                val destFile = File(File(context.cacheDir, "updates"), "rasagulla-update.apk")
                repository.downloadApkWithProgress(cleanUrl, destFile) { pct ->
                    _otaState.value = _otaState.value.copy(
                        downloadProgress = pct,
                        statusMessage = "Downloading update… $pct%"
                    )
                }
                _otaState.value = _otaState.value.copy(
                    downloading = false,
                    downloadProgress = 100,
                    statusMessage = "Launching Android installer…"
                )
                installApkFile(context, destFile)
            } catch (e: Exception) {
                _otaState.value = _otaState.value.copy(
                    downloading = false,
                    statusMessage = e.message ?: "APK download failed"
                )
            }
        }
    }

    private fun installApkFile(context: Context, apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            _otaState.value = _otaState.value.copy(
                statusMessage = "Enable 'Install unknown apps' for Rasagulla, then tap Install again."
            )
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(permIntent) }
            return
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(installIntent)
        }.onFailure { err ->
            _otaState.value = _otaState.value.copy(
                statusMessage = err.message ?: "Unable to launch package installer"
            )
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clearThumbnailAndScraperCache(context: Context) {
        viewModelScope.launch {
            repository.clearHtmlCache()
            libraryStore.clearTmdbCache()
            prefetchedStreams.clear()
            runCatching {
                val loader = Coil.imageLoader(context)
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
            }
            loadMovies(_selectedMovieCategory.value, forceRefresh = true)
            _settingsToast.value = "Cleared TMDB, thumbnail & scraper caches"
            delay(2500L)
            _settingsToast.value = null
        }
    }

    fun openAddLinksDialog() {
        _extractionStatuses.value = emptyList()
        _showAddLinksDialog.value = true
    }

    fun closeAddLinksDialog() {
        _showAddLinksDialog.value = false
    }

    fun extractCustomShowUrls(rawInput: String) {
        val urls = rawInput.lines()
            .map { it.trim() }
            .filter { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
            .distinct()
        if (urls.isEmpty() || _isExtractingLinks.value) return

        viewModelScope.launch {
            _isExtractingLinks.value = true
            val statuses = urls.mapIndexed { idx, url ->
                ExtractionStatusItem(
                    url = url,
                    title = url,
                    phase = ExtractionPhase.FETCHING,
                    editableTitle = "Custom Video ${idx + 1}"
                )
            }.toMutableList()
            _extractionStatuses.value = statuses.toList()

            for (i in urls.indices) {
                val url = urls[i]
                try {
                    val extracted = repository.extractUniversalLink(url, fallbackIndex = i + 1) { phaseName ->
                        val phase = if (phaseName == "parsing") ExtractionPhase.PARSING else ExtractionPhase.FETCHING
                        statuses[i] = statuses[i].copy(phase = phase)
                        _extractionStatuses.value = statuses.toList()
                    }
                    statuses[i] = ExtractionStatusItem(
                        url = url,
                        title = extracted.show.title,
                        phase = ExtractionPhase.READY,
                        episodeCount = extracted.show.episodes.size,
                        statusBadge = extracted.statusBadge,
                        needsUserTitle = extracted.needsUserTitle,
                        thumbnailUrl = extracted.show.coverArtwork,
                        isLive = extracted.isLive,
                        editableTitle = extracted.show.title,
                        extractedShow = extracted.show
                    )
                } catch (e: Exception) {
                    statuses[i] = ExtractionStatusItem(
                        url = url,
                        title = url,
                        phase = ExtractionPhase.ERROR,
                        statusBadge = "Failed",
                        errorMessage = e.message ?: "Extraction failed"
                    )
                }
                _extractionStatuses.value = statuses.toList()
            }

            // Smart fast-path: single cleanly-named link auto-saves right away
            val readyItems = statuses.filter { it.phase == ExtractionPhase.READY && it.extractedShow != null }
            if (urls.size == 1 && readyItems.size == 1 && !readyItems.first().needsUserTitle) {
                val item = readyItems.first()
                item.extractedShow?.let { libraryStore.upsertCustomShow(it) }
                val idx = statuses.indexOfFirst { it.url == item.url }
                if (idx >= 0) {
                    statuses[idx] = statuses[idx].copy(phase = ExtractionPhase.ADDED)
                    _extractionStatuses.value = statuses.toList()
                }
            }

            _isExtractingLinks.value = false
        }
    }

    fun updateExtractionItemTitle(url: String, newTitle: String) {
        _extractionStatuses.value = _extractionStatuses.value.map { item ->
            if (item.url == url) item.copy(editableTitle = newTitle) else item
        }
    }

    fun commitExtractedLinks(groupIntoSingleShow: Boolean, groupShowTitle: String) {
        val current = _extractionStatuses.value
        val ready = current.filter { it.phase == ExtractionPhase.READY && it.extractedShow != null }
        if (ready.isEmpty()) return

        if (groupIntoSingleShow && ready.size >= 2) {
            val cleanGroupTitle = groupShowTitle.trim().ifBlank { "Custom Show" }
            val mergedEpisodes = mutableListOf<Episode>()
            val seenEpUrls = mutableSetOf<String>()
            ready.forEachIndexed { idx, item ->
                val show = item.extractedShow ?: return@forEachIndexed
                val chosenItemTitle = item.editableTitle.trim().ifBlank { "Episode ${idx + 1}" }
                show.episodes.forEach { ep ->
                    if (seenEpUrls.add(ep.url)) {
                        val finalEpTitle = if (show.episodes.size == 1) chosenItemTitle else ep.title
                        mergedEpisodes.add(
                            ep.copy(
                                title = finalEpTitle,
                                showTitle = cleanGroupTitle
                            )
                        )
                    }
                }
            }
            val cover = ready.firstNotNullOfOrNull { it.thumbnailUrl.takeIf(String::isNotBlank) }.orEmpty()
            val primaryUrl = ready.first().url
            val groupId = "custom_group_" + cleanGroupTitle.lowercase()
                .replace(Regex("""[^a-z0-9]+"""), "_")
                .trim('_')
                .take(36) + "_" + (System.currentTimeMillis() % 10_000L)
            val groupedShow = CustomLibraryShow(
                id = groupId,
                title = cleanGroupTitle,
                channel = if (mergedEpisodes.any { it.isLive }) "Live TV" else "Custom Collection",
                coverArtwork = cover,
                sourceUrl = primaryUrl,
                episodes = mergedEpisodes,
                nextPageUrl = null,
                updatedAt = System.currentTimeMillis()
            )
            libraryStore.upsertCustomShow(groupedShow)
        } else {
            ready.forEachIndexed { idx, item ->
                val show = item.extractedShow ?: return@forEachIndexed
                val finalTitle = item.editableTitle.trim().ifBlank { "Custom Video ${idx + 1}" }
                val updatedEps = if (show.episodes.size == 1) {
                    show.episodes.map { it.copy(title = finalTitle, showTitle = finalTitle) }
                } else {
                    show.episodes.map { it.copy(showTitle = finalTitle) }
                }
                libraryStore.upsertCustomShow(
                    show.copy(
                        title = finalTitle,
                        episodes = updatedEps,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }

        _extractionStatuses.value = current.map { item ->
            if (item.phase == ExtractionPhase.READY && item.extractedShow != null) {
                item.copy(
                    title = item.editableTitle.trim().ifBlank { item.title },
                    phase = ExtractionPhase.ADDED
                )
            } else {
                item
            }
        }
    }

    fun refreshCustomShow(showId: String) {
        val target = libraryStore.getCustomShow(showId) ?: return
        viewModelScope.launch {
            _syncingCustomIds.value = _syncingCustomIds.value + showId
            try {
                val updated = repository.extractCustomShow(target.sourceUrl)
                libraryStore.upsertCustomShow(updated.copy(id = target.id))
                if (_selectedShow.value?.id == target.id) {
                    _selectedShow.value = updated.copy(id = target.id).toShow()
                    _episodes.value = updated.episodes
                    _nextPageUrl.value = updated.nextPageUrl
                }
            } catch (_: Exception) {
            } finally {
                _syncingCustomIds.value = _syncingCustomIds.value - showId
            }
        }
    }

    fun syncAllCustomShows() {
        val list = customLibrary.value
        if (list.isEmpty() || _isSyncingAllCustom.value) return
        viewModelScope.launch {
            _isSyncingAllCustom.value = true
            for (cShow in list) {
                _syncingCustomIds.value = _syncingCustomIds.value + cShow.id
                try {
                    val updated = repository.extractCustomShow(cShow.sourceUrl)
                    libraryStore.upsertCustomShow(updated.copy(id = cShow.id))
                } catch (_: Exception) {
                } finally {
                    _syncingCustomIds.value = _syncingCustomIds.value - cShow.id
                }
            }
            _isSyncingAllCustom.value = false
            _settingsToast.value = "Synced ${list.size} Custom Library show(s)"
            delay(2500L)
            _settingsToast.value = null
        }
    }

    fun deleteCustomShow(showId: String) {
        libraryStore.deleteCustomShow(showId)
    }

    fun renameCustomShow(showId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isBlank()) return
        libraryStore.renameCustomShow(showId, clean)
        if (_selectedShow.value?.id == showId) {
            _selectedShow.value = _selectedShow.value?.copy(title = clean)
        }
    }

    fun selectMovieCategory(category: MovieCategory) {
        _selectedMovieCategory.value = category
        if (_moviesByCategory.value[category].isNullOrEmpty()) {
            loadMovies(category)
        }
    }

    fun loadMovies(category: MovieCategory = _selectedMovieCategory.value, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _isLoadingMovies.value = true
            try {
                val fetched = repository.fetchMovies(category, forceRefresh = forceRefresh)
                _moviesByCategory.value = _moviesByCategory.value + (category to fetched)
            } finally {
                _isLoadingMovies.value = false
            }
        }
    }

    fun openShow(showId: String) {
        episodesLoadJob?.cancel()
        loadOlderJob?.cancel()
        _isLoadingOlderEpisodes.value = false
        val customShow = libraryStore.getCustomShow(showId)
        if (customShow != null) {
            _selectedShow.value = customShow.toShow()
            _selectedSeason.value = null
            _emptySeasonIds.value = emptySet()
            _episodes.value = customShow.episodes
            _nextPageUrl.value = customShow.nextPageUrl
            _episodesError.value = null
            _isLoadingEpisodes.value = false
            return
        }

        val show = repository.getShowById(showId) ?: return
        val isSameShow = _selectedShow.value?.id == show.id
        _selectedShow.value = show
        if (!isSameShow) {
            _emptySeasonIds.value = emptySet()
        }

        if (show.isLive || show.seasons.size <= 1) {
            val defaultSeason = show.seasons.firstOrNull()
            _selectedSeason.value = defaultSeason
            loadEpisodes(show, defaultSeason, forceRefresh = false)
            return
        }

        if (isSameShow && _selectedSeason.value != null && _episodes.value.isNotEmpty()) {
            return
        }

        // Smart Auto-Season Selection: probe unified seasons and default-select first populated season
        episodesLoadJob = viewModelScope.launch {
            _isLoadingEpisodes.value = true
            _episodesError.value = null
            _nextPageUrl.value = null
            val emptySet = _emptySeasonIds.value.toMutableSet()
            var landed = false
            try {
                for (season in show.seasons) {
                    _selectedSeason.value = season
                    val page = repository.fetchEpisodesPage(
                        show = show,
                        season = season,
                        forceRefresh = false,
                        preferredProvider = selectedTvSource.value
                    )
                    if (page.episodes.isNotEmpty()) {
                        emptySet.remove(season.id)
                        _emptySeasonIds.value = emptySet.toSet()
                        _episodes.value = page.episodes
                        _nextPageUrl.value = page.nextPageUrl
                        markEpisodeFreshnessFromList(show.id, page.episodes)
                        landed = true
                        break
                    } else {
                        emptySet.add(season.id)
                        _emptySeasonIds.value = emptySet.toSet()
                    }
                }
                if (!landed) {
                    _selectedSeason.value = show.seasons.firstOrNull()
                    _episodes.value = emptyList()
                    _nextPageUrl.value = null
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                _episodesError.value = e.message ?: "Unable to fetch episodes"
            } finally {
                _isLoadingEpisodes.value = false
            }
        }
    }

    fun selectSeason(season: ShowSeason) {
        val show = _selectedShow.value ?: return
        if (_emptySeasonIds.value.contains(season.id)) return
        _selectedSeason.value = season
        loadEpisodes(show, season, forceRefresh = false)
    }

    fun refreshCurrentShow() {
        val show = _selectedShow.value ?: return
        if (show.isCustom) {
            refreshCustomShow(show.id)
        } else {
            _emptySeasonIds.value = emptySet()
            loadEpisodes(show, _selectedSeason.value, forceRefresh = true)
        }
    }

    fun loadOlderEpisodes() {
        val show = _selectedShow.value ?: return
        val season = _selectedSeason.value
        val pageUrl = _nextPageUrl.value?.trim().orEmpty()
        if (pageUrl.isBlank() || _isLoadingOlderEpisodes.value) return

        val expectedShowId = show.id
        val expectedSeasonId = season?.id
        val expectedProvider = selectedTvSource.value

        loadOlderJob?.cancel()
        loadOlderJob = viewModelScope.launch {
            _isLoadingOlderEpisodes.value = true
            try {
                val page = repository.fetchEpisodesPage(
                    show = show,
                    season = season,
                    explicitPageUrl = pageUrl,
                    preferredProvider = expectedProvider
                )
                // Ignore stale pagination response if user switched show, season, or source mid-request
                if (_selectedShow.value?.id != expectedShowId ||
                    _selectedSeason.value?.id != expectedSeasonId ||
                    selectedTvSource.value != expectedProvider
                ) {
                    return@launch
                }

                val currentEpisodes = _episodes.value
                val existingUrls = currentEpisodes.mapTo(HashSet(currentEpisodes.size)) { it.url }
                val newUnique = page.episodes.filterNot { existingUrls.contains(it.url) }
                val merged = if (newUnique.isNotEmpty()) currentEpisodes + newUnique else currentEpisodes
                val resolvedNext = page.nextPageUrl
                    ?.trim()
                    ?.takeIf { it.isNotBlank() && !it.equals(pageUrl, ignoreCase = true) && newUnique.isNotEmpty() }

                _episodes.value = merged
                _nextPageUrl.value = resolvedNext

                if (show.isCustom && newUnique.isNotEmpty()) {
                    libraryStore.getCustomShow(show.id)?.let { cShow ->
                        libraryStore.upsertCustomShow(
                            cShow.copy(episodes = merged, nextPageUrl = resolvedNext)
                        )
                    }
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (_: Exception) {
                // Keep existing episodes intact on transient network failure
            } finally {
                _isLoadingOlderEpisodes.value = false
            }
        }
    }

    private fun loadEpisodes(show: Show, season: ShowSeason?, forceRefresh: Boolean) {
        episodesLoadJob?.cancel()
        loadOlderJob?.cancel()
        _isLoadingOlderEpisodes.value = false
        episodesLoadJob = viewModelScope.launch {
            _isLoadingEpisodes.value = true
            _episodesError.value = null
            _nextPageUrl.value = null
            try {
                val page = repository.fetchEpisodesPage(
                    show = show,
                    season = season,
                    forceRefresh = forceRefresh,
                    preferredProvider = selectedTvSource.value
                )
                _episodes.value = page.episodes
                _nextPageUrl.value = page.nextPageUrl
                markEpisodeFreshnessFromList(show.id, page.episodes)
                if (season != null) {
                    _emptySeasonIds.value = if (page.episodes.isEmpty()) {
                        _emptySeasonIds.value + season.id
                    } else {
                        _emptySeasonIds.value - season.id
                    }
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                _episodesError.value = e.message ?: "Unable to fetch episodes"
            } finally {
                _isLoadingEpisodes.value = false
            }
        }
    }

    /**
     * Resolves the newest scraped episode (or top featured movie for Movie Catalog,
     * or newest Custom Library episode / Add Links modal for Rasagulla node)
     * when the user completes the 1200ms Hold-OK Quick-Play gesture.
     */
    fun quickPlayClusterNode(
        node: ClusterNode,
        onPlayEpisode: (Episode) -> Unit,
        onPlayMovie: (Show) -> Unit,
        onFallbackOpen: () -> Unit
    ) {
        viewModelScope.launch {
            if (node.isCustomLibraryNode) {
                val newestCustomEp = customLibrary.value
                    .sortedByDescending { it.updatedAt }
                    .flatMap { it.episodes }
                    .firstOrNull()
                if (newestCustomEp != null) {
                    onPlayEpisode(newestCustomEp)
                } else {
                    openAddLinksDialog()
                }
                return@launch
            }

            if (node.isMovieCatalog) {
                val topMovie = featuredMovies.value.firstOrNull()
                    ?: repository.fetchMovies(MovieCategory.FEATURED).firstOrNull()
                if (topMovie != null) {
                    onPlayMovie(topMovie)
                } else {
                    onFallbackOpen()
                }
                return@launch
            }

            val targetShow = node.targetShowId?.let { repository.getShowById(it) }
            if (targetShow == null) {
                onFallbackOpen()
                return@launch
            }
            val page = repository.fetchEpisodesPage(targetShow, targetShow.seasons.firstOrNull())
            val newest = page.episodes.firstOrNull()
            if (newest != null) {
                onPlayEpisode(newest)
            } else {
                onFallbackOpen()
            }
        }
    }

    fun quickPlayBuiltInShow(
        show: Show,
        onPlayEpisode: (Episode) -> Unit,
        onFallbackOpen: () -> Unit
    ) {
        viewModelScope.launch {
            val page = repository.fetchEpisodesPage(show, show.seasons.firstOrNull())
            val newest = page.episodes.firstOrNull()
            if (newest != null) onPlayEpisode(newest) else onFallbackOpen()
        }
    }

    fun quickPlayCustomShow(
        customShow: CustomLibraryShow,
        onPlayEpisode: (Episode) -> Unit,
        onFallbackOpen: () -> Unit
    ) {
        val newest = customShow.episodes.firstOrNull()
        if (newest != null) {
            onPlayEpisode(newest)
        } else {
            onFallbackOpen()
        }
    }

    /**
     * Finds the next sequential episode for the Auto-Next Binge Engine.
     * Scraped episode feeds are newest-first, so index - 1 is chronologically the next episode;
     * if already at index 0, falls back to index + 1 so binge playback continues seamlessly.
     */
    fun findNextSequentialEpisode(currentUrl: String, showTitle: String): Episode? {
        val candidateLists = buildList {
            if (_episodes.value.isNotEmpty()) add(_episodes.value)
            customLibrary.value.forEach { if (it.episodes.isNotEmpty()) add(it.episodes) }
        }
        for (list in candidateLists) {
            val idx = list.indexOfFirst { it.url == currentUrl }
            if (idx >= 0) {
                val next = when {
                    idx > 0 -> list[idx - 1]
                    idx + 1 < list.size -> list[idx + 1]
                    else -> null
                }
                if (next != null && !next.isLive) return next
            }
        }
        // Fallback match by showTitle if opened directly from Resume pill
        val matchedCustom = customLibrary.value.firstOrNull {
            it.title.equals(showTitle, ignoreCase = true)
        }?.episodes.orEmpty()
        if (matchedCustom.size >= 2) {
            return matchedCustom.firstOrNull { it.url != currentUrl && !it.isLive }
        }
        return null
    }

    fun findClusterNodeForShow(showTitle: String): ClusterNode {
        val lower = showTitle.lowercase()
        return clusterNodes.firstOrNull { node ->
            lower.contains(node.title.lowercase()) ||
                node.title.lowercase().contains(lower) ||
                (node.id == "node_biggboss" && lower.contains("bigg boss")) ||
                (node.id == "node_supersinger" && lower.contains("super singer")) ||
                (node.id == "node_saregama" && lower.contains("saregamapa")) ||
                (node.id == "node_cwc" && lower.contains("cooku")) ||
                (node.id == "node_tamizha" && lower.contains("tamizha")) ||
                (node.id == "node_neeyanaana" && lower.contains("neeya")) ||
                (node.id == "node_tamilidol" && lower.contains("idol")) ||
                (node.id == "node_secondlove" && lower.contains("second love"))
        } ?: clusterNodes.last() // Default to Rasagulla node for Custom Library shows
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isNotBlank() && _moviesByCategory.value.size < 2) {
            loadMovies(MovieCategory.YEAR_2026)
        }
    }

    fun prefetchNextEpisodeStreams(episode: Episode) {
        val url = episode.url.trim()
        val now = System.currentTimeMillis()
        val existing = prefetchedStreams[url]
        if (url.isBlank() || (existing != null && now - existing.savedAtMs < PREFETCH_TTL_MS)) return
        if (!inFlightPrefetchUrls.add(url)) return
        viewModelScope.launch {
            try {
                val streams = repository.resolveStreams(
                    pageUrl = url,
                    episodeTitle = episode.title,
                    presetStreams = episode.directStreams
                )
                if (streams.isNotEmpty()) {
                    // Evict expired or oldest entries before inserting so memory stays bounded.
                    val ts = System.currentTimeMillis()
                    prefetchedStreams.entries.removeIf { ts - it.value.savedAtMs >= PREFETCH_TTL_MS }
                    while (prefetchedStreams.size >= MAX_PREFETCH_ENTRIES) {
                        val oldestKey = prefetchedStreams.entries.minByOrNull { it.value.savedAtMs }?.key ?: break
                        prefetchedStreams.remove(oldestKey)
                    }
                    prefetchedStreams[url] = PrefetchedEntry(streams, ts)
                }
            } catch (_: Exception) {
            } finally {
                inFlightPrefetchUrls.remove(url)
            }
        }
    }

    fun resolveStreamsFor(
        pageUrl: String,
        episodeTitle: String = "",
        presetStreams: List<StreamSource> = emptyList()
    ) {
        streamResolveJob?.cancel()
        extractionWatchdogJob?.cancel()
        _extractionStalled.value = false

        // Zero-wait playback launch when warmed up on focus or preloaded at 85% / final 2 min
        val normalizedUrl = pageUrl.trim()
        val now = System.currentTimeMillis()
        val cachedEntry = prefetchedStreams[normalizedUrl]
        if (cachedEntry != null && now - cachedEntry.savedAtMs >= PREFETCH_TTL_MS) {
            prefetchedStreams.remove(normalizedUrl)
        }
        val cached = cachedEntry?.takeIf {
            now - it.savedAtMs < PREFETCH_TTL_MS
        }?.streams
        if (!cached.isNullOrEmpty()) {
            _extractionStage.value = StreamExtractionStage.RESOLVING_PRIMARY
            _streamResolveState.value = StreamResolveState.Ready(cached)
            return
        }

        _extractionStage.value = StreamExtractionStage.FETCHING_PAGE
        _streamResolveState.value = StreamResolveState.Loading

        extractionWatchdogJob = viewModelScope.launch {
            delay(8_000L)
            if (_streamResolveState.value is StreamResolveState.Loading) {
                _extractionStage.value = StreamExtractionStage.SWITCHING_BACKUP
                _extractionStalled.value = true
            }
        }

        streamResolveJob = viewModelScope.launch {
            try {
                val streams = repository.resolveStreams(
                    pageUrl = pageUrl,
                    episodeTitle = episodeTitle,
                    presetStreams = presetStreams,
                    onStage = { stage ->
                        _extractionStage.value = stage
                    }
                )
                extractionWatchdogJob?.cancel()
                _extractionStalled.value = false
                if (streams.isEmpty()) {
                    _streamResolveState.value = StreamResolveState.Error("No playable streams found for this title.")
                } else {
                    if (normalizedUrl.isNotBlank()) {
                        val ts = System.currentTimeMillis()
                        prefetchedStreams.entries.removeIf { ts - it.value.savedAtMs >= PREFETCH_TTL_MS }
                        while (prefetchedStreams.size >= MAX_PREFETCH_ENTRIES) {
                            val oldestKey = prefetchedStreams.entries.minByOrNull { it.value.savedAtMs }?.key ?: break
                            prefetchedStreams.remove(oldestKey)
                        }
                        prefetchedStreams[normalizedUrl] = PrefetchedEntry(streams, ts)
                    }
                    _streamResolveState.value = StreamResolveState.Ready(streams)
                }
            } catch (e: Exception) {
                extractionWatchdogJob?.cancel()
                _extractionStalled.value = false
                _streamResolveState.value = StreamResolveState.Error(e.message ?: "Stream extraction failed.")
            }
        }
    }

    fun tryBackupStreamSource(pageUrl: String, isLive: Boolean) {
        streamResolveJob?.cancel()
        extractionWatchdogJob?.cancel()
        _extractionStage.value = StreamExtractionStage.SWITCHING_BACKUP
        _extractionStalled.value = false

        val preset = if (isLive) getPresetStreamsForUrl(pageUrl) else emptyList()
        val backupList = buildList {
            // Put backup/mirror streams first
            addAll(preset.filter { it.role != PlayerEngineRole.PRIMARY_JW })
            addAll(preset.filter { it.role == PlayerEngineRole.PRIMARY_JW })
            if (pageUrl.startsWith("http") && none { it.url == pageUrl }) {
                add(
                    StreamSource(
                        label = "Backup Web Player",
                        url = pageUrl,
                        quality = "WEB",
                        isDirectVideo = false,
                        role = PlayerEngineRole.BACKUP_PLYR,
                        engineLabel = "Backup Player"
                    )
                )
            }
        }

        if (backupList.isNotEmpty()) {
            _streamResolveState.value = StreamResolveState.Ready(backupList)
        } else {
            _streamResolveState.value = StreamResolveState.Error("No backup stream available.")
        }
    }

    fun clearStreamState() {
        streamResolveJob?.cancel()
        extractionWatchdogJob?.cancel()
        _extractionStalled.value = false
        _extractionStage.value = StreamExtractionStage.FETCHING_PAGE
        _streamResolveState.value = StreamResolveState.Idle
    }

    fun toggleWatchlist(show: Show) {
        libraryStore.toggleWatchlist(
            WatchlistItem(
                id = show.id,
                title = show.title,
                subtitle = show.subtitle,
                thumbnailUrl = show.posterUrl,
                showId = if (show.isMovie) null else show.id,
                episodeUrl = if (show.isMovie) show.categoryUrl else null,
                isMovie = show.isMovie
            )
        )
    }

    fun removeFromWatchlist(id: String) {
        val existing = watchlist.value.firstOrNull { it.id == id } ?: return
        libraryStore.toggleWatchlist(existing)
    }

    fun saveWatchProgress(
        title: String,
        episodeUrl: String,
        showTitle: String,
        thumbnailUrl: String,
        positionMs: Long,
        durationMs: Long
    ) {
        libraryStore.saveWatchProgress(
            title = title,
            episodeUrl = episodeUrl,
            showTitle = showTitle,
            thumbnailUrl = thumbnailUrl,
            positionMs = positionMs,
            durationMs = durationMs
        )
    }

    fun removeHistoryItem(episodeUrl: String) {
        libraryStore.removeHistoryItem(episodeUrl)
    }

    fun getSavedPosition(episodeUrl: String): Long = libraryStore.getSavedPosition(episodeUrl)

    fun getPresetStreamsForUrl(url: String): List<StreamSource> {
        val builtIn = shows.value.firstOrNull { it.categoryUrl == url }?.directStreams.orEmpty()
        if (builtIn.isNotEmpty()) return builtIn
        // Only reuse cached directStreams for direct media / IPTV channels (never stale timed embed tokens)
        if (repository.universalExtractor.isDirectMediaUrl(url)) {
            val customEp = customLibrary.value
                .asSequence()
                .flatMap { it.episodes.asSequence() }
                .firstOrNull { it.url == url }
            if (customEp != null && customEp.directStreams.isNotEmpty()) {
                return customEp.directStreams
            }
        }
        return emptyList()
    }

    fun exportLibraryBackupToUri(context: android.content.Context, uri: android.net.Uri) {
        viewModelScope.launch {
            val msg = runCatching {
                val jsonText = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val payload = libraryStore.exportLibraryBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to write file")
                    payload
                }
                if (jsonText.isNotEmpty()) "Exported Custom Library & Watch History backup (JSON)" else "Backup exported"
            }.getOrElse { err ->
                "Export failed: ${err.message ?: "Unknown error"}"
            }
            _settingsToast.value = msg
            kotlinx.coroutines.delay(3200L)
            if (_settingsToast.value == msg) _settingsToast.value = null
        }
    }

    fun importLibraryBackupFromUri(context: android.content.Context, uri: android.net.Uri) {
        viewModelScope.launch {
            val msg = runCatching {
                val count = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Unable to read backup file")
                    libraryStore.importLibraryBackupJson(raw)
                }
                "Imported backup ($count custom show(s) & watch progress merged)"
            }.getOrElse { err ->
                "Import failed: ${err.message ?: "Invalid JSON backup"}"
            }
            _settingsToast.value = msg
            kotlinx.coroutines.delay(3200L)
            if (_settingsToast.value == msg) _settingsToast.value = null
        }
    }
}
