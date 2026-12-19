package com.example.ui.screens

import com.example.model.PlayerEngineRole
import com.example.model.StreamSource
import com.example.model.TvSourceProvider
import com.example.repository.FailedSourceRegistry
import com.example.repository.StreamIdentity

/**
 * Pure-Kotlin failover state machine shared by ExoPlayer stalls, ExoPlayer errors,
 * and SandboxedEmbedWebView failures. Uses [FailedSourceRegistry] so dead hosts and
 * CDN host families (e.g. `acek-cdn.com` <-> `dramiyos-cdn.com` <-> `tamilgun.space`)
 * are never retried across mirrors or provider switches.
 */
internal class PlayerFailoverController {

    sealed interface FailoverAction {
        data class SwitchStream(val index: Int, val message: String, val isEmbedFallback: Boolean = false) : FailoverAction
        data class CascadeProviders(val providers: List<TvSourceProvider>) : FailoverAction
        data class FatalError(val message: String) : FailoverAction
    }

    private val failedRegistry = FailedSourceRegistry()
    private val attemptedProviders = mutableSetOf<TvSourceProvider>()
    private val recentStallTimestamps = mutableListOf<Long>()
    var isSwitchingProvider: Boolean = false

    fun resetForEpisode(initialProvider: TvSourceProvider) {
        failedRegistry.clear()
        attemptedProviders.clear()
        recentStallTimestamps.clear()
        attemptedProviders.add(initialProvider)
        isSwitchingProvider = false
    }

    fun markProviderAttempted(provider: TvSourceProvider) {
        attemptedProviders.add(provider)
    }

    fun clearFailureForManualPick(url: String) {
        recentStallTimestamps.clear()
        failedRegistry.clear()
    }

    fun resetForManualProviderSwitch(provider: TvSourceProvider) {
        failedRegistry.clear()
        attemptedProviders.clear()
        recentStallTimestamps.clear()
        attemptedProviders.add(provider)
        isSwitchingProvider = true
    }

    fun isExcluded(url: String): Boolean = failedRegistry.isExcluded(url)

    fun excludedCanonicalKeys(): Set<String> = failedRegistry.excludedCanonicalKeys()

    fun excludedHosts(): Set<String> = failedRegistry.excludedHosts()

    fun recordStallAndShouldFailover(nowMs: Long, immediateFailover: Boolean): Boolean {
        recentStallTimestamps.removeAll { nowMs - it > 25_000L }
        recentStallTimestamps.add(nowMs)
        return if (immediateFailover || recentStallTimestamps.size >= 2) {
            recentStallTimestamps.clear()
            true
        } else {
            false
        }
    }

    fun onSourceFailed(
        failedUrl: String,
        currentIndex: Int,
        streams: List<StreamSource>,
        currentProvider: TvSourceProvider,
        isMovie: Boolean,
        isLive: Boolean,
        fallbackErrorMsg: String
    ): FailoverAction {
        failedRegistry.recordFailure(failedUrl)
        attemptedProviders.add(currentProvider)

        val nextDirectIdx = streams.indices.firstOrNull { idx ->
            idx != currentIndex &&
                streams[idx].isDirectVideo &&
                !failedRegistry.isExcluded(streams[idx].url)
        }
        if (nextDirectIdx != null) {
            return FailoverAction.SwitchStream(
                index = nextDirectIdx,
                message = "Switching to faster HD server…"
            )
        }

        val nextEmbedIdx = streams.indices.firstOrNull { idx ->
            idx != currentIndex &&
                !streams[idx].isDirectVideo &&
                !failedRegistry.isExcluded(streams[idx].url)
        }

        if (!isMovie && !isLive && !isSwitchingProvider) {
            // Prioritize BACKUP (Arivumani/Playallu direct HLS) first, then TamilSiragu, then TamilDhool
            val preferredOrder = listOf(TvSourceProvider.BACKUP, TvSourceProvider.TAMILSIRAGU, TvSourceProvider.TAMILDHOOL)
            val untestedProviders = preferredOrder.filter { it != currentProvider && it !in attemptedProviders }
            if (untestedProviders.isNotEmpty()) {
                return FailoverAction.CascadeProviders(untestedProviders)
            }
        }

        return if (nextEmbedIdx != null) {
            FailoverAction.SwitchStream(
                index = nextEmbedIdx,
                message = "Trying backup HD feed…",
                isEmbedFallback = true
            )
        } else {
            FailoverAction.FatalError(fallbackErrorMsg)
        }
    }

    /**
     * Checks if a newly captured WebView media URL should be promoted straight to native ExoPlayer.
     * Returns the updated stream list and index to play, or null if excluded/duplicate.
     */
    fun buildPromotedNativeStream(
        capturedUrl: String,
        capturedHeaders: Map<String, String>,
        existingStreams: List<StreamSource>
    ): StreamSource? {
        val clean = capturedUrl.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) return null
        if (failedRegistry.isExcluded(clean)) return null
        val key = StreamIdentity.canonicalStreamKey(clean)
        if (existingStreams.any { it.isDirectVideo && StreamIdentity.canonicalStreamKey(it.url) == key }) {
            return null
        }
        val quality = if (StreamIdentity.isHlsStreamUrl(clean)) "HLS HD" else "MP4 HD"
        return StreamSource(
            label = "Captured Direct $quality",
            url = clean,
            quality = quality,
            isDirectVideo = true,
            requestHeaders = capturedHeaders,
            role = PlayerEngineRole.PRIMARY_JW,
            engineLabel = "Native Capture",
            extractionStage = "webview-promoted"
        )
    }
}
