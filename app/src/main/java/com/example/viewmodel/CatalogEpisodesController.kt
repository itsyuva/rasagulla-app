package com.example.viewmodel

import com.example.model.CatchUpEpisodeItem
import com.example.model.ClusterNode
import com.example.model.CustomLibraryShow
import com.example.model.Episode
import com.example.model.MovieCategory
import com.example.model.Show
import com.example.model.ShowSeason
import com.example.model.TvSourceProvider
import com.example.model.WatchHistoryItem
import com.example.repository.LocalLibraryStore
import com.example.repository.RasagullaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

/**
 * Domain controller for catalog shows, movies, season auto-selection, safe episode pagination,
 * freshness indicators, and search.
 */
internal class CatalogEpisodesController(
    private val scope: CoroutineScope,
    private val repository: RasagullaRepository,
    private val libraryStore: LocalLibraryStore,
    private val watchedEpisodeUrls: StateFlow<Set<String>>,
    private val watchHistory: StateFlow<List<WatchHistoryItem>>,
    private val customLibrary: StateFlow<List<CustomLibraryShow>>
) {
    val shows: StateFlow<List<Show>> = MutableStateFlow(repository.getCatalogShows()).asStateFlow()

    private val _freshEpisodeShowIds = MutableStateFlow<Set<String>>(emptySet())
    private val _latestEpisodeByShow = MutableStateFlow<Map<String, Episode>>(emptyMap())
    val latestEpisodeByShow: StateFlow<Map<String, Episode>> = _latestEpisodeByShow.asStateFlow()

    val newEpisodeCatchUps: StateFlow<List<CatchUpEpisodeItem>> = combine(
        _latestEpisodeByShow, customLibrary, watchHistory
    ) { latestMap, customShows, history ->
        val watchedUrls = history.filter { it.isCompleted }.map { it.episodeUrl }.toSet()
        val watchedShowTitles = history.map { it.showTitle.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
        val items = mutableListOf<CatchUpEpisodeItem>()
        val catalogById = shows.value.associateBy { it.id }

        latestMap.forEach { (showId, newest) ->
            if (newest.url in watchedUrls) return@forEach
            val show = catalogById[showId] ?: return@forEach
            if (show.isLive || show.isMovie) return@forEach
            val isToday = repository.isEpisodeFromToday(newest.dateLabel)
            val followed = show.title.trim().lowercase() in watchedShowTitles
            if (isToday || followed) {
                items += CatchUpEpisodeItem(show, newest, isToday, if (isToday) "NEW TODAY" else "NEW EPISODE")
            }
        }
        customShows.forEach { custom ->
            val newest = custom.episodes.firstOrNull() ?: return@forEach
            if (newest.isLive || newest.url in watchedUrls) return@forEach
            val isToday = repository.isEpisodeFromToday(newest.dateLabel)
            val followed = custom.title.trim().lowercase() in watchedShowTitles
            if (isToday || followed) {
                items += CatchUpEpisodeItem(custom.toShow(), newest, isToday, if (isToday) "NEW TODAY" else "NEW EPISODE")
            }
        }
        items.distinctBy { it.episode.url }
            .sortedWith(
                compareByDescending<CatchUpEpisodeItem> { it.isFromToday }
                    .thenByDescending { it.show.title.trim().lowercase() in watchedShowTitles }
                    .thenBy { it.show.title }
            )
            .take(10)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val freshEpisodeShowIds: StateFlow<Set<String>> = combine(_freshEpisodeShowIds, newEpisodeCatchUps) { explicit, catchUps ->
        explicit + catchUps.map { if (it.show.isCustom) "node_rasagulla" else it.show.id }.toSet()
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _selectedMovieCategory = MutableStateFlow(MovieCategory.FEATURED)
    val selectedMovieCategory: StateFlow<MovieCategory> = _selectedMovieCategory.asStateFlow()

    private val _moviesByCategory = MutableStateFlow<Map<MovieCategory, List<Show>>>(emptyMap())
    val movies: StateFlow<List<Show>> = combine(_moviesByCategory, _selectedMovieCategory) { map, cat ->
        map[cat].orEmpty()
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val featuredMovies: StateFlow<List<Show>> = _moviesByCategory.combine(_selectedMovieCategory) { map, _ ->
        map[MovieCategory.FEATURED].orEmpty()
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<Show>> = combine(shows, customLibrary, _moviesByCategory, _searchQuery) { allShows, customShows, movieMap, query ->
        val trimmed = query.trim()
        if (trimmed.isBlank()) emptyList() else {
            val allMovies = movieMap.values.flatten().distinctBy { it.id }
            (allShows + customShows.map { it.toShow() } + allMovies).filter { item ->
                item.title.contains(trimmed, ignoreCase = true) ||
                    item.subtitle.contains(trimmed, ignoreCase = true) ||
                    item.channel.contains(trimmed, ignoreCase = true)
            }
        }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchEpisodeResults: StateFlow<List<Episode>> = combine(_episodes, customLibrary, _searchQuery) { loadedEps, customShows, query ->
        val trimmed = query.trim()
        if (trimmed.isBlank()) emptyList() else {
            (customShows.flatMap { it.episodes } + loadedEps).distinctBy { it.url }.filter { ep ->
                ep.title.contains(trimmed, ignoreCase = true) ||
                    ep.showTitle.contains(trimmed, ignoreCase = true) ||
                    ep.dateLabel.contains(trimmed, ignoreCase = true)
            }.take(24)
        }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var episodesLoadJob: Job? = null
    private var loadOlderJob: Job? = null
    private val loadOlderRequestSeq = AtomicLong(0L)
    private val episodesRequestSeq = AtomicLong(0L)

    fun refreshTodayFreshnessIndicators() {
        scope.launch {
            val fresh = mutableSetOf<String>()
            val watched = watchedEpisodeUrls.value
            val discoveredLatest = _latestEpisodeByShow.value.toMutableMap()

            if (customLibrary.value.any { show ->
                    val newest = show.episodes.firstOrNull()
                    newest != null && repository.isEpisodeFromToday(newest.dateLabel) && newest.url !in watched
                }
            ) fresh.add("node_rasagulla")

            val watchedShowIds = watchHistory.value.mapNotNull { item ->
                shows.value.firstOrNull { !it.isLive && !it.isMovie && it.title.equals(item.showTitle, ignoreCase = true) }?.id
            }
            val flagshipIds = listOf(
                "bigg_boss_tamil", "super_singer_s12", "cooku_with_comali", "saregamapa_seniors",
                "neeya_naana", "tamizha_tamizha_s3", "dance_jodi_dance", "second_love"
            )
            for (showId in (watchedShowIds + flagshipIds).distinct().take(9)) {
                val show = repository.getShowById(showId) ?: continue
                runCatching {
                    val newest = repository.fetchEpisodesPage(show, show.seasons.firstOrNull()).episodes.firstOrNull()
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
        _freshEpisodeShowIds.value = if (isFresh) _freshEpisodeShowIds.value + showId else _freshEpisodeShowIds.value - showId
    }

    fun selectTvSource(provider: TvSourceProvider) {
        if (libraryStore.selectedTvSource.value == provider) return
        libraryStore.setSelectedTvSource(provider)
        cancelPagination()
        val show = _selectedShow.value
        if (show != null && !show.isCustom && !show.isMovie && !show.isLive) {
            _emptySeasonIds.value = emptySet()
            loadEpisodes(show, _selectedSeason.value, forceRefresh = false)
        }
    }

    fun selectMovieCategory(category: MovieCategory) {
        _selectedMovieCategory.value = category
        if (_moviesByCategory.value[category].isNullOrEmpty()) loadMovies(category)
    }

    fun loadMovies(category: MovieCategory = _selectedMovieCategory.value, forceRefresh: Boolean = false) {
        scope.launch {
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
        cancelPagination()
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
        if (!isSameShow) _emptySeasonIds.value = emptySet()

        if (show.isLive || show.seasons.size <= 1) {
            val defaultSeason = show.seasons.firstOrNull()
            _selectedSeason.value = defaultSeason
            loadEpisodes(show, defaultSeason, forceRefresh = false)
            return
        }
        if (isSameShow && _selectedSeason.value != null && _episodes.value.isNotEmpty()) return

        val reqId = episodesRequestSeq.incrementAndGet()
        episodesLoadJob = scope.launch {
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
                        preferredProvider = libraryStore.selectedTvSource.value
                    )
                    if (reqId != episodesRequestSeq.get()) return@launch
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
                if (!landed && reqId == episodesRequestSeq.get()) {
                    _selectedSeason.value = show.seasons.firstOrNull()
                    _episodes.value = emptyList()
                    _nextPageUrl.value = null
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (reqId == episodesRequestSeq.get()) {
                    _episodesError.value = e.message ?: "Unable to fetch episodes"
                }
            } finally {
                if (reqId == episodesRequestSeq.get()) {
                    _isLoadingEpisodes.value = false
                }
            }
        }
    }

    fun selectSeason(season: ShowSeason) {
        val show = _selectedShow.value ?: return
        if (_emptySeasonIds.value.contains(season.id)) return
        _selectedSeason.value = season
        loadEpisodes(show, season, forceRefresh = false)
    }

    fun refreshCurrentShow(onRefreshCustom: (String) -> Unit) {
        val show = _selectedShow.value ?: return
        if (show.isCustom) {
            onRefreshCustom(show.id)
        } else {
            _emptySeasonIds.value = emptySet()
            loadEpisodes(show, _selectedSeason.value, forceRefresh = true)
        }
    }

    fun applyUpdatedCustomShow(updated: CustomLibraryShow) {
        if (_selectedShow.value?.id == updated.id) {
            _selectedShow.value = updated.toShow()
            _episodes.value = updated.episodes
            _nextPageUrl.value = updated.nextPageUrl
        }
    }

    fun applyRenamedCustomShow(showId: String, newTitle: String) {
        if (_selectedShow.value?.id == showId) {
            _selectedShow.value = _selectedShow.value?.copy(title = newTitle)
        }
    }

    /**
     * Safe pagination: cancels prior request on show/season/source change, deduplicates by URL,
     * prevents duplicate loops, and guards `_isLoadingOlderEpisodes` with a monotonic token.
     */
    fun loadOlderEpisodes() {
        val show = _selectedShow.value ?: return
        val season = _selectedSeason.value
        val pageUrl = _nextPageUrl.value?.trim().orEmpty()
        if (pageUrl.isBlank() || _isLoadingOlderEpisodes.value) return

        val expectedShowId = show.id
        val expectedSeasonId = season?.id
        val expectedProvider = libraryStore.selectedTvSource.value
        val reqId = loadOlderRequestSeq.incrementAndGet()

        loadOlderJob?.cancel()
        loadOlderJob = scope.launch {
            _isLoadingOlderEpisodes.value = true
            try {
                val page = repository.fetchEpisodesPage(
                    show = show,
                    season = season,
                    explicitPageUrl = pageUrl,
                    preferredProvider = expectedProvider
                )
                if (reqId != loadOlderRequestSeq.get() ||
                    _selectedShow.value?.id != expectedShowId ||
                    _selectedSeason.value?.id != expectedSeasonId ||
                    libraryStore.selectedTvSource.value != expectedProvider
                ) return@launch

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
                        libraryStore.upsertCustomShow(cShow.copy(episodes = merged, nextPageUrl = resolvedNext))
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                // Keep existing episodes intact on transient network failure
            } finally {
                if (reqId == loadOlderRequestSeq.get()) {
                    _isLoadingOlderEpisodes.value = false
                }
            }
        }
    }

    private fun cancelPagination() {
        loadOlderRequestSeq.incrementAndGet()
        loadOlderJob?.cancel()
        _isLoadingOlderEpisodes.value = false
    }

    private fun loadEpisodes(show: Show, season: ShowSeason?, forceRefresh: Boolean) {
        episodesLoadJob?.cancel()
        cancelPagination()
        val reqId = episodesRequestSeq.incrementAndGet()
        episodesLoadJob = scope.launch {
            _isLoadingEpisodes.value = true
            _episodesError.value = null
            _nextPageUrl.value = null
            try {
                val page = repository.fetchEpisodesPage(
                    show = show,
                    season = season,
                    forceRefresh = forceRefresh,
                    preferredProvider = libraryStore.selectedTvSource.value
                )
                if (reqId != episodesRequestSeq.get()) return@launch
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
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (reqId == episodesRequestSeq.get()) {
                    _episodesError.value = e.message ?: "Unable to fetch episodes"
                }
            } finally {
                if (reqId == episodesRequestSeq.get()) {
                    _isLoadingEpisodes.value = false
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isNotBlank() && _moviesByCategory.value.size < 2) {
            loadMovies(MovieCategory.YEAR_2026)
        }
    }

    fun quickPlayClusterNode(
        node: ClusterNode,
        onPlayEpisode: (Episode) -> Unit,
        onPlayMovie: (Show) -> Unit,
        onFallbackOpen: () -> Unit,
        onOpenAddLinks: () -> Unit
    ) {
        scope.launch {
            when {
                node.isCustomLibraryNode -> {
                    val newestCustomEp = customLibrary.value.sortedByDescending { it.updatedAt }.flatMap { it.episodes }.firstOrNull()
                    if (newestCustomEp != null) onPlayEpisode(newestCustomEp) else onOpenAddLinks()
                }
                node.isMovieCatalog -> {
                    val topMovie = featuredMovies.value.firstOrNull() ?: repository.fetchMovies(MovieCategory.FEATURED).firstOrNull()
                    if (topMovie != null) onPlayMovie(topMovie) else onFallbackOpen()
                }
                else -> {
                    val targetShow = node.targetShowId?.let { repository.getShowById(it) } ?: run { onFallbackOpen(); return@launch }
                    val newest = repository.fetchEpisodesPage(targetShow, targetShow.seasons.firstOrNull()).episodes.firstOrNull()
                    if (newest != null) onPlayEpisode(newest) else onFallbackOpen()
                }
            }
        }
    }

    fun quickPlayBuiltInShow(show: Show, onPlayEpisode: (Episode) -> Unit, onFallbackOpen: () -> Unit) {
        scope.launch {
            val newest = repository.fetchEpisodesPage(show, show.seasons.firstOrNull()).episodes.firstOrNull()
            if (newest != null) onPlayEpisode(newest) else onFallbackOpen()
        }
    }

    suspend fun resolveLatestEpisodeCoverFallback(showTitle: String): String? {
        val targetLower = showTitle.trim().lowercase()
        val normTarget = repository.tmdbCacheKey(showTitle)
        customLibrary.value.firstOrNull {
            it.title.trim().lowercase() == targetLower || repository.tmdbCacheKey(it.title) == normTarget
        }?.episodes?.map { it.thumbnailUrl.trim() }?.firstOrNull { it.startsWith("http") }?.let { return it }

        val matchingShow = shows.value.firstOrNull {
            !it.isLive && (it.title.trim().lowercase() == targetLower || repository.tmdbCacheKey(it.title) == normTarget)
        } ?: return null
        return runCatching { repository.fetchEpisodesPage(matchingShow, matchingShow.seasons.firstOrNull()) }
            .getOrNull()?.episodes?.map { it.thumbnailUrl.trim() }?.firstOrNull { it.startsWith("http") }
    }
}
