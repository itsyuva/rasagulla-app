package com.example

import com.example.model.StreamSource
import com.example.repository.HlsHealthProber
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HlsHealthProberTest {

    private lateinit var server: MockWebServer
    private lateinit var prober: HlsHealthProber

    private val fakeTsSegment: ByteArray = ByteArray(188 * 4) { idx ->
        if (idx % 188 == 0) 0x47.toByte() else (idx and 0xFF).toByte()
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        prober = HlsHealthProber(OkHttpClient(), probeTimeoutMs = 1_500L)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun healthyMasterVariantAndSegmentPassProbe() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.path) {
                "/master.m3u8" -> MockResponse()
                    .setResponseCode(200)
                    .setBody("#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=1200000\n/720p/index.m3u8\n")
                "/720p/index.m3u8" -> MockResponse()
                    .setResponseCode(200)
                    .setBody("#EXTM3U\n#EXTINF:4.0,\n/720p/seg-1.ts\n")
                "/720p/seg-1.ts" -> MockResponse()
                    .setResponseCode(206)
                    .setBody(Buffer().write(fakeTsSegment))
                else -> MockResponse().setResponseCode(404)
            }
        }

        val src = StreamSource("Healthy", server.url("/master.m3u8").toString(), "HD", isDirectVideo = true)
        val result = prober.probeStream(src)
        assertTrue("Expected healthy HLS stream, got $result", result.isHealthy)
        assertTrue(result.segmentVerified)
        assertTrue(result.bytesTransferred >= 188)
    }

    @Test
    fun deadSegmentDisconnectIsRejectedEvenWhenManifestReturns200() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.path) {
                "/dead/master.m3u8" -> MockResponse()
                    .setResponseCode(200)
                    .setBody("#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=900000\n/dead/variant.m3u8\n")
                "/dead/variant.m3u8" -> MockResponse()
                    .setResponseCode(200)
                    .setBody("#EXTM3U\n#EXTINF:4.0,\n/dead/seg-1.ts\n")
                "/dead/seg-1.ts" -> MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Length", "50000")
                    .setSocketPolicy(SocketPolicy.DISCONNECT_AT_START)
                else -> MockResponse().setResponseCode(404)
            }
        }

        val src = StreamSource("DeadSeg", server.url("/dead/master.m3u8").toString(), "HD", isDirectVideo = true)
        val result = prober.probeStream(src)
        assertFalse("Stream with disconnected first segment must be rejected", result.isHealthy)
        assertFalse(result.segmentVerified)
    }

    @Test
    fun htmlPayloadInSegmentIsRejected() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.path) {
                "/html/index.m3u8" -> MockResponse()
                    .setResponseCode(200)
                    .setBody("#EXTM3U\n#EXTINF:4.0,\n/html/seg-1.ts\n")
                "/html/seg-1.ts" -> MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "text/html")
                    .setBody("<!DOCTYPE html><html><body>Access Denied</body></html>" + " ".repeat(250))
                else -> MockResponse().setResponseCode(404)
            }
        }

        val src = StreamSource("HtmlSeg", server.url("/html/index.m3u8").toString(), "HD", isDirectVideo = true)
        val result = prober.probeStream(src)
        assertFalse("HTML error masquerading as .ts segment must be rejected", result.isHealthy)
    }

    @Test
    fun encryptedStreamWith403KeyUriIsRejected() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.path) {
                "/enc/index.m3u8" -> MockResponse()
                    .setResponseCode(200)
                    .setBody(
                        "#EXTM3U\n" +
                            "#EXT-X-KEY:METHOD=AES-128,URI=\"/enc/key.bin\"\n" +
                            "#EXTINF:4.0,\n/enc/seg-1.ts\n"
                    )
                "/enc/key.bin" -> MockResponse().setResponseCode(403)
                "/enc/seg-1.ts" -> MockResponse().setResponseCode(200).setBody(Buffer().write(fakeTsSegment))
                else -> MockResponse().setResponseCode(404)
            }
        }

        val src = StreamSource("BadKey", server.url("/enc/index.m3u8").toString(), "HD", isDirectVideo = true)
        val result = prober.probeStream(src)
        assertFalse("Encrypted HLS with HTTP 403 key URI must be rejected", result.isHealthy)
    }

    @Test
    fun rankDirectStreamsBySpeedDropsDeadSegmentsAndKeepsEmbedFallback() = runBlocking {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.path) {
                "/good/index.m3u8" -> MockResponse()
                    .setResponseCode(200)
                    .setBody("#EXTM3U\n#EXTINF:4.0,\n/good/seg-1.ts\n")
                "/good/seg-1.ts" -> MockResponse()
                    .setResponseCode(200)
                    .setBody(Buffer().write(fakeTsSegment))
                "/bad/index.m3u8" -> MockResponse()
                    .setResponseCode(200)
                    .setBody("#EXTM3U\n#EXTINF:4.0,\n/bad/seg-1.ts\n")
                "/bad/seg-1.ts" -> MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Length", "40000")
                    .setSocketPolicy(SocketPolicy.DISCONNECT_AT_START)
                else -> MockResponse().setResponseCode(404)
            }
        }

        val deadDirect = StreamSource("Dead Direct", server.url("/bad/index.m3u8").toString(), "HD", isDirectVideo = true)
        val goodDirect = StreamSource("Good Direct", server.url("/good/index.m3u8").toString(), "HD", isDirectVideo = true)
        val webEmbed = StreamSource("Backup Web", "https://player.example/embed/1", "WEB", isDirectVideo = false)

        val ranked = prober.rankDirectStreamsBySpeed(listOf(deadDirect, goodDirect, webEmbed))
        assertEquals(2, ranked.size)
        assertTrue("Expected Good Direct first, got ${ranked[0].label}", ranked[0].label.startsWith("Good Direct"))
        assertEquals("Backup Web", ranked[1].label)
    }
}
