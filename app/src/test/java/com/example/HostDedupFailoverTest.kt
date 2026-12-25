package com.example

import com.example.model.PlayerEngineRole
import com.example.model.StreamSource
import com.example.model.TvSourceProvider
import com.example.repository.FailedSourceRegistry
import com.example.repository.StreamIdentity
import com.example.ui.screens.PlayerFailoverController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HostDedupFailoverTest {

    @Test
    fun failingAcekCdnExcludesDramiyosAndTamilgunSpaceFamily() {
        val registry = FailedSourceRegistry()
        val acekUrl = "https://s12.acek-cdn.com/hls/abc/master.m3u8?t=111&e=999"
        val dramiyosUrl = "https://edge4.dramiyos-cdn.com/hls/xyz/master.m3u8?t=222&e=888"
        val tamilgunUrl = "https://tamilgun.space/embed/second-love-ep-27"
        val playalluHealthy = "https://play.playallu.xyz/m3u8/tp1-tsv1/u1/f1/enc/999/sig1"

        registry.recordFailure(acekUrl)

        assertTrue(registry.isExcluded(acekUrl))
        assertTrue("dramiyos-cdn.com shares the tamilgun-acek-dramiyos family", registry.isExcluded(dramiyosUrl))
        assertTrue("tamilgun.space shares the tamilgun-acek-dramiyos family", registry.isExcluded(tamilgunUrl))
        assertFalse("Unrelated healthy CDN must NOT be excluded", registry.isExcluded(playalluHealthy))
        assertTrue(registry.excludedHosts().contains("family:tamilgun-acek-dramiyos"))
    }

    @Test
    fun sharedMultiVideoCdnsExcludeByCanonicalKeyNotWholeHost() {
        val registry = FailedSourceRegistry()
        val bunnyDead = "https://vz-abc123.b-cdn.net/11111111-2222-3333-4444-555555555555/playlist.m3u8?token=old"
        val bunnyDeadSameUuidNewToken = "https://vz-xyz999.b-cdn.net/11111111-2222-3333-4444-555555555555/720p/video.m3u8?token=new"
        val bunnyOtherShow = "https://vz-abc123.b-cdn.net/aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee/playlist.m3u8?token=fresh"

        assertEquals(
            StreamIdentity.canonicalStreamKey(bunnyDead),
            StreamIdentity.canonicalStreamKey(bunnyDeadSameUuidNewToken)
        )

        registry.recordFailure(bunnyDead)
        assertTrue(registry.isExcluded(bunnyDeadSameUuidNewToken))
        assertFalse("Different BunnyCDN video UUID must remain playable", registry.isExcluded(bunnyOtherShow))
    }

    @Test
    fun vibrantPulseLabCanonicalKeyDeduplicatesAcrossTokens() {
        val v1 = "https://media.vibrantpulselab.com/ep9721abcd/playlist.m3u8?sig=aaa"
        val v2 = "https://media.vibrantpulselab.com/ep9721abcd/master.m3u8?sig=bbb"
        val other = "https://media.vibrantpulselab.com/ep9999wxyz/playlist.m3u8?sig=bbb"

        assertEquals(StreamIdentity.canonicalStreamKey(v1), StreamIdentity.canonicalStreamKey(v2))
        assertFalse(StreamIdentity.canonicalStreamKey(v1) == StreamIdentity.canonicalStreamKey(other))
    }

    @Test
    fun failoverControllerSkipsSameHostFamilyAndCascadesProviders() {
        val controller = PlayerFailoverController()
        controller.resetForEpisode(TvSourceProvider.TAMILDHOOL)

        val streams = listOf(
            StreamSource("Primary Acek", "https://s1.acek-cdn.com/v1/master.m3u8?t=1", "HD", isDirectVideo = true, role = PlayerEngineRole.PRIMARY_JW),
            StreamSource("Mirror Dramiyos", "https://s2.dramiyos-cdn.com/v2/master.m3u8?t=2", "HD", isDirectVideo = true, role = PlayerEngineRole.BACKUP_PLYR),
            StreamSource("Healthy Playallu", "https://play.playallu.xyz/m3u8/tp1-tsv1/a1b2c3/f9e8d7/enc/1/s", "HD", isDirectVideo = true, role = PlayerEngineRole.BACKUP_PLYR)
        )

        val action1 = controller.onSourceFailed(
            failedUrl = streams[0].url,
            currentIndex = 0,
            streams = streams,
            currentProvider = TvSourceProvider.TAMILDHOOL,
            isMovie = false,
            isLive = false,
            fallbackErrorMsg = "All failed"
        )
        assertTrue(action1 is PlayerFailoverController.FailoverAction.SwitchStream)
        assertEquals(
            "Must skip Dramiyos mirror (index 1) and jump straight to Playallu (index 2)",
            2,
            (action1 as PlayerFailoverController.FailoverAction.SwitchStream).index
        )

        val action2 = controller.onSourceFailed(
            failedUrl = streams[2].url,
            currentIndex = 2,
            streams = streams,
            currentProvider = TvSourceProvider.TAMILDHOOL,
            isMovie = false,
            isLive = false,
            fallbackErrorMsg = "All failed"
        )
        assertTrue(action2 is PlayerFailoverController.FailoverAction.CascadeProviders)
        assertEquals(
            listOf(TvSourceProvider.BACKUP, TvSourceProvider.TAMILSIRAGU),
            (action2 as PlayerFailoverController.FailoverAction.CascadeProviders).providers
        )
    }

    @Test
    fun promotedWebViewNativeStreamRespectsFailedRegistryAndDuplicates() {
        val controller = PlayerFailoverController()
        controller.resetForEpisode(TvSourceProvider.BACKUP)

        val existing = listOf(
            StreamSource("Existing", "https://play.playallu.xyz/m3u8/tp1-tsv1/a1b2c3d4/11223344/e1/1/sig1", "HD", isDirectVideo = true)
        )
        // Duplicate canonical playallu key -> null
        assertNull(
            controller.buildPromotedNativeStream(
                capturedUrl = "https://play.playallu.xyz/m3u8/tp1-tsv1/a1b2c3d4/11223344/e2/9/sig2",
                capturedHeaders = emptyMap(),
                existingStreams = existing
            )
        )
        // Fresh healthy URL -> promoted
        val promoted = controller.buildPromotedNativeStream(
            capturedUrl = "https://edge.freshcdn.example/live/master.m3u8",
            capturedHeaders = mapOf("Referer" to "https://arivumani.net/"),
            existingStreams = existing
        )
        assertNotNull(promoted)
        assertTrue(promoted!!.isDirectVideo)
        assertEquals("webview-promoted", promoted.extractionStage)
    }

    @Test
    fun watchdogDoesNotFalseTriggerOnKeyframeSnapBack() {
        val tracker = com.example.ui.screens.PlaybackWatchdogTracker(resumePositionMs = 300_000L, initialNowMs = 0L)
        assertEquals(com.example.ui.screens.STARTUP_SEEK_WATCHDOG_MS, tracker.startupTimeoutMs)
        var fired = false
        var pos = 294_000L
        var now = 0L
        // First 3s buffering at keyframe snap-back 294s, then smoothly playing forward
        repeat(6) {
            now += 500L
            fired = fired || tracker.tick(500L, pos, wantsToPlay = true, isPlaying = false, isReady = false, isEnded = false, isMediaLive = false, hasRenderedFirstFrame = false, nowMs = now)
        }
        repeat(10) {
            now += 500L
            pos += 500L
            fired = fired || tracker.tick(500L, pos, wantsToPlay = true, isPlaying = true, isReady = true, isEnded = false, isMediaLive = false, hasRenderedFirstFrame = true, nowMs = now)
        }
        assertFalse("Keyframe snap-back from 300s to 294s must NOT trigger failover", fired)
        assertTrue("Playback must be proven once advancing past snap-back point", tracker.hasProvenPlayback)
    }

    @Test
    fun watchdogDoesNotTriggerAfterLongPauseAndResume() {
        val tracker = com.example.ui.screens.PlaybackWatchdogTracker(resumePositionMs = 0L, initialNowMs = 0L)
        var now = 0L
        var pos = 0L
        var fired = false
        // Prove playback
        repeat(4) {
            now += 500L; pos += 500L
            fired = fired || tracker.tick(500L, pos, true, true, true, false, false, true, now)
        }
        assertTrue(tracker.hasProvenPlayback)
        // Pause for 15 seconds
        repeat(30) {
            now += 500L
            fired = fired || tracker.tick(500L, pos, wantsToPlay = false, isPlaying = false, isReady = true, isEnded = false, isMediaLive = false, hasRenderedFirstFrame = true, nowMs = now)
        }
        assertFalse("Paused state must never trigger stall failover", fired)
        // Resume playback
        tracker.onPlayWhenReadyChanged(true, now)
        now += 500L
        fired = fired || tracker.tick(500L, pos, wantsToPlay = true, isPlaying = false, isReady = false, isEnded = false, isMediaLive = false, hasRenderedFirstFrame = true, nowMs = now)
        assertFalse("Immediately after unpausing must NOT trigger stall failover", fired)
    }

    @Test
    fun watchdogSeekGraceResetsMidStreamStallTimer() {
        val tracker = com.example.ui.screens.PlaybackWatchdogTracker(resumePositionMs = 0L, initialNowMs = 0L)
        var now = 0L
        var pos = 0L
        repeat(4) {
            now += 500L; pos += 500L
            tracker.tick(500L, pos, true, true, true, false, false, true, now)
        }
        // Stall for 6s
        repeat(12) {
            now += 500L
            assertFalse(tracker.tick(500L, pos, true, false, false, false, false, true, now))
        }
        // User seeks to 60s -> resets stall accumulator and grants seek grace
        tracker.onSeek(now, 60_000L)
        pos = 60_000L
        repeat(8) {
            now += 500L
            assertFalse(tracker.tick(500L, pos, true, false, false, false, false, true, now))
        }
        // Resume advancing
        now += 500L; pos += 500L
        assertFalse(tracker.tick(500L, pos, true, true, true, false, false, true, now))
    }

    @Test
    fun watchdogFiresOnTrueStartupFreezeAndMidStreamFreeze() {
        val coldTracker = com.example.ui.screens.PlaybackWatchdogTracker(resumePositionMs = 0L, initialNowMs = 0L)
        var now = 0L
        var firedAt = -1L
        repeat(20) {
            now += 500L
            if (coldTracker.tick(500L, 0L, true, false, false, false, false, false, now)) {
                firedAt = now
            }
        }
        assertEquals("Cold startup freeze must fire at 8000ms", com.example.ui.screens.STARTUP_COLD_WATCHDOG_MS, firedAt)

        val midTracker = com.example.ui.screens.PlaybackWatchdogTracker(resumePositionMs = 0L, initialNowMs = 0L)
        now = 0L
        var pos = 0L
        repeat(4) {
            now += 500L; pos += 500L
            assertFalse(midTracker.tick(500L, pos, true, true, true, false, false, true, now))
        }
        val stallStart = now
        var midFiredAt = -1L
        repeat(24) {
            now += 500L
            if (midTracker.tick(500L, pos, true, false, false, false, false, true, now)) {
                midFiredAt = now - stallStart
            }
        }
        assertEquals("Mid-stream freeze must fire at 9000ms", com.example.ui.screens.MID_STREAM_STALL_WATCHDOG_MS, midFiredAt)
    }
}
