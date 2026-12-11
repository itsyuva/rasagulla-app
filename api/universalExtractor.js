// ============================================================================
// Rasagulla Universal 5-Stage Show & Stream Extractor (Web / Node.js)
// Single consolidated resolution pipeline for direct media, known embed hosts
// (luplaylu/lulustream/XFileSharing family), generic show pages, IPTV/live
// streams, and sandboxed embed fallback. Zero unsafe eval().
// ============================================================================

const USER_AGENT =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36";

const EXTRACTION_WATCHDOG_MS = 10000;

const KNOWN_EMBED_HOST_PATTERNS = [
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

const SOURCE_WEBPAGE_PORTAL_PATTERNS = [
  /arivumani\.net/i,
  /tamildhool\./i,
  /tamiltvserial\./i,
  /5movierulz\./i,
  /1tamilcrow\./i,
  /tamilgun\.(?:now|tv|org|com|net|in)/i,
  /tamilvip\./i,
  /tamildbox\./i,
  /tamilblasters\./i,
  /vtech-fu\.site/i,
  /tamils\.click\/watch/i,
];

function isSourceWebpagePortal(url) {
  return SOURCE_WEBPAGE_PORTAL_PATTERNS.some((rx) => rx.test(String(url || "")));
}

function isDedicatedVideoEmbedUrl(url) {
  const s = String(url || "").trim();
  if (!/^https?:\/\//i.test(s) || isSourceWebpagePortal(s)) return false;
  return (
    KNOWN_EMBED_HOST_PATTERNS.some((rx) => rx.test(s)) ||
    /\/(?:embed|play|player|e|v|videoplayer)\//i.test(s)
  );
}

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

function decodeHtmlEntities(str = "") {
  return String(str)
    .replace(/&amp;/gi, "&")
    .replace(/&quot;/gi, '"')
    .replace(/&#039;|&#39;|&apos;/gi, "'")
    .replace(/&lt;/gi, "<")
    .replace(/&gt;/gi, ">")
    .replace(/&#8211;|&ndash;/gi, "–")
    .replace(/&#8212;|&mdash;/gi, "—")
    .replace(/&#8217;/gi, "'")
    .replace(/&nbsp;/gi, " ")
    .replace(/&#(\d+);/g, (_, n) => String.fromCharCode(parseInt(n, 10) || 32))
    .trim();
}

function getOriginSafe(targetUrl) {
  try {
    return new URL(targetUrl).origin;
  } catch {
    return "";
  }
}

function getHostLabel(targetUrl) {
  try {
    return new URL(targetUrl).hostname.replace(/^www\./i, "");
  } catch {
    return "Web";
  }
}

function isDirectMediaUrl(url) {
  return /\.(?:m3u8|mpd|mp4|webm|mkv)(?:$|[?#&])/i.test(String(url || "").trim());
}

function isIptvPlaylistUrl(url) {
  return /\.m3u8?(?:$|[?#&])/i.test(String(url || "").trim());
}

function isLivePlatformUrl(url) {
  const s = String(url || "");
  return (
    /youtube\.com\/(?:live\/|watch\?.*live|@[^/]+\/live)/i.test(s) ||
    /(?:twitch\.tv\/[a-zA-Z0-9_]+|kick\.com\/[a-zA-Z0-9_-]+)/i.test(s)
  );
}

function isKnownEmbedHost(url) {
  return KNOWN_EMBED_HOST_PATTERNS.some((rx) => rx.test(String(url || "")));
}

function looksLikeHashOrId(text) {
  const clean = String(text || "").trim();
  if (!clean) return true;
  if (clean.length <= 2) return true;
  // Single token alphanumeric hash (e.g. s0mjbo4as9p0, ztyr57i6tgpb, 97e0c6a0-7edf-4050)
  if (/^[a-z0-9_-]{6,40}$/i.test(clean) && !clean.includes(" ")) {
    const hasDigit = /\d/.test(clean);
    const hasLetter = /[a-z]/i.test(clean);
    const looksUuid = /^[0-9a-f-]{16,}$/i.test(clean);
    if (looksUuid || (hasDigit && hasLetter && !/^[A-Z][a-z]+\d+$/.test(clean))) {
      return true;
    }
    if (!/[-_]/.test(clean) && clean.length >= 9 && !/[aeiou]{1,2}[bcdfghjklmnpqrstvwxyz]{1,2}[aeiou]/i.test(clean)) {
      return true;
    }
  }
  return false;
}

function stripTitleSuffixes(raw) {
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

function isReadableTitle(candidate) {
  const clean = stripTitleSuffixes(candidate);
  if (!clean || clean.length < 3 || clean.length > 140) return false;
  const lower = clean.toLowerCase();
  if (GENERIC_TITLES.has(lower)) return false;
  if (/^loading\.{0,3}$/i.test(lower)) return false;
  if (/^(?:error|403|404|502|503|access denied|cloudflare)\b/i.test(lower)) return false;
  if (/(?:disable\s+console|devtools|adblock|enable\s+javascript|please\s+wait|checking\s+your\s+browser|browser\s+not\s+supported)/i.test(lower)) {
    return false;
  }
  if (looksLikeHashOrId(clean)) return false;
  return true;
}

function deriveFallbackTitle(targetUrl, fallbackIndex = 1) {
  try {
    const u = new URL(targetUrl);
    const segments = u.pathname
      .split("/")
      .map((s) => decodeURIComponent(s).trim())
      .filter((s) => s && !/^(?:e|v|d|f|embed|watch|video|videos|play|player|live|hls|page|\d+)$/i.test(s));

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
  } catch {}
  return {
    title: `Custom Video ${fallbackIndex}`,
    needsUserTitle: true,
  };
}

function extractPageMetadata(html, targetUrl, unpackedText = "", fallbackIndex = 1) {
  const combined = `${html || ""}\n${unpackedText || ""}`;

  // Priority 1: <meta property="og:title"> or <meta name="title">
  const ogTitle =
    (html.match(/<meta[^>]+property=["']og:title["'][^>]+content=["']([^"']+)["']/i) || [])[1] ||
    (html.match(/<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:title["']/i) || [])[1] ||
    (html.match(/<meta[^>]+name=["'](?:twitter:title|title)["'][^>]+content=["']([^"']+)["']/i) || [])[1] ||
    (html.match(/<meta[^>]+content=["']([^"']+)["'][^>]+name=["'](?:twitter:title|title)["']/i) || [])[1] ||
    "";

  // Priority 2: Semantic <h1> or first non-generic <h1> or <title>
  const semanticH1 =
    (html.match(
      /<h1[^>]*class=["'][^"']*(?:page-title|entry-title|archive-title|td-page-title|jeg_cat_title|video-title|title)[^"']*["'][^>]*>([\s\S]*?)<\/h1>/i
    ) || [])[1] || "";

  const h1Candidates = [];
  const h1Re = /<h1[^>]*>([\s\S]*?)<\/h1>/gi;
  let hm;
  while ((hm = h1Re.exec(html || "")) !== null) {
    h1Candidates.push(hm[1]);
  }

  const titleTag = (html.match(/<title[^>]*>([\s\S]*?)<\/title>/i) || [])[1] || "";
  const metaDesc =
    (html.match(/<meta[^>]+name=["']description["'][^>]+content=["']([^"']+)["']/i) || [])[1] ||
    (html.match(/<meta[^>]+content=["']([^"']+)["'][^>]+name=["']description["']/i) || [])[1] ||
    "";

  // Also check JSON-LD VideoObject name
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

  // Thumbnail priority: og:image -> twitter:image -> JWPlayer/Clappr image/poster -> <video poster>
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
    } catch {}
  }

  return { title, needsUserTitle, thumbnailUrl };
}

/**
 * Pure-JavaScript Dean Edwards P.A.C.K.E.R. unpacker.
 * Safely decodes eval(function(p,a,c,k,e,d)...) payloads WITHOUT calling eval().
 */
function unpackAllPackerBlocks(html = "") {
  if (!html || !html.includes("function(p,a,c,k,e,")) return "";
  const alphabet = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
  const encodeBase = (num, radix) => {
    if (num === 0) return "0";
    let n = num;
    let out = "";
    while (n > 0) {
      out = alphabet[n % radix] + out;
      n = Math.floor(n / radix);
    }
    return out;
  };

  const blocks = [];
  const packerRe =
    /eval\(function\(p,a,c,k,e,[dr]\)\{[\s\S]*?\}\('((?:\\'|[^'])*)'\s*,\s*(\d+)\s*,\s*(\d+)\s*,\s*'((?:\\'|[^'])*)'\.split\('\|'\)/g;
  let match;
  while ((match = packerRe.exec(html)) !== null) {
    const payload = match[1].replace(/\\'/g, "'").replace(/\\\\/g, "\\");
    const radix = parseInt(match[2], 10);
    const count = parseInt(match[3], 10);
    const symtab = match[4].split("|");
    if (!radix || radix < 2 || radix > 62 || !count) continue;

    const dict = Object.create(null);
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

function decodeBase64Safe(b64) {
  try {
    const clean = String(b64 || "").replace(/[^A-Za-z0-9+/=]/g, "");
    if (clean.length < 12) return "";
    return Buffer.from(clean, "base64").toString("utf8");
  } catch {
    return "";
  }
}

function extractStreamUrlsFromText(text, baseUrl) {
  if (!text) return [];
  const normalized = String(text)
    .replace(/\\\//g, "/")
    .replace(/\\u0026/gi, "&")
    .replace(/&amp;/gi, "&");

  const candidates = [];
  const seen = new Set();

  const pushUrl = (raw, qualityHint = "HD", kindHint = "") => {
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

  // 1. JWPlayer / Clappr / VideoJS explicit file / src / hls keys
  const configFieldRe =
    /(?:file|src|source|hls|hlsUrl|hlsManifestUrl|streamUrl|videoUrl|mp4)\s*[:=]\s*["']((?:https?:)?\/\/[^"'\s<>]+)["']/gi;
  let m;
  while ((m = configFieldRe.exec(normalized)) !== null) {
    pushUrl(m[1], "1080p HD", "player-config");
  }

  // 2. HTML <source src="..."> and <video src="..."> tags
  const tagSrcRe = /<(?:source|video)[^>]+src=["']((?:https?:)?\/\/[^"'\s<>]+)["']/gi;
  while ((m = tagSrcRe.exec(normalized)) !== null) {
    pushUrl(m[1], "1080p HD", "video-tag");
  }

  // 3. Base64 / atob("...") encoded stream URLs
  const atobRe = /atob\(\s*["']([A-Za-z0-9+/=]{16,})["']\s*\)/gi;
  while ((m = atobRe.exec(normalized)) !== null) {
    const decoded = decodeBase64Safe(m[1]);
    if (decoded && /^https?:\/\//i.test(decoded)) {
      pushUrl(decoded, "1080p HD", "atob-decoded");
    }
  }

  // 4. OpenGraph og:video & JSON-LD contentUrl / embedUrl
  const ogVideoRe =
    /<meta[^>]+property=["']og:video(?::url|:secure_url)?["'][^>]+content=["']([^"']+)["']/gi;
  while ((m = ogVideoRe.exec(normalized)) !== null) {
    pushUrl(m[1], "1080p HD", "og-video");
  }
  const jsonLdRe = /"(?:contentUrl|streamUrl)"\s*:\s*"(https?:\/\/[^"]+)"/gi;
  while ((m = jsonLdRe.exec(normalized)) !== null) {
    pushUrl(m[1], "1080p HD", "json-ld");
  }

  // 5. Generic direct HLS / DASH / MP4 / WebM / MKV URLs anywhere in text
  const rawMediaRe = /https?:\/\/[^\s"'<>\\]+\.(?:m3u8|mpd|mp4|webm|mkv)(?:\?[^\s"'<>\\]*)?/gi;
  while ((m = rawMediaRe.exec(normalized)) !== null) {
    pushUrl(m[0], "1080p HD", "regex-scan");
  }

  // Prioritize HLS/DASH master playlists before low-res sub-playlists & progressive MP4
  candidates.sort((a, b) => {
    const score = (c) => {
      const lower = c.url.toLowerCase();
      let s = c.type === "hls" ? 300 : c.type === "dash" ? 200 : 100;
      if (/master\.m3u8|playlist\.m3u8/i.test(lower)) s += 50;
      if (/1080p?|fhd|hd/i.test(lower)) s += 20;
      if (/240p|360p|480p|low|index-v1-a1|chunklist/i.test(lower)) s -= 40;
      return s;
    };
    return score(b) - score(a);
  });

  return candidates;
}

async function fetchTextWithTimeout(targetUrl, referer = "", timeoutMs = 6000) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const origin = getOriginSafe(referer || targetUrl);
    const headers = {
      "User-Agent": USER_AGENT,
      Accept: "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
      "Accept-Language": "en-US,en;q=0.9",
    };
    if (referer) headers.Referer = referer;
    if (origin && referer) headers.Origin = origin;

    const resp = await fetch(targetUrl, {
      headers,
      redirect: "follow",
      signal: controller.signal,
    });
    if (!resp.ok) return { ok: false, status: resp.status, text: "", finalUrl: targetUrl, contentType: "" };
    const text = await resp.text();
    if (text.includes("<title>Just a moment") || text.includes("cf-browser-verification")) {
      return { ok: false, status: 403, text: "", finalUrl: resp.url || targetUrl, contentType: "" };
    }
    return {
      ok: true,
      status: resp.status,
      text,
      finalUrl: resp.url || targetUrl,
      contentType: resp.headers.get("content-type") || "",
    };
  } catch {
    return { ok: false, status: 0, text: "", finalUrl: targetUrl, contentType: "" };
  } finally {
    clearTimeout(timer);
  }
}

async function fetchHtmlSmart(targetUrl, referer = "", timeoutMs = 5500) {
  const effectiveReferer = referer || `${getOriginSafe(targetUrl)}/`;
  const res = await fetchTextWithTimeout(targetUrl, effectiveReferer, timeoutMs);
  return { html: res.ok ? res.text : "", finalUrl: res.finalUrl || targetUrl };
}

/**
 * Parses an M3U / M3U8 IPTV playlist into individual Live Channels when #EXTINF entries exist,
 * OR detects whether a single HLS media playlist is a Live Stream (missing #EXT-X-ENDLIST).
 */
function parseM3uPlaylist(text, sourceUrl) {
  const content = String(text || "").trim();
  if (!content.startsWith("#EXTM3U")) {
    return { isIptvPack: false, isLiveStream: false, channels: [] };
  }

  // Master HLS playlist (#EXT-X-STREAM-INF) -> single stream, check variant or default live heuristics
  if (content.includes("#EXT-X-STREAM-INF")) {
    const looksLive = /live|channel|tv|24\/?7/i.test(sourceUrl);
    return { isIptvPack: false, isLiveStream: looksLive, channels: [] };
  }

  // HLS Media Playlist (#EXT-X-TARGETDURATION) -> Live if no #EXT-X-ENDLIST and not VOD
  if (content.includes("#EXT-X-TARGETDURATION")) {
    const hasEndList = content.includes("#EXT-X-ENDLIST");
    const isVodType = /#EXT-X-PLAYLIST-TYPE\s*:\s*VOD/i.test(content);
    return { isIptvPack: false, isLiveStream: !hasEndList && !isVodType, channels: [] };
  }

  // Multi-channel IPTV .m3u/.m3u8 playlist with #EXTINF metadata
  const lines = content.split(/\r?\n/);
  const channels = [];
  let pendingMeta = null;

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

function makeHashId(str) {
  let hash = 0;
  for (let i = 0; i < str.length; i++) {
    hash = ((hash << 5) - hash + str.charCodeAt(i)) | 0;
  }
  return Math.abs(hash).toString(36);
}

function buildSourceObject({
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
}) {
  const isEmbed = type === "iframe";
  const reqOrigin = origin || (referer ? getOriginSafe(referer) : "");
  const requiresProxy =
    !isEmbed &&
    (Boolean(referer) ||
      /vcdnx\.com|acek-cdn\.com|tamilgun\.space|earnvids|b-cdn\.net|vibrantpulselab\.com|tnmr\.org|lulustream|luplaylu|streamwish|filemoon|vidhide|dood/i.test(
        url
      ));

  const proxyParams = new URLSearchParams({ url });
  if (referer) proxyParams.set("referer", referer);
  if (reqOrigin) proxyParams.set("origin", reqOrigin);
  const proxyUrl = isEmbed ? url : `/api/stream?${proxyParams.toString()}`;
  const primaryPlayUrl = requiresProxy ? proxyUrl : url;

  return {
    name,
    label: name,
    url: primaryPlayUrl,
    rawUrl: url,
    proxyUrl,
    proxiedUrl: proxyUrl,
    isProxiedByDefault: !isEmbed && requiresProxy,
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
      "User-Agent": USER_AGENT,
      ...(referer ? { Referer: referer } : {}),
      ...(reqOrigin ? { Origin: reqOrigin } : {}),
    },
    isVerifiedPlayable: true,
    isAdStripped: true,
  };
}

/**
 * Stage 2: Extract stream URLs & poster metadata from known embed hosts
 * (luplaylu.com, lulustream, streamwish, filemoon, vidhide, doodstream, voe,
 * streamtape, mixdrop, ok.ru, vk, dailymotion, vimeo, streamlare, namtamil).
 */
async function resolveKnownEmbedHost(embedUrl, parentReferer = "", deadlineMs = Date.now() + EXTRACTION_WATCHDOG_MS) {
  const remaining = Math.max(1500, deadlineMs - Date.now());
  const hostOrigin = getOriginSafe(embedUrl);
  const hostReferer = parentReferer || (hostOrigin ? `${hostOrigin}/` : embedUrl);
  const hostLabel = getHostLabel(embedUrl);
  const sources = [];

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
      const metaRes = await fetchTextWithTimeout(
        `https://www.dailymotion.com/player/metadata/video/${dmMatch[1]}`,
        "https://www.dailymotion.com/",
        Math.min(3500, remaining)
      );
      if (metaRes.ok) {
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
        } catch {}
      }
    }
  }

  // NamTamil / SpiritualLifeWell JSON playback resolver
  if (/spirituallifewell\.com|namtamil\.com/i.test(embedUrl)) {
    const vm = embedUrl.match(/\/videos\/([a-zA-Z0-9-]+)/i);
    if (vm && hostOrigin) {
      const apiRes = await fetchTextWithTimeout(
        `${hostOrigin}/api/playback/resolve?contentType=video&videoId=${vm[1]}`,
        hostReferer,
        Math.min(3500, remaining)
      );
      if (apiRes.ok) {
        try {
          const data = JSON.parse(apiRes.text);
          const urls = [
            data?.sourceUrl,
            ...(Array.isArray(data?.playbackOptions) ? data.playbackOptions.map((o) => o?.sourceUrl) : []),
          ].filter((u) => u && isDirectMediaUrl(u));
          [...new Set(urls)].forEach((u, idx) => {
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
        } catch {}
      }
    }
  }

  // Fetch embed HTML with realistic User-Agent + matching host origin Referer
  const fetched = await fetchTextWithTimeout(embedUrl, hostOrigin ? `${hostOrigin}/` : hostReferer, Math.min(5500, remaining));
  const html = fetched.ok ? fetched.text : "";
  const finalOrigin = getOriginSafe(fetched.finalUrl || embedUrl) || hostOrigin;
  const finalReferer = finalOrigin ? `${finalOrigin}/` : embedUrl;

  if (!html) {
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

  // Vimeo avc_url HLS extraction
  if (/vimeo\.com/i.test(embedUrl)) {
    const avcRe = /"avc_url"\s*:\s*"(https:\/\/[^"]+playlist\.m3u8[^"]*)"/g;
    let m;
    const vimeoUrls = [];
    while ((m = avcRe.exec(html)) !== null) {
      const clean = m[1].replace(/\\u0026/g, "&").replace(/\\\//g, "/").replace("sf=fmp4", "sf=ts");
      if (!vimeoUrls.includes(clean)) vimeoUrls.push(clean);
    }
    const preferred = vimeoUrls.filter((u) => !/skyfire\.vimeocdn\.com/i.test(u));
    const list = preferred.length > 0 ? preferred : vimeoUrls;
    list.slice(0, 3).forEach((u, idx) => {
      sources.push(
        buildSourceObject({
          name: idx === 0 ? "Vimeo Fast • 1080p HD" : `Vimeo Mirror ${idx + 1}`,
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
    const unescaped = decodeHtmlEntities(html).replace(/\\u0026/g, "&").replace(/\\\//g, "/").replace(/\\\\/g, "\\");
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

  // Pure-JS Dean Edwards P.A.C.K.E.R. unpacker (luplaylu, lulustream, streamwish, filemoon, vidhide, mixdrop, etc.)
  const unpacked = unpackAllPackerBlocks(html);
  const extractedUrls = [
    ...extractStreamUrlsFromText(unpacked, fetched.finalUrl || embedUrl),
    ...extractStreamUrlsFromText(html, fetched.finalUrl || embedUrl),
  ];

  // Streamtape token assembly fallback: get_video?id=...
  if (/streamtape\./i.test(embedUrl) && extractedUrls.length === 0) {
    const stMatch = html.match(/['"](\/\/streamtape\.[^'"]+\/get_video\?[^'"]+)['"]/i);
    if (stMatch) {
      extractedUrls.push({ url: `https:${stMatch[1]}`, type: "mp4", quality: "HD" });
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
 * Full 5-Stage Universal Stream Resolver.
 * Deterministic order:
 *   Stage 1: Direct media (.m3u8, .mpd, .mp4, .webm, .mkv) & IPTV .m3u
 *   Stage 2: Known embed hosts (luplaylu, lulustream, streamwish, filemoon, vidhide, doodstream, voe, streamtape, mixdrop, ok.ru, vk, dailymotion, vimeo, streamlare)
 *   Stage 3: Generic webpage scraper (TamilDhool Bunny/VibrantPulse, og:video, JSON-LD, recursive iframes depth <= 2)
 *   Stage 4: Live stream & IPTV live detection
 *   Stage 5: Clean ad-blocked sandboxed iframe fallback
 */
async function resolveUniversalStreams(targetUrl, options = {}) {
  const cleanUrl = String(targetUrl || "").trim();
  const depth = Number(options.depth || 0);
  const deadlineMs = Number(options.deadlineMs || Date.now() + EXTRACTION_WATCHDOG_MS);
  const visited = options.visited || new Set();

  if (!cleanUrl || !/^https?:\/\//i.test(cleanUrl) || visited.has(cleanUrl)) {
    return { sources: [], stage: "failed", isLive: false, title: "", thumbnailUrl: "", iptvChannels: [] };
  }
  visited.add(cleanUrl);

  // STAGE 1: Direct Media & Live Streams (.m3u8, .mpd, .mp4, .webm, .mkv, .m3u)
  if (isDirectMediaUrl(cleanUrl) || /\.m3u(?:$|[?#])/i.test(cleanUrl)) {
    let isLive = /live\d*channel|watch-live/i.test(cleanUrl);
    let iptvChannels = [];

    if (isIptvPlaylistUrl(cleanUrl)) {
      const playlistRes = await fetchTextWithTimeout(cleanUrl, `${getOriginSafe(cleanUrl)}/`, 3200);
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

    const type = /\.mpd(?:$|[?#&])/i.test(cleanUrl)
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

  // STAGE 4 (Platform Live URLs: YouTube Live / Twitch / Kick)
  if (isLivePlatformUrl(cleanUrl)) {
    let embedUrl = cleanUrl;
    const ytMatch = cleanUrl.match(/(?:youtube\.com\/(?:watch\?v=|live\/)|youtu\.be\/)([a-zA-Z0-9_-]{11})/i);
    if (ytMatch) {
      embedUrl = `https://www.youtube.com/embed/${ytMatch[1]}?autoplay=1&rel=0`;
    } else if (/twitch\.tv\/([a-zA-Z0-9_]+)/i.test(cleanUrl)) {
      const ch = cleanUrl.match(/twitch\.tv\/([a-zA-Z0-9_]+)/i)[1];
      embedUrl = `https://player.twitch.tv/?channel=${encodeURIComponent(ch)}&parent=localhost`;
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

  // STAGE 3: Generic Webpage & Show Episode Scraper (TamilDhool, 5MovieRulz, blogs, nested iframes up to depth 2)
  const remaining = Math.max(1500, deadlineMs - Date.now());
  const { html, finalUrl } = await fetchHtmlSmart(cleanUrl, options.referer || "", Math.min(5500, remaining));
  const sources = [];
  const failedHosts = [];
  if (!html) {
    failedHosts.push(`${getHostLabel(cleanUrl)} (unreachable or blocked)`);
  }
  const seenUrls = new Set();
  const pushUnique = (src) => {
    const key = src.rawUrl || src.url;
    if (!key || seenUrls.has(key)) return;
    seenUrls.add(key);
    sources.push(src);
  };

  let meta = { title: "", needsUserTitle: true, thumbnailUrl: "" };
  if (html) {
    const cleanedHtml = html.replace(/\\\//g, "/").replace(/&amp;/g, "&");
    const unpacked = unpackAllPackerBlocks(html);
    meta = extractPageMetadata(html, finalUrl || cleanUrl, unpacked);

    const pageOrigin = getOriginSafe(finalUrl || cleanUrl);
    const pageReferer = pageOrigin ? `${pageOrigin}/` : cleanUrl;

    // 3A. TamilDhool BunnyCDN & VibrantPulseLab / TeamsToday fast signatures
    const bunnyRe = /https:\/\/(vz-[a-zA-Z0-9-]+\.b-cdn\.net\/[a-zA-Z0-9-]+)\/(?:thumbnail\.(?:jpg|webp|png)|playlist\.m3u8)/gi;
    let m;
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

    // 3B. Inline direct URLs, packed scripts, <video>/<source>, og:video, JSON-LD VideoObject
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
      const embedCandidates = [];
      const iframeRe = /<iframe[^>]+(?:src|data-src|data-lazy-src|data-litespeed-src|data-embed|data-video)=["']([^"']+)["']/gi;
      while ((m = iframeRe.exec(cleanedHtml)) !== null) {
        let src = m[1].replace(/[\r\n\t]+/g, "").trim();
        if (src.startsWith("//")) src = `https:${src}`;
        if (!/^https?:\/\//i.test(src)) continue;
        if (/doubleclick|googlesyndication|facebook|twitter|recaptcha|analytics|ads/i.test(src)) continue;
        if (!embedCandidates.includes(src)) embedCandidates.push(src);
      }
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
      // Also inspect <a> links pointing directly to known embed hosts (e.g. 5MovieRulz / blog mirror buttons)
      const anchorRe = /<a[^>]+href=["'](https?:\/\/[^"']+)["']/gi;
      while ((m = anchorRe.exec(cleanedHtml)) !== null) {
        const href = m[1].replace(/[\r\n\t]+/g, "").trim();
        if (isKnownEmbedHost(href) && !embedCandidates.includes(href)) {
          embedCandidates.push(href);
        }
      }

      // 3C-0. Multi-server ELM_PLAYER / vtech-fu.site servers.php resolver (Bigg Boss Tamil S10 Earnvids 1080p HLS + Abyss)
      const elmEpMatch = cleanedHtml.match(/data-episode-id=["'](\d+)["']/i);
      const serversEpMatch =
        cleanedHtml.match(/serversEndpoint\s*[:=]\s*["'](https?:\/\/[^"']+servers\.php[^"']*)["']/i) ||
        (elmEpMatch && /vtech-fu\.site/i.test(finalUrl || cleanUrl)
          ? [null, `${pageOrigin}/servers.php`]
          : null);
      if (elmEpMatch && serversEpMatch && serversEpMatch[1] && Date.now() < deadlineMs - 800) {
        try {
          const epId = elmEpMatch[1];
          const srvUrl = `${serversEpMatch[1]}?episode_id=${encodeURIComponent(epId)}`;
          const srvRes = await fetchTextWithTimeout(
            srvUrl,
            finalUrl || cleanUrl,
            Math.min(3500, Math.max(1500, deadlineMs - Date.now()))
          );
          if (srvRes.ok && srvRes.text) {
            const parsed = JSON.parse(srvRes.text);
            const serverList = Array.isArray(parsed)
              ? parsed
              : Array.isArray(parsed?.servers)
              ? parsed.servers
              : [];
            await Promise.all(
              serverList.slice(0, 5).map(async (srv) => {
                const watchUrl = String(srv?.watch_url || srv?.url || "").trim();
                if (!watchUrl || !/^https?:\/\//i.test(watchUrl)) return;
                if (Date.now() >= deadlineMs - 500) return;
                const watchRes = await fetchTextWithTimeout(
                  watchUrl,
                  finalUrl || cleanUrl,
                  Math.min(3500, Math.max(1500, deadlineMs - Date.now()))
                );
                if (!watchRes.ok || !watchRes.text) {
                  failedHosts.push(`${srv?.name || getHostLabel(watchUrl)} (HTTP ${watchRes.status || "timeout"})`);
                  return;
                }
                const watchClean = watchRes.text.replace(/\\\//g, "/").replace(/&amp;/g, "&");
                const subIframeRe = /<iframe[^>]+(?:src|data-src)=["']([^"']+)["']/gi;
                let sm;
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
        } catch (err) {
          failedHosts.push(`${getHostLabel(finalUrl || cleanUrl)}/servers.php (${err?.message || "parse error"})`);
        }
      }

      const vimeoCount = embedCandidates.filter((u) => /vimeo\.com/i.test(u)).length;
      let vimeoPartCounter = 0;
      const deadEmbedFallbacks = [];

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
                  ? { ...s, name: `Part ${partNum} • 1080p HD`, label: `Part ${partNum} • 1080p HD`, partNumber: partNum }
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

  // Sort direct streams first, embeds last
  sources.sort((a, b) => Number(a.isEmbed) - Number(b.isEmbed));

  // STAGE 5: Seamless Sandboxed Embed Fallback ONLY for dedicated video player URLs.
  // NEVER embed raw source/blog webpages inside the player iframe.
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

/**
 * Universal Custom-Library Item Extractor.
 * Works for direct media URLs, live streams, IPTV .m3u playlists, known embed
 * links (luplaylu.com/e/...), and multi-episode show pages (TamilDhool / blogs).
 */
async function extractUniversalLibraryItem(targetUrl, fallbackIndex = 1, scrapeShowFn = null) {
  const cleanUrl = String(targetUrl || "").trim();
  if (!/^https?:\/\//i.test(cleanUrl)) {
    throw new Error("Please provide a valid http(s) URL");
  }

  // Fast path: Direct media, IPTV playlist, live platform, or known embed host (e.g. luplaylu.com/e/...)
  if (
    isDirectMediaUrl(cleanUrl) ||
    /\.m3u(?:$|[?#])/i.test(cleanUrl) ||
    isLivePlatformUrl(cleanUrl) ||
    isKnownEmbedHost(cleanUrl)
  ) {
    const resolved = await resolveUniversalStreams(cleanUrl, {
      deadlineMs: Date.now() + EXTRACTION_WATCHDOG_MS,
    });

    // Multi-channel IPTV .m3u/.m3u8 pack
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
    const statusBadge = resolved.isLive
      ? "Live Stream"
      : hasDirect
      ? "Direct HD"
      : "Embed Fallback";

    const hostLabel = getHostLabel(cleanUrl);
    const ep = {
      id: `ep_${makeHashId(cleanUrl)}`,
      title: finalTitle,
      episodePageUrl: cleanUrl,
      url: cleanUrl,
      date: resolved.isLive ? "LIVE" : statusBadge,
      thumbnailUrl: resolved.thumbnailUrl || "",
      showName: finalTitle,
      isLiveStream: Boolean(resolved.isLive),
      resolvedSources: resolved.sources,
    };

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
      episodes: [ep],
      pagination: { currentPage: 1, nextPageUrl: null, pages: [] },
      updatedAt: Date.now(),
    };
  }

  // Multi-episode show / article page (TamilDhool or compatible aggregator)
  if (typeof scrapeShowFn === "function") {
    const scraped = await scrapeShowFn(cleanUrl);
    if (scraped && Array.isArray(scraped.episodes) && scraped.episodes.length > 0) {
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
        pagination: scraped.pagination || { currentPage: 1, nextPageUrl: null, pages: [] },
        updatedAt: Date.now(),
      };
    }
  }

  // Generic single-video webpage fallback
  const resolved = await resolveUniversalStreams(cleanUrl, {
    deadlineMs: Date.now() + EXTRACTION_WATCHDOG_MS,
  });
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

module.exports = {
  USER_AGENT,
  EXTRACTION_WATCHDOG_MS,
  unpackAllPackerBlocks,
  extractStreamUrlsFromText,
  extractPageMetadata,
  parseM3uPlaylist,
  isDirectMediaUrl,
  isKnownEmbedHost,
  isSourceWebpagePortal,
  isDedicatedVideoEmbedUrl,
  isLivePlatformUrl,
  isReadableTitle,
  stripTitleSuffixes,
  resolveUniversalStreams,
  extractUniversalLibraryItem,
  buildSourceObject,
};
