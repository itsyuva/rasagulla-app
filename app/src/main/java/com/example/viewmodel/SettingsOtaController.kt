package com.example.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.example.model.AppMeta
import com.example.model.OtaUiState
import com.example.model.TmdbArtwork
import com.example.repository.LocalLibraryStore
import com.example.repository.RasagullaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Domain controller for Settings, OTA release checks/installs, TMDB artwork/credentials,
 * cache management, and brand easter egg.
 */
internal class SettingsOtaController(
    private val scope: CoroutineScope,
    private val repository: RasagullaRepository,
    private val libraryStore: LocalLibraryStore,
    private val resolveEpisodeCoverFallback: suspend (String) -> String?,
    private val onClearExternalCaches: () -> Unit
) {
    private val inFlightTmdbKeys = ConcurrentHashMap.newKeySet<String>()

    private var logoTapCount = 0
    private var lastLogoTapMs = 0L
    private val _showYuvaEasterEgg = MutableStateFlow(false)
    val showYuvaEasterEgg: StateFlow<Boolean> = _showYuvaEasterEgg.asStateFlow()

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

    fun showToast(message: String, durationMs: Long = 2500L) {
        scope.launch {
            _settingsToast.value = message
            delay(durationMs)
            if (_settingsToast.value == message) _settingsToast.value = null
        }
    }

    fun onBrandLogoTap() {
        val now = System.currentTimeMillis()
        if (now - lastLogoTapMs > 2400L) logoTapCount = 0
        lastLogoTapMs = now
        logoTapCount += 1
        if (logoTapCount >= 5) {
            logoTapCount = 0
            scope.launch {
                _showYuvaEasterEgg.value = true
                delay(3200L)
                _showYuvaEasterEgg.value = false
            }
        }
    }

    fun openSettingsDialog() { _showSettingsDialog.value = true }
    fun closeSettingsDialog() { _showSettingsDialog.value = false }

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
        if (!force && now - libraryStore.getOtaLastCheckMs() < OTA_CHECK_THROTTLE_MS) return
        libraryStore.setOtaGithubRepo(repo)
        libraryStore.setOtaLastCheckMs(now)

        scope.launch {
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
                _otaState.value = _otaState.value.copy(checking = false, latestRelease = release, statusMessage = msg)
            } catch (e: Exception) {
                _otaState.value = _otaState.value.copy(
                    checking = false,
                    statusMessage = if (silent) _otaState.value.statusMessage else e.message ?: "Unable to check updates"
                )
            }
        }
    }

    fun downloadAndInstallApk(context: Context, apkUrl: String) {
        val cleanUrl = apkUrl.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            _otaState.value = _otaState.value.copy(statusMessage = "Enter a valid direct .apk URL")
            return
        }
        if (_otaState.value.downloading) return

        scope.launch {
            _otaState.value = _otaState.value.copy(downloading = true, downloadProgress = 0, statusMessage = "Downloading APK update…")
            try {
                val destFile = File(File(context.cacheDir, "updates"), "rasagulla-update.apk")
                repository.downloadApkWithProgress(cleanUrl, destFile) { pct ->
                    _otaState.value = _otaState.value.copy(downloadProgress = pct, statusMessage = "Downloading update… $pct%")
                }
                _otaState.value = _otaState.value.copy(downloading = false, downloadProgress = 100, statusMessage = "Launching Android installer…")
                installApkFile(context, destFile)
            } catch (e: Exception) {
                _otaState.value = _otaState.value.copy(downloading = false, statusMessage = e.message ?: "APK download failed")
            }
        }
    }

    private fun installApkFile(context: Context, apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            _otaState.value = _otaState.value.copy(statusMessage = "Enable 'Install unknown apps' for Rasagulla, then tap Install again.")
            val permIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(permIntent) }
            return
        }
        val pkgInfo = runCatching {
            context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
        }.getOrNull()
        if (pkgInfo == null) {
            apkFile.delete()
            _otaState.value = _otaState.value.copy(statusMessage = "Downloaded APK is corrupted. Clear cache and retry.")
            return
        }
        if (pkgInfo.packageName != context.packageName) {
            apkFile.delete()
            _otaState.value = _otaState.value.copy(statusMessage = "APK package mismatch (${pkgInfo.packageName}).")
            return
        }
        val apkUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(installIntent) }.onFailure { err ->
            _otaState.value = _otaState.value.copy(statusMessage = err.message ?: "Unable to launch package installer")
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clearThumbnailAndScraperCache(context: Context) {
        scope.launch {
            repository.clearHtmlCache()
            libraryStore.clearTmdbCache()
            onClearExternalCaches()
            runCatching {
                val loader = Coil.imageLoader(context)
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
            }
            showToast("Cleared TMDB, thumbnail & scraper caches", 2500L)
        }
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
        scope.launch {
            _isTestingTmdb.value = true
            _tmdbTestResult.value = null
            try {
                val result = repository.testTmdbConnection(libraryStore.tmdbCredential.value)
                _tmdbTestResult.value = result
                if (result.first) requestTmdbArtworkForShow("Bigg Boss Tamil")
            } finally {
                _isTestingTmdb.value = false
            }
        }
    }

    fun requestTmdbArtworkForShow(showTitle: String) {
        val key = repository.tmdbCacheKey(showTitle)
        if (key.length < 2 || libraryStore.getCachedTmdb(key) != null || !inFlightTmdbKeys.add(key)) return
        scope.launch {
            try {
                val artwork = repository.lookupTmdbArtwork(showTitle, libraryStore.tmdbCredential.value)
                if (artwork != null && artwork.found) {
                    libraryStore.putCachedTmdb(key, artwork)
                    return@launch
                }
                val episodeCover = resolveEpisodeCoverFallback(showTitle)
                if (!episodeCover.isNullOrBlank()) {
                    libraryStore.putCachedTmdb(key, TmdbArtwork(episodeCover, episodeCover, found = true, cachedAt = System.currentTimeMillis()))
                } else if (artwork != null) {
                    libraryStore.putCachedTmdb(key, artwork)
                }
            } finally {
                inFlightTmdbKeys.remove(key)
            }
        }
    }

    companion object {
        private const val OTA_CHECK_THROTTLE_MS = 30L * 60L * 1000L
    }
}
