package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.repository.PageMetadataExtractor
import com.example.repository.StreamIdentity
import com.example.repository.UniversalExtractor
import kotlinx.coroutines.delay
import java.io.ByteArrayInputStream
import java.util.concurrent.ConcurrentHashMap

private val AD_HOST_KEYWORDS = listOf(
    "doubleclick", "googlesyndication", "adservice", "popads", "popcash",
    "propellerads", "exoclick", "juicyads", "clickadu", "adsterra",
    "hilltopads", "trafficjunky", "monetag", "adnxs", "taboola", "outbrain",
    "mgid", "revcontent", "tsyndicate", "acscdn", "onclickalgo"
)

private val TRUSTED_EMBED_HOSTS = listOf(
    "playallu", "vnstream", "abyssplayer", "abysscdn", "hydrax", "short.icu",
    "vimeo.com", "vimeocdn.com", "dailymotion.com", "ok.ru", "vk.com",
    "vidhide", "streamwish", "filemoon", "lulustream", "earnvids", "dood",
    "vibrantpulselab", "b-cdn.net", "bunnycdn", "vcdnx"
)

private const val EMBED_TIMEOUT_MS = 5_000L

private val RX_PROMOTABLE_MEDIA = Regex("""(?:\.(?:m3u8|mp4)(?:$|[?#])|/(?:m3u8|hls)/[a-zA-Z0-9_=\-!+/]{8,})""", RegexOption.IGNORE_CASE)
private val RX_SKIP_SEGMENT_EXT = Regex("""\.(?:ts|m4s|key|vtt|srt|jpg|jpeg|png|webp|gif|svg|css|js|ico|woff2?)(?:$|[?#])""", RegexOption.IGNORE_CASE)

private const val EMBED_AUTOPLAY_VERIFIER_JS = """
(function() {
  if (window.__rasagullaAutoplayInstalled) return;
  window.__rasagullaAutoplayInstalled = true;
  var confirmed = false;
  var attempts = 0;
  function tryPlayDoc(doc) {
    if (!doc) return false;
    try {
      if (window.jwplayer && typeof window.jwplayer === 'function') {
        var jw = window.jwplayer();
        if (jw) {
          if (typeof jw.getPosition === 'function' && jw.getPosition() > 0.2 &&
              typeof jw.getState === 'function' && jw.getState() === 'playing') {
            return true;
          }
          if (typeof jw.play === 'function') {
            try { jw.play(true); } catch (e) {}
          }
        }
      }
    } catch (e) {}
    try {
      var selectors = [
        '.jw-display-icon-display',
        '.jw-icon-playback',
        '.plyr__control--overlaid',
        '.vjs-big-play-button',
        'button[aria-label*="play" i]',
        '.play-button',
        '#over'
      ];
      for (var i = 0; i < selectors.length; i++) {
        var el = doc.querySelector(selectors[i]);
        if (el && el.offsetParent !== null) {
          try { el.click(); } catch (e) {}
        }
      }
      var vids = doc.querySelectorAll('video');
      for (var j = 0; j < vids.length; j++) {
        var v = vids[j];
        if (!v) continue;
        if (v.currentTime > 0.2 && !v.paused && v.readyState >= 2) {
          return true;
        }
        try {
          var p = v.play();
          if (p && typeof p.catch === 'function') {
            p.catch(function() {
              try { v.muted = true; v.play(); } catch (e2) {}
            });
          }
        } catch (e) {}
      }
      var iframes = doc.querySelectorAll('iframe');
      for (var k = 0; k < iframes.length; k++) {
        try {
          if (iframes[k].contentDocument && tryPlayDoc(iframes[k].contentDocument)) {
            return true;
          }
        } catch (e) {}
      }
    } catch (e) {}
    return false;
  }
  var timer = setInterval(function() {
    attempts++;
    if (tryPlayDoc(document) && !confirmed) {
      confirmed = true;
      clearInterval(timer);
      try {
        if (window.RasagullaEmbedBridge && window.RasagullaEmbedBridge.onVideoPlaying) {
          window.RasagullaEmbedBridge.onVideoPlaying(1.0);
        }
      } catch (e) {}
    } else if (attempts >= 16) {
      clearInterval(timer);
    }
  }, 300);
  tryPlayDoc(document);
})();
"""

internal fun isPromotableNativeMediaUrl(url: String): Boolean {
    val clean = url.trim()
    if (!clean.startsWith("http://") && !clean.startsWith("https://")) return false
    val lower = clean.lowercase()
    if (AD_HOST_KEYWORDS.any { lower.contains(it) }) return false
    if (RX_SKIP_SEGMENT_EXT.containsMatchIn(lower)) return false
    return RX_PROMOTABLE_MEDIA.containsMatchIn(clean)
}

/**
 * Stage 5 last-resort sandboxed WebView embed player:
 *  - Non-focus-trapping on Android TV (`isFocusable = false`, `FOCUS_BLOCK_DESCENDANTS`).
 *  - Intercepts `.m3u8` / `.mp4` media requests in `shouldInterceptRequest` (capturing `Referer`/`Origin`)
 *    and promotes them straight to native ExoPlayer via [onNativeMediaCaptured].
 *  - Programmatically triggers autoplay on load and confirms `video.currentTime > 0.2` via JS bridge.
 *  - Strict 5-second timeout discards dead embeds cleanly.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun SandboxedEmbedWebView(
    embedUrl: String,
    referer: String? = null,
    onPageReady: () -> Unit = {},
    onNativeMediaCaptured: (url: String, headers: Map<String, String>) -> Unit = { _, _ -> },
    onEmbedFailed: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val latestOnPageReady by rememberUpdatedState(onPageReady)
    val latestOnNativeMediaCaptured by rememberUpdatedState(onNativeMediaCaptured)
    val latestOnEmbedFailed by rememberUpdatedState(onEmbedFailed)
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var playbackConfirmed by remember(embedUrl) { mutableStateOf(false) }
    var nativePromoted by remember(embedUrl) { mutableStateOf(false) }
    var embedFailureFired by remember(embedUrl) { mutableStateOf(false) }
    val seenCapturedKeys = remember(embedUrl) { ConcurrentHashMap.newKeySet<String>() }

    val allowedHost = remember(embedUrl) {
        runCatching { Uri.parse(embedUrl).host.orEmpty().lowercase() }.getOrDefault("")
    }

    LaunchedEffect(embedUrl) {
        delay(EMBED_TIMEOUT_MS)
        if (!playbackConfirmed && !nativePromoted && !embedFailureFired) {
            embedFailureFired = true
            latestOnEmbedFailed("Web embed did not start playback within 5s")
        }
    }

    AndroidView(
        factory = { ctx ->
            runCatching {
                WebView(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    // CRITICAL for Android TV: NEVER trap hardware Back or D-pad focus
                    isFocusable = false
                    isFocusableInTouchMode = false
                    descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    setBackgroundColor(android.graphics.Color.BLACK)
                    runCatching {
                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, true)
                    }
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        javaScriptCanOpenWindowsAutomatically = false
                        setSupportMultipleWindows(false)
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        allowFileAccess = false
                        allowContentAccess = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        userAgentString = UniversalExtractor.DESKTOP_USER_AGENT
                    }
                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onVideoPlaying(@Suppress("UNUSED_PARAMETER") currentTimeSec: Double) {
                                mainHandler.post {
                                    if (!playbackConfirmed && !nativePromoted) {
                                        playbackConfirmed = true
                                        latestOnPageReady()
                                    }
                                }
                            }
                        },
                        "RasagullaEmbedBridge"
                    )
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            runCatching { view?.evaluateJavascript(EMBED_AUTOPLAY_VERIFIER_JS, null) }
                        }

                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val target = request?.url ?: return true
                            val scheme = target.scheme?.lowercase().orEmpty()
                            if (scheme != "http" && scheme != "https") return true
                            val targetHost = target.host?.lowercase().orEmpty()
                            if (AD_HOST_KEYWORDS.any { targetHost.contains(it) }) return true
                            val trustedPlayerHost = TRUSTED_EMBED_HOSTS.any { targetHost.contains(it) }
                            if (request.isForMainFrame && allowedHost.isNotBlank() && !trustedPlayerHost &&
                                !targetHost.endsWith(allowedHost) && !allowedHost.endsWith(targetHost)
                            ) return true
                            return false
                        }

                        override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                            val uri = request?.url ?: return null
                            val reqUrl = uri.toString()
                            val host = uri.host?.lowercase().orEmpty()
                            if (AD_HOST_KEYWORDS.any { host.contains(it) }) {
                                return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                            }
                            if (isPromotableNativeMediaUrl(reqUrl)) {
                                val canonical = StreamIdentity.canonicalStreamKey(reqUrl)
                                if (seenCapturedKeys.add(canonical)) {
                                    val reqHeaders = request.requestHeaders.orEmpty()
                                    val embedOrigin = PageMetadataExtractor.getOriginSafe(embedUrl)
                                    val capturedReferer = reqHeaders["Referer"]
                                        ?: reqHeaders["referer"]
                                        ?: referer
                                        ?: embedUrl
                                    val capturedOrigin = reqHeaders["Origin"]
                                        ?: reqHeaders["origin"]
                                        ?: embedOrigin
                                    val headers = buildMap {
                                        put("User-Agent", reqHeaders["User-Agent"] ?: reqHeaders["user-agent"] ?: UniversalExtractor.DESKTOP_USER_AGENT)
                                        if (capturedReferer.startsWith("http")) put("Referer", capturedReferer)
                                        if (capturedOrigin.startsWith("http")) put("Origin", capturedOrigin)
                                    }
                                    mainHandler.post {
                                        if (!nativePromoted && !embedFailureFired) {
                                            nativePromoted = true
                                            latestOnNativeMediaCaptured(reqUrl, headers)
                                        }
                                    }
                                }
                            }
                            return super.shouldInterceptRequest(view, request)
                        }
                    }
                    tag = embedUrl
                    if (!referer.isNullOrBlank()) loadUrl(embedUrl, mapOf("Referer" to referer)) else loadUrl(embedUrl)
                }
            }.getOrElse {
                FrameLayout(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.BLACK)
                }
            }
        },
        update = { view ->
            val webView = view as? WebView ?: return@AndroidView
            runCatching {
                if (webView.tag != embedUrl && embedUrl.startsWith("http")) {
                    webView.tag = embedUrl
                    if (!referer.isNullOrBlank()) webView.loadUrl(embedUrl, mapOf("Referer" to referer)) else webView.loadUrl(embedUrl)
                }
            }
        },
        onRelease = { view ->
            val webView = view as? WebView ?: return@AndroidView
            runCatching {
                webView.removeJavascriptInterface("RasagullaEmbedBridge")
                webView.stopLoading()
                webView.onPause()
                webView.loadUrl("about:blank")
                webView.destroy()
            }
        },
        modifier = modifier
    )
}
