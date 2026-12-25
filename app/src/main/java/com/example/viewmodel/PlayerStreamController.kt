package com.example.viewmodel

import com.example.model.ClusterNode
import com.example.model.CustomLibraryShow
import com.example.model.Episode
import com.example.model.PlayerEngineRole
import com.example.model.Show
import com.example.model.StreamExtractionStage
import com.example.model.StreamResolveState
import com.example.model.StreamSource
import com.example.model.TvSourceProvider
import com.example.model.WatchHistoryItem
import com.example.repository.LocalLibraryStore
import com.example.repository.RasagullaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Domain controller for stream resolution, bounded TTL prefetch cache, focus warm-ups,
 * provider failover switching, and binge episode traversal.
 */
internal class PlayerStreamController(
    private val scope: CoroutineScope,
    private val repository: RasagullaRepository,
    private val libraryStore: LocalLibraryStore,
    private val clusterNodes: List<ClusterNode>,
    private val shows: StateFlow<List<Show>>,
    private val loadedEpisodes: StateFlow<List<Episode>>,
    private val latestEpisodeByShow: StateFlow<Map<String, Episode>>,
    private val customLibrary: StateFlow<List<CustomLibraryShow>>,
    private val watchHistory: StateFlow<List<WatchHistoryItem>>,
    private val onMarkFreshness: (String, List<Episode>) -> Unit
) {
    private data class PrefetchedEntry(val streams: List<StreamSource>, val savedAtMs: Long)

    private val prefetchedStreams = ConcurrentHashMap<String, PrefetchedEntry>()
    private val inFlightPrefetchUrls = ConcurrentHashMap.newKeySet<String>()

    private val _streamResolveState = MutableStateFlow<StreamResolveState>(StreamResolveState.Idle)
    val streamResolveState: StateFlow<StreamResolveState> = _streamResolveState.asStateFlow()

    private val _extractionStage = MutableStateFlow(StreamExtractionStage.FETCHING_PAGE)
    val extractionStage: StateFlow<StreamExtractionStage> = _extractionStage.asStateFlow()

    private val _extractionStalled = MutableStateFlow(false)
    val extractionStalled: StateFlow<Boolean> = _extractionStalled.asStateFlow()

    private val _playerShowEpisodes = MutableStateFlow<List<Episode>>(emptyList())
    val playerShowEpisodes: StateFlow<List<Episode>> = _playerShowEpisodes.asStateFlow()

    private var streamResolveJob: Job? = null
    private var extractionWatchdogJob: Job? = null
    private var focusWarmupJob: Job? = null
    private var playerEpisodesLoadJob: Job? = null

    fun clearPrefetchCache() {
        prefetchedStreams.clear()
    }

    fun warmUpShowStream(showId: String?) {
        if (showId.isNullOrBlank()) return
        val show = repository.getShowById(showId)
            ?: customLibrary.value.firstOrNull { it.id == showId }?.toShow()
            ?: return
        if (show.isMovie) return

        focusWarmupJob?.cancel()
        focusWarmupJob = scope.launch {
            delay(420L)
            if (show.isLive) {
                prefetchNextEpisodeStreams(
                    Episode(
                        id = "${show.id}_live",
                        title = "${show.title} • Live",
                        url = show.categoryUrl,
                        showTitle = show.title,
                        channelBadge = show.channel,
                        isLive = true,
                        directStreams = show.directStreams
                    )
                )
                return@launch
            }
            val unfinished = watchHistory.value.firstOrNull {
                !it.isCompleted && it.positionMs >= 5_000L && it.showTitle.equals(show.title, ignoreCase = true)
            }
            if (unfinished != null) {
                prefetchNextEpisodeStreams(
                    Episode(unfinished.id, unfinished.title, unfinished.episodeUrl, thumbnailUrl = unfinished.thumbnailUrl, showTitle = unfinished.showTitle)
                )
                return@launch
            }
            val cachedNewest = latestEpisodeByShow.value[show.id]
                ?: customLibrary.value.firstOrNull { it.id == show.id }?.episodes?.firstOrNull()
            val targetEpisode = cachedNewest ?: runCatching {
                repository.fetchEpisodesPage(show, show.seasons.firstOrNull()).episodes.firstOrNull()
                    ?.also { ep -> onMarkFreshness(show.id, listOf(ep)) }
            }.getOrNull()
            if (targetEpisode != null) prefetchNextEpisodeStreams(targetEpisode)
        }
    }

    fun warmUpEpisodeStream(episode: Episode?) {
        if (episode == null || episode.url.isBlank()) return
        focusWarmupJob?.cancel()
        focusWarmupJob = scope.launch {
            delay(320L)
            prefetchNextEpisodeStreams(episode)
        }
    }

    fun prefetchNextEpisodeStreams(episode: Episode) {
        val url = episode.url.trim()
        val now = System.currentTimeMillis()
        val existing = prefetchedStreams[url]
        if (url.isBlank() || (existing != null && now - existing.savedAtMs < PREFETCH_TTL_MS)) return
        if (!inFlightPrefetchUrls.add(url)) return
        scope.launch {
            try {
                val streams = repository.resolveStreams(url, episode.title, episode.directStreams)
                if (streams.isNotEmpty()) putPrefetch(url, streams)
            } catch (_: Exception) {
            } finally {
                inFlightPrefetchUrls.remove(url)
            }
        }
    }

    fun resolveStreamsFor(pageUrl: String, episodeTitle: String = "", presetStreams: List<StreamSource> = emptyList()) {
        streamResolveJob?.cancel()
        extractionWatchdogJob?.cancel()
        _extractionStalled.value = false

        val normalizedUrl = pageUrl.trim()
        val now = System.currentTimeMillis()
        val cachedEntry = prefetchedStreams[normalizedUrl]
        if (cachedEntry != null && now - cachedEntry.savedAtMs >= PREFETCH_TTL_MS) {
            prefetchedStreams.remove(normalizedUrl)
        }
        val cached = cachedEntry?.takeIf { now - it.savedAtMs < PREFETCH_TTL_MS }?.streams
        if (!cached.isNullOrEmpty()) {
            _extractionStage.value = StreamExtractionStage.RESOLVING_PRIMARY
            _streamResolveState.value = StreamResolveState.Ready(cached)
            return
        }

        _extractionStage.value = StreamExtractionStage.FETCHING_PAGE
        _streamResolveState.value = StreamResolveState.Loading

        extractionWatchdogJob = scope.launch {
            delay(8_000L)
            if (_streamResolveState.value is StreamResolveState.Loading) {
                _extractionStage.value = StreamExtractionStage.SWITCHING_BACKUP
                _extractionStalled.value = true
            }
        }

        streamResolveJob = scope.launch {
            try {
                val streams = repository.resolveStreams(
                    pageUrl = pageUrl,
                    episodeTitle = episodeTitle,
                    presetStreams = presetStreams,
                    onStage = { _extractionStage.value = it }
                )
                extractionWatchdogJob?.cancel()
                _extractionStalled.value = false
                if (streams.isEmpty()) {
                    _streamResolveState.value = StreamResolveState.Error("No playable streams found for this title.")
                } else {
                    if (normalizedUrl.isNotBlank()) putPrefetch(normalizedUrl, streams)
                    _streamResolveState.value = StreamResolveState.Ready(streams)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                extractionWatchdogJob?.cancel()
                _extractionStalled.value = false
                _streamResolveState.value = StreamResolveState.Error(e.message ?: "Stream extraction failed.")
            }
        }
    }

    fun switchPlayerTvSource(
        showTitle: String,
        episodeTitle: String,
        provider: TvSourceProvider,
        excludedCanonicalKeys: Set<String> = emptySet(),
        excludedHosts: Set<String> = emptySet(),
        persistSelection: Boolean = true,
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        if (persistSelection) {
            libraryStore.setSelectedTvSource(provider)
        }
        streamResolveJob?.cancel()
        extractionWatchdogJob?.cancel()
        _extractionStage.value = StreamExtractionStage.SWITCHING_BACKUP
        _extractionStalled.value = false

        streamResolveJob = scope.launch {
            try {
                val streams = repository.resolveStreamsForProvider(
                    showTitle = showTitle,
                    episodeTitle = episodeTitle,
                    provider = provider,
                    excludedCanonicalKeys = excludedCanonicalKeys,
                    excludedHosts = excludedHosts
                )
                if (streams.isNotEmpty()) {
                    if (!persistSelection && streams.none { it.isDirectVideo }) {
                        onResult?.invoke(false, "No direct HD stream on ${provider.shortLabel}")
                    } else {
                        _streamResolveState.value = StreamResolveState.Ready(streams)
                        onResult?.invoke(true, "Switched to ${provider.shortLabel}")
                    }
                } else {
                    onResult?.invoke(false, "No distinct working stream on ${provider.shortLabel}")
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                onResult?.invoke(false, e.message ?: "Unable to switch to ${provider.shortLabel}")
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
        _streamResolveState.value = if (backupList.isNotEmpty()) {
            StreamResolveState.Ready(backupList)
        } else {
            StreamResolveState.Error("No backup stream available.")
        }
    }

    fun clearStreamState() {
        streamResolveJob?.cancel()
        extractionWatchdogJob?.cancel()
        _extractionStalled.value = false
        _extractionStage.value = StreamExtractionStage.FETCHING_PAGE
        _streamResolveState.value = StreamResolveState.Idle
    }

    fun loadPlayerEpisodesForShow(showTitle: String, currentEpisodeUrl: String) {
        playerEpisodesLoadJob?.cancel()
        val trimmedTitle = showTitle.trim()
        val existing = loadedEpisodes.value
        if (existing.isNotEmpty() && (existing.any { it.url == currentEpisodeUrl } ||
                (trimmedTitle.isNotBlank() && existing.first().showTitle.equals(trimmedTitle, ignoreCase = true)))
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
                (show.title.equals(trimmedTitle, ignoreCase = true) || trimmedTitle.contains(show.title, ignoreCase = true))
        } ?: run {
            _playerShowEpisodes.value = emptyList()
            return
        }
        playerEpisodesLoadJob = scope.launch {
            runCatching {
                val page = repository.fetchEpisodesPage(matchingShow, matchingShow.seasons.firstOrNull())
                if (page.episodes.isNotEmpty()) {
                    _playerShowEpisodes.value = page.episodes
                    onMarkFreshness(matchingShow.id, page.episodes)
                }
            }
        }
    }

    fun findNextSequentialEpisode(currentUrl: String, showTitle: String): Episode? {
        val candidateLists = buildList {
            if (loadedEpisodes.value.isNotEmpty()) add(loadedEpisodes.value)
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
        val matchedCustom = customLibrary.value.firstOrNull { it.title.equals(showTitle, ignoreCase = true) }?.episodes.orEmpty()
        return if (matchedCustom.size >= 2) matchedCustom.firstOrNull { it.url != currentUrl && !it.isLive } else null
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
        } ?: clusterNodes.last()
    }

    fun getPresetStreamsForUrl(url: String): List<StreamSource> {
        val builtIn = shows.value.firstOrNull { it.categoryUrl == url }?.directStreams.orEmpty()
        if (builtIn.isNotEmpty()) return builtIn
        if (repository.universalExtractor.isDirectMediaUrl(url)) {
            val customEp = customLibrary.value.asSequence().flatMap { it.episodes.asSequence() }.firstOrNull { it.url == url }
            if (customEp != null && customEp.directStreams.isNotEmpty()) return customEp.directStreams
        }
        return emptyList()
    }

    private fun putPrefetch(url: String, streams: List<StreamSource>) {
        val ts = System.currentTimeMillis()
        prefetchedStreams.entries.removeIf { ts - it.value.savedAtMs >= PREFETCH_TTL_MS }
        while (prefetchedStreams.size >= MAX_PREFETCH_ENTRIES) {
            val oldestKey = prefetchedStreams.entries.minByOrNull { it.value.savedAtMs }?.key ?: break
            prefetchedStreams.remove(oldestKey)
        }
        prefetchedStreams[url] = PrefetchedEntry(streams, ts)
    }

    companion object {
        private const val PREFETCH_TTL_MS = 10 * 60 * 1000L
        private const val MAX_PREFETCH_ENTRIES = 24
    }
}
