package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.CatchUpEpisodeItem
import com.example.model.ClusterNode
import com.example.model.CustomLibraryShow
import com.example.model.Episode
import com.example.model.ExtractionStatusItem
import com.example.model.MovieCategory
import com.example.model.OtaUiState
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Facade ViewModel delegating domain logic to [CatalogEpisodesController],
 * [PlayerStreamController], [LibraryController], and [SettingsOtaController].
 */
class RasagullaViewModel(application: Application) : AndroidViewModel(application) {

    val repository = RasagullaRepository()
    private val libraryStore = LocalLibraryStore(application)

    val clusterNodes: List<ClusterNode> = ClusterNodesSeed.buildNodes()

    // Default focus on Thalapathy Vijay (Front Row Center, index 7)
    private val _focusedClusterIndex = MutableStateFlow(7)
    val focusedClusterIndex: StateFlow<Int> = _focusedClusterIndex.asStateFlow()

    private val _lastHomeFocusKey = MutableStateFlow<String?>(null)
    val lastHomeFocusKey: StateFlow<String?> = _lastHomeFocusKey.asStateFlow()

    private lateinit var catalogController: CatalogEpisodesController
    private lateinit var settingsController: SettingsOtaController

    private val libraryController = LibraryController(
        scope = viewModelScope,
        repository = repository,
        libraryStore = libraryStore,
        showToast = { msg, ms -> settingsController.showToast(msg, ms) },
        onCustomShowUpdated = { updated -> catalogController.applyUpdatedCustomShow(updated) },
        onCustomShowRenamed = { id, title -> catalogController.applyRenamedCustomShow(id, title) }
    )

    init {
        catalogController = CatalogEpisodesController(
            scope = viewModelScope,
            repository = repository,
            libraryStore = libraryStore,
            watchedEpisodeUrls = libraryController.watchedEpisodeUrls,
            watchHistory = libraryController.watchHistory,
            customLibrary = libraryController.customLibrary
        )
        settingsController = SettingsOtaController(
            scope = viewModelScope,
            repository = repository,
            libraryStore = libraryStore,
            resolveEpisodeCoverFallback = { catalogController.resolveLatestEpisodeCoverFallback(it) },
            onClearExternalCaches = {
                playerController.clearPrefetchCache()
                catalogController.loadMovies(catalogController.selectedMovieCategory.value, forceRefresh = true)
            }
        )
    }

    private val playerController = PlayerStreamController(
        scope = viewModelScope,
        repository = repository,
        libraryStore = libraryStore,
        clusterNodes = clusterNodes,
        shows = catalogController.shows,
        loadedEpisodes = catalogController.episodes,
        latestEpisodeByShow = catalogController.latestEpisodeByShow,
        customLibrary = libraryController.customLibrary,
        watchHistory = libraryController.watchHistory,
        onMarkFreshness = { showId, eps -> catalogController.markEpisodeFreshnessFromList(showId, eps) }
    )

    // Library & Preferences
    val watchHistory: StateFlow<List<WatchHistoryItem>> get() = libraryController.watchHistory
    val watchlist: StateFlow<List<WatchlistItem>> get() = libraryController.watchlist
    val customLibrary: StateFlow<List<CustomLibraryShow>> get() = libraryController.customLibrary
    val latestUnfinishedHistory: StateFlow<WatchHistoryItem?> get() = libraryController.latestUnfinishedHistory
    val watchedEpisodeUrls: StateFlow<Set<String>> get() = libraryController.watchedEpisodeUrls
    val hasCompletedHoldOk: StateFlow<Boolean> = libraryStore.hasCompletedHoldOk
    val autoNextEnabled: StateFlow<Boolean> = libraryStore.autoNextEnabled
    val defaultAspectMode: StateFlow<VideoAspectMode> = libraryStore.defaultAspectMode
    val showStreamStats: StateFlow<Boolean> = libraryStore.showStreamStats
    val selectedTvSource: StateFlow<TvSourceProvider> = libraryStore.selectedTvSource
    val tmdbCredential: StateFlow<String> = libraryStore.tmdbCredential
    val tmdbArtworkByShow: StateFlow<Map<String, TmdbArtwork>> = libraryStore.tmdbCache

    // Catalog, Movies, Episodes & Search
    val shows: StateFlow<List<Show>> get() = catalogController.shows
    val latestEpisodeByShow: StateFlow<Map<String, Episode>> get() = catalogController.latestEpisodeByShow
    val newEpisodeCatchUps: StateFlow<List<CatchUpEpisodeItem>> get() = catalogController.newEpisodeCatchUps
    val freshEpisodeShowIds: StateFlow<Set<String>> get() = catalogController.freshEpisodeShowIds
    val selectedMovieCategory: StateFlow<MovieCategory> get() = catalogController.selectedMovieCategory
    val movies: StateFlow<List<Show>> get() = catalogController.movies
    val featuredMovies: StateFlow<List<Show>> get() = catalogController.featuredMovies
    val isLoadingMovies: StateFlow<Boolean> get() = catalogController.isLoadingMovies
    val selectedShow: StateFlow<Show?> get() = catalogController.selectedShow
    val selectedSeason: StateFlow<ShowSeason?> get() = catalogController.selectedSeason
    val episodes: StateFlow<List<Episode>> get() = catalogController.episodes
    val nextPageUrl: StateFlow<String?> get() = catalogController.nextPageUrl
    val isLoadingEpisodes: StateFlow<Boolean> get() = catalogController.isLoadingEpisodes
    val isLoadingOlderEpisodes: StateFlow<Boolean> get() = catalogController.isLoadingOlderEpisodes
    val episodesError: StateFlow<String?> get() = catalogController.episodesError
    val emptySeasonIds: StateFlow<Set<String>> get() = catalogController.emptySeasonIds
    val searchQuery: StateFlow<String> get() = catalogController.searchQuery
    val searchResults: StateFlow<List<Show>> get() = catalogController.searchResults
    val searchEpisodeResults: StateFlow<List<Episode>> get() = catalogController.searchEpisodeResults

    // Settings, OTA & Add Links
    val showYuvaEasterEgg: StateFlow<Boolean> get() = settingsController.showYuvaEasterEgg
    val showSettingsDialog: StateFlow<Boolean> get() = settingsController.showSettingsDialog
    val otaState: StateFlow<OtaUiState> get() = settingsController.otaState
    val settingsToast: StateFlow<String?> get() = settingsController.settingsToast
    val isTestingTmdb: StateFlow<Boolean> get() = settingsController.isTestingTmdb
    val tmdbTestResult: StateFlow<Pair<Boolean, String>?> get() = settingsController.tmdbTestResult
    val showAddLinksDialog: StateFlow<Boolean> get() = libraryController.showAddLinksDialog
    val extractionStatuses: StateFlow<List<ExtractionStatusItem>> get() = libraryController.extractionStatuses
    val isExtractingLinks: StateFlow<Boolean> get() = libraryController.isExtractingLinks
    val isSyncingAllCustom: StateFlow<Boolean> get() = libraryController.isSyncingAllCustom
    val syncingCustomIds: StateFlow<Set<String>> get() = libraryController.syncingCustomIds

    // Player & Streams
    val streamResolveState: StateFlow<StreamResolveState> get() = playerController.streamResolveState
    val extractionStage: StateFlow<StreamExtractionStage> get() = playerController.extractionStage
    val extractionStalled: StateFlow<Boolean> get() = playerController.extractionStalled
    val playerShowEpisodes: StateFlow<List<Episode>> get() = playerController.playerShowEpisodes

    init {
        catalogController.loadMovies(MovieCategory.FEATURED)
        catalogController.refreshTodayFreshnessIndicators()
        viewModelScope.launch {
            delay(2_000L)
            settingsController.checkForOtaUpdates(silent = true, force = true)
        }
    }

    fun selectClusterNode(index: Int) {
        _focusedClusterIndex.value = ((index % clusterNodes.size) + clusterNodes.size) % clusterNodes.size
    }

    fun rememberHomeFocusKey(key: String?) { _lastHomeFocusKey.value = key }

    fun moveClusterFocusLeftRight(delta: Int): Boolean {
        if (delta == 0) return false
        val order = ClusterNodesSeed.VISUAL_ENSEMBLE_ORDER
        val currentPos = order.indexOf(_focusedClusterIndex.value).let { if (it >= 0) it else 4 }
        val step = if (delta > 0) 1 else -1
        _focusedClusterIndex.value = order[((currentPos + step) % order.size + order.size) % order.size]
        return true
    }

    fun markHoldOkCompleted() = libraryStore.markHoldOkCompleted()
    fun setAutoNextEnabled(enabled: Boolean) = libraryStore.setAutoNextEnabled(enabled)
    fun toggleAutoNext() = libraryStore.setAutoNextEnabled(!autoNextEnabled.value)
    fun setDefaultAspectMode(mode: VideoAspectMode) = libraryStore.setDefaultAspectMode(mode)
    fun cycleDefaultAspectMode(): VideoAspectMode = defaultAspectMode.value.next().also { libraryStore.setDefaultAspectMode(it) }
    fun toggleShowStreamStats() = libraryStore.setShowStreamStats(!showStreamStats.value)
    fun setShowStreamStats(enabled: Boolean) = libraryStore.setShowStreamStats(enabled)

    fun tmdbCacheKey(showTitle: String): String = repository.tmdbCacheKey(showTitle)
    fun updateTmdbCredential(value: String) = settingsController.updateTmdbCredential(value)
    fun testTmdbConnection(overrideInput: String) = settingsController.testTmdbConnection(overrideInput)
    fun requestTmdbArtworkForShow(showTitle: String) = settingsController.requestTmdbArtworkForShow(showTitle)
    fun onBrandLogoTap() = settingsController.onBrandLogoTap()
    fun openSettingsDialog() = settingsController.openSettingsDialog()
    fun closeSettingsDialog() = settingsController.closeSettingsDialog()
    fun updateOtaRepo(repo: String) = settingsController.updateOtaRepo(repo)
    fun updateOtaManualUrl(url: String) = settingsController.updateOtaManualUrl(url)
    fun resetOtaSource() = settingsController.resetOtaSource()
    fun dismissOtaBanner() = settingsController.dismissOtaBanner()
    fun checkForOtaUpdates(silent: Boolean = false, force: Boolean = true) = settingsController.checkForOtaUpdates(silent, force)
    fun downloadAndInstallApk(context: Context, apkUrl: String) = settingsController.downloadAndInstallApk(context, apkUrl)
    fun clearThumbnailAndScraperCache(context: Context) = settingsController.clearThumbnailAndScraperCache(context)

    fun openAddLinksDialog() = libraryController.openAddLinksDialog()
    fun closeAddLinksDialog() = libraryController.closeAddLinksDialog()
    fun extractCustomShowUrls(rawInput: String) = libraryController.extractCustomShowUrls(rawInput)
    fun updateExtractionItemTitle(url: String, newTitle: String) = libraryController.updateExtractionItemTitle(url, newTitle)
    fun commitExtractedLinks(groupIntoSingleShow: Boolean, groupShowTitle: String) = libraryController.commitExtractedLinks(groupIntoSingleShow, groupShowTitle)
    fun refreshCustomShow(showId: String) = libraryController.refreshCustomShow(showId)
    fun syncAllCustomShows() = libraryController.syncAllCustomShows()
    fun deleteCustomShow(showId: String) = libraryController.deleteCustomShow(showId)
    fun renameCustomShow(showId: String, newTitle: String) = libraryController.renameCustomShow(showId, newTitle)
    fun toggleWatchlist(show: Show) = libraryController.toggleWatchlist(show)
    fun removeFromWatchlist(id: String) = libraryController.removeFromWatchlist(id)
    fun saveWatchProgress(title: String, episodeUrl: String, showTitle: String, thumbnailUrl: String, positionMs: Long, durationMs: Long) =
        libraryController.saveWatchProgress(title, episodeUrl, showTitle, thumbnailUrl, positionMs, durationMs)
    fun removeHistoryItem(episodeUrl: String) = libraryController.removeHistoryItem(episodeUrl)
    fun getSavedPosition(episodeUrl: String): Long = libraryStore.getSavedPosition(episodeUrl)
    fun exportLibraryBackupToUri(context: Context, uri: Uri) = libraryController.exportLibraryBackupToUri(context, uri)
    fun importLibraryBackupFromUri(context: Context, uri: Uri) = libraryController.importLibraryBackupFromUri(context, uri)

    fun markEpisodeFreshnessFromList(showId: String, episodes: List<Episode>) = catalogController.markEpisodeFreshnessFromList(showId, episodes)
    fun selectTvSource(provider: TvSourceProvider) = catalogController.selectTvSource(provider)
    fun selectMovieCategory(category: MovieCategory) = catalogController.selectMovieCategory(category)
    fun loadMovies(category: MovieCategory = selectedMovieCategory.value, forceRefresh: Boolean = false) = catalogController.loadMovies(category, forceRefresh)
    fun openShow(showId: String) = catalogController.openShow(showId)
    fun selectSeason(season: ShowSeason) = catalogController.selectSeason(season)
    fun refreshCurrentShow() = catalogController.refreshCurrentShow(libraryController::refreshCustomShow)
    fun loadOlderEpisodes() = catalogController.loadOlderEpisodes()
    fun updateSearchQuery(query: String) = catalogController.updateSearchQuery(query)
    fun quickPlayClusterNode(node: ClusterNode, onPlayEpisode: (Episode) -> Unit, onPlayMovie: (Show) -> Unit, onFallbackOpen: () -> Unit) =
        catalogController.quickPlayClusterNode(node, onPlayEpisode, onPlayMovie, onFallbackOpen, libraryController::openAddLinksDialog)
    fun quickPlayBuiltInShow(show: Show, onPlayEpisode: (Episode) -> Unit, onFallbackOpen: () -> Unit) =
        catalogController.quickPlayBuiltInShow(show, onPlayEpisode, onFallbackOpen)
    fun quickPlayCustomShow(customShow: CustomLibraryShow, onPlayEpisode: (Episode) -> Unit, onFallbackOpen: () -> Unit) {
        val newest = customShow.episodes.firstOrNull()
        if (newest != null) onPlayEpisode(newest) else onFallbackOpen()
    }

    fun warmUpShowStream(showId: String?) = playerController.warmUpShowStream(showId)
    fun warmUpEpisodeStream(episode: Episode?) = playerController.warmUpEpisodeStream(episode)
    fun loadPlayerEpisodesForShow(showTitle: String, currentEpisodeUrl: String) = playerController.loadPlayerEpisodesForShow(showTitle, currentEpisodeUrl)
    fun findNextSequentialEpisode(currentUrl: String, showTitle: String): Episode? = playerController.findNextSequentialEpisode(currentUrl, showTitle)
    fun findClusterNodeForShow(showTitle: String): ClusterNode = playerController.findClusterNodeForShow(showTitle)
    fun prefetchNextEpisodeStreams(episode: Episode) = playerController.prefetchNextEpisodeStreams(episode)
    fun resolveStreamsFor(pageUrl: String, episodeTitle: String = "", presetStreams: List<StreamSource> = emptyList()) =
        playerController.resolveStreamsFor(pageUrl, episodeTitle, presetStreams)
    fun switchPlayerTvSource(
        showTitle: String,
        episodeTitle: String,
        provider: TvSourceProvider,
        excludedCanonicalKeys: Set<String> = emptySet(),
        excludedHosts: Set<String> = emptySet(),
        persistSelection: Boolean = true,
        onResult: ((Boolean, String) -> Unit)? = null
    ) = playerController.switchPlayerTvSource(showTitle, episodeTitle, provider, excludedCanonicalKeys, excludedHosts, persistSelection, onResult)
    fun tryBackupStreamSource(pageUrl: String, isLive: Boolean) = playerController.tryBackupStreamSource(pageUrl, isLive)
    fun clearStreamState() = playerController.clearStreamState()
    fun getPresetStreamsForUrl(url: String): List<StreamSource> = playerController.getPresetStreamsForUrl(url)
}
