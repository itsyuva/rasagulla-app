package com.example.repository

import android.content.Context
import com.example.model.AppMeta
import com.example.model.CustomLibraryShow
import com.example.model.TmdbArtwork
import com.example.model.TvSourceProvider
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

    private val _showStreamStats = MutableStateFlow(prefs.getBoolean(KEY_SHOW_STREAM_STATS, false))
    val showStreamStats: StateFlow<Boolean> = _showStreamStats.asStateFlow()

    private val _selectedTvSource = MutableStateFlow(
        TvSourceProvider.fromId(prefs.getString(KEY_SELECTED_TV_SOURCE, TvSourceProvider.TAMILDHOOL.id))
    )
    val selectedTvSource: StateFlow<TvSourceProvider> = _selectedTvSource.asStateFlow()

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

    fun setShowStreamStats(enabled: Boolean) {
        _showStreamStats.value = enabled
        prefs.edit().putBoolean(KEY_SHOW_STREAM_STATS, enabled).apply()
    }

    fun setSelectedTvSource(provider: TvSourceProvider) {
        _selectedTvSource.value = provider
        prefs.edit().putString(KEY_SELECTED_TV_SOURCE, provider.id).apply()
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
            .remove(KEY_OTA_DISMISSED_VERSION)
            .apply()
    }

    fun getOtaLastCheckMs(): Long = prefs.getLong(KEY_OTA_LAST_CHECK, 0L)

    fun setOtaLastCheckMs(timestampMs: Long) {
        prefs.edit().putLong(KEY_OTA_LAST_CHECK, timestampMs).apply()
    }

    fun getOtaDismissedVersion(): String = prefs.getString(KEY_OTA_DISMISSED_VERSION, "").orEmpty().trim()

    fun setOtaDismissedVersion(version: String) {
        prefs.edit().putString(KEY_OTA_DISMISSED_VERSION, version.trim()).apply()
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

    /**
     * Exports Custom Library, Watchlist, Watch History & Playback Preferences into a
     * cross-platform JSON backup compatible with both Rasagulla Android APK and Vercel Web PWA.
     */
    fun exportLibraryBackupJson(): String {
        val root = org.json.JSONObject()
        root.put("app", "Rasagulla")
        root.put("schemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("platform", "android-apk")
        root.put("customLibrary", org.json.JSONArray(json.encodeToString(_customLibrary.value)))
        root.put("watchlist", org.json.JSONArray(json.encodeToString(_watchlist.value)))
        root.put("watchHistory", org.json.JSONArray(json.encodeToString(_watchHistory.value)))
        val prefObj = org.json.JSONObject()
        prefObj.put("defaultAspectMode", _defaultAspectMode.value.label.lowercase())
        prefObj.put("autoNextEnabled", _autoNextEnabled.value)
        prefObj.put("showStreamStats", _showStreamStats.value)
        prefObj.put("selectedTvSource", _selectedTvSource.value.id)
        root.put("preferences", prefObj)
        return root.toString(2)
    }

    /**
     * Imports a JSON backup exported from either Vercel Web PWA or Rasagulla Android APK.
     * Returns the number of Custom Library shows imported/merged.
     */
    fun importLibraryBackupJson(rawJson: String): Int {
        val root = org.json.JSONObject(rawJson)
        var importedShowsCount = 0

        // 1. Merge Custom Library (handles both Web episodePageUrl/showName and Android url/showTitle)
        val customArr = root.optJSONArray("customLibrary")
        if (customArr != null) {
            val mergedMap = _customLibrary.value.associateBy { it.id }.toMutableMap()
            for (i in 0 until customArr.length()) {
                val obj = customArr.optJSONObject(i) ?: continue
                val sourceUrl = obj.optString("sourceUrl").trim()
                if (sourceUrl.isBlank()) continue
                val showId = obj.optString("id").ifBlank { "custom_${kotlin.math.abs(sourceUrl.hashCode())}" }
                val showTitle = obj.optString("title").ifBlank { "Custom Show" }
                val channel = obj.optString("channel").ifBlank { "Custom Library" }
                val cover = obj.optString("coverArtwork")
                val nextPage = obj.optString("nextPageUrl").ifBlank {
                    obj.optJSONObject("pagination")?.optString("nextPageUrl").orEmpty()
                }.ifBlank { null }

                val epList = mutableListOf<com.example.model.Episode>()
                val epArr = obj.optJSONArray("episodes")
                if (epArr != null) {
                    for (j in 0 until epArr.length()) {
                        val epObj = epArr.optJSONObject(j) ?: continue
                        val epUrl = epObj.optString("url").ifBlank { epObj.optString("episodePageUrl") }.ifBlank { sourceUrl }
                        val epId = epObj.optString("id").ifBlank { "ep_${kotlin.math.abs(epUrl.hashCode())}" }
                        epList.add(
                            com.example.model.Episode(
                                id = epId,
                                title = epObj.optString("title").ifBlank { showTitle },
                                url = epUrl,
                                dateLabel = epObj.optString("dateLabel").ifBlank { epObj.optString("date", "1080p HD") },
                                thumbnailUrl = epObj.optString("thumbnailUrl").ifBlank { cover },
                                showTitle = epObj.optString("showTitle").ifBlank { epObj.optString("showName", showTitle) },
                                channelBadge = epObj.optString("channelBadge").ifBlank { channel },
                                isLive = epObj.optBoolean("isLive", epObj.optBoolean("isLiveStream", false))
                            )
                        )
                    }
                }
                mergedMap[showId] = CustomLibraryShow(
                    id = showId,
                    title = showTitle,
                    channel = channel,
                    coverArtwork = cover.ifBlank { epList.firstOrNull()?.thumbnailUrl.orEmpty() },
                    sourceUrl = sourceUrl,
                    episodes = epList,
                    nextPageUrl = nextPage,
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
                importedShowsCount++
            }
            val updatedShows = mergedMap.values.sortedByDescending { it.updatedAt }.take(MAX_CUSTOM_SHOWS)
            _customLibrary.value = updatedShows
            prefs.edit().putString(KEY_CUSTOM_LIBRARY, json.encodeToString(updatedShows)).apply()
        }

        // 2. Merge Watchlist / Web myList
        val listArr = root.optJSONArray("watchlist") ?: root.optJSONArray("myList")
        if (listArr != null) {
            val existingIds = _watchlist.value.map { it.id }.toMutableSet()
            val mergedList = _watchlist.value.toMutableList()
            for (i in 0 until listArr.length()) {
                val item = listArr.optJSONObject(i) ?: continue
                val id = item.optString("id").trim()
                if (id.isBlank() || !existingIds.add(id)) continue
                mergedList.add(
                    WatchlistItem(
                        id = id,
                        title = item.optString("title", "Saved Video"),
                        subtitle = item.optString("subtitle").ifBlank { item.optString("showName", "Tamil TV") },
                        thumbnailUrl = item.optString("thumbnailUrl"),
                        episodeUrl = item.optString("episodeUrl").ifBlank { item.optString("episodePageUrl") }.ifBlank { null },
                        addedAt = item.optLong("addedAt", System.currentTimeMillis())
                    )
                )
            }
            _watchlist.value = mergedList
            prefs.edit().putString(KEY_WATCHLIST, json.encodeToString(mergedList)).apply()
        }

        // 3. Merge Watch History (handles Android JSONArray OR Web JSONObject map)
        val histByUrl = _watchHistory.value.associateBy { it.episodeUrl }.toMutableMap()
        val histArr = root.optJSONArray("watchHistory")
        val histObj = root.optJSONObject("watchHistory")
        val parseHistEntry = { h: org.json.JSONObject ->
            val epUrl = h.optString("episodeUrl").ifBlank { h.optString("episodePageUrl") }
            if (epUrl.isNotBlank()) {
                val posMs = if (h.has("positionMs")) h.optLong("positionMs") else h.optLong("positionSec") * 1000L
                val durMs = if (h.has("durationMs")) h.optLong("durationMs") else h.optLong("durationSec") * 1000L
                val updatedAt = h.optLong("updatedAt", System.currentTimeMillis())
                val prev = histByUrl[epUrl]
                if (prev == null || updatedAt >= prev.updatedAt) {
                    histByUrl[epUrl] = WatchHistoryItem(
                        id = h.optString("id").ifBlank { epUrl.hashCode().toString() },
                        title = h.optString("title", "Episode"),
                        episodeUrl = epUrl,
                        showTitle = h.optString("showTitle").ifBlank { h.optString("showName", "Tamil TV") },
                        thumbnailUrl = h.optString("thumbnailUrl"),
                        positionMs = posMs,
                        durationMs = durMs,
                        isWatched = h.optBoolean("isWatched", h.optBoolean("watched", false)),
                        updatedAt = updatedAt
                    )
                }
            }
        }
        if (histArr != null) {
            for (i in 0 until histArr.length()) {
                histArr.optJSONObject(i)?.let(parseHistEntry)
            }
        } else if (histObj != null) {
            val keys = histObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                histObj.optJSONObject(k)?.let(parseHistEntry)
            }
        }
        val updatedHist = histByUrl.values.sortedByDescending { it.updatedAt }.take(MAX_HISTORY)
        _watchHistory.value = updatedHist
        prefs.edit().putString(KEY_HISTORY, json.encodeToString(updatedHist)).apply()

        // 4. Restore Preferences
        root.optJSONObject("preferences")?.let { pref ->
            when (pref.optString("defaultAspectMode").lowercase()) {
                "fill" -> setDefaultAspectMode(VideoAspectMode.FILL)
                "zoom" -> setDefaultAspectMode(VideoAspectMode.ZOOM)
                "fit" -> setDefaultAspectMode(VideoAspectMode.FIT)
            }
            if (pref.has("autoNextEnabled")) {
                setAutoNextEnabled(pref.optBoolean("autoNextEnabled", true))
            }
            if (pref.has("showStreamStats")) {
                setShowStreamStats(pref.optBoolean("showStreamStats", false))
            }
            if (pref.has("selectedTvSource")) {
                setSelectedTvSource(TvSourceProvider.fromId(pref.optString("selectedTvSource")))
            }
        }
        return importedShowsCount
    }

    companion object {
        private const val PREFS_NAME = "rasagulla_library_prefs"
        private const val KEY_HISTORY = "watch_history_json"
        private const val KEY_WATCHLIST = "watchlist_json"
        private const val KEY_CUSTOM_LIBRARY = "custom_library_shows_v1"
        private const val KEY_OTA_REPO = "ota_github_repo_v1"
        private const val KEY_OTA_MANUAL_URL = "ota_manual_url_v1"
        private const val KEY_OTA_LAST_CHECK = "ota_last_check_ms_v1"
        private const val KEY_OTA_DISMISSED_VERSION = "ota_dismissed_version_v1"
        private const val KEY_HOLD_OK_DONE = "hold_ok_hint_completed_v1"
        private const val KEY_AUTO_NEXT = "playback_auto_next_v1"
        private const val KEY_DEFAULT_ASPECT = "playback_default_aspect_v1"
        private const val KEY_SHOW_STREAM_STATS = "playback_show_stream_stats_v1"
        private const val KEY_SELECTED_TV_SOURCE = "playback_selected_tv_source_v1"
        private const val KEY_TMDB_CRED = "tmdb_credential_v1"
        private const val KEY_TMDB_CACHE = "tmdb_artwork_cache_v3"
        private const val TMDB_CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L
        private const val MAX_HISTORY = 40
        private const val MAX_CUSTOM_SHOWS = 60
    }
}
