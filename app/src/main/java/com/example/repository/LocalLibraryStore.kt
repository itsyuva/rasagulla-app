package com.example.repository

import android.content.Context
import com.example.model.AppMeta
import com.example.model.CustomLibraryShow
import com.example.model.TmdbArtwork
import com.example.model.VideoAspectMode
import com.example.model.WatchHistoryItem
import com.example.model.WatchlistItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class LocalLibraryStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _watchHistory = MutableStateFlow(loadWatchHistory())
    val watchHistory: StateFlow<List<WatchHistoryItem>> = _watchHistory.asStateFlow()

    private val _watchlist = MutableStateFlow(loadWatchlist())
    val watchlist: StateFlow<List<WatchlistItem>> = _watchlist.asStateFlow()

    private val _customLibrary = MutableStateFlow(loadCustomLibrary())
    val customLibrary: StateFlow<List<CustomLibraryShow>> = _customLibrary.asStateFlow()

    private val _hasCompletedHoldOk = MutableStateFlow(prefs.getBoolean(KEY_HOLD_OK_DONE, false))
    val hasCompletedHoldOk: StateFlow<Boolean> = _hasCompletedHoldOk.asStateFlow()

    private val _autoNextEnabled = MutableStateFlow(prefs.getBoolean(KEY_AUTO_NEXT, true))
    val autoNextEnabled: StateFlow<Boolean> = _autoNextEnabled.asStateFlow()

    private val _defaultAspectMode = MutableStateFlow(loadDefaultAspectMode())
    val defaultAspectMode: StateFlow<VideoAspectMode> = _defaultAspectMode.asStateFlow()

    private val _tmdbCredential = MutableStateFlow(prefs.getString(KEY_TMDB_CRED, "").orEmpty().trim())
    val tmdbCredential: StateFlow<String> = _tmdbCredential.asStateFlow()

    private val _tmdbCache = MutableStateFlow(loadTmdbCache())
    val tmdbCache: StateFlow<Map<String, TmdbArtwork>> = _tmdbCache.asStateFlow()

    private fun loadDefaultAspectMode(): VideoAspectMode {
        val raw = prefs.getString(KEY_DEFAULT_ASPECT, VideoAspectMode.FIT.name)
        return runCatching { VideoAspectMode.valueOf(raw ?: VideoAspectMode.FIT.name) }
            .getOrDefault(VideoAspectMode.FIT)
    }

    private fun loadTmdbCache(): Map<String, TmdbArtwork> {
        val raw = prefs.getString(KEY_TMDB_CACHE, null) ?: return emptyMap()
        val now = System.currentTimeMillis()
        return runCatching {
            json.decodeFromString<Map<String, TmdbArtwork>>(raw)
                .filterValues { now - it.cachedAt < TMDB_CACHE_TTL_MS }
        }.getOrDefault(emptyMap())
    }

    fun setTmdbCredential(value: String) {
        val clean = value.trim()
        _tmdbCredential.value = clean
        prefs.edit().putString(KEY_TMDB_CRED, clean).apply()
    }

    fun getCachedTmdb(normalizedKey: String): TmdbArtwork? {
        val entry = _tmdbCache.value[normalizedKey] ?: return null
        return if (System.currentTimeMillis() - entry.cachedAt < TMDB_CACHE_TTL_MS) entry else null
    }

    fun putCachedTmdb(normalizedKey: String, artwork: TmdbArtwork) {
        val now = System.currentTimeMillis()
        val updated = (_tmdbCache.value.filterValues { now - it.cachedAt < TMDB_CACHE_TTL_MS } +
            (normalizedKey to artwork.copy(cachedAt = now)))
        _tmdbCache.value = updated
        prefs.edit().putString(KEY_TMDB_CACHE, json.encodeToString(updated)).apply()
    }

    fun clearNegativeTmdbCache() {
        val updated = _tmdbCache.value.filterValues { it.found }
        _tmdbCache.value = updated
        prefs.edit().putString(KEY_TMDB_CACHE, json.encodeToString(updated)).apply()
    }

    fun clearTmdbCache() {
        _tmdbCache.value = emptyMap()
        prefs.edit().remove(KEY_TMDB_CACHE).apply()
    }

    fun markHoldOkCompleted() {
        if (!_hasCompletedHoldOk.value) {
            _hasCompletedHoldOk.value = true
            prefs.edit().putBoolean(KEY_HOLD_OK_DONE, true).apply()
        }
    }

    fun setAutoNextEnabled(enabled: Boolean) {
        _autoNextEnabled.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_NEXT, enabled).apply()
    }

    fun setDefaultAspectMode(mode: VideoAspectMode) {
        _defaultAspectMode.value = mode
        prefs.edit().putString(KEY_DEFAULT_ASPECT, mode.name).apply()
    }

    private fun loadWatchHistory(): List<WatchHistoryItem> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<WatchHistoryItem>>(raw)
                .sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    private fun loadWatchlist(): List<WatchlistItem> {
        val raw = prefs.getString(KEY_WATCHLIST, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<WatchlistItem>>(raw)
                .sortedByDescending { it.addedAt }
        }.getOrDefault(emptyList())
    }

    private fun loadCustomLibrary(): List<CustomLibraryShow> {
        val raw = prefs.getString(KEY_CUSTOM_LIBRARY, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<CustomLibraryShow>>(raw)
                .sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    fun getOtaGithubRepo(): String {
        val saved = prefs.getString(KEY_OTA_REPO, AppMeta.DEFAULT_OTA_REPO)
            ?.trim()
            .orEmpty()
        return if (saved.isBlank() || saved == "YOUR_GITHUB_USERNAME/rasagulla-app") {
            AppMeta.DEFAULT_OTA_REPO
        } else {
            saved
        }
    }

    fun setOtaGithubRepo(repo: String) {
        val clean = repo.trim().ifBlank { AppMeta.DEFAULT_OTA_REPO }
        prefs.edit().putString(KEY_OTA_REPO, clean).apply()
    }

    fun getOtaManualUrl(): String {
        return prefs.getString(KEY_OTA_MANUAL_URL, "").orEmpty().trim()
    }

    fun setOtaManualUrl(url: String) {
        prefs.edit().putString(KEY_OTA_MANUAL_URL, url.trim()).apply()
    }

    fun resetOtaSettings() {
        prefs.edit()
            .putString(KEY_OTA_REPO, AppMeta.DEFAULT_OTA_REPO)
            .putString(KEY_OTA_MANUAL_URL, "")
            .apply()
    }

    fun upsertCustomShow(show: CustomLibraryShow) {
        val updated = (listOf(show.copy(updatedAt = System.currentTimeMillis())) +
            _customLibrary.value.filterNot { it.id == show.id || it.sourceUrl == show.sourceUrl })
            .sortedByDescending { it.updatedAt }
            .take(MAX_CUSTOM_SHOWS)
        _customLibrary.value = updated
        prefs.edit().putString(KEY_CUSTOM_LIBRARY, json.encodeToString(updated)).apply()
    }

    fun deleteCustomShow(showId: String) {
        val updated = _customLibrary.value.filterNot { it.id == showId }
        _customLibrary.value = updated
        prefs.edit().putString(KEY_CUSTOM_LIBRARY, json.encodeToString(updated)).apply()
    }

    fun renameCustomShow(showId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isBlank()) return
        val updated = _customLibrary.value.map { show ->
            if (show.id == showId) {
                show.copy(
                    title = clean,
                    episodes = show.episodes.map { ep -> ep.copy(showTitle = clean) },
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                show
            }
        }
        _customLibrary.value = updated
        prefs.edit().putString(KEY_CUSTOM_LIBRARY, json.encodeToString(updated)).apply()
    }

    fun getCustomShow(showId: String): CustomLibraryShow? {
        return _customLibrary.value.firstOrNull { it.id == showId }
    }

    fun saveWatchProgress(
        title: String,
        episodeUrl: String,
        showTitle: String,
        thumbnailUrl: String,
        positionMs: Long,
        durationMs: Long
    ) {
        if (episodeUrl.isBlank()) return
        val safePos = positionMs.coerceAtLeast(0L)
        val safeDur = durationMs.coerceAtLeast(0L)
        val fraction = if (safeDur > 0L) (safePos.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f) else 0f
        val completed = fraction >= 0.90f
        val id = episodeUrl.hashCode().toString()
        val entry = WatchHistoryItem(
            id = id,
            title = title,
            episodeUrl = episodeUrl,
            showTitle = showTitle,
            thumbnailUrl = thumbnailUrl,
            positionMs = safePos,
            durationMs = safeDur,
            isWatched = completed,
            updatedAt = System.currentTimeMillis()
        )
        val updated = (_watchHistory.value.filterNot { it.episodeUrl == episodeUrl } + entry)
            .sortedByDescending { it.updatedAt }
            .take(MAX_HISTORY)
        _watchHistory.value = updated
        prefs.edit().putString(KEY_HISTORY, json.encodeToString(updated)).apply()
    }

    fun removeHistoryItem(episodeUrl: String) {
        val updated = _watchHistory.value.filterNot { it.episodeUrl == episodeUrl }
        _watchHistory.value = updated
        prefs.edit().putString(KEY_HISTORY, json.encodeToString(updated)).apply()
    }

    fun toggleWatchlist(item: WatchlistItem): Boolean {
        val exists = _watchlist.value.any { it.id == item.id }
        val updated = if (exists) {
            _watchlist.value.filterNot { it.id == item.id }
        } else {
            (listOf(item.copy(addedAt = System.currentTimeMillis())) + _watchlist.value)
                .distinctBy { it.id }
        }
        _watchlist.value = updated
        prefs.edit().putString(KEY_WATCHLIST, json.encodeToString(updated)).apply()
        return !exists
    }

    fun isInWatchlist(id: String): Boolean = _watchlist.value.any { it.id == id }

    fun getSavedPosition(episodeUrl: String): Long {
        val existing = _watchHistory.value.firstOrNull { it.episodeUrl == episodeUrl } ?: return 0L
        return if (existing.isCompleted) 0L else existing.positionMs
    }

    companion object {
        private const val PREFS_NAME = "rasagulla_library_prefs"
        private const val KEY_HISTORY = "watch_history_json"
        private const val KEY_WATCHLIST = "watchlist_json"
        private const val KEY_CUSTOM_LIBRARY = "custom_library_shows_v1"
        private const val KEY_OTA_REPO = "ota_github_repo_v1"
        private const val KEY_OTA_MANUAL_URL = "ota_manual_url_v1"
        private const val KEY_HOLD_OK_DONE = "hold_ok_hint_completed_v1"
        private const val KEY_AUTO_NEXT = "playback_auto_next_v1"
        private const val KEY_DEFAULT_ASPECT = "playback_default_aspect_v1"
        private const val KEY_TMDB_CRED = "tmdb_credential_v1"
        private const val KEY_TMDB_CACHE = "tmdb_artwork_cache_v1"
        private const val TMDB_CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L
        private const val MAX_HISTORY = 40
        private const val MAX_CUSTOM_SHOWS = 60
    }
}
