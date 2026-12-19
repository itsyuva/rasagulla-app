package com.example.viewmodel

import android.content.Context
import android.net.Uri
import com.example.model.CustomLibraryShow
import com.example.model.Episode
import com.example.model.ExtractionPhase
import com.example.model.ExtractionStatusItem
import com.example.model.Show
import com.example.model.WatchHistoryItem
import com.example.model.WatchlistItem
import com.example.repository.LocalLibraryStore
import com.example.repository.RasagullaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Domain controller for watch history, watchlist, custom library CRUD, link extraction,
 * and JSON backup export/import.
 */
internal class LibraryController(
    private val scope: CoroutineScope,
    private val repository: RasagullaRepository,
    private val libraryStore: LocalLibraryStore,
    private val showToast: (String, Long) -> Unit,
    private val onCustomShowUpdated: (CustomLibraryShow) -> Unit,
    private val onCustomShowRenamed: (String, String) -> Unit
) {
    val watchHistory: StateFlow<List<WatchHistoryItem>> = libraryStore.watchHistory
    val watchlist: StateFlow<List<WatchlistItem>> = libraryStore.watchlist
    val customLibrary: StateFlow<List<CustomLibraryShow>> = libraryStore.customLibrary

    val latestUnfinishedHistory: StateFlow<WatchHistoryItem?> = watchHistory
        .map { list -> list.firstOrNull { !it.isCompleted && it.positionMs >= 5_000L } }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), null)

    val watchedEpisodeUrls: StateFlow<Set<String>> = watchHistory
        .map { list -> list.filter { it.isCompleted }.map { it.episodeUrl }.toSet() }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptySet())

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

        scope.launch {
            _isExtractingLinks.value = true
            val statuses = urls.mapIndexed { idx, url ->
                ExtractionStatusItem(url, url, ExtractionPhase.FETCHING, editableTitle = "Custom Video ${idx + 1}")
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
                        mergedEpisodes.add(
                            ep.copy(
                                title = if (show.episodes.size == 1) chosenItemTitle else ep.title,
                                showTitle = cleanGroupTitle
                            )
                        )
                    }
                }
            }
            val groupId = "custom_group_" + cleanGroupTitle.lowercase()
                .replace(Regex("""[^a-z0-9]+"""), "_")
                .trim('_')
                .take(36) + "_" + (System.currentTimeMillis() % 10_000L)
            libraryStore.upsertCustomShow(
                CustomLibraryShow(
                    id = groupId,
                    title = cleanGroupTitle,
                    channel = if (mergedEpisodes.any { it.isLive }) "Live TV" else "Custom Collection",
                    coverArtwork = ready.firstNotNullOfOrNull { it.thumbnailUrl.takeIf(String::isNotBlank) }.orEmpty(),
                    sourceUrl = ready.first().url,
                    episodes = mergedEpisodes,
                    nextPageUrl = null,
                    updatedAt = System.currentTimeMillis()
                )
            )
        } else {
            ready.forEachIndexed { idx, item ->
                val show = item.extractedShow ?: return@forEachIndexed
                val finalTitle = item.editableTitle.trim().ifBlank { "Custom Video ${idx + 1}" }
                val updatedEps = if (show.episodes.size == 1) {
                    show.episodes.map { it.copy(title = finalTitle, showTitle = finalTitle) }
                } else {
                    show.episodes.map { it.copy(showTitle = finalTitle) }
                }
                libraryStore.upsertCustomShow(show.copy(title = finalTitle, episodes = updatedEps, updatedAt = System.currentTimeMillis()))
            }
        }

        _extractionStatuses.value = current.map { item ->
            if (item.phase == ExtractionPhase.READY && item.extractedShow != null) {
                item.copy(title = item.editableTitle.trim().ifBlank { item.title }, phase = ExtractionPhase.ADDED)
            } else item
        }
    }

    fun refreshCustomShow(showId: String) {
        val target = libraryStore.getCustomShow(showId) ?: return
        scope.launch {
            _syncingCustomIds.value = _syncingCustomIds.value + showId
            try {
                val updated = repository.extractCustomShow(target.sourceUrl).copy(id = target.id)
                libraryStore.upsertCustomShow(updated)
                onCustomShowUpdated(updated)
            } catch (_: Exception) {
            } finally {
                _syncingCustomIds.value = _syncingCustomIds.value - showId
            }
        }
    }

    fun syncAllCustomShows() {
        val list = customLibrary.value
        if (list.isEmpty() || _isSyncingAllCustom.value) return
        scope.launch {
            _isSyncingAllCustom.value = true
            for (cShow in list) {
                _syncingCustomIds.value = _syncingCustomIds.value + cShow.id
                try {
                    libraryStore.upsertCustomShow(repository.extractCustomShow(cShow.sourceUrl).copy(id = cShow.id))
                } catch (_: Exception) {
                } finally {
                    _syncingCustomIds.value = _syncingCustomIds.value - cShow.id
                }
            }
            _isSyncingAllCustom.value = false
            showToast("Synced ${list.size} Custom Library show(s)", 2500L)
        }
    }

    fun deleteCustomShow(showId: String) = libraryStore.deleteCustomShow(showId)

    fun renameCustomShow(showId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isBlank()) return
        libraryStore.renameCustomShow(showId, clean)
        onCustomShowRenamed(showId, clean)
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
        watchlist.value.firstOrNull { it.id == id }?.let { libraryStore.toggleWatchlist(it) }
    }

    fun saveWatchProgress(title: String, episodeUrl: String, showTitle: String, thumbnailUrl: String, positionMs: Long, durationMs: Long) {
        libraryStore.saveWatchProgress(title, episodeUrl, showTitle, thumbnailUrl, positionMs, durationMs)
    }

    fun removeHistoryItem(episodeUrl: String) = libraryStore.removeHistoryItem(episodeUrl)

    fun getSavedPosition(episodeUrl: String): Long = libraryStore.getSavedPosition(episodeUrl)

    fun exportLibraryBackupToUri(context: Context, uri: Uri) {
        scope.launch {
            val msg = runCatching {
                val jsonText = withContext(Dispatchers.IO) {
                    val payload = libraryStore.exportLibraryBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                        ?: error("Unable to write file")
                    payload
                }
                if (jsonText.isNotEmpty()) "Exported Custom Library & Watch History backup (JSON)" else "Backup exported"
            }.getOrElse { "Export failed: ${it.message ?: "Unknown error"}" }
            showToast(msg, 3200L)
        }
    }

    fun importLibraryBackupFromUri(context: Context, uri: Uri) {
        scope.launch {
            val msg = runCatching {
                val count = withContext(Dispatchers.IO) {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("Unable to read backup file")
                    libraryStore.importLibraryBackupJson(raw)
                }
                "Imported backup ($count custom show(s) & watch progress merged)"
            }.getOrElse { "Import failed: ${it.message ?: "Invalid JSON backup"}" }
            showToast(msg, 3200L)
        }
    }
}
