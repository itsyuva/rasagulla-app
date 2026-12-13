// ============================================================================
// AUTO-GENERATED STATIC BUNDLE — DO NOT EDIT DIRECTLY
// Built from src/utils/platform.ts, src/services/networkAdapter.ts,
// and src/services/universalExtractor.ts via scripts/build.mjs.
// 100% Static Browser & Capacitor Android/TV APK Compatible (Zero Node Imports).
// ============================================================================
(function () {
  "use strict";
  window.__RASAGULLA_PUBLIC_ENV__ = Object.freeze({
    TMDB_API_KEY: "",
  });
  // --- src/utils/platform.ts ---
// ============================================================================
// Rasagulla Platform Detection Layer (Dual-Target: Vercel Web PWA + Capacitor APK)
// Zero Node.js or Vercel serverless imports — 100% browser & WebView safe.
// ============================================================================

                                        
                
                 
                                  
               
 

                                      
                
                
                                     
                            
                         
                                                            
                                     
 

                                  
                                   
                             
             
                                        
                           
    
 

                
                    
                                
                     
                           
                                                                       
                             
      
   
 

/**
 * Returns true inside the compiled Capacitor Android / Android TV APK
 * (or native Android WebView bridge), false in any standard web browser.
 */
function isNativeApp()          {
  if (typeof window === "undefined") return false;
  try {
    if (typeof window.Capacitor?.isNativePlatform === "function") {
      return Boolean(window.Capacitor.isNativePlatform());
    }
    if (window.AndroidBridge && typeof window.AndroidBridge === "object") {
      return true;
    }
  } catch {
    return false;
  }
  return false;
}

/**
 * Returns true when running in a Desktop, Mobile, or Smart TV Web Browser (Vercel / PWA).
 */
function isWebApp()          {
  return !isNativeApp();
}

/**
 * Returns true on touch-capable phones and tablets.
 */
function isTouchDevice()          {
  if (typeof window === "undefined") return false;
  try {
    if ("ontouchstart" in window) return true;
    if (typeof navigator !== "undefined" && (navigator.maxTouchPoints || 0) > 0) return true;
    if (typeof window.matchMedia === "function" && window.matchMedia("(pointer: coarse)").matches) {
      return true;
    }
  } catch {
    return false;
  }
  return false;
}

/**
 * Returns true on Android TV, Fire TV, Google TV, Smart TV browsers, or large 10-foot displays.
 */
function isTVLayout()          {
  if (typeof window === "undefined") return false;
  try {
    const ua = typeof navigator !== "undefined" ? navigator.userAgent || "" : "";
    if (/\b(?:AFT[A-Z0-9]+|BRAVIA|Android\s+TV|SmartTV|SMART-TV|GoogleTV|HbbTV|Tizen|Web0S|MIBOX|SHIELD)\b/i.test(ua)) {
      return true;
    }
    const wideViewport = (window.innerWidth || 0) >= 1280;
    const noHoverNoTouch =
      !isTouchDevice() &&
      typeof window.matchMedia === "function" &&
      window.matchMedia("(hover: none)").matches;
    return wideViewport && noHoverNoTouch;
  } catch {
    return false;
  }
}


//# sourceURL=src/utils/platform.ts
  window.RasagullaPlatform = Object.freeze({ isNativeApp, isWebApp, isTouchDevice, isTVLayout });

  // --- src/services/networkAdapter.ts ---
// ============================================================================
// Rasagulla Platform-Aware Network Adapter
// - Native APK Mode (isNativeApp()): Uses CapacitorHttp.get() directly on-device
//   with custom User-Agent, Referer, and Origin headers.
// - Vercel Web Mode (isWebApp()): Routes scraping requests through POST /api/fetch
//   to bypass browser CORS cleanly.
// - TMDB Direct Guard: api.themoviedb.org & image.tmdb.org ALWAYS stay direct HTTPS
//   on BOTH Web and Native APK (never routed through /api/fetch).
// ============================================================================
// imported: isNativeApp
const DESKTOP_USER_AGENT =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36";

                                      
                                   
                   
                  
                     
 

                                     
              
                 
               
                   
                      
 

/**
 * Returns true for TMDB v3 API and TMDB image CDN hosts, which MUST remain
 * direct HTTPS requests on both Web and Android APK.
 */
function isTmdbDirectUrl(targetUrl        )          {
  try {
    const host = new URL(targetUrl).hostname.toLowerCase();
    return (
      host === "api.themoviedb.org" ||
      host.endsWith(".themoviedb.org") ||
      host === "image.tmdb.org" ||
      host.endsWith(".tmdb.org")
    );
  } catch {
    return false;
  }
}

function getOriginSafe(targetUrl        )         {
  try {
    return new URL(targetUrl).origin;
  } catch {
    return "";
  }
}

function isCloudflareChallengeHtml(text        )          {
  if (!text) return false;
  return text.includes("<title>Just a moment") || text.includes("cf-browser-verification");
}

/**
 * Fetches text/HTML/JSON using CapacitorHttp on Native APK or POST /api/fetch on Vercel Web.
 * Direct HTTPS is enforced automatically for TMDB URLs.
 */
async function networkFetchText(
  targetUrl        ,
  options                      = {}
)                              {
  const cleanUrl = String(targetUrl || "").trim();
  if (!cleanUrl || !/^https?:\/\//i.test(cleanUrl)) {
    return { ok: false, status: 0, text: "", finalUrl: cleanUrl, contentType: "" };
  }

  const timeoutMs = Math.max(1500, Math.min(15000, Number(options.timeoutMs || 6500)));

  // 1. TMDB Guard: ALWAYS execute direct HTTPS fetch on BOTH Web & APK (never route through /api/fetch)
  if (isTmdbDirectUrl(cleanUrl)) {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs);
    try {
      const resp = await fetch(cleanUrl, {
        method: "GET",
        headers: options.headers ? { ...options.headers } : undefined,
        referrerPolicy: "no-referrer",
        signal: controller.signal,
      });
      const text = await resp.text();
      return {
        ok: resp.ok,
        status: resp.status,
        text,
        finalUrl: resp.url || cleanUrl,
        contentType: resp.headers.get("content-type") || "",
      };
    } catch {
      return { ok: false, status: 0, text: "", finalUrl: cleanUrl, contentType: "" };
    } finally {
      clearTimeout(timer);
    }
  }

  const referer = options.referer || options.headers?.Referer || options.headers?.referer || "";
  const origin =
    options.origin ||
    options.headers?.Origin ||
    options.headers?.origin ||
    (referer ? getOriginSafe(referer) : "");

  const mergedHeaders                         = {
    "User-Agent": DESKTOP_USER_AGENT,
    Accept: "text/html,application/xhtml+xml,application/xml;q=0.9,application/json,*/*;q=0.8",
    "Accept-Language": "en-US,en;q=0.9",
    ...(options.headers || {}),
  };
  if (referer) mergedHeaders.Referer = referer;
  if (origin) mergedHeaders.Origin = origin;

  // 2. Native APK Mode: Use CapacitorHttp.get() directly on the device
  if (isNativeApp()) {
    const capHttp = typeof window !== "undefined" ? window.Capacitor?.Plugins?.CapacitorHttp : undefined;
    if (capHttp && typeof capHttp.get === "function") {
      try {
        const res = await capHttp.get({
          url: cleanUrl,
          headers: mergedHeaders,
          connectTimeout: timeoutMs,
          readTimeout: timeoutMs,
          responseType: "text",
        });
        const rawData = res?.data;
        const text =
          typeof rawData === "string"
            ? rawData
            : rawData !== null && rawData !== undefined
            ? JSON.stringify(rawData)
            : "";
        const status = Number(res?.status || 0);
        const ok = status >= 200 && status < 300 && !isCloudflareChallengeHtml(text);
        const contentType =
          res?.headers?.["content-type"] || res?.headers?.["Content-Type"] || "";
        return {
          ok,
          status: isCloudflareChallengeHtml(text) ? 403 : status,
          text: ok ? text : "",
          finalUrl: res?.url || cleanUrl,
          contentType,
        };
      } catch {
        return { ok: false, status: 0, text: "", finalUrl: cleanUrl, contentType: "" };
      }
    }

    // Native WebView fallback when CapacitorHttp plugin object is absent
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs);
    try {
      const resp = await fetch(cleanUrl, {
        method: "GET",
        signal: controller.signal,
      });
      const text = await resp.text();
      const blocked = isCloudflareChallengeHtml(text);
      return {
        ok: resp.ok && !blocked,
        status: blocked ? 403 : resp.status,
        text: resp.ok && !blocked ? text : "",
        finalUrl: resp.url || cleanUrl,
        contentType: resp.headers.get("content-type") || "",
      };
    } catch {
      return { ok: false, status: 0, text: "", finalUrl: cleanUrl, contentType: "" };
    } finally {
      clearTimeout(timer);
    }
  }

  // 3. Vercel Web Mode: Route through POST /api/fetch serverless proxy (fallback /api/proxy)
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs + 1500);
  const postPayload = JSON.stringify({
    url: cleanUrl,
    headers: mergedHeaders,
    timeoutMs,
  });
  try {
    let resp = await fetch("/api/fetch", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: postPayload,
      signal: controller.signal,
    });
    if (resp.status === 404 || resp.status === 405) {
      resp = await fetch("/api/proxy", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: postPayload,
        signal: controller.signal,
      });
    }
    const finalUrl = resp.headers.get("x-final-url") || cleanUrl;
    const upstreamStatus = Number(resp.headers.get("x-upstream-status") || resp.status || 0);
    const contentType = resp.headers.get("content-type") || "";
    if (!resp.ok) {
      return { ok: false, status: upstreamStatus || resp.status, text: "", finalUrl, contentType };
    }
    const text = await resp.text();
    if (isCloudflareChallengeHtml(text)) {
      return { ok: false, status: 403, text: "", finalUrl, contentType };
    }
    return {
      ok: true,
      status: upstreamStatus || resp.status,
      text,
      finalUrl,
      contentType,
    };
  } catch {
    return { ok: false, status: 0, text: "", finalUrl: cleanUrl, contentType: "" };
  } finally {
    clearTimeout(timer);
  }
}
async function networkFetchJson             (
  targetUrl        ,
  options                      = {}
)                                                                             {
  const res = await networkFetchText(targetUrl, {
    ...options,
    headers: {
      Accept: "application/json,text/plain,*/*",
      ...(options.headers || {}),
    },
  });
  if (!res.ok || !res.text) {
    return { ok: false, status: res.status, data: null, finalUrl: res.finalUrl };
  }
  try {
    return {
      ok: true,
      status: res.status,
      data: JSON.parse(res.text)     ,
      finalUrl: res.finalUrl,
    };
  } catch {
    return { ok: false, status: res.status, data: null, finalUrl: res.finalUrl };
  }
}

/**
 * Lightweight reachability check (HEAD with Range-GET fallback) for validating
 * direct media URLs before saving them to Custom Library.
 */
async function networkProbeUrl(
  targetUrl        ,
  options                      = {}
)                                                                                                  {
  const cleanUrl = String(targetUrl || "").trim();
  if (!cleanUrl || !/^https?:\/\//i.test(cleanUrl)) {
    return { ok: false, status: 0, contentType: "", finalUrl: cleanUrl, error: "Invalid URL" };
  }
  const timeoutMs = Math.max(1500, Math.min(8000, Number(options.timeoutMs || 5000)));
  const origin = options.origin || getOriginSafe(cleanUrl);
  const referer = options.referer || (origin ? `${origin}/` : "");
  const headers                         = {
    "User-Agent": DESKTOP_USER_AGENT,
    Accept: "*/*",
    ...(options.headers || {}),
  };
  if (referer) headers.Referer = referer;
  if (origin) headers.Origin = origin;

  if (isNativeApp()) {
    const capHttp = typeof window !== "undefined" ? window.Capacitor?.Plugins?.CapacitorHttp : undefined;
    if (capHttp && typeof capHttp.get === "function") {
      try {
        const res = await capHttp.get({
          url: cleanUrl,
          headers: { ...headers, Range: "bytes=0-63" },
          connectTimeout: timeoutMs,
          readTimeout: timeoutMs,
          responseType: "text",
        });
        const status = Number(res?.status || 0);
        const ok = status >= 200 && status < 400;
        const ct = res?.headers?.["content-type"] || res?.headers?.["Content-Type"] || "";
        return { ok, status, contentType: ct, finalUrl: res?.url || cleanUrl, error: ok ? undefined : `HTTP ${status}` };
      } catch (err) {
        return {
          ok: false,
          status: 0,
          contentType: "",
          finalUrl: cleanUrl,
          error: err instanceof Error ? err.message : "Host unreachable",
        };
      }
    }
  }

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs + 1000);
  try {
    const resp = await fetch("/api/fetch", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        url: cleanUrl,
        method: "HEAD",
        headOnly: true,
        headers,
        timeoutMs,
      }),
      signal: controller.signal,
    });
    const upstreamStatus = Number(resp.headers.get("x-upstream-status") || resp.status || 0);
    const finalUrl = resp.headers.get("x-final-url") || cleanUrl;
    const contentType = resp.headers.get("content-type") || "";
    const ok = resp.ok && upstreamStatus >= 200 && upstreamStatus < 400;
    let errorMsg                    ;
    if (!ok) {
      try {
        const body = await resp.json();
        errorMsg = body?.error || `HTTP ${upstreamStatus || resp.status}`;
      } catch {
        errorMsg = `HTTP ${upstreamStatus || resp.status}`;
      }
    }
    return { ok, status: upstreamStatus || resp.status, contentType, finalUrl, error: errorMsg };
  } catch (err) {
    return {
      ok: false,
      status: 0,
      contentType: "",
      finalUrl: cleanUrl,
      error: err instanceof Error ? err.message : "Host unreachable",
    };
  } finally {
    clearTimeout(timer);
  }
}



//# sourceURL=src/services/networkAdapter.ts
  window.RasagullaNetwork = Object.freeze({ isTmdbDirectUrl, networkFetchText, networkFetchJson, networkProbeUrl, DESKTOP_USER_AGENT });

  // --- src/services/universalExtractor.ts ---
// ============================================================================
// Rasagulla Universal 5-Stage Show & Stream Extractor (Dual-Target Frontend)
// Uses networkAdapter.ts (CapacitorHttp on Native APK, POST /api/fetch on Web)
// and Smart Bandwidth Saver (direct playback on Native & CORS-open Web streams,
// /api/stream proxy wrapping strictly on Web for Referer-protected streams).
// Zero Node.js imports & zero unsafe eval().
// ============================================================================
// imported: isNativeApp
// imported: DESKTOP_USER_AGENT, networkFetchText, networkProbeUrl
const EXTRACTION_WATCHDOG_MS = 10000;

                               
               
                
              
                 
                   
                     
                        
                              
                   
                                          
                  
                     
                     
                                   
                       
                          
                            
                                  
                              
                        
                          
                                                                       
 

                                   
             
                
                         
              
               
                       
                   
                        
                     
                                   
 

                                 
                      
                             
                                              
 

                                      
             
                
                          
                  
                       
                    
                  
                      
                          
                               
                             
                    
 

                                         
                          
                
                  
                
                       
                                   
                         
 

const KNOWN_EMBED_HOST_PATTERNS           = [
  /playallu\.xyz/i,
  /abyssplayer\.com|abysscdn\.com/i,
  /tamilgun\.space\/embed\//i,
  /earnvids\./i,
  /youtube\.com|youtu\.be|youtube-nocookie\.com/i,
  /luplaylu\.com/i,
  /lulustream\./i,
  /luluvdo\./i,
  /streamwish\./i,
  /swishsrv\./i,
  /hglink\.to/i,
  /filemoon\./i,
  /vidhide/i,
  /minochinos\.com/i,
  /filelions\./i,
  /morencius\.com/i,
  /dood(?:stream)?\.|d000d\.|ds2play\.|dood\./i,
  /voe\.sx|voeunblock/i,
  /streamtape\./i,
  /mixdrop\./i,
  /ok\.ru/i,
  /vk\.com|vkvideo\.ru/i,
  /dailymotion\.com|dai\.ly/i,
  /vimeo\.com/i,
  /vcdnlare\.com|streamlare\./i,
  /spirituallifewell\.com|namtamil\.com/i,
  /vibrantpulselab\.com/i,
];

// Source blog / aggregator portals & cloaked ?video_id= wrappers that MUST NEVER be rendered raw inside the player iframe
const SOURCE_WEBPAGE_PORTAL_PATTERNS           = [
  /arivumani\.net/i,
  /tamildhool\./i,
  /tamilsiragu\.com/i,
  /tamiltvserial\./i,
  /5movierulz\./i,
  /1tamilcrow\./i,
  /tamilgun\.(?:now|tv|org|com|net|in)/i,
  /tamilvip\./i,
  /tamildbox\./i,
  /tamilblasters\./i,
  /vtech-fu\.site/i,
  /tamils\.click\/watch/i,
  /wellhabitatlas\.com/i,
];
function isCloakedVideoWrapperUrl(url        )          {
  const s = String(url || "").trim();
  return /^https?:\/\//i.test(s) && /[?&]video_id=[a-zA-Z0-9_-]{4,}/i.test(s);
}
function isSourceWebpagePortal(url        )          {
  const s = String(url || "");
  return SOURCE_WEBPAGE_PORTAL_PATTERNS.some((rx) => rx.test(s)) || isCloakedVideoWrapperUrl(s);
}
function isDedicatedVideoEmbedUrl(url        )          {
  const s = String(url || "").trim();
  if (!/^https?:\/\//i.test(s) || isSourceWebpagePortal(s)) return false;
  return (
    KNOWN_EMBED_HOST_PATTERNS.some((rx) => rx.test(s)) ||
    /\/(?:embed|play|player|e|v|videoplayer)\//i.test(s)
  );
}

// ONLY hosts whose CDN edges strictly reject direct browser fetches without Referer/Origin headers.
// CORS-open CDNs (dramiyos-cdn.com, acek-cdn.com, callistanise, minochinos, earnvids, filemoon, etc.)
// MUST stay direct on Web to eliminate Vercel serverless hops, cold starts, and 10s timeouts!
const REFERER_LOCKED_STREAM_PATTERNS =
  /(?:^|\/\/|\.)(?:b-cdn\.net|vimeocdn\.com|okcdn\.ru|ok\.ru|vibrantpulselab\.com|tnmr\.org|newcdn\.tamils\.click)(?:\/|$)/i;

const GENERIC_TITLES = new Set([
  "",
  "loading",
  "loading...",
  "untitled",
  "video",
  "watch",
  "embed",
  "player",
  "stream",
  "luplaylu",
  "lulustream",
  "streamwish",
  "filemoon",
  "vidhide",
  "doodstream",
  "voe",
  "streamtape",
  "mixdrop",
  "ok.ru",
  "vk",
  "dailymotion",
  "vimeo",
  "tamildhool",
  "tamil dhool",
  "1tamilcrow",
  "tamilcrow",
  "5movierulz",
  "movierulz",
  "home",
  "index",
  "404",
  "just a moment",
  "just a moment...",
  "attention required",
  "vijay tv",
  "zee tamil",
  "sun tv",
  "sony vizha",
  "colors tamil",
  "tamil tv",
  "tamil tv shows",
]);
function decodeHtmlEntities(str = "")         {
  return String(str)
    .replace(/&amp;|&#038;/gi, "&")
    .replace(/&quot;|&#8220;|&#8221;|&ldquo;|&rdquo;/gi, '"')
    .replace(/&#039;|&#39;|&apos;|&#8217;|&#8216;|&rsquo;|&lsquo;/gi, "'")
    .replace(/&lt;/gi, "<")
    .replace(/&gt;/gi, ">")
    .replace(/&#8211;|&ndash;/gi, "–")
    .replace(/&#8212;|&mdash;/gi, "—")
    .replace(/&nbsp;/gi, " ")
    .replace(/&#(\d+);/g, (_, n) => String.fromCharCode(parseInt(n, 10) || 32))
    .trim();
}
function getOriginSafe(targetUrl        )         {
  try {
    return new URL(targetUrl).origin;
  } catch {
    return "";
  }
}
function getHostLabel(targetUrl        )         {
  try {
    return new URL(targetUrl).hostname.replace(/^www\./i, "");
  } catch {
    return "Web";
  }
}
function isDirectMediaUrl(url        )          {
  return /\.(?:m3u8|mpd|mp4|webm|mkv)(?:$|[?#&])/i.test(String(url || "").trim());
}
function isIptvPlaylistUrl(url        )          {
  return /\.m3u8?(?:$|[?#&])/i.test(String(url || "").trim());
}
function isLivePlatformUrl(url        )          {
  const s = String(url || "");
  return (
    /youtube\.com\/(?:live\/|watch\?.*live|@[^/]+\/live)/i.test(s) ||
    /(?:twitch\.tv\/[a-zA-Z0-9_]+|kick\.com\/[a-zA-Z0-9_-]+)/i.test(s)
  );
}
function isKnownEmbedHost(url        )          {
  return KNOWN_EMBED_HOST_PATTERNS.some((rx) => rx.test(String(url || "")));
}

function makeHashId(str        )         {
  let hash = 0;
  for (let i = 0; i < str.length; i++) {
    hash = ((hash << 5) - hash + str.charCodeAt(i)) | 0;
  }
  return Math.abs(hash).toString(36);
}

function looksLikeHashOrId(text        )          {
  const clean = String(text || "").trim();
  if (!clean || clean.length <= 2) return true;
  if (/^[a-z0-9_-]{6,40}$/i.test(clean) && !clean.includes(" ")) {
    const hasDigit = /\d/.test(clean);
    const hasLetter = /[a-z]/i.test(clean);
    const looksUuid = /^[0-9a-f-]{16,}$/i.test(clean);
    if (looksUuid || (hasDigit && hasLetter && !/^[A-Z][a-z]+\d+$/.test(clean))) {
      return true;
    }
    if (
      !/[-_]/.test(clean) &&
      clean.length >= 9 &&
      !/[aeiou]{1,2}[bcdfghjklmnpqrstvwxyz]{1,2}[aeiou]/i.test(clean)
    ) {
      return true;
    }
  }
  return false;
}
function stripTitleSuffixes(raw        )         {
  return decodeHtmlEntities(String(raw || "").replace(/<[^>]+>/g, " "))
    .replace(/\s+/g, " ")
    .replace(
      /\s*[-|–—:]\s*(?:Watch\s+Online.*|Full\s+(?:Episode|Movie|Video).*|Luplaylu.*|LuluStream.*|StreamWish.*|FileMoon.*|VidHide.*|DoodStream.*|StreamTape.*|MixDrop.*|TamilDhool.*|1TamilCrow.*|5MovieRulz.*|OK\.RU.*|Dailymotion.*|Vimeo.*)$/i,
      ""
    )
    .replace(/^(?:Watch|Stream|Download|Embed)\s+/i, "")
    .replace(/\s*\b(?:Archives?|Category|Watch\s+Online|Full\s+Episodes?)\b.*$/i, "")
    .replace(/\s+/g, " ")
    .trim();
}
function isReadableTitle(candidate        )          {
  const clean = stripTitleSuffixes(candidate);
  if (!clean || clean.length < 3 || clean.length > 140) return false;
  const lower = clean.toLowerCase();
  if (GENERIC_TITLES.has(lower)) return false;
  if (/^loading\.{0,3}$/i.test(lower)) return false;
  if (/^(?:error|403|404|502|503|access denied|cloudflare)\b/i.test(lower)) return false;
  if (
    /(?:disable\s+console|devtools|adblock|enable\s+javascript|please\s+wait|checking\s+your\s+browser|browser\s+not\s+supported)/i.test(
      lower
    )
  ) {
    return false;
  }
  if (looksLikeHashOrId(clean)) return false;
  return true;
}
function deriveFallbackTitle(
  targetUrl        ,
  fallbackIndex = 1
)                                             {
  try {
    const u = new URL(targetUrl);
    const segments = u.pathname
      .split("/")
      .map((s) => decodeURIComponent(s).trim())
      .filter(
        (s) =>
          s &&
          !/^(?:e|v|d|f|embed|watch|video|videos|play|player|live|hls|page|\d+)$/i.test(s)
      );

    for (let i = segments.length - 1; i >= 0; i--) {
      const seg = segments[i].replace(/\.(?:html?|php|m3u8?|mpd|mp4|webm|mkv)$/i, "");
      if (!seg || looksLikeHashOrId(seg)) continue;
      const pretty = seg
        .replace(/[-_]+/g, " ")
        .replace(/\b\w/g, (c) => c.toUpperCase())
        .trim();
      if (isReadableTitle(pretty)) {
        return { title: pretty, needsUserTitle: false };
      }
    }
  } catch {
    // ignore malformed URL
  }
  return {
    title: `Custom Video ${fallbackIndex}`,
    needsUserTitle: true,
  };
}
function extractPageMetadata(
  html        ,
  targetUrl        ,
  unpackedText = "",
  fallbackIndex = 1
)                                                                   {
  const combined = `${html || ""}\n${unpackedText || ""}`;

  const ogTitle =
    (html.match(/<meta[^>]+property=["']og:title["'][^>]+content=["']([^"']+)["']/i) || [])[1] ||
    (html.match(/<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:title["']/i) || [])[1] ||
    (html.match(/<meta[^>]+name=["'](?:twitter:title|title)["'][^>]+content=["']([^"']+)["']/i) || [])[1] ||
    (html.match(/<meta[^>]+content=["']([^"']+)["'][^>]+name=["'](?:twitter:title|title)["']/i) || [])[1] ||
    "";

  const semanticH1 =
    (html.match(
      /<h1[^>]*class=["'][^"']*(?:page-title|entry-title|archive-title|td-page-title|jeg_cat_title|video-title|title)[^"']*["'][^>]*>([\s\S]*?)<\/h1>/i
    ) || [])[1] || "";

  const h1Candidates           = [];
  const h1Re = /<h1[^>]*>([\s\S]*?)<\/h1>/gi;
  let hm                        ;
  while ((hm = h1Re.exec(html || "")) !== null) {
    h1Candidates.push(hm[1]);
  }

  const titleTag = (html.match(/<title[^>]*>([\s\S]*?)<\/title>/i) || [])[1] || "";
  const metaDesc =
    (html.match(/<meta[^>]+name=["']description["'][^>]+content=["']([^"']+)["']/i) || [])[1] ||
    (html.match(/<meta[^>]+content=["']([^"']+)["'][^>]+name=["']description["']/i) || [])[1] ||
    "";
  const jsonLdName =
    (html.match(/"@type"\s*:\s*"VideoObject"[\s\S]{0,600}?"name"\s*:\s*"([^"]+)"/i) || [])[1] || "";

  const orderedCandidates = [ogTitle, semanticH1, ...h1Candidates, jsonLdName, titleTag, metaDesc];
  let title = "";
  let needsUserTitle = false;

  for (const cand of orderedCandidates) {
    const cleaned = stripTitleSuffixes(cand);
    if (isReadableTitle(cleaned)) {
      title = cleaned;
      break;
    }
  }

  if (!title) {
    const derived = deriveFallbackTitle(targetUrl, fallbackIndex);
    title = derived.title;
    needsUserTitle = derived.needsUserTitle;
  }

  const rawThumbCandidates = [
    (html.match(/<meta[^>]+property=["']og:image["'][^>]+content=["']([^"']+)["']/i) || [])[1],
    (html.match(/<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:image["']/i) || [])[1],
    (html.match(/<meta[^>]+name=["']twitter:image["'][^>]+content=["']([^"']+)["']/i) || [])[1],
    (combined.match(/\b(?:image|poster)\s*:\s*["'](https?:\/\/[^"']+\.(?:jpg|jpeg|png|webp)[^"']*)["']/i) || [])[1],
    (html.match(/<video[^>]+poster=["']([^"']+)["']/i) || [])[1],
  ];

  let thumbnailUrl = "";
  for (const rawImg of rawThumbCandidates) {
    if (!rawImg) continue;
    const cleanImg = decodeHtmlEntities(rawImg).replace(/\\\//g, "/").trim();
    if (!cleanImg || /^data:|blank\.gif|1x1|spacer|player-logo/i.test(cleanImg)) continue;
    try {
      thumbnailUrl = new URL(cleanImg, targetUrl).toString();
      break;
    } catch {
      // ignore invalid relative thumb
    }
  }

  return { title, needsUserTitle, thumbnailUrl };
}

/**
 * Pure-TypeScript Dean Edwards P.A.C.K.E.R. unpacker.
 * Safely decodes eval(function(p,a,c,k,e,d)...) payloads WITHOUT calling eval().
 */
function unpackAllPackerBlocks(html = "")         {
  if (!html || !html.includes("function(p,a,c,k,e,")) return "";
  const alphabet = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
  const encodeBase = (num        , radix        )         => {
    if (num === 0) return "0";
    let n = num;
    let out = "";
    while (n > 0) {
      out = alphabet[n % radix] + out;
      n = Math.floor(n / radix);
    }
    return out;
  };

  const blocks           = [];
  const packerRe =
    /eval\(function\(p,a,c,k,e,[dr]\)\{[\s\S]*?\}\('((?:\\'|[^'])*)'\s*,\s*(\d+)\s*,\s*(\d+)\s*,\s*'((?:\\'|[^'])*)'\.split\('\|'\)/g;
  let match                        ;
  while ((match = packerRe.exec(html)) !== null) {
    const payload = match[1].replace(/\\'/g, "'").replace(/\\\\/g, "\\");
    const radix = parseInt(match[2], 10);
    const count = parseInt(match[3], 10);
    const symtab = match[4].split("|");
    if (!radix || radix < 2 || radix > 62 || !count) continue;

    const dict                         = Object.create(null);
    for (let i = 0; i < count; i++) {
      const key = encodeBase(i, radix);
      dict[key] = i < symtab.length && symtab[i] ? symtab[i] : key;
    }

    const unpacked = payload.replace(/\b\w+\b/g, (token) =>
      Object.prototype.hasOwnProperty.call(dict, token) ? dict[token] : token
    );
    blocks.push(unpacked);
  }
  return blocks.join("\n");
}

function decodeBase64BrowserSafe(b64        )         {
  try {
    const clean = String(b64 || "").replace(/[^A-Za-z0-9+/=]/g, "");
    if (clean.length < 12) return "";
    if (typeof atob === "function") {
      return atob(clean);
    }
    return "";
  } catch {
    return "";
  }
}
function extractStreamUrlsFromText(
  text        ,
  baseUrl        
)                                                                                          {
  if (!text) return [];
  const normalized = String(text)
    .replace(/\\\//g, "/")
    .replace(/\\u0026/gi, "&")
    .replace(/&amp;/gi, "&");

  const candidates                                                                                          = [];
  const seen = new Set        ();

  const pushUrl = (raw        , qualityHint = "HD", kindHint = "") => {
    if (!raw) return;
    let clean = String(raw)
      .replace(/[\r\n\t]+/g, "")
      .trim()
      .replace(/^["']|["']$/g, "")
      .replace(/[,;)\]]+$/, "");
    if (clean.startsWith("//")) clean = `https:${clean}`;
    if (!/^https?:\/\//i.test(clean)) {
      try {
        clean = new URL(clean, baseUrl).toString();
      } catch {
        return;
      }
    }
    const lower = clean.toLowerCase();
    if (
      /\.(?:jpg|jpeg|png|webp|gif|svg|css|js|srt|vtt|woff2?|ico)(?:$|[?#])/i.test(lower) ||
      /thumb|preview|sprite|poster|logo|doubleclick|googlesyndication/i.test(lower)
    ) {
      return;
    }
    if (!/\.(?:m3u8|mpd|mp4|webm|mkv)(?:$|[?#&])|\/hls\d*\/|playlist\.m3u8|master\.m3u8|urlset/i.test(lower)) {
      return;
    }
    if (seen.has(clean)) return;
    seen.add(clean);
    const isDash = /\.mpd(?:$|[?#&])/i.test(lower);
    const isHls = !isDash && (/\.m3u8(?:$|[?#&])|\/hls\d*\/|master\.m3u8|playlist\.m3u8/i.test(lower));
    candidates.push({
      url: clean,
      type: isDash ? "dash" : isHls ? "hls" : "mp4",
      quality: qualityHint || (isHls ? "1080p HD" : "HD"),
      kindHint,
    });
  };

  const configFieldRe =
    /(?:file|src|source|hls|hlsUrl|hlsManifestUrl|streamUrl|videoUrl|mp4)\s*[:=]\s*["']((?:https?:)?\/\/[^"'\s<>]+)["']/gi;
  let m                        ;
  while ((m = configFieldRe.exec(normalized)) !== null) {
    pushUrl(m[1], "1080p HD", "player-config");
  }

  const tagSrcRe = /<(?:source|video)[^>]+src=["']((?:https?:)?\/\/[^"'\s<>]+)["']/gi;
  while ((m = tagSrcRe.exec(normalized)) !== null) {
    pushUrl(m[1], "1080p HD", "video-tag");
  }

  const atobRe = /atob\(\s*["']([A-Za-z0-9+/=]{16,})["']\s*\)/gi;
  while ((m = atobRe.exec(normalized)) !== null) {
    const decoded = decodeBase64BrowserSafe(m[1]);
    if (decoded && /^https?:\/\//i.test(decoded)) {
      pushUrl(decoded, "1080p HD", "atob-decoded");
    }
  }

  const ogVideoRe =
    /<meta[^>]+property=["']og:video(?::url|:secure_url)?["'][^>]+content=["']([^"']+)["']/gi;
  while ((m = ogVideoRe.exec(normalized)) !== null) {
    pushUrl(m[1], "1080p HD", "og-video");
  }

  const jsonLdRe = /"(?:contentUrl|streamUrl)"\s*:\s*"(https?:\/\/[^"]+)"/gi;
  while ((m = jsonLdRe.exec(normalized)) !== null) {
    pushUrl(m[1], "1080p HD", "json-ld");
  }

  const rawMediaRe = /https?:\/\/[^\s"'<>\\]+\.(?:m3u8|mpd|mp4|webm|mkv)(?:\?[^\s"'<>\\]*)?/gi;
  while ((m = rawMediaRe.exec(normalized)) !== null) {
    pushUrl(m[0], "1080p HD", "regex-scan");
  }

  const extensionlessHlsRe = /https?:\/\/[^\s"'<>\\]+\/hls\/[a-zA-Z0-9_=\-!+/]{8,}[^\s"'<>\\]*/gi;
  while ((m = extensionlessHlsRe.exec(normalized)) !== null) {
    pushUrl(m[0], "1080p HD", "hls-path");
  }

  candidates.sort((a, b) => {
    const score = (c                               ) => {
      const lower = c.url.toLowerCase();
      let s = c.type === "hls" ? 300 : c.type === "dash" ? 200 : 100;
      if (/vcdnx\.com/i.test(lower)) s += 80;
      if (/dramiyos-cdn\.com/i.test(lower)) s -= 60;
      if (/master\.m3u8|playlist\.m3u8/i.test(lower)) s += 50;
      if (/1080p?|fhd|hd/i.test(lower)) s += 20;
      if (/240p|360p|480p|low|index-v1-a1|chunklist/i.test(lower)) s -= 40;
      return s;
    };
    return score(b) - score(a);
  });

  return candidates;
}

/**
 * Wraps a stream URL in the Vercel /api/stream proxy URL for Web playback.
 * By default (`proxySegments = false`), ONLY the .m3u8 manifest is proxied while standard
 * .ts/.m4s segments load directly from the CDN to avoid serverless cold starts and 10s timeouts.
 */
function wrapWebStreamProxyUrl(
  rawUrl        ,
  referer = "",
  origin = "",
  proxySegments = false
)         {
  const params = new URLSearchParams({ url: rawUrl });
  if (referer) params.set("referer", referer);
  const effectiveOrigin = origin || (referer ? getOriginSafe(referer) : "");
  if (effectiveOrigin) params.set("origin", effectiveOrigin);
  if (proxySegments) params.set("proxySegments", "1");
  return `/api/stream?${params.toString()}`;
}

/**
 * Smart Bandwidth Saver Source Builder:
 * - On Native APK (isNativeApp()): NEVER uses /api/stream; passes direct stream URL
 *   and custom Referer/Origin headers directly to the player.
 * - On Web (isWebApp()): Streams directly from the resolved video CDN by default.
 *   Only wraps strictly Referer-locked CDNs (e.g. b-cdn, vimeocdn, okcdn) in manifest-only
 *   /api/stream, while keeping `proxiedUrl` (manifest-only) and `fullProxyUrl` (segment proxy)
 *   ready for automatic CORS/403 failover.
 */
function buildSourceObject(opts   
               
              
                                           
                      
                      
                   
                  
                   
                                    
                        
                           
                             
 )               {
  const {
    name,
    url,
    type = "hls",
    resolution = "1080p",
    hostPortal = "Direct CDN",
    referer = "",
    origin = "",
    isLive = false,
    playerRole = "primary",
    playerEngine = "Direct HD",
    extractionStage = "stage-1-direct",
    partNumber = null,
  } = opts;

  const isEmbed = type === "iframe";
  const nativeMode = isNativeApp();
  const reqOrigin = origin || (referer ? getOriginSafe(referer) : "");

  // Native APK NEVER touches /api/stream
  if (nativeMode || isEmbed) {
    return {
      name,
      label: name,
      url,
      rawUrl: url,
      proxyUrl: "",
      proxiedUrl: "",
      fullProxyUrl: "",
      isProxiedByDefault: false,
      isEmbed,
      type,
      isLive: Boolean(isLive),
      resolution,
      hostPortal,
      playerRole,
      playerEngine,
      extractionStage,
      partNumber,
      headers: {
        "User-Agent": DESKTOP_USER_AGENT,
        ...(referer ? { Referer: referer } : {}),
        ...(reqOrigin ? { Origin: reqOrigin } : {}),
      },
      isVerifiedPlayable: true,
      isAdStripped: true,
      transportMode: isEmbed ? "embed" : "direct",
    };
  }

  // Vercel Web Mode: Stream DIRECT from video CDN unless the actual video CDN host
  // strictly enforces Referer/Origin checks (never check embed-page referer alone).
  const requiresImmediateWebProxy = REFERER_LOCKED_STREAM_PATTERNS.test(url);
  const manifestProxyUrl = wrapWebStreamProxyUrl(url, referer, reqOrigin, false);
  const fullProxyUrl = wrapWebStreamProxyUrl(url, referer, reqOrigin, true);
  const primaryPlayUrl = requiresImmediateWebProxy ? manifestProxyUrl : url;

  return {
    name,
    label: name,
    url: primaryPlayUrl,
    rawUrl: url,
    proxyUrl: manifestProxyUrl,
    proxiedUrl: manifestProxyUrl,
    fullProxyUrl,
    isProxiedByDefault: requiresImmediateWebProxy,
    isEmbed: false,
    type,
    isLive: Boolean(isLive),
    resolution,
    hostPortal,
    playerRole,
    playerEngine,
    extractionStage,
    partNumber,
    headers: {
      "User-Agent": DESKTOP_USER_AGENT,
      ...(referer ? { Referer: referer } : {}),
      ...(reqOrigin ? { Origin: reqOrigin } : {}),
    },
    isVerifiedPlayable: true,
    isAdStripped: true,
    transportMode: requiresImmediateWebProxy ? "manifest-proxy" : "direct",
  };
}
function parseM3uPlaylist(
  text        ,
  sourceUrl        
)                                                                               {
  const content = String(text || "").trim();
  if (!content.startsWith("#EXTM3U")) {
    return { isIptvPack: false, isLiveStream: false, channels: [] };
  }

  if (content.includes("#EXT-X-STREAM-INF")) {
    const looksLive = /live|channel|tv|24\/?7/i.test(sourceUrl);
    return { isIptvPack: false, isLiveStream: looksLive, channels: [] };
  }

  if (content.includes("#EXT-X-TARGETDURATION")) {
    const hasEndList = content.includes("#EXT-X-ENDLIST");
    const isVodType = /#EXT-X-PLAYLIST-TYPE\s*:\s*VOD/i.test(content);
    return { isIptvPack: false, isLiveStream: !hasEndList && !isVodType, channels: [] };
  }

  const lines = content.split(/\r?\n/);
  const channels                     = [];
  let pendingMeta                                                                = null;

  for (const rawLine of lines) {
    const line = rawLine.trim();
    if (!line) continue;
    if (line.startsWith("#EXTINF:")) {
      const logo = (line.match(/tvg-logo=["']([^"']+)["']/i) || [])[1] || "";
      const group = (line.match(/group-title=["']([^"']+)["']/i) || [])[1] || "Live TV";
      const commaIdx = line.lastIndexOf(",");
      const name = commaIdx >= 0 ? line.slice(commaIdx + 1).trim() : "";
      pendingMeta = {
        title: name || `Live Channel ${channels.length + 1}`,
        thumbnailUrl: logo,
        group,
      };
    } else if (!line.startsWith("#") && /^https?:\/\//i.test(line)) {
      const meta = pendingMeta || {
        title: `Live Channel ${channels.length + 1}`,
        thumbnailUrl: "",
        group: "Live TV",
      };
      channels.push({
        id: `iptv_${makeHashId(line)}`,
        title: meta.title,
        episodePageUrl: line,
        url: line,
        date: "LIVE",
        thumbnailUrl: meta.thumbnailUrl,
        showName: meta.group,
        isLiveStream: true,
        directUrl: line,
      });
      pendingMeta = null;
    }
  }

  return {
    isIptvPack: channels.length >= 2,
    isLiveStream: channels.length > 0,
    channels,
  };
}

async function resolveKnownEmbedHost(
  embedUrl        ,
  parentReferer = "",
  deadlineMs = Date.now() + EXTRACTION_WATCHDOG_MS
)           
                          
                
                       
                  
                
                  
                     
   {
  const remaining = Math.max(1500, deadlineMs - Date.now());
  const hostOrigin = getOriginSafe(embedUrl);
  const hostReferer = parentReferer || (hostOrigin ? `${hostOrigin}/` : embedUrl);
  const hostLabel = getHostLabel(embedUrl);
  const sources                 = [];

  // YouTube VOD & Embed normalization
  if (/youtube\.com|youtu\.be|youtube-nocookie\.com/i.test(embedUrl)) {
    const ytMatch = embedUrl.match(
      /(?:youtube\.com\/(?:watch\?(?:.*&)?v=|embed\/|shorts\/|live\/)|youtu\.be\/|youtube-nocookie\.com\/embed\/)([a-zA-Z0-9_-]{11})/i
    );
    if (ytMatch && ytMatch[1]) {
      const ytId = ytMatch[1];
      const isLiveYt = /\/live(?:$|[/?#])|[?&]live=/i.test(embedUrl);
      sources.push(
        buildSourceObject({
          name: isLiveYt ? "YouTube • Live HD" : "YouTube • 1080p HD",
          url: `https://www.youtube.com/embed/${ytId}?autoplay=1&rel=0&playsinline=1`,
          type: "iframe",
          hostPortal: "YouTube",
          isLive: isLiveYt,
          playerRole: "primary",
          playerEngine: "YouTube Embed",
          extractionStage: "stage-2-embed-host",
        })
      );
      return {
        sources,
        title: "",
        thumbnailUrl: `https://i.ytimg.com/vi/${ytId}/hqdefault.jpg`,
        isLive: isLiveYt,
        stage: "stage-2-embed-host",
        httpOk: true,
        httpStatus: 200,
      };
    }
  }

  // Dailymotion fast metadata API
  if (/dailymotion\.com|dai\.ly/i.test(embedUrl)) {
    const dmMatch = embedUrl.match(/(?:\/video\/|\/embed\/video\/|dai\.ly\/)([a-zA-Z0-9]+)/i);
    if (dmMatch) {
      const metaRes = await networkFetchText(
        `https://www.dailymotion.com/player/metadata/video/${dmMatch[1]}`,
        {
          referer: "https://www.dailymotion.com/",
          origin: "https://www.dailymotion.com",
          timeoutMs: Math.min(3500, remaining),
        }
      );
      if (metaRes.ok && metaRes.text) {
        try {
          const data = JSON.parse(metaRes.text);
          const autoUrl = data?.qualities?.auto?.[0]?.url;
          if (autoUrl) {
            sources.push(
              buildSourceObject({
                name: "Dailymotion • 1080p HD",
                url: autoUrl,
                type: "hls",
                hostPortal: "Dailymotion",
                referer: "https://www.dailymotion.com/",
                origin: "https://www.dailymotion.com",
                extractionStage: "stage-2-embed-host",
              })
            );
            return {
              sources,
              title: isReadableTitle(data?.title) ? stripTitleSuffixes(data.title) : "",
              thumbnailUrl: data?.posters?.["720"] || data?.posters?.["480"] || "",
              isLive: Boolean(data?.mode === "live"),
              stage: "stage-2-embed-host",
              httpOk: true,
              httpStatus: 200,
            };
          }
        } catch {
          // fall through
        }
      }
    }
  }

  // NamTamil / SpiritualLifeWell JSON playback resolver
  if (/spirituallifewell\.com|namtamil\.com/i.test(embedUrl)) {
    const vm = embedUrl.match(/\/videos\/([a-zA-Z0-9-]+)/i);
    if (vm && hostOrigin) {
      const apiRes = await networkFetchText(
        `${hostOrigin}/api/playback/resolve?contentType=video&videoId=${vm[1]}`,
        {
          referer: hostReferer,
          origin: hostOrigin,
          timeoutMs: Math.min(3500, remaining),
        }
      );
      if (apiRes.ok && apiRes.text) {
        try {
          const data = JSON.parse(apiRes.text);
          const urls           = [
            data?.sourceUrl,
            ...(Array.isArray(data?.playbackOptions)
              ? data.playbackOptions.map((o                        ) => o?.sourceUrl)
              : []),
          ].filter((u)              => Boolean(u && isDirectMediaUrl(u)));
          Array.from(new Set(urls)).forEach((u, idx) => {
            sources.push(
              buildSourceObject({
                name: idx === 0 ? "Studio Direct • 1080p HD" : `Studio Mirror ${idx + 1}`,
                url: u,
                type: /\.mpd/i.test(u) ? "dash" : /\.m3u8/i.test(u) ? "hls" : "mp4",
                hostPortal: hostLabel,
                referer: `${hostOrigin}/`,
                origin: hostOrigin,
                playerRole: idx === 0 ? "primary" : "backup",
                extractionStage: "stage-2-embed-host",
              })
            );
          });
          if (sources.length > 0) {
            return {
              sources,
              title: "",
              thumbnailUrl: "",
              isLive: false,
              stage: "stage-2-embed-host",
              httpOk: true,
              httpStatus: 200,
            };
          }
        } catch {
          // fall through
        }
      }
    }
  }

  // Fetch embed HTML via networkAdapter (CapacitorHttp on APK, POST /api/fetch on Web).
  // For Vimeo embeds from TamilDhool cloaked wrappers (e.g. wellhabitatlas.com), pass the wrapper Referer first!
  const fetchReferer = /vimeo\.com/i.test(embedUrl)
    ? parentReferer || "https://wellhabitatlas.com/"
    : hostOrigin
    ? `${hostOrigin}/`
    : hostReferer;
  const fetchOrigin = /vimeo\.com/i.test(embedUrl)
    ? getOriginSafe(fetchReferer) || hostOrigin
    : hostOrigin;

  let fetched = await networkFetchText(embedUrl, {
    referer: fetchReferer,
    origin: fetchOrigin,
    timeoutMs: Math.min(5500, remaining),
  });
  if (!fetched.ok && /vimeo\.com/i.test(embedUrl) && fetchReferer !== "https://www.tamildhool.tech/") {
    fetched = await networkFetchText(embedUrl, {
      referer: "https://www.tamildhool.tech/",
      origin: "https://www.tamildhool.tech",
      timeoutMs: Math.min(3500, remaining),
    });
  }
  const html = fetched.ok ? fetched.text : "";
  const finalOrigin = getOriginSafe(fetched.finalUrl || embedUrl) || hostOrigin;
  const finalReferer = finalOrigin ? `${finalOrigin}/` : embedUrl;

  if (!html) {
    // Domain-locked Vimeo players often return 401/403 to server-side scrapers while playing HD cleanly in an iframe
    if (/vimeo\.com/i.test(embedUrl)) {
      const vidMatch = embedUrl.match(/vimeo\.com\/(?:video\/)?(\d{6,14})/i);
      const hashMatch = embedUrl.match(/[?&]h=([a-zA-Z0-9]+)/i);
      const hashPart = hashMatch && hashMatch[1] ? `h=${hashMatch[1]}&` : "";
      const cleanEmbed = vidMatch
        ? `https://player.vimeo.com/video/${vidMatch[1]}?${hashPart}autoplay=1&dnt=1`
        : embedUrl;
      sources.push(
        buildSourceObject({
          name: "Vimeo • HD Player",
          url: cleanEmbed,
          type: "iframe",
          resolution: "1080p",
          hostPortal: "Vimeo HD",
          referer: parentReferer || "https://wellhabitatlas.com/",
          origin: getOriginSafe(parentReferer || "https://wellhabitatlas.com/"),
          playerRole: "primary",
          playerEngine: "Vimeo Embed",
          extractionStage: "stage-2-vimeo-wrapper",
        })
      );
      return {
        sources,
        title: "",
        thumbnailUrl: "",
        isLive: false,
        stage: "stage-2-vimeo-wrapper",
        httpOk: true,
        httpStatus: fetched.status || 200,
      };
    }
    return {
      sources: [],
      title: "",
      thumbnailUrl: "",
      isLive: false,
      stage: "stage-5-iframe-fallback",
      httpOk: false,
      httpStatus: fetched.status || 0,
    };
  }

  // Vimeo avc_url HLS + progressive MP4 extraction
  if (/vimeo\.com/i.test(embedUrl)) {
    const avcRe = /"avc_url"\s*:\s*"(https:\/\/[^"]+playlist\.m3u8[^"]*)"/g;
    let m                        ;
    const vimeoUrls           = [];
    while ((m = avcRe.exec(html)) !== null) {
      const clean = m[1].replace(/\\u0026/g, "&").replace(/\\\//g, "/").replace("sf=fmp4", "sf=ts");
      if (!vimeoUrls.includes(clean)) vimeoUrls.push(clean);
    }
    const preferred = vimeoUrls.filter((u) => !/skyfire\.vimeocdn\.com/i.test(u));
    const list = preferred.length > 0 ? preferred : vimeoUrls;
    list.slice(0, 3).forEach((u, idx) => {
      sources.push(
        buildSourceObject({
          name: idx === 0 ? "TamilDhool Vimeo • 1080p HD" : `Vimeo Mirror ${idx + 1}`,
          url: u,
          type: "hls",
          hostPortal: "Vimeo CDN",
          referer: "https://player.vimeo.com/",
          origin: "https://player.vimeo.com",
          playerRole: idx === 0 ? "primary" : "backup",
          extractionStage: "stage-2-embed-host",
        })
      );
    });
  }

  // OK.ru hlsManifestUrl extraction
  if (/ok\.ru/i.test(embedUrl)) {
    const unescaped = decodeHtmlEntities(html)
      .replace(/\\u0026/g, "&")
      .replace(/\\\//g, "/")
      .replace(/\\\\/g, "\\");
    const hlsMatch = unescaped.match(/hlsManifestUrl\\?"?\s*:\s*\\?"?(https?:\/\/[^"'\s\\]+)/i);
    if (hlsMatch && hlsMatch[1]) {
      sources.push(
        buildSourceObject({
          name: "OK.ru • 1080p Direct HLS",
          url: hlsMatch[1],
          type: "hls",
          hostPortal: "OK.ru",
          referer: "https://ok.ru/",
          origin: "https://ok.ru",
          extractionStage: "stage-2-embed-host",
        })
      );
    }
  }

  // Pure-TS Dean Edwards P.A.C.K.E.R. unpacker (luplaylu.com, lulustream, streamwish, filemoon, vidhide, etc.)
  const unpacked = unpackAllPackerBlocks(html);
  const extractedUrls = [
    ...extractStreamUrlsFromText(unpacked, fetched.finalUrl || embedUrl),
    ...extractStreamUrlsFromText(html, fetched.finalUrl || embedUrl),
  ];

  // Streamtape token assembly fallback
  if (/streamtape\./i.test(embedUrl) && extractedUrls.length === 0) {
    const stMatch = html.match(/['"](\/\/streamtape\.[^'"]+\/get_video\?[^'"]+)['"]/i);
    if (stMatch) {
      extractedUrls.push({ url: `https:${stMatch[1]}`, type: "mp4", quality: "HD", kindHint: "streamtape" });
    }
  }

  const seen = new Set(sources.map((s) => s.rawUrl));
  extractedUrls.forEach((item, idx) => {
    if (seen.has(item.url)) return;
    seen.add(item.url);
    sources.push(
      buildSourceObject({
        name: idx === 0 && sources.length === 0 ? `${hostLabel} • Direct HD` : `${hostLabel} Mirror ${idx + 1}`,
        url: item.url,
        type: item.type,
        resolution: item.quality || "1080p",
        hostPortal: hostLabel,
        referer: finalReferer,
        origin: finalOrigin,
        playerRole: sources.length === 0 ? "primary" : "backup",
        playerEngine: unpacked ? "JW / Unpacked HD" : "Direct HD",
        extractionStage: "stage-2-embed-host",
      })
    );
  });

  const meta = extractPageMetadata(html, embedUrl, unpacked);
  return {
    sources,
    title: meta.needsUserTitle ? "" : meta.title,
    thumbnailUrl: meta.thumbnailUrl,
    isLive: false,
    stage: sources.length > 0 ? "stage-2-embed-host" : "stage-5-iframe-fallback",
    httpOk: Boolean(fetched.ok),
    httpStatus: fetched.status || 200,
  };
}

/**
 * Full 5-Stage Universal Stream Resolver (Web + Native Capacitor APK).
 */
async function resolveUniversalStreams(
  targetUrl        ,
  options   
                   
                     
                        
                          
    = {}
)                                  {
  const cleanUrl = String(targetUrl || "").trim();
  const depth = Number(options.depth || 0);
  const deadlineMs = Number(options.deadlineMs || Date.now() + EXTRACTION_WATCHDOG_MS);
  const visited = options.visited || new Set        ();

  if (!cleanUrl || !/^https?:\/\//i.test(cleanUrl) || visited.has(cleanUrl)) {
    return { sources: [], stage: "failed", isLive: false, title: "", thumbnailUrl: "", iptvChannels: [] };
  }
  visited.add(cleanUrl);

  // STAGE 1: Direct Media & Live Streams (.m3u8, .mpd, .mp4, .webm, .mkv, .m3u)
  if (isDirectMediaUrl(cleanUrl) || /\.m3u(?:$|[?#])/i.test(cleanUrl)) {
    let isLive = /live\d*channel|watch-live/i.test(cleanUrl);
    let iptvChannels                     = [];

    if (isIptvPlaylistUrl(cleanUrl)) {
      const playlistRes = await networkFetchText(cleanUrl, {
        referer: `${getOriginSafe(cleanUrl)}/`,
        timeoutMs: 3200,
      });
      if (playlistRes.ok && playlistRes.text) {
        const parsed = parseM3uPlaylist(playlistRes.text, cleanUrl);
        if (parsed.isIptvPack) {
          iptvChannels = parsed.channels;
          const first = parsed.channels[0];
          return {
            sources: first
              ? [
                  buildSourceObject({
                    name: `${first.title} • Live`,
                    url: first.url,
                    type: /\.mpd/i.test(first.url) ? "dash" : "hls",
                    hostPortal: "IPTV Playlist",
                    isLive: true,
                    extractionStage: "stage-4-iptv-live",
                  }),
                ]
              : [],
            stage: "stage-4-iptv-live",
            isLive: true,
            title: "Live Channels Pack",
            thumbnailUrl: first?.thumbnailUrl || "",
            iptvChannels,
          };
        }
        if (parsed.isLiveStream) isLive = true;
      }
    }

    const type                         = /\.mpd(?:$|[?#&])/i.test(cleanUrl)
      ? "dash"
      : /\.m3u8?(?:$|[?#&])/i.test(cleanUrl)
      ? "hls"
      : "mp4";

    return {
      sources: [
        buildSourceObject({
          name: isLive ? "Live Stream • 1080p HD" : "Direct HD Stream",
          url: cleanUrl,
          type,
          hostPortal: isLive ? "Live CDN" : "Direct Media",
          isLive,
          extractionStage: isLive ? "stage-4-live-direct" : "stage-1-direct",
        }),
      ],
      stage: isLive ? "stage-4-live-direct" : "stage-1-direct",
      isLive,
      title: "",
      thumbnailUrl: "",
      iptvChannels,
    };
  }

  // STAGE 4: Platform Live URLs (YouTube Live / Twitch / Kick)
  if (isLivePlatformUrl(cleanUrl)) {
    let embedUrl = cleanUrl;
    const ytMatch = cleanUrl.match(/(?:youtube\.com\/(?:watch\?v=|live\/)|youtu\.be\/)([a-zA-Z0-9_-]{11})/i);
    if (ytMatch) {
      embedUrl = `https://www.youtube.com/embed/${ytMatch[1]}?autoplay=1&rel=0`;
    } else if (/twitch\.tv\/([a-zA-Z0-9_]+)/i.test(cleanUrl)) {
      const ch = (cleanUrl.match(/twitch\.tv\/([a-zA-Z0-9_]+)/i) || [])[1] || "";
      const parentHost =
        typeof window !== "undefined" && window.location?.hostname
          ? window.location.hostname
          : "localhost";
      embedUrl = `https://player.twitch.tv/?channel=${encodeURIComponent(ch)}&parent=${encodeURIComponent(parentHost)}`;
    }
    return {
      sources: [
        buildSourceObject({
          name: `${getHostLabel(cleanUrl)} • Live Embed`,
          url: embedUrl,
          type: "iframe",
          hostPortal: getHostLabel(cleanUrl),
          isLive: true,
          extractionStage: "stage-4-live-platform",
        }),
      ],
      stage: "stage-4-live-platform",
      isLive: true,
      title: "",
      thumbnailUrl: "",
      iptvChannels: [],
    };
  }

  // STAGE 2: Known Embed Hosts (playallu.xyz, abyssplayer.com, YouTube VOD, luplaylu.com, lulustream, etc.)
  if (isKnownEmbedHost(cleanUrl)) {
    const res = await resolveKnownEmbedHost(cleanUrl, options.referer || "", deadlineMs);
    const sources = [...res.sources];
    const isYouTube = /youtube\.com|youtu\.be|youtube-nocookie\.com/i.test(cleanUrl);
    if (!isYouTube) {
      sources.push(
        buildSourceObject({
          name:
            res.sources.length === 0 && res.httpOk
              ? `${getHostLabel(cleanUrl)} • HD Player`
              : `${getHostLabel(cleanUrl)} • Embed Fallback`,
          url: cleanUrl,
          type: "iframe",
          hostPortal: getHostLabel(cleanUrl),
          playerRole: res.sources.length === 0 && res.httpOk ? "primary" : "backup",
          playerEngine: "Web Embed",
          extractionStage: "stage-5-iframe-fallback",
        })
      );
    }
    return {
      sources,
      stage: res.sources.length > 0 ? "stage-2-embed-host" : "stage-5-iframe-fallback",
      isLive: Boolean(res.isLive),
      title: res.title,
      thumbnailUrl: res.thumbnailUrl,
      iptvChannels: [],
    };
  }

  // STAGE 3: Generic Webpage, Cloaked ?video_id= Wrapper & Show Episode Scraper
  // (TamilDhool, wellhabitatlas.com, TamilSiragu, 1TamilCrow, 5MovieRulz, blogs)
  const remaining = Math.max(1500, deadlineMs - Date.now());
  const pageOriginGuess = getOriginSafe(cleanUrl);
  const isWrapperLink = isCloakedVideoWrapperUrl(cleanUrl);
  // Cloaked blog wrappers (e.g. wellhabitatlas.com/?video_id=...) ONLY inject #svr-video-wrapper
  // when fetched with a TamilDhool Referer!
  const initialReferer = isWrapperLink
    ? options.referer || "https://www.tamildhool.tech/"
    : options.referer || (pageOriginGuess ? `${pageOriginGuess}/` : "");
  const initialOrigin = isWrapperLink
    ? getOriginSafe(initialReferer) || "https://www.tamildhool.tech"
    : pageOriginGuess;

  let fetched = await networkFetchText(cleanUrl, {
    referer: initialReferer,
    origin: initialOrigin,
    timeoutMs: Math.min(5500, remaining),
  });

  // TamilDhool .tech Cloudflare 403/503 datacenter fallback -> try tamildhool.online exact path,
  // then smart WP REST slug search on tamildhool.online & tamilsiragu.com (handles day-97 vs s10ep98 slugs).
  if (
    (!fetched.ok || /just a moment|cf-browser-verification/i.test(fetched.text || "")) &&
    /tamildhool\.(?:tech|online)/i.test(cleanUrl)
  ) {
    const onlineMirror = cleanUrl.replace(
      /https?:\/\/(?:www\.)?tamildhool\.tech/i,
      "https://tamildhool.online"
    );
    if (onlineMirror !== cleanUrl) {
      const alt = await networkFetchText(onlineMirror, {
        referer: "https://tamildhool.online/",
        origin: "https://tamildhool.online",
        timeoutMs: Math.min(4500, remaining),
      });
      if (alt.ok && alt.text && !/just a moment|cf-browser-verification/i.test(alt.text)) {
        fetched = alt;
      }
    }

    if (!fetched.ok || /just a moment|cf-browser-verification/i.test(fetched.text || "")) {
      try {
        const parsedPath = new URL(cleanUrl).pathname.split("/").filter(Boolean);
        const rawSlug = parsedPath[parsedPath.length - 1] || "";
        const searchQuery = rawSlug
          .replace(/-\d{2}-\d{2}-\d{4}(?=-|$)/g, "")
          .replace(/-(?:vijay|zee|sun|colors|star|kalaignar)-tv-show$/i, "")
          .replace(/-(?:watch-online|full-episode|latest-episode|tamil-show)$/i, "")
          .replace(/[^a-zA-Z0-9]+/g, " ")
          .trim();
        if (searchQuery.length >= 4) {
          const dayNumMatch = rawSlug.match(/\bday[- ]?(\d{1,3})\b/i);
          const epNumMatch = rawSlug.match(/\b(?:s\d+ep|ep(?:isode)?)[- ]?(\d{1,4})\b/i);
          const wpBases = ["https://tamildhool.online", "https://tamilsiragu.com"];
          for (const wpBase of wpBases) {
            const apiUrl = `${wpBase}/wp-json/wp/v2/posts?search=${encodeURIComponent(searchQuery)}&per_page=5`;
            const wpResp = await networkFetchText(apiUrl, {
              referer: `${wpBase}/`,
              origin: wpBase,
              timeoutMs: Math.min(4500, remaining),
            });
            if (!wpResp.ok || !wpResp.text) continue;
            let posts                                                          = [];
            try {
              const parsed = JSON.parse(wpResp.text);
              if (Array.isArray(parsed)) posts = parsed;
            } catch {
              posts = [];
            }
            if (!posts.length) continue;
            const bestPost =
              posts.find((p) => {
                const hay = `${p.title?.rendered || ""} ${p.link || ""}`.toLowerCase();
                if (dayNumMatch && new RegExp(`\\bday\\s*${dayNumMatch[1]}\\b`, "i").test(hay)) return true;
                if (epNumMatch && new RegExp(`(?:ep|episode)\\s*${epNumMatch[1]}\\b`, "i").test(hay)) return true;
                return false;
              }) || posts[0];
            const resolvedLink = String(bestPost?.link || "").trim();
            if (resolvedLink) {
              const postResp = await networkFetchText(resolvedLink, {
                referer: `${wpBase}/`,
                origin: wpBase,
                timeoutMs: Math.min(5000, remaining),
              });
              if (postResp.ok && postResp.text && !/just a moment|cf-browser-verification/i.test(postResp.text)) {
                fetched = { ...postResp, finalUrl: postResp.finalUrl || resolvedLink };
                break;
              }
            }
          }
        }
      } catch {
        // ignore WP slug fallback errors
      }
    }
  }

  const html = fetched.ok ? fetched.text : "";
  const finalUrl = fetched.finalUrl || cleanUrl;

  const sources                 = [];
  const failedHosts           = [];
  if (!html) {
    failedHosts.push(`${getHostLabel(cleanUrl)} (HTTP ${fetched.status || "timeout"})`);
  }
  const seenUrls = new Set        ();
  const pushUnique = (src              ) => {
    const key = src.rawUrl || src.url;
    if (!key || seenUrls.has(key)) return;
    seenUrls.add(key);
    sources.push(src);
  };

  let meta = { title: "", needsUserTitle: true, thumbnailUrl: "" };
  if (html) {
    const cleanedHtml = html.replace(/\\\//g, "/").replace(/&amp;/g, "&");
    const unpacked = unpackAllPackerBlocks(html);
    meta = extractPageMetadata(html, finalUrl, unpacked);

    const pageOrigin = getOriginSafe(finalUrl);
    const pageReferer = pageOrigin ? `${pageOrigin}/` : cleanUrl;

    // 3A. TamilDhool BunnyCDN & VibrantPulseLab / TeamsToday fast signatures
    const bunnyRe =
      /https:\/\/(vz-[a-zA-Z0-9-]+\.b-cdn\.net\/[a-zA-Z0-9-]+)\/(?:thumbnail\.(?:jpg|webp|png)|playlist\.m3u8)/gi;
    let m                        ;
    let bIdx = 0;
    while ((m = bunnyRe.exec(cleanedHtml)) !== null) {
      pushUnique(
        buildSourceObject({
          name: bIdx === 0 ? "Recommended (JW Player) • 1080p HD" : `Alternative (Plyr) Mirror ${bIdx + 1}`,
          url: `https://${m[1]}/playlist.m3u8`,
          type: "hls",
          hostPortal: bIdx === 0 ? "JW Player CDN" : "Plyr Backup CDN",
          referer: "https://www.tamildhool.tech/",
          origin: "https://www.tamildhool.tech",
          playerRole: bIdx === 0 ? "primary" : "backup",
          playerEngine: bIdx === 0 ? "JW Player" : "Plyr Player",
          extractionStage: "stage-3-webpage",
        })
      );
      bIdx += 1;
    }

    const vpRe = /media\.vibrantpulselab\.com\/thumbs\/([a-zA-Z0-9_-]+)\.webp/gi;
    while ((m = vpRe.exec(cleanedHtml)) !== null) {
      pushUnique(
        buildSourceObject({
          name: sources.length === 0 ? "Recommended (JW Player) • 1080p HD" : "Alternative (Plyr) • 1080p HD",
          url: `https://media.vibrantpulselab.com/${m[1]}/playlist.m3u8`,
          type: "hls",
          hostPortal: "VibrantPulse CDN",
          referer: "https://player.vibrantpulselab.com/",
          origin: "https://player.vibrantpulselab.com",
          playerRole: sources.length === 0 ? "primary" : "backup",
          playerEngine: "Plyr Player",
          extractionStage: "stage-3-webpage",
        })
      );
    }

    const ttRe = /teamstoday\.com\/\?video=([a-zA-Z0-9_-]+)/gi;
    while ((m = ttRe.exec(cleanedHtml)) !== null) {
      const id = m[1];
      const streamUrl = id.includes("-")
        ? `https://vz-8cf4325c-bc5.b-cdn.net/${id}/playlist.m3u8`
        : `https://media.vibrantpulselab.com/${id}/playlist.m3u8`;
      pushUnique(
        buildSourceObject({
          name: "Alternative (TeamsToday) • 1080p HD",
          url: streamUrl,
          type: "hls",
          hostPortal: "TeamsToday CDN",
          referer: pageReferer,
          origin: pageOrigin,
          playerRole: sources.length === 0 ? "primary" : "backup",
          extractionStage: "stage-3-webpage",
        })
      );
    }

    // 3B. Inline direct URLs, packed scripts, <video>/<source>, og:video, JSON-LD
    [...extractStreamUrlsFromText(unpacked, finalUrl), ...extractStreamUrlsFromText(html, finalUrl)].forEach(
      (item, idx) => {
        pushUnique(
          buildSourceObject({
            name: idx === 0 && sources.length === 0 ? "Direct HD Stream" : `Direct Mirror ${idx + 1}`,
            url: item.url,
            type: item.type,
            resolution: item.quality || "1080p",
            hostPortal: getHostLabel(finalUrl),
            referer: pageReferer,
            origin: pageOrigin,
            playerRole: sources.length === 0 ? "primary" : "backup",
            extractionStage: "stage-3-webpage",
          })
        );
      }
    );

    // 3C. Nested <iframe> & known embed host links (recursively fed back into Stage 2 up to depth 2)
    if (depth < 2 && Date.now() < deadlineMs - 1000) {
      const embedCandidates           = [];
      const iframeRe = /<iframe[^>]+(?:src|data-src|data-lazy-src|data-litespeed-src|data-embed|data-video)=["']([^"']+)["']/gi;
      while ((m = iframeRe.exec(cleanedHtml)) !== null) {
        let src = m[1].replace(/[\r\n\t]+/g, "").trim();
        if (src.startsWith("//")) src = `https:${src}`;
        if (!/^https?:\/\//i.test(src)) continue;
        if (/doubleclick|googlesyndication|facebook|twitter|recaptcha|analytics|ads/i.test(src)) continue;
        if (!embedCandidates.includes(src)) embedCandidates.push(src);
      }

      // Also scan inline/unpacked scripts & data-embed attributes for dedicated video player URLs
      const dataEmbedRe = /\bdata-(?:embed|video|player|src)=["'](https?:\/\/[^"']+)["']/gi;
      while ((m = dataEmbedRe.exec(cleanedHtml)) !== null) {
        const src = m[1].replace(/[\r\n\t]+/g, "").trim();
        if (isDedicatedVideoEmbedUrl(src) && !embedCandidates.includes(src)) {
          embedCandidates.push(src);
        }
      }

      if (unpacked) {
        const scriptIframeRe = /https?:\/\/[^\s"'<>\\]+/gi;
        while ((m = scriptIframeRe.exec(unpacked.replace(/\\\//g, "/"))) !== null) {
          const cand = m[0].replace(/[),;]+$/, "").trim();
          if (isKnownEmbedHost(cand) && !embedCandidates.includes(cand)) {
            embedCandidates.push(cand);
          }
        }
      }

      // Also detect cloaked external ?video_id= wrapper links (e.g. wellhabitatlas.com/.../?video_id=1254822661)
      // and clean embedded \r\n inside 5movierulz movie mirror hrefs!
      const anchorRe = /<a[^>]+href=["'](https?:\/\/[^"']+)["']/gi;
      while ((m = anchorRe.exec(cleanedHtml)) !== null) {
        const href = m[1].replace(/[\r\n\t]+/g, "").trim();
        if ((isKnownEmbedHost(href) || isCloakedVideoWrapperUrl(href)) && !embedCandidates.includes(href)) {
          embedCandidates.push(href);
        }
      }

      // If this page itself is a cloaked ?video_id=<numeric> wrapper and didn't emit an iframe yet,
      // synthesize the Vimeo player URL cleanly with the wrapper's Referer.
      if (isWrapperLink) {
        const vidIdMatch = cleanUrl.match(/[?&]video_id=(\d{6,14})(?:&|$)/i);
        if (vidIdMatch && vidIdMatch[1]) {
          const vimeoCandidate = `https://player.vimeo.com/video/${vidIdMatch[1]}`;
          if (!embedCandidates.some((u) => u.includes(vidIdMatch[1]))) {
            embedCandidates.push(vimeoCandidate);
          }
        }
      }

      // 3C-0. Multi-server ELM_PLAYER / vtech-fu.site servers.php resolver (Bigg Boss Tamil S10 Earnvids 1080p HLS + Abyss)
      const elmEpMatch = cleanedHtml.match(/data-episode-id=["'](\d+)["']/i);
      const serversEpMatch =
        cleanedHtml.match(/serversEndpoint\s*[:=]\s*["'](https?:\/\/[^"']+servers\.php[^"']*)["']/i) ||
        (elmEpMatch && /vtech-fu\.site/i.test(finalUrl)
          ? [null, `${pageOrigin}/servers.php`]
          : null);
      if (elmEpMatch && serversEpMatch && serversEpMatch[1] && Date.now() < deadlineMs - 800) {
        try {
          const epId = elmEpMatch[1];
          const srvUrl = `${serversEpMatch[1]}?episode_id=${encodeURIComponent(epId)}`;
          const srvRes = await networkFetchText(srvUrl, {
            referer: finalUrl,
            origin: pageOrigin,
            timeoutMs: Math.min(3500, Math.max(1500, deadlineMs - Date.now())),
          });
          if (srvRes.ok && srvRes.text) {
            const parsed = JSON.parse(srvRes.text);
            const serverList                                                             = Array.isArray(parsed)
              ? parsed
              : Array.isArray(parsed?.servers)
              ? parsed.servers
              : [];
            await Promise.all(
              serverList.slice(0, 5).map(async (srv) => {
                const watchUrl = String(srv?.watch_url || srv?.url || "").trim();
                if (!watchUrl || !/^https?:\/\//i.test(watchUrl)) return;
                if (Date.now() >= deadlineMs - 500) return;
                const watchRes = await networkFetchText(watchUrl, {
                  referer: finalUrl,
                  origin: pageOrigin,
                  timeoutMs: Math.min(3500, Math.max(1500, deadlineMs - Date.now())),
                });
                if (!watchRes.ok || !watchRes.text) {
                  failedHosts.push(`${srv?.name || getHostLabel(watchUrl)} (HTTP ${watchRes.status || "timeout"})`);
                  return;
                }
                const watchClean = watchRes.text.replace(/\\\//g, "/").replace(/&amp;/g, "&");
                const subIframeRe = /<iframe[^>]+(?:src|data-src)=["']([^"']+)["']/gi;
                let sm                        ;
                while ((sm = subIframeRe.exec(watchClean)) !== null) {
                  let subSrc = sm[1].replace(/[\r\n\t]+/g, "").trim();
                  if (subSrc.startsWith("//")) subSrc = `https:${subSrc}`;
                  if (/^https?:\/\//i.test(subSrc) && !embedCandidates.includes(subSrc)) {
                    embedCandidates.push(subSrc);
                  }
                }
              })
            );
          }
        } catch (err         ) {
          failedHosts.push(`${getHostLabel(finalUrl)}/servers.php (${err instanceof Error ? err.message : "parse error"})`);
        }
      }

      const vimeoCount = embedCandidates.filter((u) => /vimeo\.com/i.test(u)).length;
      let vimeoPartCounter = 0;
      const deadEmbedFallbacks                 = [];

      await Promise.all(
        embedCandidates.slice(0, 8).map(async (embedUrl) => {
          if (Date.now() >= deadlineMs - 500) return;
          const partNum = vimeoCount > 1 && /vimeo\.com/i.test(embedUrl) ? ++vimeoPartCounter : null;
          if (isKnownEmbedHost(embedUrl)) {
            const sub = await resolveKnownEmbedHost(embedUrl, pageReferer, deadlineMs);
            if (!sub.httpOk) {
              failedHosts.push(`${getHostLabel(embedUrl)} (HTTP ${sub.httpStatus || "timeout"})`);
            }
            sub.sources.forEach((s) => {
              pushUnique(
                partNum
                  ? {
                      ...s,
                      name: `Part ${partNum} • 1080p HD`,
                      label: `Part ${partNum} • 1080p HD`,
                      partNumber: partNum,
                    }
                  : s
              );
            });
            if (sub.sources.length === 0) {
              const fb = buildSourceObject({
                name: partNum
                  ? `Part ${partNum} (${getHostLabel(embedUrl)})`
                  : sub.httpOk
                  ? `${getHostLabel(embedUrl)} • HD Player`
                  : `${getHostLabel(embedUrl)} • Embed`,
                url: embedUrl,
                type: "iframe",
                hostPortal: getHostLabel(embedUrl),
                playerRole: sub.httpOk ? "primary" : "backup",
                partNumber: partNum,
                extractionStage: "stage-5-iframe-fallback",
              });
              if (sub.httpOk) {
                pushUnique(fb);
              } else {
                deadEmbedFallbacks.push(fb);
              }
            }
          } else if (depth + 1 < 2) {
            const nested = await resolveUniversalStreams(embedUrl, {
              depth: depth + 1,
              referer: pageReferer,
              deadlineMs,
              visited,
            });
            if (Array.isArray(nested.failedHosts)) {
              failedHosts.push(...nested.failedHosts);
            }
            nested.sources.forEach((s) => pushUnique(s));
          }
        })
      );

      if (sources.length === 0 && deadEmbedFallbacks.length > 0) {
        deadEmbedFallbacks.forEach((s) => pushUnique(s));
      }
    }
  }

  // Fallback for direct ?video_id=<numeric> wrapper if fetch failed (e.g. network hiccup)
  if (sources.length === 0 && isWrapperLink) {
    const vidIdMatch = cleanUrl.match(/[?&]video_id=(\d{6,14})(?:&|$)/i);
    if (vidIdMatch && vidIdMatch[1]) {
      const vimeoRes = await resolveKnownEmbedHost(
        `https://player.vimeo.com/video/${vidIdMatch[1]}`,
        `${pageOriginGuess || "https://wellhabitatlas.com"}/`,
        deadlineMs
      );
      vimeoRes.sources.forEach((s) => pushUnique(s));
    }
  }

  // Demote TamilGun portal backups below primary sources, and prefer direct streams over embeds
  const isTamilGunPortalBackup = (s              )          =>
    /tamilgun\.(?:now|tv|org|com|net|in)/i.test(`${s.rawUrl} ${s.hostPortal} ${s.name}`);

  sources.sort((a, b) => {
    const embedDiff = Number(a.isEmbed) - Number(b.isEmbed);
    if (embedDiff !== 0) return embedDiff;
    const tgDiff = Number(isTamilGunPortalBackup(a)) - Number(isTamilGunPortalBackup(b));
    if (tgDiff !== 0) return tgDiff;
    return 0;
  });

  // Smart Mirror Speed Selection (depth === 0):
  // Run fast parallel HEAD/Range probe (2.5s timeout) across multiple direct video mirrors
  // so the fastest responding, unthrottled HD mirror automatically plays first!
  const directCandidates = sources.filter((s) => !s.isEmbed);
  if (depth === 0 && directCandidates.length > 1) {
    const toProbe = directCandidates.slice(0, 5);
    const probeResults = await Promise.all(
      toProbe.map(async (src) => {
        const t0 = Date.now();
        try {
          const probe = await networkProbeUrl(src.rawUrl || src.url, {
            referer: src.headers?.Referer || "",
            origin: src.headers?.Origin || "",
            timeoutMs: 2500,
          });
          const elapsed = Date.now() - t0;
          return { src, ok: Boolean(probe.ok), latencyMs: elapsed };
        } catch {
          return { src, ok: false, latencyMs: 9999 };
        }
      })
    );
    const scoreByRaw = new Map                                            ();
    probeResults.forEach((r) => {
      r.src.probeLatencyMs = r.latencyMs;
      r.src.isVerifiedPlayable = r.ok;
      scoreByRaw.set(r.src.rawUrl || r.src.url, { ok: r.ok, latencyMs: r.latencyMs });
    });

    sources.sort((a, b) => {
      const embedDiff = Number(a.isEmbed) - Number(b.isEmbed);
      if (embedDiff !== 0) return embedDiff;
      const tgDiff = Number(isTamilGunPortalBackup(a)) - Number(isTamilGunPortalBackup(b));
      if (tgDiff !== 0) return tgDiff;
      const sa = scoreByRaw.get(a.rawUrl || a.url);
      const sb = scoreByRaw.get(b.rawUrl || b.url);
      if (sa && sb) {
        if (sa.ok !== sb.ok) return sa.ok ? -1 : 1;
        // Prefer fast unthrottled CDNs (e.g. vcdnx) over chronically throttled dramiyos-cdn
        const hlsBonusA = a.type === "hls" ? -200 : 0;
        const hlsBonusB = b.type === "hls" ? -200 : 0;
        const slowPenA = /dramiyos-cdn\.com/i.test(a.rawUrl || a.url) ? 1500 : 0;
        const slowPenB = /dramiyos-cdn\.com/i.test(b.rawUrl || b.url) ? 1500 : 0;
        return sa.latencyMs + hlsBonusA + slowPenA - (sb.latencyMs + hlsBonusB + slowPenB);
      }
      return 0;
    });
  }

  // STAGE 5: Seamless Sandboxed Embed Fallback ONLY for dedicated video player URLs.
  // NEVER embed raw source/blog webpages (arivumani.net, tamildhool, tamilsiragu, 5movierulz, wellhabitatlas, etc.)
  const hasDirect = sources.some((s) => !s.isEmbed);
  if (!hasDirect && sources.length === 0 && isDedicatedVideoEmbedUrl(cleanUrl)) {
    pushUnique(
      buildSourceObject({
        name: `${getHostLabel(cleanUrl)} • Web Embed`,
        url: cleanUrl,
        type: "iframe",
        hostPortal: getHostLabel(cleanUrl),
        playerRole: "backup",
        playerEngine: "Web Embed",
        extractionStage: "stage-5-iframe-fallback",
      })
    );
  }

  return {
    sources,
    stage: hasDirect ? "stage-3-webpage" : "stage-5-iframe-fallback",
    isLive: sources.some((s) => s.isLive),
    title: meta.needsUserTitle ? "" : meta.title,
    thumbnailUrl: meta.thumbnailUrl,
    iptvChannels: [],
    failedHosts: Array.from(new Set(failedHosts)),
  };
}

// ============================================================================
// Multi-Episode Show & TamilDhool Page Scraper (via networkAdapter.ts)
// Enables 100% feature parity across Vercel Web AND Native Capacitor APK!
// ============================================================================

function normalizeScrapedImageUrl(raw        , baseUrl        )         {
  let u = decodeHtmlEntities(String(raw || "")).replace(/[\r\n]+/g, "").trim();
  if (!u || /^data:|blank\.gif|spacer\.gif|1x1|pixel\.gif|placeholder|loading\.gif/i.test(u)) return "";
  if (u.startsWith("//")) u = `https:${u}`;
  else if (!/^https?:\/\//i.test(u)) {
    try {
      u = new URL(u, baseUrl).toString();
    } catch {
      return "";
    }
  }
  return u;
}

function extractBestImgFromArticle(block        , baseUrl        )         {
  const imgTags = block.match(/<img\b[^>]*>/gi) || [];
  for (const tag of imgTags) {
    const getAttr = (name        ) => {
      const m = tag.match(new RegExp(`\\b${name}\\s*=\\s*(?:"([^"]*)"|'([^']*)')`, "i"));
      return m ? (m[1] || m[2] || "").trim() : "";
    };
    const candidates = [
      normalizeScrapedImageUrl(getAttr("data-lazy-src"), baseUrl),
      normalizeScrapedImageUrl(getAttr("data-src"), baseUrl),
      normalizeScrapedImageUrl(getAttr("data-original"), baseUrl),
      normalizeScrapedImageUrl(getAttr("src"), baseUrl),
    ].filter(Boolean);
    if (candidates.length > 0) return candidates[0];
  }
  return "";
}

function detectChannelFromUrlOrTitle(url        , title        )         {
  const combined = `${url} ${title}`;
  if (/vijay[-_\s]*tv/i.test(combined)) return "Vijay TV";
  if (/zee[-_\s]*tamil/i.test(combined)) return "Zee Tamil";
  if (/sony[-_\s]*vizha/i.test(combined)) return "Sony Vizha";
  if (/sun[-_\s]*tv/i.test(combined)) return "Sun TV";
  if (/colors[-_\s]*tamil/i.test(combined)) return "Colors Tamil";
  return getHostLabel(url);
}

function extractPaginationFromHtml(html        , baseUrl        )                 {
  const pages                                       = [];
  const seen = new Set        ();
  const cleanBase = baseUrl.replace(/\/page\/\d+\/?$/, "").replace(/\/+$/, "");
  const normBase = cleanBase.replace(/^https?:\/\/(?:www\.)?/i, "").toLowerCase();
  const currentPageMatch = baseUrl.match(/\/page\/(\d+)\/?/);
  const currentPage = currentPageMatch ? parseInt(currentPageMatch[1], 10) : 1;

  const pageRegex = /href=["'](https?:\/\/[^"']*\/page\/(\d+)\/?)["']/gi;
  let m                        ;
  while ((m = pageRegex.exec(html)) !== null) {
    const pUrl = m[1].trim();
    const pNum = parseInt(m[2], 10);
    const normUrl = pUrl.replace(/^https?:\/\/(?:www\.)?/i, "").toLowerCase();
    if (pNum > 1 && !seen.has(pUrl) && (!normBase || normUrl.startsWith(normBase))) {
      seen.add(pUrl);
      pages.push({ page: pNum, url: pUrl });
    }
  }
  pages.sort((a, b) => a.page - b.page);
  const nextObj = pages.find((p) => p.page === currentPage + 1);
  return {
    currentPage,
    nextPageUrl: nextObj ? nextObj.url : null,
    pages: pages.slice(0, 12),
  };
}
async function scrapeShowEpisodesPage(
  targetUrl        ,
  showNameOverride = ""
)           
                
                  
                       
                               
                             
   {
  const cleanUrl = String(targetUrl || "").trim();
  const origin = getOriginSafe(cleanUrl);
  let res = await networkFetchText(cleanUrl, {
    referer: origin ? `${origin}/` : "",
    origin,
    timeoutMs: 6500,
  });

  // TamilDhool .tech Cloudflare fallback -> try tamildhool.online if .tech returns 403/503 challenge
  if (
    (!res.ok || !res.text || /just a moment|cf-browser-verification/i.test(res.text)) &&
    /tamildhool\.tech/i.test(cleanUrl)
  ) {
    const onlineUrl = cleanUrl.replace(/https?:\/\/(?:www\.)?tamildhool\.tech/i, "https://www.tamildhool.online");
    const alt = await networkFetchText(onlineUrl, {
      referer: "https://www.tamildhool.online/",
      origin: "https://www.tamildhool.online",
      timeoutMs: 6500,
    });
    if (alt.ok && alt.text) res = alt;
  }

  if (!res.ok || !res.text) {
    return {
      title: showNameOverride || "",
      channel: detectChannelFromUrlOrTitle(cleanUrl, showNameOverride),
      coverArtwork: "",
      episodes: [],
      pagination: { currentPage: 1, nextPageUrl: null, pages: [] },
    };
  }

  const html = res.text;
  const finalUrl = res.finalUrl || cleanUrl;

  if (/youtube\.com\/feeds\/videos\.xml/i.test(cleanUrl) || /^\s*<\?xml|<feed\b/i.test(html)) {
    const feedTitle = decodeHtmlEntities((html.match(/<feed[\s\S]*?<title>([^<]+)<\/title>/i) || [])[1] || "");
    const showTitle = showNameOverride || feedTitle || "Sony Vizha";
    const episodes                     = [];
    const entryRe = /<entry>([\s\S]*?)<\/entry>/gi;
    let mEntry                        ;
    while ((mEntry = entryRe.exec(html)) !== null) {
      const blk = mEntry[1];
      const videoId = ((blk.match(/<yt:videoId>([^<]+)<\/yt:videoId>/i) || [])[1] || "").trim();
      if (!videoId) continue;
      const epTitle = decodeHtmlEntities((blk.match(/<title>([^<]+)<\/title>/i) || [])[1] || "");
      if (!epTitle) continue;
      const pubRaw = (blk.match(/<published>([^<]+)<\/published>/i) || [])[1] || "";
      let dateStr = "1080p HD";
      if (pubRaw) {
        const dt = new Date(pubRaw);
        if (!Number.isNaN(dt.getTime())) {
          const dd = String(dt.getDate()).padStart(2, "0");
          const mm = String(dt.getMonth() + 1).padStart(2, "0");
          dateStr = `${dd}-${mm}-${dt.getFullYear()}`;
        }
      }
      const thumb =
        (blk.match(/<media:thumbnail[^>]+url=["']([^"']+)["']/i) || [])[1] ||
        `https://i.ytimg.com/vi/${videoId}/hqdefault.jpg`;
      const epUrl = `https://www.youtube.com/watch?v=${videoId}`;
      episodes.push({
        id: `ep_${makeHashId(epUrl)}`,
        title: epTitle,
        episodePageUrl: epUrl,
        url: epUrl,
        date: dateStr,
        thumbnailUrl: thumb,
        showName: showTitle,
        isLiveStream: false,
      });
    }
    return {
      title: showTitle,
      channel: "Sony Vizha",
      coverArtwork: episodes[0]?.thumbnailUrl || "",
      episodes,
      pagination: { currentPage: 1, nextPageUrl: null, pages: [] },
    };
  }

  const meta = extractPageMetadata(html, finalUrl);
  const showTitle =
    showNameOverride ||
    (!meta.needsUserTitle && meta.title ? meta.title : deriveFallbackTitle(finalUrl, 1).title);
  const channel = detectChannelFromUrlOrTitle(finalUrl, showTitle);
  const pagination = extractPaginationFromHtml(html, finalUrl);

  const episodes                     = [];
  const seenUrls = new Set        ();

  const cleanedHtml = String(html || "").replace(/<aside\b[\s\S]*?<\/aside>/gi, "");
  const articleRe = /<article[\s\S]*?<\/article>/gi;
  let match                        ;
  while ((match = articleRe.exec(cleanedHtml)) !== null) {
    const block = match[0];
    const headingLink =
      block.match(/<h[23][^>]*>\s*<a[^>]+href=["']([^"']+)["'][^>]*>([\s\S]*?)<\/a>/i) ||
      block.match(/<a[^>]+href=["']([^"']+)["'][^>]+title=["']([^"']+)["']/i);
    if (!headingLink) continue;

    let href = decodeHtmlEntities(headingLink[1]).replace(/[\r\n]+/g, "").trim();
    if (
      !href ||
      href.includes("/category/") ||
      href.includes("/categories/") ||
      href.includes("watch-live-stream-bigg-boss") ||
      href.includes("live-24-7")
    ) {
      continue;
    }
    try {
      href = new URL(href, finalUrl).toString();
    } catch {
      continue;
    }
    if (seenUrls.has(href)) continue;

    let rawTitle = decodeHtmlEntities(headingLink[2].replace(/<[^>]+>/g, " "))
      .replace(/\s+/g, " ")
      .trim();
    if (!rawTitle || /^(?:episode\s*\d+|watch\s*now)$/i.test(rawTitle)) {
      const altCandidate =
        (block.match(/<a[^>]+title=["']([^"']+)["']/i) || [])[1] ||
        (block.match(/<img[^>]+alt=["']([^"']+)["']/i) || [])[1] ||
        "";
      const decodedAlt = decodeHtmlEntities(altCandidate).replace(/\s+/g, " ").trim();
      if (decodedAlt && decodedAlt.length > rawTitle.length) {
        rawTitle = decodedAlt;
      }
    }
    if (!rawTitle) continue;

    seenUrls.add(href);
    const slashDateMatch = rawTitle.match(/(\d{2})\/(\d{2})\/(\d{4})/);
    const dateMatch =
      (rawTitle.match(/(\d{2}-\d{2}-\d{4})/) || [])[1] ||
      (slashDateMatch ? `${slashDateMatch[1]}-${slashDateMatch[2]}-${slashDateMatch[3]}` : "") ||
      (href.match(/(\d{2}-\d{2}-\d{4})/) || [])[1] ||
      (rawTitle.match(/(Day\s*\d+|S\d+Ep\d+)/i) || [])[1] ||
      "1080p HD";

    const cleanedTitle = rawTitle
      .replace(/\b(?:Vijay\s*Tv|Zee\s*Tamil|Sony\s*Vizha|Sun\s*Tv|Star\s*Vijay)\s*(?:Show|Serial)?\b/gi, "")
      .replace(/\s*\|\s*/g, " — ")
      .replace(/\s*—\s*—\s*/g, " — ")
      .replace(/^[\s—|-]+|[\s—|-]+$/g, "")
      .replace(/\s+/g, " ")
      .trim();
    const displayTitle =
      cleanedTitle &&
      dateMatch &&
      dateMatch !== "1080p HD" &&
      cleanedTitle.toLowerCase() === showTitle.trim().toLowerCase()
        ? `${cleanedTitle} — ${dateMatch}`
        : cleanedTitle || rawTitle;

    const thumb = extractBestImgFromArticle(block, finalUrl) || meta.thumbnailUrl || "";
    episodes.push({
      id: `ep_${makeHashId(href)}`,
      title: displayTitle,
      episodePageUrl: href,
      url: href,
      date: dateMatch,
      thumbnailUrl: thumb,
      showName: showTitle,
      isLiveStream: false,
    });
  }

  return {
    title: showTitle,
    channel,
    coverArtwork: meta.thumbnailUrl || episodes[0]?.thumbnailUrl || "",
    episodes,
    pagination,
  };
}

/**
 * Universal Custom Library Item Extractor (Web + Native Capacitor APK).
 */
async function extractUniversalLibraryItem(
  targetUrl        ,
  fallbackIndex = 1
)                               {
  const cleanUrl = String(targetUrl || "").trim();
  if (!/^https?:\/\//i.test(cleanUrl)) {
    throw new Error("Please provide a valid http(s) URL");
  }

  // Fast path: Direct media, IPTV playlist, live platform, or known embed host (luplaylu.com/e/...)
  if (
    isDirectMediaUrl(cleanUrl) ||
    /\.m3u(?:$|[?#])/i.test(cleanUrl) ||
    isLivePlatformUrl(cleanUrl) ||
    isKnownEmbedHost(cleanUrl)
  ) {
    // Validate reachability of direct media URLs before saving so dead/404/DNS-failed links fail loudly
    if (isDirectMediaUrl(cleanUrl) || /\.m3u(?:$|[?#])/i.test(cleanUrl)) {
      const probe = await networkProbeUrl(cleanUrl, { timeoutMs: 5500 });
      if (!probe.ok) {
        const detail = probe.status ? `HTTP ${probe.status}` : probe.error || "host unreachable";
        throw new Error(`Unreachable URL (${detail})`);
      }
    }

    const resolved = await resolveUniversalStreams(cleanUrl, {
      deadlineMs: Date.now() + EXTRACTION_WATCHDOG_MS,
    });

    if (resolved.sources.length === 0 && (!resolved.iptvChannels || resolved.iptvChannels.length === 0)) {
      throw new Error("Unreachable URL (no playable stream detected)");
    }

    if (resolved.iptvChannels && resolved.iptvChannels.length >= 2) {
      const derived = deriveFallbackTitle(cleanUrl, fallbackIndex);
      const packTitle = derived.needsUserTitle ? "Live Channels Pack" : derived.title;
      return {
        id: `custom_${makeHashId(cleanUrl)}`,
        title: packTitle,
        needsUserTitle: false,
        channel: "Live TV",
        coverArtwork: resolved.thumbnailUrl || "",
        sourceUrl: cleanUrl,
        isLive: true,
        statusBadge: "Live Stream",
        extractionStage: resolved.stage,
        episodes: resolved.iptvChannels,
        pagination: { currentPage: 1, nextPageUrl: null, pages: [] },
        updatedAt: Date.now(),
      };
    }

    const derived = deriveFallbackTitle(cleanUrl, fallbackIndex);
    const hasReadable = Boolean(resolved.title && isReadableTitle(resolved.title));
    const finalTitle = hasReadable ? resolved.title : derived.title;
    const needsUserTitle = !hasReadable && derived.needsUserTitle;
    const hasDirect = resolved.sources.some((s) => !s.isEmbed);
    const statusBadge = resolved.isLive ? "Live Stream" : hasDirect ? "Direct HD" : "Embed Fallback";
    const hostLabel = getHostLabel(cleanUrl);

    return {
      id: `custom_${makeHashId(cleanUrl)}`,
      title: finalTitle,
      needsUserTitle,
      channel: resolved.isLive ? "Live TV" : hostLabel,
      coverArtwork: resolved.thumbnailUrl || "",
      sourceUrl: cleanUrl,
      isLive: Boolean(resolved.isLive),
      statusBadge,
      extractionStage: resolved.stage,
      episodes: [
        {
          id: `ep_${makeHashId(cleanUrl)}`,
          title: finalTitle,
          episodePageUrl: cleanUrl,
          url: cleanUrl,
          date: resolved.isLive ? "LIVE" : statusBadge,
          thumbnailUrl: resolved.thumbnailUrl || "",
          showName: finalTitle,
          isLiveStream: Boolean(resolved.isLive),
          resolvedSources: resolved.sources,
        },
      ],
      pagination: { currentPage: 1, nextPageUrl: null, pages: [] },
      updatedAt: Date.now(),
    };
  }

  // Multi-episode show / category page (TamilDhool, 1TamilCrow, WordPress show archive)
  const scraped = await scrapeShowEpisodesPage(cleanUrl);
  if (scraped.episodes.length > 0) {
    const cleanShowTitle = isReadableTitle(scraped.title)
      ? stripTitleSuffixes(scraped.title)
      : deriveFallbackTitle(cleanUrl, fallbackIndex).title;
    return {
      id: `custom_${makeHashId(cleanUrl)}`,
      title: cleanShowTitle,
      needsUserTitle: !isReadableTitle(scraped.title),
      channel: scraped.channel || getHostLabel(cleanUrl),
      coverArtwork: scraped.coverArtwork || scraped.episodes[0]?.thumbnailUrl || "",
      sourceUrl: cleanUrl,
      isLive: false,
      statusBadge: "Direct HD",
      extractionStage: "stage-3-webpage",
      episodes: scraped.episodes,
      pagination: scraped.pagination,
      updatedAt: Date.now(),
    };
  }

  // Generic single-video webpage fallback
  const resolved = await resolveUniversalStreams(cleanUrl, {
    deadlineMs: Date.now() + EXTRACTION_WATCHDOG_MS,
  });
  if (!resolved.sources || resolved.sources.length === 0) {
    const reason = resolved.failedHosts?.[0] || "no playable media found";
    throw new Error(`Unreachable URL (${reason})`);
  }
  const derived = deriveFallbackTitle(cleanUrl, fallbackIndex);
  const hasReadable = Boolean(resolved.title && isReadableTitle(resolved.title));
  const finalTitle = hasReadable ? resolved.title : derived.title;
  const hasDirect = resolved.sources.some((s) => !s.isEmbed);
  const statusBadge = resolved.isLive ? "Live Stream" : hasDirect ? "Direct HD" : "Embed Fallback";

  return {
    id: `custom_${makeHashId(cleanUrl)}`,
    title: finalTitle,
    needsUserTitle: !hasReadable && derived.needsUserTitle,
    channel: resolved.isLive ? "Live TV" : getHostLabel(cleanUrl),
    coverArtwork: resolved.thumbnailUrl || "",
    sourceUrl: cleanUrl,
    isLive: Boolean(resolved.isLive),
    statusBadge,
    extractionStage: resolved.stage,
    episodes: [
      {
        id: `ep_${makeHashId(cleanUrl)}`,
        title: finalTitle,
        episodePageUrl: cleanUrl,
        url: cleanUrl,
        date: resolved.isLive ? "LIVE" : statusBadge,
        thumbnailUrl: resolved.thumbnailUrl || "",
        showName: finalTitle,
        isLiveStream: Boolean(resolved.isLive),
        resolvedSources: resolved.sources,
      },
    ],
    pagination: { currentPage: 1, nextPageUrl: null, pages: [] },
    updatedAt: Date.now(),
  };
}


//# sourceURL=src/services/universalExtractor.ts
  window.RasagullaExtractor = Object.freeze({ isCloakedVideoWrapperUrl, isSourceWebpagePortal, isDedicatedVideoEmbedUrl, decodeHtmlEntities, getOriginSafe, getHostLabel, isDirectMediaUrl, isIptvPlaylistUrl, isLivePlatformUrl, isKnownEmbedHost, stripTitleSuffixes, isReadableTitle, deriveFallbackTitle, extractPageMetadata, unpackAllPackerBlocks, extractStreamUrlsFromText, wrapWebStreamProxyUrl, buildSourceObject, parseM3uPlaylist, resolveUniversalStreams, scrapeShowEpisodesPage, extractUniversalLibraryItem, EXTRACTION_WATCHDOG_MS });
})();
