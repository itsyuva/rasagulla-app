/* ============================================================================
   RASAGULLA — STREAMING PLATFORM FOR WEB, MOBILE & SMART TV BROWSERS
   Netflix / Apple TV+ / Prime Video Grade UI, Deterministic Row-Based D-Pad
   Engine, TV Remote KeyCodes, Virtual Cursor Scroll Paddles & HLS Player
   ============================================================================ */

const APP_VERSION = "2.0.0";
const DEFAULT_OTA_REPO = "itsyuva/rasagulla-app";

const ICONS = {
  home: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 9.5L12 3l9 6.5V20a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1V9.5z"/></svg>`,
  tv: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="7" width="20" height="14" rx="2"/><polyline points="17 2 12 7 7 2"/></svg>`,
  film: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="3" width="20" height="18" rx="2"/><line x1="7" y1="3" x2="7" y2="21"/><line x1="17" y1="3" x2="17" y2="21"/><line x1="2" y1="12" x2="22" y2="12"/><line x1="2" y1="7.5" x2="7" y2="7.5"/><line x1="2" y1="16.5" x2="7" y2="16.5"/><line x1="17" y1="7.5" x2="22" y2="7.5"/><line x1="17" y1="16.5" x2="22" y2="16.5"/></svg>`,
  live: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="2.5" fill="currentColor"/><path d="M16.24 7.76a6 6 0 0 1 0 8.49m-8.48-.01a6 6 0 0 1 0-8.49m11.31-2.82a10 10 0 0 1 0 14.14m-14.14 0a10 10 0 0 1 0-14.14"/></svg>`,
  bookmark: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M19 21l-7-5-7 5V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2z"/></svg>`,
  bookmarkFilled: `<svg viewBox="0 0 24 24" fill="currentColor" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M19 21l-7-5-7 5V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2z"/></svg>`,
  search: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>`,
  refresh: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><polyline points="23 4 23 10 17 10"/><polyline points="1 20 1 14 7 14"/><path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15"/></svg>`,
  settings: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>`,
  download: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>`,
  play: `<svg viewBox="0 0 24 24" fill="currentColor"><polygon points="6 3 20 12 6 21 6 3"/></svg>`,
  pause: `<svg viewBox="0 0 24 24" fill="currentColor"><rect x="6" y="4" width="4.5" height="16" rx="1"/><rect x="13.5" y="4" width="4.5" height="16" rx="1"/></svg>`,
  back: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><line x1="19" y1="12" x2="5" y2="12"/><polyline points="12 19 5 12 12 5"/></svg>`,
  chevronLeft: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="15 18 9 12 15 6"/></svg>`,
  chevronRight: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="9 18 15 12 9 6"/></svg>`,
  rewind10: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><polyline points="1 4 1 10 7 10"/><path d="M3.51 15a9 9 0 1 0 2.13-9.36L1 10"/><text x="12" y="15.5" text-anchor="middle" fill="currentColor" stroke="none" font-size="7.5" font-weight="900">10</text></svg>`,
  forward10: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><polyline points="23 4 23 10 17 10"/><path d="M20.49 15a9 9 0 1 1-2.12-9.36L23 10"/><text x="12" y="15.5" text-anchor="middle" fill="currentColor" stroke="none" font-size="7.5" font-weight="900">10</text></svg>`,
  fullscreen: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M8 3H5a2 2 0 0 0-2 2v3m18 0V5a2 2 0 0 0-2-2h-3m0 18h3a2 2 0 0 0 2-2v-3M3 16v3a2 2 0 0 0 2 2h3"/></svg>`,
  fitScreen: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="4" width="20" height="16" rx="2"/><path d="M6 8h4M6 8v4M18 16h-4M18 16v-4"/></svg>`,
  shield: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>`,
  close: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>`,
  sparkle: `<svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 2L14.8 9.2L22 12L14.8 14.8L12 22L9.2 14.8L2 12L9.2 9.2L12 2Z"/></svg>`,
  server: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="2" width="20" height="8" rx="2"/><rect x="2" y="14" width="20" height="8" rx="2"/><line x1="6" y1="6" x2="6.01" y2="6"/><line x1="6" y1="18" x2="6.01" y2="18"/></svg>`,
  edit: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 20h9"/><path d="M16.5 3.5a2.121 2.121 0 1 1 3 3L7 19l-4 1 1-4L16.5 3.5z"/></svg>`,
  moon: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>`,
  speed: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><polyline points="12 7 12 12 15.5 14"/></svg>`,
  volumeOn: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><path d="M15.54 8.46a5 5 0 0 1 0 7.07"/><path d="M19.07 4.93a10 10 0 0 1 0 14.14"/></svg>`,
  volumeMuted: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><line x1="23" y1="9" x2="17" y2="15"/><line x1="17" y1="9" x2="23" y2="15"/></svg>`,
  upload: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" y1="3" x2="12" y2="15"/></svg>`,
  pip: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="4" width="20" height="16" rx="2"/><rect x="12" y="11" width="7" height="6" rx="1" fill="currentColor" stroke="none"/></svg>`,
  subtitles: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="4" width="20" height="16" rx="2"/><path d="M7 15h4M15 15h2M7 11h2M13 11h4"/></svg>`,
  audioTrack: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/></svg>`,
};

function isNativePlatformRuntime() {
  return Boolean(window.RasagullaPlatform?.isNativeApp?.());
}

function isWebPlatformRuntime() {
  return !isNativePlatformRuntime();
}

// Visual left-to-right order across the 10-character staggered 2-row ensemble (9% -> 91%)
const ENSEMBLE_VISUAL_LR_ORDER = [5, 0, 6, 1, 7, 2, 8, 3, 9, 4];

const SOURCE_WEBPAGE_PORTAL_RE =
  /arivumani\.net|tamildhool\.|tamiltvserial\.|5movierulz\.|1tamilcrow\.|tamilgun\.|tamilvip\.|tamildbox\.|tamilblasters\.|vtech-fu\.site|tamils\.click\/watch/i;

function isSourceWebpagePortalUrl(url) {
  const s = String(url || "").trim();
  if (!s) return false;
  if (typeof window.RasagullaExtractor?.isSourceWebpagePortal === "function") {
    return window.RasagullaExtractor.isSourceWebpagePortal(s);
  }
  return SOURCE_WEBPAGE_PORTAL_RE.test(s);
}

function isDedicatedVideoEmbedPlayerUrl(url) {
  const s = String(url || "").trim();
  if (!/^https?:\/\//i.test(s) || isSourceWebpagePortalUrl(s)) return false;
  if (typeof window.RasagullaExtractor?.isDedicatedVideoEmbedUrl === "function") {
    return window.RasagullaExtractor.isDedicatedVideoEmbedUrl(s);
  }
  return /playallu\.xyz|abyssplayer\.com|abysscdn\.com|luplaylu\.com|lulustream|streamwish|filemoon|vidhide|minochinos|filelions|dood|voe\.sx|streamtape|mixdrop|ok\.ru|vk\.com|dailymotion|vimeo\.com|youtube\.com\/embed|\/(?:embed|play|player|e)\//i.test(
    s
  );
}

function filterPlayableStreamSources(sources) {
  if (!Array.isArray(sources)) return [];
  const filtered = sources.filter((src) => {
    if (!src) return false;
    const raw = String(src.rawUrl || src.url || "").trim();
    if (!raw) return false;
    if (src.type === "iframe" && isSourceWebpagePortalUrl(raw)) {
      return false;
    }
    return true;
  });
  // Prioritize direct HLS / MP4 streams strictly ahead of third-party iframe embeds
  return filtered
    .map((src, idx) => ({
      src,
      idx,
      rank:
        src.type === "hls" || /\.m3u8(?:$|[?#])/i.test(String(src.rawUrl || src.url || ""))
          ? 0
          : src.type === "iframe"
          ? 2
          : 1,
    }))
    .sort((a, b) => a.rank - b.rank || a.idx - b.idx)
    .map((x) => x.src);
}

/**
 * Generates an instant inline 16:9 SVG Data-URI poster if any image ever fails to load.
 * Ensures zero broken browser image icons or raw alt text anywhere in the UI.
 */
function buildSvgPosterDataUri(title = "Rasagulla HD", subtitle = "1080P STREAM") {
  const safeTitle = String(title || "Rasagulla HD")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .slice(0, 42);
  const safeSub = String(subtitle || "1080P HD")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .slice(0, 28);

  let hash = 0;
  for (let i = 0; i < safeTitle.length; i++) {
    hash = (hash * 31 + safeTitle.charCodeAt(i)) >>> 0;
  }
  const palettes = [
    ["#1a0912", "#3b0a1e", "#ff2a54"],
    ["#071426", "#0d2847", "#00e5ff"],
    ["#1c1108", "#3d220a", "#ff9e00"],
    ["#0c1a14", "#113628", "#00e676"],
    ["#140c24", "#28154a", "#b388ff"],
  ];
  const [c1, c2, accent] = palettes[hash % palettes.length];

  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 640 360" width="640" height="360">
    <defs>
      <linearGradient id="g" x1="0%" y1="0%" x2="100%" y2="100%">
        <stop offset="0%" stop-color="${c1}"/>
        <stop offset="60%" stop-color="${c2}"/>
        <stop offset="100%" stop-color="#05060a"/>
      </linearGradient>
    </defs>
    <rect width="640" height="360" fill="url(#g)"/>
    <circle cx="520" cy="80" r="160" fill="${accent}" fill-opacity="0.14"/>
    <rect x="28" y="26" width="136" height="28" rx="14" fill="rgba(0,0,0,0.55)" stroke="${accent}" stroke-width="1.5"/>
    <text x="96" y="45" text-anchor="middle" fill="${accent}" font-family="system-ui,sans-serif" font-size="11" font-weight="800" letter-spacing="1">${safeSub}</text>
    <circle cx="320" cy="155" r="34" fill="rgba(229,9,20,0.9)" stroke="#ffffff" stroke-width="2"/>
    <polygon points="312,141 312,169 336,155" fill="#ffffff"/>
    <text x="32" y="292" fill="#ffffff" font-family="system-ui,sans-serif" font-size="23" font-weight="800">${safeTitle}</text>
    <text x="32" y="322" fill="#94a3b8" font-family="system-ui,sans-serif" font-size="13" font-weight="700" letter-spacing="1.2">RASAGULLA • 1080P SMART STREAM</text>
  </svg>`;

  return `data:image/svg+xml;utf8,${encodeURIComponent(svg)}`;
}

// ============================================================================
// 3-TIER THUMBNAIL WATERFALL (TMDB v3 + 7-DAY CACHE + APPLE TV EDITORIAL FALLBACK)
// Zero standing character sprites on show cards or episode thumbnails!
// ============================================================================
const TMDB_CACHE_KEY = "rasagulla_tmdb_cache_v3";
const TMDB_CACHE_TTL_MS = 7 * 24 * 60 * 60 * 1000;
const TMDB_INFLIGHT = new Map();
const TMDB_SHOW_ALIASES = {
  "saregamapa seniors": "Sa Re Ga Ma Pa",
  "super singer season 12": "Super Singer",
  "tamizha tamizha s3": "Tamizha Tamizha",
  "bigg boss tamil": "Bigg Boss Tamil",
  "cooku with comali": "Cooku with Comali",
  "neeya naana": "Neeya Naana",
  "tamil idol": "Tamil Idol",
};
let tmdbLocalCache = loadJsonStorageSafe(TMDB_CACHE_KEY, {});
let tmdbTestState = { testing: false, ok: null, message: "" };

function loadJsonStorageSafe(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch (_) {
    return fallback;
  }
}

function normalizeTmdbMovieName(raw) {
  return String(raw || "")
    .replace(/\[[^\]]*\]/g, " ")
    .replace(/\(\s*(?:19|20)\d{2}\s*\)/g, " ")
    .replace(
      /\b(?:19|20)\d{2}\b|\b(?:hdrip|web-dl|webrip|bluray|dvdscr|pre-?dvd|hdtc|camrip|1080p|720p|480p|x264|x265|hevc|aac|esub|hq|full|movie|watch|online|free|tamil|telugu|hindi|malayalam|kannada|dubbed)\b/gi,
      " "
    )
    .replace(/[|•–—:()[\]]+/g, " ")
    .replace(/\s+/g, " ")
    .trim();
}

function normalizeTmdbShowName(raw, isMovie = false) {
  if (isMovie) return normalizeTmdbMovieName(raw);
  return String(raw || "")
    .replace(/\b\d{1,4}[-/]\d{1,2}[-/]\d{2,4}\b/g, " ")
    .replace(/\b(?:season|series|s)\s*\d+\b/gi, " ")
    .replace(/\b(?:ep|episode)\s*\d+\b/gi, " ")
    .replace(
      /\b(?:vijay\s*tv|star\s*vijay|zee\s*tamil|sun\s*tv|sony\s*vizha|colors\s*tamil|tamil\s*dhool|tamildhool|live\s*24\/?7|watch\s*online|full\s*episode|show|promo)\b/gi,
      " "
    )
    .replace(/[|•–—:()[\]]+/g, " ")
    .replace(/\s+/g, " ")
    .trim();
}

function resolveTmdbQueryAlias(raw, isMovie = false) {
  if (isMovie) return normalizeTmdbMovieName(raw);
  const lowered = String(raw || "").trim().toLowerCase().replace(/\s+/g, " ");
  if (TMDB_SHOW_ALIASES[lowered]) return TMDB_SHOW_ALIASES[lowered];
  const normalized = normalizeTmdbShowName(raw, false);
  const normLower = normalized.toLowerCase();
  if (TMDB_SHOW_ALIASES[normLower]) return TMDB_SHOW_ALIASES[normLower];
  if (normLower.includes("saregamapa") || normLower.includes("sa re ga ma pa")) return "Sa Re Ga Ma Pa";
  if (normLower.includes("super singer")) return "Super Singer";
  if (normLower.includes("tamizha tamizha")) return "Tamizha Tamizha";
  return normalized;
}

function getTmdbCacheKey(showTitle, isMovie = false) {
  const slug = normalizeTmdbShowName(showTitle, isMovie)
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "");
  if (!slug) return "";
  return isMovie ? `mov-${slug}` : slug;
}

function getCachedTmdbArtwork(showTitle, isMovie = false) {
  const key = getTmdbCacheKey(showTitle, isMovie);
  if (!key) return null;
  const entry = tmdbLocalCache[key];
  if (!entry) return null;
  if (Date.now() - (entry.cachedAt || 0) > TMDB_CACHE_TTL_MS) {
    delete tmdbLocalCache[key];
    return null;
  }
  return entry;
}

function persistTmdbCacheEntry(showTitle, entry, isMovie = false) {
  const key = getTmdbCacheKey(showTitle, isMovie);
  if (!key) return;
  tmdbLocalCache[key] = { ...entry, cachedAt: Date.now() };
  try {
    localStorage.setItem(TMDB_CACHE_KEY, JSON.stringify(tmdbLocalCache));
  } catch (_) {}
}

function pickBestTmdbTvMatch(results, cleanName, requireRegional = false, isMovie = false) {
  if (!Array.isArray(results) || !results.length) return null;
  const queryLower = cleanName.toLowerCase();
  let best = null;
  let bestScore = -1e9;
  for (const item of results) {
    const bp = typeof item?.backdrop_path === "string" && item.backdrop_path.startsWith("/") ? item.backdrop_path : null;
    const pp = typeof item?.poster_path === "string" && item.poster_path.startsWith("/") ? item.poster_path : null;
    if (!bp && !pp) continue;
    const isTamil = String(item.original_language || "").toLowerCase() === "ta";
    const isIndian = Array.isArray(item.origin_country) && item.origin_country.includes("IN");
    if (requireRegional && !isTamil && !isIndian) continue;
    let score = 0;
    if (isTamil) score += 100;
    if (isIndian) score += 60;
    const name = String((isMovie ? item.title : item.name) || item.title || item.name || "").toLowerCase();
    const orig = String((isMovie ? item.original_title : item.original_name) || item.original_title || item.original_name || "").toLowerCase();
    if (name === queryLower || orig === queryLower) score += 40;
    else if (name.includes(queryLower) || queryLower.includes(name)) score += 20;
    if (bp) score += 15;
    if (pp) score += 10;
    if (score > bestScore) {
      bestScore = score;
      best = {
        found: true,
        backdropUrl: bp ? `https://image.tmdb.org/t/p/w1280${bp}` : null,
        posterUrl: pp ? `https://image.tmdb.org/t/p/w500${pp}` : null,
        isPosterFallback: !bp && Boolean(pp),
        matchedName: (isMovie ? item.title : item.name) || item.title || item.name || cleanName,
      };
    }
  }
  return best;
}

function formatEpisodeDisplayTitle(ep) {
  const rawTitle = String(ep?.title || "").trim();
  const showName = String(ep?.showName || "").trim();
  const dateStr = String(ep?.date || "").trim();
  if (!rawTitle) return showName || "Episode";
  if (
    dateStr &&
    !rawTitle.includes("—") &&
    !/\b(?:ep(?:isode)?\s*\d+|grand\s*launch|final|finale|promo|special|audition)\b/i.test(rawTitle) &&
    !/\d{1,2}[-/]\d{1,2}[-/]\d{2,4}/.test(rawTitle)
  ) {
    return `${rawTitle} — ${dateStr}`;
  }
  return rawTitle;
}

function formatMovieDisplayTitle(mov) {
  const raw = String(mov?.title || "").trim();
  if (!raw) return "Tamil Movie";
  const cleaned = normalizeTmdbMovieName(raw);
  return cleaned && cleaned.length >= 2 ? cleaned : raw;
}

function resolveEpisodeCoverFallback(showTitle) {
  const normTarget = normalizeTmdbShowName(showTitle).toLowerCase();
  if (!normTarget) return null;

  // 1. Check Custom Library extracted shows first
  const customShows = Array.isArray(state.customLibrary) ? state.customLibrary : [];
  for (const cShow of customShows) {
    if (!cShow) continue;
    const cNorm = normalizeTmdbShowName(cShow.title).toLowerCase();
    if (cNorm !== normTarget && String(cShow.title || "").toLowerCase() !== String(showTitle || "").toLowerCase()) {
      continue;
    }
    const directCover = resolveDirectScrapedImageUrl(cShow.coverArtwork);
    if (directCover) {
      return { found: true, backdropUrl: directCover, posterUrl: null, isPosterFallback: false, source: "episode-fallback" };
    }
    const eps = Array.isArray(cShow.episodes) ? cShow.episodes : [];
    for (const ep of eps) {
      const thumb = resolveDirectScrapedImageUrl(ep?.thumbnailUrl);
      if (thumb) {
        return { found: true, backdropUrl: thumb, posterUrl: null, isPosterFallback: false, source: "episode-fallback" };
      }
    }
  }

  // 2. Check built-in scraped episodes (e.g., Second Love or other regional shows absent from TMDB)
  const allEps = Array.isArray(state.episodes) ? state.episodes : [];
  for (const ep of allEps) {
    if (!ep) continue;
    const epShowNorm = normalizeTmdbShowName(ep.showName).toLowerCase();
    if (epShowNorm !== normTarget && String(ep.showName || "").toLowerCase() !== String(showTitle || "").toLowerCase()) {
      continue;
    }
    const thumb = resolveDirectScrapedImageUrl(ep.thumbnailUrl);
    if (thumb) {
      return { found: true, backdropUrl: thumb, posterUrl: null, isPosterFallback: false, source: "episode-fallback" };
    }
  }
  return null;
}

async function fetchTmdbArtworkDirectOrProxy(rawShowTitle, isMovie = false) {
  const queryName = resolveTmdbQueryAlias(rawShowTitle, isMovie);
  const userCred = String(
    state.tmdbCredential || window.__RASAGULLA_PUBLIC_ENV__?.TMDB_API_KEY || ""
  ).trim();
  const isBearer = userCred.includes(".") || userCred.length > 48;
  const searchSegment = isMovie ? "movie" : "tv";

  // Direct HTTPS TMDB v3 call on BOTH Web and APK (supports v3 API key OR v4 Bearer token directly; never touches /api/fetch)
  if (userCred) {
    const buildUrl = (withRegion) => {
      const params = new URLSearchParams({
        query: queryName,
        include_adult: "false",
        page: "1",
      });
      if (withRegion) params.set("language", "ta-IN");
      if (!isBearer) params.set("api_key", userCred);
      return `https://api.themoviedb.org/3/search/${searchSegment}?${params.toString()}`;
    };
    const fetchOpts = isBearer
      ? { headers: { Authorization: `Bearer ${userCred}`, Accept: "application/json" }, referrerPolicy: "no-referrer" }
      : { referrerPolicy: "no-referrer" };

    const resp1 = await fetch(buildUrl(true), fetchOpts);
    const data1 = await resp1.json().catch(() => ({}));
    if (!resp1.ok) {
      throw new Error(data1?.status_message || `TMDB HTTP ${resp1.status}`);
    }
    let match = pickBestTmdbTvMatch(data1?.results, queryName, true, isMovie);
    let totalCount = Array.isArray(data1?.results) ? data1.results.length : 0;

    if (!match) {
      const resp2 = await fetch(buildUrl(false), fetchOpts);
      const data2 = await resp2.json().catch(() => ({}));
      if (resp2.ok) {
        totalCount = Math.max(totalCount, Array.isArray(data2?.results) ? data2.results.length : 0);
        match = pickBestTmdbTvMatch(data2?.results, queryName, false, isMovie);
      }
      if (!match) {
        match = pickBestTmdbTvMatch(data1?.results, queryName, false, isMovie);
      }
    }

    return {
      configured: true,
      found: Boolean(match?.found),
      backdropUrl: match?.backdropUrl || null,
      posterUrl: match?.posterUrl || null,
      isPosterFallback: Boolean(match?.isPosterFallback),
      count: totalCount,
      matchedName: match?.matchedName || data1?.results?.[0]?.title || data1?.results?.[0]?.name || queryName,
    };
  }

  // On Native APK without user-supplied TMDB key, skip Vercel /api/tmdb call cleanly
  if (isNativePlatformRuntime()) {
    return {
      configured: false,
      found: false,
      backdropUrl: null,
      posterUrl: null,
      isPosterFallback: false,
      count: 0,
      matchedName: queryName,
    };
  }

  // Optional Vercel server-env TMDB helper when server-side TMDB_API_KEY is configured in Vercel
  const resp = await fetch(`/api/tmdb?title=${encodeURIComponent(queryName)}${isMovie ? "&type=movie" : ""}`);
  const data = await resp.json().catch(() => ({}));
  if (!resp.ok) {
    throw new Error(data?.error || `TMDB HTTP ${resp.status}`);
  }
  const hasBackdrop = Boolean(data?.backdropUrl);
  const hasPoster = Boolean(data?.posterUrl);
  return {
    configured: data?.configured !== false,
    found: Boolean(data?.found && (hasBackdrop || hasPoster)),
    backdropUrl: data?.backdropUrl || null,
    posterUrl: data?.posterUrl || null,
    isPosterFallback: !hasBackdrop && hasPoster,
    count: data?.found ? 1 : 0,
    matchedName: data?.matchedName || queryName,
  };
}

function applyResolvedArtworkToDom(key, entry) {
  if (!entry?.found) return;
  document.querySelectorAll(`[data-tmdb-key="${CSS.escape(key)}"]`).forEach((host) => {
    if (host.tagName === "IMG") return;
    const preferPortrait = host.getAttribute("data-tmdb-shape") === "poster";
    const url = preferPortrait
      ? entry.posterUrl || entry.backdropUrl
      : entry.backdropUrl || entry.posterUrl;
    if (!url) return;
    const usePosterCrop = !preferPortrait && !entry.backdropUrl && Boolean(entry.posterUrl);
    const img = document.createElement("img");
    img.src = url;
    img.alt = "";
    img.loading = "lazy";
    img.decoding = "async";
    img.referrerPolicy = "no-referrer";
    if (usePosterCrop) img.className = "tmdb-poster-top-crop";
    img.dataset.fallbackStage = "2";
    img.onerror = () => {
      img.remove();
    };
    const ed = host.querySelector(".editorial-fallback-card");
    if (ed) ed.remove();
    host.insertBefore(img, host.firstChild);
  });
}

function requestTmdbArtworkForShow(showTitle, onResolved, isMovie = false) {
  const clean = normalizeTmdbShowName(showTitle, isMovie);
  const key = getTmdbCacheKey(showTitle, isMovie);
  if (!clean || !key) return;
  const cached = getCachedTmdbArtwork(showTitle, isMovie);
  if (cached) {
    if (cached.found && onResolved) onResolved(cached);
    return;
  }
  if (TMDB_INFLIGHT.has(key)) {
    if (onResolved) TMDB_INFLIGHT.get(key).then((res) => res?.found && onResolved(res));
    return;
  }
  const p = fetchTmdbArtworkDirectOrProxy(showTitle, isMovie)
    .then((data) => {
      let entry = {
        found: Boolean(data?.found && (data?.backdropUrl || data?.posterUrl)),
        backdropUrl: data?.backdropUrl || null,
        posterUrl: data?.posterUrl || null,
        isPosterFallback: Boolean(data?.isPosterFallback),
      };
      // If TMDB has no artwork (regional/new show like Second Love or Custom Library), pull latest episode thumbnail
      if (!entry.found && !isMovie) {
        const epFallback = resolveEpisodeCoverFallback(showTitle);
        if (epFallback) {
          entry = epFallback;
        }
      }
      if (entry.found || data?.configured !== false) {
        persistTmdbCacheEntry(showTitle, entry, isMovie);
      }
      if (entry.found) {
        applyResolvedArtworkToDom(key, entry);
        if (onResolved) onResolved(entry);
      }
      return entry;
    })
    .catch(() => {
      const epFallback = !isMovie ? resolveEpisodeCoverFallback(showTitle) : null;
      if (epFallback) {
        persistTmdbCacheEntry(showTitle, epFallback, false);
        applyResolvedArtworkToDom(key, epFallback);
        if (onResolved) onResolved(epFallback);
        return epFallback;
      }
      return null;
    })
    .finally(() => {
      TMDB_INFLIGHT.delete(key);
    });
  TMDB_INFLIGHT.set(key, p);
}

function getChannelEditorialClass(channelOrShow) {
  const meta = SHOW_METADATA[channelOrShow];
  const ch = String(meta?.channel || channelOrShow || "").toLowerCase();
  if (/vijay|bigg\s*boss|super\s*singer|cooku|neeya|second\s*love/.test(ch)) return "editorial-ch-vijay";
  if (/zee|saregama|tamizha|dance\s*jodi/.test(ch)) return "editorial-ch-zee";
  if (/sony|master\s*chef|tamil\s*idol/.test(ch)) return "editorial-ch-sony";
  return "";
}

function buildEditorialFallbackMarkup(showTitle = "Rasagulla", channelName = "", episodeBadge = "") {
  const safeTitle = escapeHtml(showTitle || "Rasagulla");
  const chClass = getChannelEditorialClass(channelName || showTitle);
  return `
    <div class="editorial-fallback-card ${chClass}">
      <div class="editorial-fallback-title">${safeTitle}</div>
    </div>
    ${episodeBadge ? `<div class="media-thumb-vignette"></div><span class="episode-date-glass-badge">${escapeHtml(episodeBadge)}</span>` : ""}
  `;
}

function upgradeArtworkUrlWithFallback(rawUrl) {
  const url = String(rawUrl || "").trim();
  if (!url) return { primary: "", fallback: "", isYtMaxres: false };

  // Upgrade YouTube 4:3 hqdefault.jpg (black bars) to 16:9 maxresdefault with mqdefault fallback
  const ytMatch = url.match(/^(https?:\/\/i\.ytimg\.com\/vi\/[A-Za-z0-9_-]+\/)hqdefault\.jpg(\?.*)?$/i);
  if (ytMatch) {
    return {
      primary: `${ytMatch[1]}maxresdefault.jpg${ytMatch[2] || ""}`,
      fallback: `${ytMatch[1]}mqdefault.jpg${ytMatch[2] || ""}`,
      isYtMaxres: true,
    };
  }

  // Strip WordPress -230x150 thumbnail suffix from arivumani.net URLs (direct or via /api/image) with safe fallback
  if (/arivumani\.net/i.test(url) && /-230x150(?=\.(?:jpe?g|png|webp)|%2E)/i.test(url)) {
    const upgraded = url.replace(/-230x150(?=(?:\.|%2E)(?:jpe?g|png|webp))/i, "");
    if (upgraded !== url) {
      return { primary: upgraded, fallback: url, isYtMaxres: false };
    }
  }

  return { primary: url, fallback: "", isYtMaxres: false };
}

function renderTieredThumbnailMarkup({
  rawUrl,
  showTitle,
  channelName = "",
  episodeBadge = "",
  preferPortrait = false,
  isMovie = false,
  eager = false,
}) {
  const tmdbKey = getTmdbCacheKey(showTitle, isMovie);
  const meta = isMovie ? null : SHOW_METADATA[showTitle];
  const primary = resolveDirectScrapedImageUrl(rawUrl);
  const cachedTmdb = getCachedTmdbArtwork(showTitle, isMovie);
  const tmdbUrl = cachedTmdb?.found
    ? preferPortrait
      ? cachedTmdb.posterUrl || cachedTmdb.backdropUrl
      : cachedTmdb.backdropUrl || cachedTmdb.posterUrl
    : null;
  const isPosterTopCrop = Boolean(!primary && !preferPortrait && cachedTmdb?.found && !cachedTmdb.backdropUrl && cachedTmdb.posterUrl);
  const metaPoster =
    meta?.poster && !meta.poster.startsWith("/sprites/") ? resolveDirectScrapedImageUrl(meta.poster) : null;

  const chosenRaw = primary || tmdbUrl || metaPoster;
  if (!primary && !cachedTmdb && tmdbKey) {
    // Trigger background TMDB + episode-cover lookup (updates DOM smoothly when resolved)
    setTimeout(() => requestTmdbArtworkForShow(showTitle, null, isMovie), 10);
  }

  if (chosenRaw) {
    const upgraded = upgradeArtworkUrlWithFallback(chosenRaw);
    const chosenUrl = upgraded.primary || chosenRaw;
    const isParentBackdropFallback = !primary && Boolean(tmdbUrl || metaPoster);
    return `
      <img
        src="${escapeAttr(chosenUrl)}"
        alt=""
        ${eager ? 'loading="eager"' : 'loading="lazy"'}
        decoding="async"
        referrerpolicy="no-referrer"
        ${isPosterTopCrop ? 'class="tmdb-poster-top-crop"' : ""}
        ${upgraded.fallback ? `data-upgrade-fallback="${escapeAttr(upgraded.fallback)}"` : ""}
        ${upgraded.isYtMaxres ? 'data-yt-maxres="1" onload="if(this.dataset.ytMaxres && this.naturalWidth<=120 && this.dataset.upgradeFallback){ delete this.dataset.ytMaxres; this.dataset.upgradeFallbackUsed=\'1\'; this.src=this.dataset.upgradeFallback; }"' : ""}
        data-tmdb-key="${escapeAttr(tmdbKey)}"
        data-tmdb-shape="${preferPortrait ? "poster" : "backdrop"}"
        data-tmdb-type="${isMovie ? "movie" : "tv"}"
        data-ep-badge="${escapeAttr(episodeBadge)}"
        onerror="window.__onImgErr(this, '${escapeAttr(showTitle)}', '${escapeAttr(channelName)}', ${isMovie ? "true" : "false"})"
      />
      ${
        isParentBackdropFallback && episodeBadge
          ? `<div class="media-thumb-vignette"></div><span class="episode-date-glass-badge">${escapeHtml(episodeBadge)}</span>`
          : ""
      }
    `;
  }

  return buildEditorialFallbackMarkup(showTitle, channelName, episodeBadge);
}

// 3-Tier Thumbnail Error Handler: Tier 0 Upgrade Fallback -> Tier 1 Scraped -> Tier 2 TMDB Backdrop/Poster -> Tier 3 Editorial Fallback
window.__onImgErr = function (imgEl, showTitle, channelName, isMovieArg = false) {
  if (!imgEl) return;
  if (imgEl.dataset.upgradeFallback && !imgEl.dataset.upgradeFallbackUsed) {
    imgEl.dataset.upgradeFallbackUsed = "1";
    delete imgEl.dataset.ytMaxres;
    const fb = imgEl.dataset.upgradeFallback;
    if (fb && imgEl.src !== fb) {
      imgEl.src = fb;
      return;
    }
  }
  const isMovie = Boolean(isMovieArg || imgEl.dataset.tmdbType === "movie");
  const stage = Number(imgEl.dataset.fallbackStage || "0");
  const preferPortrait = imgEl.dataset.tmdbShape === "poster";
  const epBadge = imgEl.dataset.epBadge || "";
  if (stage === 0) {
    imgEl.dataset.fallbackStage = "1";
    const cached = getCachedTmdbArtwork(showTitle, isMovie);
    const tmdbUrl = cached?.found
      ? preferPortrait
        ? cached.posterUrl || cached.backdropUrl
        : cached.backdropUrl || cached.posterUrl
      : null;
    if (tmdbUrl && imgEl.src !== tmdbUrl) {
      if (!preferPortrait && !cached.backdropUrl && cached.posterUrl) {
        imgEl.classList.add("tmdb-poster-top-crop");
      }
      imgEl.src = tmdbUrl;
      return;
    }
    const meta = isMovie ? null : SHOW_METADATA[showTitle];
    if (meta?.poster && !meta.poster.startsWith("/sprites/")) {
      const safeMeta = resolveDirectScrapedImageUrl(meta.poster);
      if (safeMeta && imgEl.src !== safeMeta) {
        imgEl.src = safeMeta;
        return;
      }
    }
    requestTmdbArtworkForShow(showTitle, null, isMovie);
  }
  if (stage >= 2) return;
  imgEl.dataset.fallbackStage = "2";
  const wrap = imgEl.parentElement;
  if (wrap && !wrap.querySelector(".editorial-fallback-card")) {
    imgEl.style.display = "none";
    wrap.insertAdjacentHTML("afterbegin", buildEditorialFallbackMarkup(showTitle, channelName, epBadge));
  }
};

function isEpisodeFromToday(dateStr) {
  if (!dateStr) return false;
  const s = String(dateStr).trim();
  if (/\btoday\b/i.test(s)) return true;
  const now = new Date();
  const dd = String(now.getDate()).padStart(2, "0");
  const mm = String(now.getMonth() + 1).padStart(2, "0");
  const yyyy = String(now.getFullYear());
  const variants = [
    `${dd}-${mm}-${yyyy}`,
    `${yyyy}-${mm}-${dd}`,
    `${dd}/${mm}/${yyyy}`,
    `${now.getDate()}-${now.getMonth() + 1}-${yyyy}`,
  ];
  return variants.some((v) => s.includes(v));
}

function hasNewEpisodeForShow(showName) {
  if (!showName) return false;
  if (showName === "Rasagulla") {
    return (state.customLibrary || []).some((c) =>
      (c.episodes || []).some((ep) => !ep.isLiveStream && !isEpisodeWatched(ep.id) && isEpisodeFromToday(ep.date || ep.title))
    );
  }
  if (showName === "Movie Catalog") return false;
  return (state.episodes || []).some(
    (ep) =>
      ep.showName === showName &&
      !ep.isLiveStream &&
      !isEpisodeWatched(ep.id) &&
      isEpisodeFromToday(ep.date || ep.title)
  );
}

// Verified HTTP-200 Official Posters & Unified Multi-Season Catalog (Silent Mirror Failover)
const SHOW_METADATA = {
  "Bigg Boss Tamil": {
    id: "Bigg Boss Tamil",
    shortTitle: "Bigg Boss Tamil",
    channel: "Vijay TV",
    tagline: "Vijay Sethupathi • 24/7 Live & Daily Episodes",
    eyebrow: "SEASON 10 · VIJAY SETHUPATHI",
    badge: "Vijay TV • 24/7 Live & S10",
    poster: "https://arivumani.net/wp-content/uploads/2026/09/bigg-boss-live--230x150.jpg",
    accent: "#FF3B30",
    seasons: [
      {
        id: "s10",
        label: "Season 10",
        categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
          backup: "https://arivumani.net/category/bigg-boss-tamil-season-10/",
        },
        mirrorUrls: [
          "https://arivumani.net/category/bigg-boss-tamil-season-10/",
          "https://tamilsiragu.com/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
          "https://www.tamiltvserial.com/category/vijay-tv/vijay-tv-shows/bigg-boss-tamil-season-10/",
        ],
        year: "2026",
      },
      {
        id: "s9",
        label: "Season 9",
        categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-9/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-9/",
          tamilsiragu: "https://tamilsiragu.com/?s=bigg+boss+tamil+season+9",
          backup: "https://arivumani.net/categories/bigg-boss-tamil-season-9/",
        },
        mirrorUrls: ["https://arivumani.net/categories/bigg-boss-tamil-season-9/"],
        year: "2025",
      },
      {
        id: "bb_common",
        label: "Common Man Specials",
        categoryUrl: "https://arivumani.net/categories/bigg-boss-the-common-man/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
          backup: "https://arivumani.net/categories/bigg-boss-the-common-man/",
        },
        mirrorUrls: [],
        year: "2026",
      },
    ],
  },
  "Super Singer Season 12": {
    id: "Super Singer Season 12",
    shortTitle: "Super Singer S12",
    channel: "Vijay TV",
    tagline: "Anirudh Ravichander • Musical Battle Season 12",
    eyebrow: "SEASON 12 · ANIRUDH RAVICHANDER",
    badge: "Vijay TV • Season 12",
    poster: "https://arivumani.net/wp-content/uploads/2026/11/sss12.jpg-230x150.webp",
    accent: "#00E5FF",
    seasons: [
      {
        id: "ss12_p1",
        label: "Season 12 (Latest)",
        categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-12/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-12/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
          backup: "https://arivumani.net/categories/super-singer-s12/",
        },
        mirrorUrls: [
          "https://arivumani.net/categories/super-singer-s12/",
          "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
          "https://www.tamiltvserial.com/category/vijay-tv/vijay-tv-shows/super-singer-season-12/",
        ],
        year: "2026",
      },
      {
        id: "ssj_11",
        label: "Super Singer Jr 11",
        categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
          backup: "https://arivumani.net/categories/super-singer-junior-11/",
        },
        mirrorUrls: ["https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/", "https://arivumani.net/categories/super-singer-junior-11/"],
        year: "2026",
      },
      {
        id: "ss_11",
        label: "Super Singer 11",
        categoryUrl: "https://arivumani.net/categories/super-singer-s11/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-11/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
          backup: "https://arivumani.net/categories/super-singer-s11/",
        },
        mirrorUrls: ["https://arivumani.net/categories/super-singer-s11/", "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/"],
        year: "2025",
      },
    ],
  },
  "Second Love": {
    id: "Second Love",
    shortTitle: "Second Love",
    channel: "Vijay TV",
    tagline: "Samantha • Vijay TV Romantic Reality Show",
    eyebrow: "VIJAY TV · SAMANTHA",
    badge: "Vijay TV • Show",
    poster: "https://arivumani.net/wp-content/uploads/2026/07/2nd-love-230x150.jpg",
    accent: "#FF4D94",
    seasons: [
      {
        id: "sl_p1",
        label: "Latest Episodes",
        categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/second-love/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/second-love/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/second-love/",
          backup: "https://arivumani.net/categories/second-love/",
        },
        mirrorUrls: ["https://tamilsiragu.com/vijay-tv/vijay-tv-show/second-love/", "https://arivumani.net/categories/second-love/"],
        year: "2026",
      },
      {
        id: "sl_p2",
        label: "Older Episodes (Page 2)",
        categoryUrl: "https://arivumani.net/categories/second-love/page/2/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/second-love/page/2/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/second-love/page/2/",
          backup: "https://arivumani.net/categories/second-love/page/2/",
        },
        mirrorUrls: [],
        year: "2026",
      },
    ],
  },
  "SaReGaMaPa Seniors": {
    id: "SaReGaMaPa Seniors",
    shortTitle: "SaReGaMaPa Seniors",
    channel: "Zee Tamil",
    tagline: "Ilaiyaraaja • Zee Tamil Classic Vocal Showdown",
    eyebrow: "ZEE TAMIL · ILAIYARAAJA",
    badge: "Zee Tamil • Seniors",
    poster: "https://arivumani.net/wp-content/uploads/2026/10/images-3-230x150.jpeg",
    accent: "#FFB300",
    seasons: [
      {
        id: "srgmp_s6",
        label: "Season 6 (Latest)",
        categoryUrl: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-seniors/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-seniors/",
          tamilsiragu: "https://tamilsiragu.com/?s=saregamapa",
          backup: "https://arivumani.net/categories/saregamapa-seniors-s6/",
        },
        mirrorUrls: ["https://tamilsiragu.com/?s=saregamapa", "https://arivumani.net/categories/saregamapa-seniors-s6/"],
        year: "2026",
      },
      {
        id: "srgmp_s5",
        label: "Season 5",
        categoryUrl: "https://arivumani.net/categories/saregamapa-seniors-s5/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-seniors/",
          tamilsiragu: "https://tamilsiragu.com/?s=saregamapa+seniors",
          backup: "https://arivumani.net/categories/saregamapa-seniors-s5/",
        },
        mirrorUrls: [],
        year: "2025",
      },
      {
        id: "srgmp_lc5",
        label: "Little Champs S5",
        categoryUrl: "https://arivumani.net/categories/saregamapa-little-champs-s5/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/sa-re-ga-ma-pa-lil-champs/",
          tamilsiragu: "https://tamilsiragu.com/?s=little+champs",
          backup: "https://arivumani.net/categories/saregamapa-little-champs-s5/",
        },
        mirrorUrls: [],
        year: "2025",
      },
    ],
  },
  "Tamizha Tamizha S3": {
    id: "Tamizha Tamizha S3",
    shortTitle: "Tamizha Tamizha S3",
    channel: "Zee Tamil",
    tagline: "Suriya • Zee Tamil High-Impact Social Debates",
    eyebrow: "SEASON 3 · SURIYA",
    badge: "Zee Tamil • Season 3",
    poster: "https://arivumani.net/wp-content/uploads/2025/10/Tamizha-Tamizha-S3-12-10-2025-230x150.webp",
    accent: "#38BDF8",
    seasons: [
      {
        id: "tt3_p1",
        label: "Season 3 (Latest)",
        categoryUrl: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
          tamilsiragu: "https://tamilsiragu.com/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
          backup: "https://arivumani.net/categories/tamizha-tamizha-s3/",
        },
        mirrorUrls: [
          "https://tamilsiragu.com/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
          "https://arivumani.net/categories/tamizha-tamizha-s3/",
          "https://www.tamiltvserial.com/category/zee-tamil/zee-tamil-tv-shows/tamizha-tamizha/",
        ],
        year: "2026",
      },
      {
        id: "tt3_p2",
        label: "Season 3 (Page 2)",
        categoryUrl: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/page/2/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/page/2/",
          tamilsiragu: "https://tamilsiragu.com/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/page/2/",
          backup: "https://arivumani.net/categories/tamizha-tamizha-s3/page/2/",
        },
        mirrorUrls: ["https://arivumani.net/categories/tamizha-tamizha-s3/page/2/"],
        year: "2026",
      },
    ],
  },
  "Tamil Idol": {
    id: "Tamil Idol",
    shortTitle: "Tamil Idol",
    channel: "Sony Vizha",
    tagline: "A.R. Rahman • Sony Vizha Premier Singing Arena",
    eyebrow: "SONY VIZHA · A.R. RAHMAN",
    badge: "Sony Vizha • Music",
    poster: "https://i.ytimg.com/vi/YRAmpYpc6_U/hqdefault.jpg",
    accent: "#A855F7",
    seasons: [
      {
        id: "ti_p1",
        label: "Full Episodes",
        categoryUrl: "https://www.tamildhool.tech/sony-vizha/sony-vizha-shows/tamil-idol/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/sony-vizha/sony-vizha-shows/tamil-idol/",
          tamilsiragu: "https://tamilsiragu.com/sony-vizha/sony-vizha-shows/tamil-idol/",
          backup: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLUNoh9IdYwmQ",
        },
        mirrorUrls: [
          "https://tamilsiragu.com/sony-vizha/sony-vizha-shows/tamil-idol/",
          "https://www.youtube.com/feeds/videos.xml?playlist_id=PLUNoh9IdYwmQ",
        ],
        year: "2026",
      },
      {
        id: "ti_p2",
        label: "Auditions & Performances",
        categoryUrl: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLaT-G1REBs7I",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/sony-vizha/sony-vizha-shows/tamil-idol/",
          tamilsiragu: "https://tamilsiragu.com/sony-vizha/sony-vizha-shows/tamil-idol/",
          backup: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLaT-G1REBs7I",
        },
        mirrorUrls: ["https://www.youtube.com/feeds/videos.xml?playlist_id=PLCYO7Y7_mTMI"],
        year: "2026",
      },
    ],
  },
  "Cooku with Comali": {
    id: "Cooku with Comali",
    shortTitle: "Cooku with Comali",
    channel: "Vijay TV",
    tagline: "Vadivelu • Non-Stop Kitchen Comedy Madness",
    eyebrow: "SEASON 7 · VADIVELU",
    badge: "Vijay TV • Season 7",
    poster: "https://arivumani.net/wp-content/uploads/2026/04/COOKU-WITH-COMALI-230x150.webp",
    accent: "#FF7A00",
    seasons: [
      {
        id: "cwc_s7",
        label: "Season 7",
        categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
          backup: "https://arivumani.net/categories/cooku-with-comali-season-7/",
        },
        mirrorUrls: [
          "https://tamilsiragu.com/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
          "https://arivumani.net/categories/cooku-with-comali-season-7/",
          "https://www.tamiltvserial.com/category/vijay-tv/vijay-tv-shows/cooku-with-comali/",
        ],
        year: "2026",
      },
      {
        id: "cwc_archive",
        label: "Earlier Seasons",
        categoryUrl: "https://arivumani.net/categories/cooku-with-comali/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
          backup: "https://arivumani.net/categories/cooku-with-comali/",
        },
        mirrorUrls: [],
        year: "2025",
      },
    ],
  },
  "Neeya Naana": {
    id: "Neeya Naana",
    shortTitle: "Neeya Naana",
    channel: "Vijay TV",
    tagline: "Kamal Haasan • Iconic Unfiltered Social Debates",
    eyebrow: "VIJAY TV · KAMAL HAASAN",
    badge: "Vijay TV • Debates",
    poster: "https://arivumani.net/wp-content/uploads/2025/11/neeja-nana-230x150.webp",
    accent: "#60A5FA",
    seasons: [
      {
        id: "nn_2026",
        label: "2026 Latest Debates",
        categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/neeya-naana/",
          backup: "https://arivumani.net/categories/neeya-naana/",
        },
        mirrorUrls: [
          "https://tamilsiragu.com/vijay-tv/vijay-tv-show/neeya-naana/",
          "https://arivumani.net/categories/neeya-naana/",
          "https://www.tamiltvserial.com/category/vijay-tv/vijay-tv-shows/neeya-naana/",
        ],
        year: "2026",
      },
      {
        id: "nn_2026_p2",
        label: "2026 Debates (Page 2)",
        categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/page/2/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/page/2/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/neeya-naana/page/2/",
          backup: "https://arivumani.net/categories/neeya-naana/page/2/",
        },
        mirrorUrls: ["https://arivumani.net/categories/neeya-naana/page/2/"],
        year: "2026",
      },
    ],
  },
  "Dance Jodi Dance": {
    id: "Dance Jodi Dance",
    shortTitle: "Dance Jodi Dance",
    channel: "Zee Tamil",
    tagline: "Zee Tamil • High-Octane Dance Competition",
    badge: "Zee Tamil • Dance",
    poster: "https://arivumani.net/wp-content/uploads/2026/08/djd-230x150.webp",
    accent: "#F43F5E",
    seasons: [
      {
        id: "djd_p1",
        label: "Latest Episodes",
        categoryUrl: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/",
          tamilsiragu: "https://tamilsiragu.com/zee-tamil/zee-tamil-show/dance-jodi-dance/",
          backup: "https://arivumani.net/categories/dance-jodi-dance/",
        },
        mirrorUrls: [
          "https://tamilsiragu.com/zee-tamil/zee-tamil-show/dance-jodi-dance/",
          "https://arivumani.net/categories/dance-jodi-dance/",
        ],
        year: "2026",
      },
      {
        id: "djd_p2",
        label: "Older Episodes (Page 2)",
        categoryUrl: "https://arivumani.net/categories/dance-jodi-dance/page/2/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/page/2/",
          tamilsiragu: "https://tamilsiragu.com/zee-tamil/zee-tamil-show/dance-jodi-dance/page/2/",
          backup: "https://arivumani.net/categories/dance-jodi-dance/page/2/",
        },
        mirrorUrls: [],
        year: "2026",
      },
    ],
  },
  "Celebrity MasterChef Tamil": {
    id: "Celebrity MasterChef Tamil",
    shortTitle: "MasterChef Tamil",
    channel: "Sony Vizha",
    tagline: "Culinary Battles • High-Heat Kitchen Drama",
    badge: "Sony Vizha • 2026 HD",
    poster: "https://i.ytimg.com/vi/gHXYs5Tjnxs/hqdefault.jpg",
    accent: "#FF8A00",
    seasons: [
      {
        id: "cmc_s1",
        label: "Season 1 (Full Episodes)",
        categoryUrl: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLMe34SE8ZYjE",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/?s=masterchef+tamil",
          tamilsiragu: "https://tamilsiragu.com/?s=masterchef",
          backup: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLMe34SE8ZYjE",
        },
        mirrorUrls: [],
        year: "2026",
      },
      {
        id: "cmc_clips",
        label: "Kitchen Highlights & Challenges",
        categoryUrl: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLS5EjVKHs7Eo",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/?s=masterchef+tamil",
          tamilsiragu: "https://tamilsiragu.com/?s=masterchef",
          backup: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLS5EjVKHs7Eo",
        },
        mirrorUrls: [],
        year: "2026",
      },
    ],
  },
};

/**
 * Staggered 2-Row 10-Character Ensemble Formation (Transparent 2x6 Sprites at 60 FPS)
 * Back Row (stageRow 0, cols 0..4): Ilaiyaraaja, A.R. Rahman, Suriya, Anirudh, Kamal Haasan
 * Front Row (stageRow 1, cols 0..4): Vadivelu, Samantha, Thalapathy Vijay (center), Vijay Sethupathi, Rasagulla
 */
const HERO_CHARACTERS = [
  // BACK ROW (row 0, bottom: 5%, scale: 0.90) — interleaved cleanly into front-row shoulder gaps
  {
    id: "char_saregama",
    title: "SaReGaMaPa Seniors",
    subtitle: "Ilaiyaraaja • Zee Tamil Classic Voices",
    spriteUrl: "/sprites/saregama.webp",
    accentHex: "#FFB300",
    rimGlow: "drop-shadow(0 0 10px rgba(255,179,0,0.42))",
    stageRow: 0,
    stageCol: 0,
    leftPct: 18,
    targetShow: "SaReGaMaPa Seniors",
    targetTab: "shows",
  },
  {
    id: "char_tamilidol",
    title: "Tamil Idol",
    subtitle: "A.R. Rahman • Sony Vizha Premier Music",
    spriteUrl: "/sprites/tamilidol.webp",
    accentHex: "#A855F7",
    rimGlow: "drop-shadow(0 0 10px rgba(168,85,247,0.42))",
    stageRow: 0,
    stageCol: 1,
    leftPct: 36,
    targetShow: "Tamil Idol",
    targetTab: "shows",
  },
  {
    id: "char_tamizha",
    title: "Tamizha Tamizha S3",
    subtitle: "Suriya • Zee Tamil High-Voltage Debates",
    spriteUrl: "/sprites/tamizha.webp",
    accentHex: "#38BDF8",
    rimGlow: "drop-shadow(0 0 10px rgba(56,189,248,0.42))",
    stageRow: 0,
    stageCol: 2,
    leftPct: 55,
    targetShow: "Tamizha Tamizha S3",
    targetTab: "shows",
  },
  {
    id: "char_supersinger",
    title: "Super Singer Season 12",
    subtitle: "Anirudh Ravichander • Vijay TV Musical Battle",
    spriteUrl: "/sprites/supersinger.webp",
    accentHex: "#00E5FF",
    rimGlow: "drop-shadow(0 0 10px rgba(0,229,255,0.42))",
    stageRow: 0,
    stageCol: 3,
    leftPct: 73,
    targetShow: "Super Singer Season 12",
    targetTab: "shows",
  },
  {
    id: "char_neeyanaana",
    title: "Neeya Naana",
    subtitle: "Kamal Haasan • Iconic Sunday Debates",
    spriteUrl: "/sprites/neeyanaana.webp",
    accentHex: "#60A5FA",
    rimGlow: "drop-shadow(0 0 10px rgba(96,165,250,0.42))",
    stageRow: 0,
    stageCol: 4,
    leftPct: 91,
    targetShow: "Neeya Naana",
    targetTab: "shows",
  },
  // FRONT ROW (row 1, bottom: 0%, scale: 1.0)
  {
    id: "char_cwc",
    title: "Cooku with Comali",
    subtitle: "Vadivelu • Fiery Kitchen Comedy S7",
    spriteUrl: "/sprites/cwc.webp",
    accentHex: "#FF7A00",
    rimGlow: "drop-shadow(0 0 10px rgba(255,122,0,0.42))",
    stageRow: 1,
    stageCol: 0,
    leftPct: 9,
    targetShow: "Cooku with Comali",
    targetTab: "shows",
  },
  {
    id: "char_secondlove",
    title: "Second Love",
    subtitle: "Samantha • Vijay TV Original Reality",
    spriteUrl: "/sprites/secondlove.webp",
    accentHex: "#FF4D94",
    rimGlow: "drop-shadow(0 0 10px rgba(255,77,148,0.42))",
    stageRow: 1,
    stageCol: 1,
    leftPct: 27,
    targetShow: "Second Love",
    targetTab: "shows",
  },
  {
    id: "char_movies",
    title: "Movie Catalog",
    subtitle: "Thalapathy Vijay • 1080p Tamil Blockbusters",
    spriteUrl: "/sprites/movies.webp",
    accentHex: "#FFD54F",
    rimGlow: "drop-shadow(0 0 10px rgba(255,213,79,0.42))",
    stageRow: 1,
    stageCol: 2,
    leftPct: 46,
    targetShow: "Movie Catalog",
    targetTab: "movies",
  },
  {
    id: "char_biggboss",
    title: "Bigg Boss Tamil",
    subtitle: "Vijay Sethupathi • 24/7 Live & Daily Episodes",
    spriteUrl: "/sprites/biggboss.webp",
    accentHex: "#FF3B30",
    rimGlow: "drop-shadow(0 0 10px rgba(255,59,48,0.42))",
    stageRow: 1,
    stageCol: 3,
    leftPct: 64,
    targetShow: "Bigg Boss Tamil",
    targetTab: "shows",
  },
  {
    id: "char_rasagulla",
    title: "Rasagulla",
    subtitle: "Custom Library & Extracted Shows",
    spriteUrl: "/sprites/rasagulla.webp",
    accentHex: "#10B981",
    rimGlow: "drop-shadow(0 0 10px rgba(16,185,129,0.42))",
    stageRow: 1,
    stageCol: 4,
    leftPct: 82,
    targetShow: "Rasagulla",
    targetTab: "mylist",
    isCustomLibraryNode: true,
  },
];

// Preload all 10 2x6 sprite sheets at app boot with img.decode() so TV focus switching never flickers
const PRELOADED_SPRITES = new Map();
function preloadAllSprites() {
  HERO_CHARACTERS.forEach((char) => {
    if (!char.spriteUrl || PRELOADED_SPRITES.has(char.spriteUrl)) return;
    const img = new Image();
    img.decoding = "async";
    img.src = char.spriteUrl;
    PRELOADED_SPRITES.set(char.spriteUrl, img);
    if (typeof img.decode === "function") {
      img.decode().catch(() => {});
    }
  });
}

function renderSpriteLoop(spriteUrl, mode = "paused", rimGlow = "") {
  const isFocused = mode === "focused";
  const rowClass = isFocused ? "row-focused" : "";
  const colClass =
    mode === "focused" ? "anim-focused" : mode === "idle" ? "anim-idle" : "anim-paused";
  const filterStyle = isFocused && rimGlow ? `filter: ${rimGlow};` : "";
  return `
    <div class="sprite-loop-viewport" style="${filterStyle}">
      <div class="sprite-row-layer ${rowClass}">
        <div class="sprite-col-layer ${colClass}">
          <img src="${escapeAttr(spriteUrl)}" alt="" draggable="false" decoding="async" />
        </div>
      </div>
    </div>
  `;
}

// Verified 2026 Initial Episodes & Movies across all 10 shows (replaced immediately by live /api/catalog sync)
const INITIAL_EPISODES = [
  {
    id: "bb-live-24x7-main",
    showName: "Bigg Boss Tamil",
    title: "Watch Live Stream: Bigg Boss Tamil Season 10 24/7",
    date: "24/7 LIVE • 1080P HD",
    thumbnailUrl: SHOW_METADATA["Bigg Boss Tamil"].poster,
    episodePageUrl: "https://newcdn.tamils.click/live1channel/index.m3u8",
    seasonNumber: 10,
    isLiveStream: true,
  },
  {
    id: "bb-live-24x7-cam2",
    showName: "Bigg Boss Tamil",
    title: "Bigg Boss Tamil Season 10 — Live Uncut Feed 2",
    date: "LIVE CAM 2 • 1080P HD",
    thumbnailUrl: SHOW_METADATA["Bigg Boss Tamil"].poster,
    episodePageUrl: "https://newcdn.tamils.click/live2channel/index.m3u8",
    seasonNumber: 10,
    isLiveStream: true,
  },
  {
    id: "bb-ep-latest",
    showName: "Bigg Boss Tamil",
    title: "Bigg Boss Day 99 — 10-12-2026",
    date: "10-12-2026 • Day 99",
    thumbnailUrl: SHOW_METADATA["Bigg Boss Tamil"].poster,
    episodePageUrl: "https://arivumani.net/bigg-boss-day-99-10-12-2026-all-promo/",
    seasonNumber: 10,
    isLiveStream: false,
  },
  {
    id: "ss-ep-latest",
    showName: "Super Singer Season 12",
    title: "Super Singer Season 12 — 06-12-2026",
    date: "06-12-2026 • 1080p HD",
    thumbnailUrl: SHOW_METADATA["Super Singer Season 12"].poster,
    episodePageUrl: "https://arivumani.net/video/super-singer-season-12-06-12-2026-vijay-tv-show/",
    seasonNumber: 12,
    isLiveStream: false,
  },
  {
    id: "sl-ep-latest",
    showName: "Second Love",
    title: "Second Love — Grand Final Episode",
    date: "GRAND FINAL • 1080p HD",
    thumbnailUrl: SHOW_METADATA["Second Love"].poster,
    episodePageUrl: "https://arivumani.net/video/second-love-grand-final-episode-vijay-tv-show/",
    seasonNumber: 1,
    isLiveStream: false,
  },
  {
    id: "srgmp-ep-latest",
    showName: "SaReGaMaPa Seniors",
    title: "SaReGaMaPa Seniors — 06-12-2026",
    date: "06-12-2026 • 1080p HD",
    thumbnailUrl: SHOW_METADATA["SaReGaMaPa Seniors"].poster,
    episodePageUrl: "https://arivumani.net/video/saregamapa-seniors-06-12-2026-zee-tamil-show/",
    seasonNumber: 6,
    isLiveStream: false,
  },
  {
    id: "tt3-ep-latest",
    showName: "Tamizha Tamizha S3",
    title: "Tamizha Tamizha S3 — 06-12-2026",
    date: "06-12-2026 • 1080p HD",
    thumbnailUrl: SHOW_METADATA["Tamizha Tamizha S3"].poster,
    episodePageUrl: "https://arivumani.net/video/tamizha-tamizha-s3-06-12-2026-zee-tamil-show/",
    seasonNumber: 3,
    isLiveStream: false,
  },
  {
    id: "ti-ep-latest",
    showName: "Tamil Idol",
    title: "Blockbuster Diwali Special - Part 1 | Tamil Idol | Ep 5",
    date: "Ep 5 • 1080p HD",
    thumbnailUrl: SHOW_METADATA["Tamil Idol"].poster,
    episodePageUrl: "https://www.youtube.com/watch?v=YRAmpYpc6_U",
    seasonNumber: 1,
    isLiveStream: false,
  },
  {
    id: "cwc-ep-latest",
    showName: "Cooku with Comali",
    title: "Cooku with Comali S7 — 23-08-2026",
    date: "23-08-2026 • S7",
    thumbnailUrl: SHOW_METADATA["Cooku with Comali"].poster,
    episodePageUrl: "https://arivumani.net/video/cooku-with-comali-s7-23-08-2026-vijay-tv-show/",
    seasonNumber: 7,
    isLiveStream: false,
  },
  {
    id: "nn-ep-latest",
    showName: "Neeya Naana",
    title: "Neeya Naana — 06-12-2026",
    date: "06-12-2026 • 1080p HD",
    thumbnailUrl: SHOW_METADATA["Neeya Naana"].poster,
    episodePageUrl: "https://arivumani.net/video/neeya-naana-06-12-2026-vijay-tv-show/",
    seasonNumber: 2026,
    isLiveStream: false,
  },
  {
    id: "djd-ep-latest",
    showName: "Dance Jodi Dance",
    title: "Dance Jodi Dance — 20-09-2026",
    date: "20-09-2026 • 1080p HD",
    thumbnailUrl: SHOW_METADATA["Dance Jodi Dance"].poster,
    episodePageUrl: "https://arivumani.net/video/dance-jodi-dance-20-09-2026-zee-tamil-show-2/",
    seasonNumber: 1,
    isLiveStream: false,
  },
  {
    id: "mc-ep-latest",
    showName: "Celebrity MasterChef Tamil",
    title: "Pair Challenge | Celebrity Master Chef - Tamil | Ep 32",
    date: "Ep 32 • 1080p HD",
    thumbnailUrl: SHOW_METADATA["Celebrity MasterChef Tamil"].poster,
    episodePageUrl: "https://www.youtube.com/watch?v=gHXYs5Tjnxs",
    seasonNumber: 1,
    isLiveStream: false,
  },
];

// Initial active 2026 Tamil movies (replaced immediately by live /api/catalog sync)
const INITIAL_MOVIES = [
  {
    id: "mov-john-doe",
    title: "John Doe (2026) HDRip [Tamil]",
    languageAndYear: "2026 • HDRip",
    qualityBadge: "HDRip 1080p",
    posterUrl: "https://www.5movierulz.training/uploads/John-Doe-Tamil.jpg",
    moviePageUrl: "https://www.5movierulz.training/john-doe-2026-hdrip-tamil-7890.html",
  },
  {
    id: "mov-niram",
    title: "Niram (2026) HDRip [Tamil]",
    languageAndYear: "2026 • HDRip",
    qualityBadge: "HDRip 1080p",
    posterUrl: "https://www.5movierulz.training/uploads/Niram-Tamil.jpg",
    moviePageUrl: "https://www.5movierulz.training/niram-2026-hdrip-tamil-7886.html",
  },
  {
    id: "mov-bouma",
    title: "Bouma (2026) HDRip [Tamil]",
    languageAndYear: "2026 • HDRip",
    qualityBadge: "HDRip 1080p",
    posterUrl: "https://www.5movierulz.training/uploads/Bouma-Tamil.jpg",
    moviePageUrl: "https://www.5movierulz.training/bouma-2026-hdrip-tamil-7881.html",
  },
  {
    id: "mov-singgaramm",
    title: "Singgaramm (2026) HDRip [Tamil]",
    languageAndYear: "2026 • HDRip",
    qualityBadge: "HDRip 1080p",
    posterUrl: "https://www.5movierulz.training/uploads/Singgaramm-Tamil.jpg",
    moviePageUrl: "https://www.5movierulz.training/singgaramm-2026-hdrip-tamil-7873.html",
  },
];

// Client-Side Stream Cache + Smart Hover/Focus Prefetch (for instant <100ms playback)
const STREAM_PREFETCH_CACHE = new Map();
const STREAM_INFLIGHT = new Map();
const STREAM_CACHE_TTL_MS = 120 * 1000;
let prefetchHoverTimer = null;
let lastDpadMoveTs = 0;

// Application State
const state = {
  activeTab: "home", // home | shows | movies | live | mylist
  selectedShow: "Bigg Boss Tamil",
  selectedTvSource: loadJsonStorage("rasagulla_tv_source_v1", "tamildhool"), // tamildhool | tamilsiragu | backup
  showStreamStats: loadJsonStorage("rasagulla_show_stream_stats_v1", false),
  selectedSeason: null,
  seasonEpisodes: null,
  seasonEpisodesKey: null,
  seasonPagination: null,
  emptySeasonIds: {},
  loadingSeason: false,
  seasonFetchSeq: 0,
  seasonAbortController: null,
  progressStorage: "local",
  webInputMode: isNativePlatformRuntime() ? "dpad" : "pointer",
  heroIndex: 7, // Front Row Center: Thalapathy Vijay (Movie Catalog)
  ambientWashLayer: 0,
  tmdbCredential: loadJsonStorage("rasagulla_tmdb_cred_v1", ""),
  hasCompletedHoldOk: loadJsonStorage("rasagulla_hold_ok_done_v1", false),
  autoNextEnabled: loadJsonStorage("rasagulla_autonext_v1", true),
  defaultAspectMode: loadJsonStorage("rasagulla_aspect_mode_v1", "fit"), // fit | fill | zoom
  preferredQuality: loadJsonStorage("rasagulla_pref_quality_v1", "1080p"),
  shelfOpenForShow: null,
  episodes: [...INITIAL_EPISODES],
  movies: [...INITIAL_MOVIES],
  loadingCatalog: true,
  catalogSynced: false,
  searchModalOpen: false,
  searchQuery: "",
  addLinksModalOpen: false,
  addLinksDraft: "",
  addLinksGroupIntoSingleShow: false,
  addLinksGroupTitle: "My Custom Show",
  extractionStatuses: [],
  isExtractingLinks: false,
  customLibrary: loadJsonStorage("rasagulla_custom_library_v1", []),
  activeCustomShowId: null,
  syncingCustomIds: {},
  syncingAllCustom: false,
  logoTapCount: 0,
  logoLastTapTs: 0,
  lastHomeBackTs: 0,
  toastMessage: null,
  settingsDrawerOpen: false,
  ota: {
    repo: loadJsonStorage("rasagulla_ota_repo_v1", DEFAULT_OTA_REPO),
    manualUrl: loadJsonStorage("rasagulla_ota_manual_url_v1", ""),
    showManualInput: false,
    checking: false,
    downloading: false,
    applyingWebUpdate: false,
    downloadProgress: 0,
    statusText: "",
    dismissedVersion: loadJsonStorage("rasagulla_ota_dismissed_version_v1", ""),
    latestRelease: null, // { version, hasUpdate, notes, apkUrl, apkName, htmlUrl }
  },
  myList: loadJsonStorage("rasagulla_mylist_v3", []),
  watchHistory: loadJsonStorage("rasagulla_history_v3", {}),
  rowFocusMemory: {},
  lastMainStageFocusId: "hero-primary-btn",
  lastLaunchedCardFocusId: "hero-primary-btn",
  modalHistoryDepth: 0,
  player: {
    open: false,
    sessionSeq: 0,
    episode: null,
    sources: [],
    activeSourceIndex: 0,
    loadingStream: false,
    extractionStage: 1, // 1: Fetching episode/movie page, 2: Resolving primary HD stream, 3: Switching to backup player
    extractionStalled: false,
    extractionWatchdogTimer: null,
    firstFrameWatchdogTimer: null,
    firstFrameRendered: false,
    offlineBanner: false,
    liveHealthNotice: null,
    lastHlsNonFatalDetail: "",
    stallEvents: [],
    activeStallStartTs: 0,
    activeStallTimer: null,
    lastStallFreeCheckTimer: null,
    steppedDownLevelIdx: -1,
    manualQualityLocked: false,
    singleVariantRouteFlipped: false,
    singleVariantMirrorPrompt: false,
    singleVariantMirrorPromptDismissed: false,
    lastRecoveryTriggerTs: 0,
    error: null,
    isPlaying: true,
    isMuted: false,
    volume: 1.0,
    isBuffering: false,
    pausedAt: null,
    pendingSeekSec: 0,
    scrubThrottleTimer: null,
    pendingScrubSec: null,
    isLive: false,
    currentTime: 0,
    duration: 0,
    lastRenderedSec: -1,
    hlsRecoveryAttempts: 0,
    hlsNetworkRetries: 0,
    networkRetryTimer: null,
    iframeLoadTimer: null,
    playerAbort: null,
    availableQualityLevels: [],
    activeStreamHeight: 0,
    subtitleTracks: [],
    activeSubtitleTrack: -1,
    audioTracks: [],
    activeAudioTrack: 0,
    selectedQuality: loadJsonStorage("rasagulla_pref_quality_v1", "1080p"),
    useProxy: false,
    useFullProxy: false,
    transportMode: "Direct CDN",
    bufferHealthSec: 0,
    statsInterval: null,
    activeTvSource: "tamildhool",
    tvSourceFallbackTried: false,
    aspectMode: loadJsonStorage("rasagulla_aspect_mode_v1", "fit"), // fit | fill | zoom
    playbackRate: 1,
    sleepTimerMode: "off", // off | 30m | 60m | end
    sleepTimerEndsAt: null,
    sleepTimerInterval: null,
    upNextPrefetchedUrl: null,
    brightness: 1.0,
    gestureText: null,
    gestureTimer: null,
    hudVisible: true,
    hlsInstance: null,
    hudTimer: null,
    progressInterval: null,
    unmuteAbort: null,
    failoverState: "hidden", // hidden | switching | locked
    failoverTimer: null,
    upNext: {
      visible: false,
      dismissed: false,
      episode: null,
      countdown: 10,
      timerId: null,
    },
  },
};

function loadJsonStorage(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch (_) {
    return fallback;
  }
}

function saveJsonStorage(key, val) {
  try {
    localStorage.setItem(key, JSON.stringify(val));
  } catch (_) {}
}

function showToast(msg) {
  state.toastMessage = msg;
  renderToast();
  clearTimeout(window.__toastTimer);
  window.__toastTimer = setTimeout(() => {
    state.toastMessage = null;
    renderToast();
  }, 2800);
}

function renderToast() {
  let el = document.getElementById("rasagulla-toast");
  if (!state.toastMessage) {
    if (el) el.remove();
    return;
  }
  if (!el) {
    el = document.createElement("div");
    el.id = "rasagulla-toast";
    el.className = "toast-banner";
    document.body.appendChild(el);
  }
  el.textContent = state.toastMessage;
}

function escapeHtml(str) {
  return String(str || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function escapeAttr(str) {
  return escapeHtml(str).replace(/'/g, "&#39;");
}

function isPlaceholderImg(url) {
  const s = String(url || "").trim().toLowerCase();
  return (
    !s ||
    s.startsWith("data:image/svg+xml") ||
    s.startsWith("data:image/gif") ||
    /blank\.gif|transparent\.png|1x1|spacer|placeholder|lazy-load/i.test(s)
  );
}

function resolveDirectScrapedImageUrl(rawUrl) {
  if (!rawUrl || typeof rawUrl !== "string") return "";
  const cleaned = rawUrl.replace(/[\r\n]+/g, "").trim();
  if (!cleaned || isPlaceholderImg(cleaned) || cleaned.startsWith("/sprites/")) return "";
  if (
    cleaned.startsWith("/api/image") ||
    cleaned.startsWith("/assets/") ||
    cleaned.startsWith("https://wsrv.nl/") ||
    cleaned.startsWith("https://image.tmdb.org/")
  ) {
    return cleaned;
  }
  const normalized = cleaned.startsWith("//")
    ? `https:${cleaned}`
    : cleaned.startsWith("/wp-content/")
    ? `https://www.tamildhool.tech${cleaned}`
    : cleaned;
  if (
    normalized.startsWith("http://") ||
    /tamildhool\.|1tamilcrow\.|5movierulz\.|arivumani\.|tamilgun\.|wp-content/i.test(normalized)
  ) {
    if (isNativePlatformRuntime()) {
      return `https://wsrv.nl/?url=${encodeURIComponent(normalized)}&w=640&q=82`;
    }
    const refOrigin = /1tamilcrow/i.test(normalized)
      ? "https://www.1tamilcrow.net/"
      : /5movierulz/i.test(normalized)
      ? "https://www.5movierulz.training/"
      : /arivumani/i.test(normalized)
      ? "https://arivumani.net/"
      : /tamildhool/i.test(normalized)
      ? "https://tamildhool.online/"
      : "https://arivumani.net/";
    return `/api/image?url=${encodeURIComponent(normalized)}&ref=${encodeURIComponent(refOrigin)}`;
  }
  return normalized;
}

function resolveSafeImageUrl(rawUrl, showOrMovieTitle = "Rasagulla HD") {
  const direct = resolveDirectScrapedImageUrl(rawUrl);
  if (direct) return direct;
  const cached = getCachedTmdbArtwork(showOrMovieTitle);
  if (cached?.found && (cached.backdropUrl || cached.posterUrl)) {
    return cached.backdropUrl || cached.posterUrl;
  }
  const meta = SHOW_METADATA[showOrMovieTitle];
  if (meta?.poster && !meta.poster.startsWith("/sprites/")) {
    return resolveDirectScrapedImageUrl(meta.poster);
  }
  return "";
}

function isInMyList(id) {
  return state.myList.some((item) => item.id === id);
}

function toggleMyList(item) {
  const idx = state.myList.findIndex((x) => x.id === item.id);
  if (idx >= 0) {
    state.myList.splice(idx, 1);
    showToast(`Removed from My List`);
  } else {
    state.myList.unshift({
      id: item.id,
      title: item.title,
      showName: item.showName || "Tamil Cinema",
      date: item.date || item.languageAndYear || "1080p HD",
      thumbnailUrl: item.thumbnailUrl || item.posterUrl,
      episodePageUrl: item.episodePageUrl || item.moviePageUrl,
      isLiveStream: Boolean(item.isLiveStream),
    });
    showToast(`Added to My List`);
  }
  saveJsonStorage("rasagulla_mylist_v3", state.myList);
  renderApp();
}

function isEpisodeWatched(epId) {
  const entry = state.watchHistory[epId];
  return Boolean(entry && (entry.watched || (entry.progressRatio || 0) >= 0.9));
}

function getLatestUnfinishedItem() {
  const items = Object.values(state.watchHistory || {})
    .filter(
      (item) =>
        item &&
        !item.isLiveStream &&
        !item.watched &&
        (item.progressRatio || 0) < 0.9 &&
        (item.positionSec || 0) >= 5
    )
    .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0));
  return items[0] || null;
}

function syncProgressItemToCloud(entry) {
  if (!entry || !entry.id || isNativePlatformRuntime()) return;
  fetch("/api/progress", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ item: entry }),
  }).catch(() => {});
}

async function hydrateProgressFromCloud() {
  if (isNativePlatformRuntime()) return;
  try {
    const res = await fetch("/api/progress");
    const data = await res.json();
    if (data?.storage) {
      state.progressStorage = data.storage;
    }
    if (data?.ok && data.history && typeof data.history === "object") {
      let changed = false;
      Object.entries(data.history).forEach(([id, remote]) => {
        if (!remote || !id) return;
        const local = state.watchHistory[id];
        if (!local || (remote.updatedAt || 0) > (local.updatedAt || 0)) {
          state.watchHistory[id] = {
            ...remote,
            watched: Boolean(remote.watched || (remote.progressRatio || 0) >= 0.9),
          };
          changed = true;
        }
      });
      if (changed) {
        saveJsonStorage("rasagulla_history_v3", state.watchHistory);
        renderApp();
      }
    }
  } catch (_) {}
}

function recordIframeWatchStarted(episode, syncCloud = true) {
  if (!episode || !episode.id || episode.isLiveStream) return;
  const prev = state.watchHistory[episode.id];
  const entry = {
    id: episode.id,
    title: episode.title,
    showName: episode.showName || "Tamil Cinema",
    date: episode.date || "1080p HD",
    thumbnailUrl: episode.thumbnailUrl || episode.posterUrl,
    episodePageUrl: episode.episodePageUrl || episode.moviePageUrl,
    isLiveStream: false,
    positionSec: prev?.positionSec || 0,
    durationSec: prev?.durationSec || 0,
    progressRatio: prev?.progressRatio || 0,
    started: true,
    watched: Boolean(prev?.watched),
    updatedAt: Date.now(),
  };
  state.watchHistory[episode.id] = entry;
  saveJsonStorage("rasagulla_history_v3", state.watchHistory);
  if (syncCloud) {
    syncProgressItemToCloud(entry);
  }
}

function saveWatchProgress(episode, positionSec, durationSec, syncCloud = true) {
  if (!episode || !episode.id || durationSec <= 0 || episode.isLiveStream) return;
  const ratio = Math.min(1, Math.max(0, positionSec / durationSec));
  const watched = ratio >= 0.9;
  const entry = {
    id: episode.id,
    title: episode.title,
    showName: episode.showName || "Tamil Cinema",
    date: episode.date || "1080p HD",
    thumbnailUrl: episode.thumbnailUrl || episode.posterUrl,
    episodePageUrl: episode.episodePageUrl || episode.moviePageUrl,
    isLiveStream: Boolean(episode.isLiveStream),
    positionSec: Math.floor(positionSec),
    durationSec: Math.floor(durationSec),
    progressRatio: ratio,
    started: true,
    watched,
    updatedAt: Date.now(),
  };
  state.watchHistory[episode.id] = entry;
  saveJsonStorage("rasagulla_history_v3", state.watchHistory);
  if (syncCloud) {
    syncProgressItemToCloud(entry);
  }
}

function formatTime(sec) {
  if (!Number.isFinite(sec) || sec < 0) return "0:00";
  const s = Math.floor(sec);
  const hrs = Math.floor(s / 3600);
  const mins = Math.floor((s % 3600) / 60);
  const secs = s % 60;
  if (hrs > 0) {
    return `${hrs}:${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
  }
  return `${mins}:${String(secs).padStart(2, "0")}`;
}

const STREAM_FAILURE_DIAGNOSTICS = new Map();

function resolveStreamWithCache(targetUrl, _title = "", bypassCache = false) {
  if (!targetUrl) return Promise.resolve([]);
  const now = Date.now();
  if (bypassCache) {
    STREAM_PREFETCH_CACHE.delete(targetUrl);
  } else {
    const cached = STREAM_PREFETCH_CACHE.get(targetUrl);
    if (cached && now - cached.ts < STREAM_CACHE_TTL_MS) {
      return Promise.resolve(cached.sources);
    }
  }
  if (STREAM_INFLIGHT.has(targetUrl)) {
    return STREAM_INFLIGHT.get(targetUrl);
  }
  const extractor = window.RasagullaExtractor;
  const reqPromise = (async () => {
    let sources = [];
    const failedHosts = [];
    if (extractor && typeof extractor.resolveUniversalStreams === "function") {
      try {
        const result = await extractor.resolveUniversalStreams(targetUrl);
        if (Array.isArray(result?.failedHosts)) {
          failedHosts.push(...result.failedHosts);
        }
        sources = filterPlayableStreamSources(result?.sources);
      } catch (err) {
        failedHosts.push(`extractor (${err?.message || "network error"})`);
      }
    }

    // Resilient Vercel Web server-side fallback when client-side /api/fetch returns 0 playable streams
    if (sources.length === 0 && isWebPlatformRuntime() && /^https?:\/\//i.test(targetUrl)) {
      try {
        const resp = await fetch("/api/custom-library?action=resolve-stream", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ url: targetUrl }),
        });
        if (resp.ok) {
          const data = await resp.json();
          if (Array.isArray(data?.failedHosts)) {
            failedHosts.push(...data.failedHosts);
          }
          sources = filterPlayableStreamSources(data?.sources);
        } else {
          failedHosts.push(`api/resolve-stream (HTTP ${resp.status})`);
        }
      } catch (err) {
        failedHosts.push(`api/resolve-stream (${err?.message || "timeout"})`);
      }
    }

    if (failedHosts.length > 0) {
      STREAM_FAILURE_DIAGNOSTICS.set(targetUrl, Array.from(new Set(failedHosts)).slice(0, 6));
    } else {
      STREAM_FAILURE_DIAGNOSTICS.delete(targetUrl);
    }

    if (sources.length > 0) {
      STREAM_PREFETCH_CACHE.set(targetUrl, { ts: Date.now(), sources });
    }
    return sources;
  })()
    .catch(() => [])
    .finally(() => {
      STREAM_INFLIGHT.delete(targetUrl);
    });
  STREAM_INFLIGHT.set(targetUrl, reqPromise);
  return reqPromise;
}

function scheduleStreamPrefetchForEl(el) {
  clearTimeout(prefetchHoverTimer);
  const mediaUrl = el?.getAttribute?.("data-prefetch-url");
  if (!mediaUrl || /\.(m3u8|mp4)(\?|$)/i.test(mediaUrl)) return;
  prefetchHoverTimer = setTimeout(() => {
    resolveStreamWithCache(mediaUrl, el.getAttribute("data-prefetch-title") || "").catch(() => {});
  }, 260);
}

// Fetch Live Catalog (Serverless /api/catalog on Web, direct CapacitorHttp scraper on Native APK)
async function fetchLiveCatalog(silent = false, forceRefresh = false) {
  if (!silent) {
    state.loadingCatalog = true;
    renderApp();
  }
  try {
    let data = { episodes: [], movies: [] };
    if (isNativePlatformRuntime() && window.RasagullaExtractor?.scrapeShowEpisodesPage) {
      const showEntries = Object.entries(SHOW_METADATA).slice(0, 8);
      const scrapedPages = await Promise.all(
        showEntries.map(([showKey, meta]) => {
          const catUrl = meta?.seasons?.[0]?.categoryUrl;
          return catUrl
            ? window.RasagullaExtractor.scrapeShowEpisodesPage(catUrl, showKey).catch(() => ({ episodes: [] }))
            : Promise.resolve({ episodes: [] });
        })
      );
      const liveSeeds = (state.episodes || []).filter((e) => e.isLiveStream);
      data.episodes = [...liveSeeds, ...scrapedPages.flatMap((p) => p.episodes || [])];
    } else {
      const endpoint = forceRefresh ? "/api/catalog?refresh=1" : "/api/catalog";
      const res = await fetch(endpoint);
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      data = await res.json();
    }
    if (Array.isArray(data.episodes) && data.episodes.length > 0) {
      if (state.seasonEpisodes && state.seasonEpisodes.length > 0) {
        const merged = [...data.episodes];
        const ids = new Set(merged.map((e) => e.id));
        state.seasonEpisodes.forEach((se) => {
          if (!ids.has(se.id)) merged.push(se);
        });
        state.episodes = merged;
      } else {
        state.episodes = data.episodes;
      }
      // Backfill any show with missing TMDB artwork (e.g., Second Love) from its scraped episodes
      Object.keys(SHOW_METADATA).forEach((showKey) => {
        const existing = getCachedTmdbArtwork(showKey);
        if (!existing || !existing.found) {
          const epCover = resolveEpisodeCoverFallback(showKey);
          if (epCover) {
            persistTmdbCacheEntry(showKey, epCover);
          }
        }
      });
    }
    if (Array.isArray(data.movies) && data.movies.length > 0) {
      state.movies = data.movies;
    }
    if (!silent) {
      showToast(`Synced ${state.episodes.length} episodes & ${state.movies.length} movies`);
    }
  } catch (err) {
    console.warn("Catalog sync fallback:", err);
  } finally {
    state.loadingCatalog = false;
    state.catalogSynced = true;
    const prevScrollY = window.scrollY;
    const prevStageTop = document.querySelector(".main-stage")?.scrollTop || 0;
    renderApp();
    if (prevStageTop > 0) {
      const nextStageEl = document.querySelector(".main-stage");
      if (nextStageEl) nextStageEl.scrollTop = prevStageTop;
      requestAnimationFrame(() => {
        const rafStageEl = document.querySelector(".main-stage");
        if (rafStageEl && prevStageTop > 0) rafStageEl.scrollTop = prevStageTop;
      });
    }
    if (prevScrollY > 0) {
      window.scrollTo(0, prevScrollY);
    }
  }
}

// ============================================================================
// TV FOCUS APPLY & SYNC HELPER
// Explicitly sets both DOM .focus() AND .tv-focused class so every TV browser
// (JioSphere, TV Bro, Android TV WebView, Tizen, WebOS, Silk) shows the ring.
// ============================================================================
function syncWebModeClasses() {
  const isWeb = isWebPlatformRuntime();
  document.documentElement.classList.toggle("web-mode", isWeb);
  document.documentElement.classList.toggle("dpad-active", !isWeb || state.webInputMode === "dpad");
}

function applyTvFocus(el, shouldScroll = false) {
  if (!el) return;
  if (!el.hasAttribute("tabindex")) {
    el.setAttribute("tabindex", "0");
  }
  if (isWebPlatformRuntime() && state.webInputMode !== "dpad") {
    return;
  }
  document.querySelectorAll(".tv-focused").forEach((node) => {
    if (node !== el) node.classList.remove("tv-focused");
  });
  el.classList.add("tv-focused");
  try {
    el.focus({ preventScroll: !shouldScroll });
  } catch (_) {}

  const focusId = el.getAttribute("data-focus-id");
  const rowId = el.getAttribute("data-focus-row");

  // Sync active Ensemble character immediately when D-pad/Keyboard focuses an ensemble character
  if (rowId === "row-ensemble" && focusId && focusId.startsWith("ensemble-char-")) {
    const idx = parseInt(focusId.replace("ensemble-char-", ""), 10);
    if (!Number.isNaN(idx) && idx >= 0 && idx < HERO_CHARACTERS.length && idx !== state.heroIndex) {
      state.heroIndex = idx;
      const char = HERO_CHARACTERS[idx];
      if (char && char.targetShow && SHOW_METADATA[char.targetShow]) {
        state.selectedShow = char.targetShow;
      }
      updateHeroStageInPlace();
    }
  }

  if (focusId && rowId) {
    state.rowFocusMemory[rowId] = focusId;
    if (rowId !== "left-rail" && !rowId.startsWith("player-") && !rowId.startsWith("shelf-") && !rowId.startsWith("search-")) {
      state.lastMainStageFocusId = focusId;
      if (state.activeTab === "home") {
        state.homeReturnFocusId = focusId;
      }
    }
  }

  scheduleStreamPrefetchForEl(el);

  if (shouldScroll) {
    const now = Date.now();
    const isRapidHold = now - lastDpadMoveTs < 140;
    lastDpadMoveTs = now;
    const scrollBehavior = isRapidHold ? "auto" : "smooth";

    // Smoothly center inside any horizontal scroll rail
    const rail = el.closest(".horizontal-rail, .show-pills-bar, .player-scroll-strip, .netflix-detail-episodes-rail");
    if (rail) {
      const elRect = el.getBoundingClientRect();
      const railRect = rail.getBoundingClientRect();
      const offset = elRect.left - railRect.left - railRect.width / 2 + elRect.width / 2;
      rail.scrollBy({ left: offset, behavior: scrollBehavior });
    }
    if (rowId !== "row-ensemble") {
      el.scrollIntoView({ behavior: scrollBehavior, block: "center", inline: "nearest" });
    } else {
      window.scrollTo({ top: 0, behavior: scrollBehavior });
    }
  }
}

window.__scrollRail = function (railDomId, dir) {
  const rail = document.getElementById(railDomId);
  if (!rail) return;
  const step = Math.max(480, Math.floor(rail.clientWidth * 0.75));
  rail.scrollBy({ left: dir * step, behavior: "smooth" });
};

// ============================================================================
// MAIN RENDER ENGINE
// ============================================================================

window.__recoverAppView = function () {
  state.player.open = false;
  state.searchModalOpen = false;
  state.addLinksModalOpen = false;
  state.settingsDrawerOpen = false;
  state.shelfOpenForShow = null;
  state.activeTab = "home";
  renderApp();
};

function renderApp() {
  const root = document.getElementById("app");
  if (!root) return;

  try {
    const activeFocusId =
      document.activeElement?.getAttribute("data-focus-id") ||
      document.querySelector(".tv-focused")?.getAttribute("data-focus-id") ||
      state.lastMainStageFocusId;

    // Keep video element alive across HUD updates when player is open
    if (state.player.open && document.getElementById("rasagulla-player-modal")) {
      updatePlayerHudInPlace();
      return;
    }

    root.innerHTML = `
      <div class="app-shell">
        ${renderLeftRail()}
        <div class="main-stage">
          ${renderSleekTopBar()}
          ${state.activeTab === "home" ? renderClusterPortalHero() : ""}
          ${state.activeTab === "home" ? renderResumeFloatingPill() : ""}
          <div class="content-container">
            ${renderActiveTabView()}
          </div>
        </div>
        ${renderMobileBottomNav()}
      </div>
      ${state.shelfOpenForShow ? renderQuickShelfModal() : ""}
      ${state.searchModalOpen ? renderSearchModal() : ""}
      ${state.addLinksModalOpen ? renderAddShowLinksModal() : ""}
      ${state.settingsDrawerOpen ? renderSettingsDrawer() : ""}
      ${state.player.open ? renderPlayerModal() : ""}
      ${renderUpdateToastBanner()}
    `;

    // Ensure every [data-focusable] node is keyboard-reachable via Tab / Arrow focus
    root.querySelectorAll("[data-focusable]:not([tabindex])").forEach((el) => {
      el.setAttribute("tabindex", "0");
    });

    // Bind scroll performance throttle onto .main-stage (primary web scroll container)
    const stageEl = root.querySelector(".main-stage");
    if (stageEl && !stageEl.__scrollPerfBound) {
      stageEl.__scrollPerfBound = true;
      let stageScrollTimer = null;
      stageEl.addEventListener(
        "scroll",
        () => {
          document.body.classList.add("is-scrolling");
          clearTimeout(stageScrollTimer);
          stageScrollTimer = setTimeout(() => document.body.classList.remove("is-scrolling"), 140);
        },
        { passive: true }
      );
    }

    // Guarantee every focusable card, pill, tab, and episode row has tabIndex=0
    root.querySelectorAll("[data-focusable]").forEach((node) => {
      if (!node.hasAttribute("tabindex")) {
        node.setAttribute("tabindex", "0");
      }
    });

    if (state.activeTab === "home") {
      requestAnimationFrame(() => centerEnsembleCastTrack());
    }

    if (activeFocusId) {
      const target = document.querySelector(`[data-focus-id="${CSS.escape(activeFocusId)}"]`);
      if (target) {
        applyTvFocus(target, false);
        return;
      }
    }
    const defaultTarget =
      document.querySelector('[data-focus-id="detail-play-latest"]') ||
      document.querySelector(`[data-focus-id="ensemble-char-${state.heroIndex}"]`) ||
      document.querySelector('[data-focus-id="hero-primary-btn"]') ||
      document.querySelector("[data-focusable]");
    if (defaultTarget) {
      applyTvFocus(defaultTarget, false);
    }
  } catch (renderErr) {
    console.error("[Rasagulla] Render error caught by boundary:", renderErr);
    root.innerHTML = `
      <div style="min-height:100dvh; display:flex; align-items:center; justify-content:center; background:#000; color:#fff; padding:24px;">
        <div style="max-width:420px; width:100%; padding:28px; border-radius:20px; background:rgba(16,20,30,0.95); border:1px solid rgba(255,255,255,0.14); text-align:center;">
          <div style="font-size:18px; font-weight:800; margin-bottom:8px;">Something went wrong</div>
          <div style="font-size:13px; color:rgba(255,255,255,0.68); margin-bottom:18px;">
            We hit an unexpected display error. Reload the view to continue watching.
          </div>
          <button
            type="button"
            class="pill-action-btn live-pill"
            style="margin:0 auto;"
            onclick="window.__recoverAppView()"
          >
            <span>Reload View</span>
          </button>
        </div>
      </div>
    `;
  }
}

function renderLeftRail() {
  const customCount = state.customLibrary.length + state.myList.length;
  const updateAvailable = hasPendingAppUpdate();
  const navItems = [
    { id: "home", label: "Home", icon: ICONS.home },
    { id: "shows", label: "Shows", icon: ICONS.tv },
    { id: "movies", label: "Movies", icon: ICONS.film },
    { id: "live", label: "Live TV", icon: ICONS.live },
    {
      id: "mylist",
      label: "My Library",
      icon: ICONS.bookmark,
      badge: customCount > 0 ? customCount : null,
    },
  ];

  return `
    <aside class="tv-left-rail" aria-label="Main Navigation">
      <div
        class="brand-header"
        tabindex="0"
        data-focusable="true"
        data-focus-row="left-rail"
        data-focus-id="rail-brand"
        onclick="window.__onBrandLogoTap()"
      >
        <div class="brand-emblem">
          <img
            src="/assets/cutouts/img_rasagulla_icon.png"
            alt=""
            onerror="if(!this.dataset.fb){this.dataset.fb='1';this.src='/sprites/rasagulla.webp';}"
          />
        </div>
        <div>
          <div class="brand-title">Rasagulla</div>
          <div class="brand-subtitle">Tamil TV &amp; Film</div>
        </div>
      </div>

      <nav class="rail-nav-list">
        ${navItems
          .map(
            (item) => `
          <button
            class="rail-nav-btn ${state.activeTab === item.id ? "active" : ""}"
            data-focusable="true"
            data-focus-row="left-rail"
            data-focus-id="rail-nav-${item.id}"
            onclick="window.__switchTab('${item.id}')"
          >
            ${item.icon}
            <span>${item.label}</span>
            ${item.badge ? `<span class="rail-nav-badge">${item.badge}</span>` : ""}
          </button>
        `
          )
          .join("")}
        <button
          class="rail-nav-btn ${state.settingsDrawerOpen ? "active" : ""}"
          data-focusable="true"
          data-focus-row="left-rail"
          data-focus-id="rail-nav-settings"
          onclick="window.__openSettingsDrawer()"
        >
          ${ICONS.settings}
          <span>Settings</span>
          ${updateAvailable ? `<span class="settings-update-dot" aria-label="Update available"></span>` : ""}
        </button>
      </nav>

      ${
        isNativePlatformRuntime() || state.webInputMode === "dpad"
          ? `<div class="rail-footer-hint">Hold OK 1.2s<br/>Quick-Play</div>`
          : ""
      }
    </aside>
  `;
}

function renderSleekTopBar() {
  const tabTitles = {
    home: "Pure Tamil TV, Serials & Cinema",
    shows: `All Shows & Seasons • ${state.selectedShow}`,
    movies: "Tamil Movie Catalog (1080p HD)",
    live: "24/7 Live Star Vijay Broadcast Feeds",
    mylist: `My Library (${state.customLibrary.length} Custom Shows • ${state.myList.length} Saved)`,
  };

  return `
    <header class="sleek-top-bar">
      <div class="mobile-brand" onclick="window.__onBrandLogoTap()">
        <div class="brand-emblem" style="width:36px; height:36px; border-radius:10px;">
          <img
            src="/assets/cutouts/img_rasagulla_icon.png"
            alt=""
            decoding="async"
            onerror="if(!this.dataset.fb){this.dataset.fb='1';this.src='/sprites/rasagulla.webp';}"
          />
        </div>
        <div>
          <div class="brand-title" style="font-size:17px;">Rasagulla</div>
          <div class="brand-subtitle" style="font-size:8.5px;">TAMIL TV &amp; FILM</div>
        </div>
      </div>

      <div class="tv-top-breadcrumb">
        <span class="tv-top-kicker">1080P HD</span>
        <span class="tv-top-title">${escapeHtml(tabTitles[state.activeTab] || tabTitles.home)}</span>
      </div>

      <div class="top-bar-actions">
        <button
          class="pill-action-btn top-add-links-mobile-hide"
          data-focusable
          data-focus-row="row-top-bar"
          data-focus-id="top-add-links-btn"
          onclick="window.__openAddLinksModal()"
        >
          <span>+ Add Show Links</span>
        </button>

        <button
          class="icon-glass-btn"
          title="Search Shows & Movies"
          aria-label="Search Shows & Movies"
          data-focusable
          data-focus-row="row-top-bar"
          data-focus-id="top-search-btn"
          onclick="window.__openSearch()"
        >
          ${ICONS.search}
        </button>

        <button
          class="icon-glass-btn"
          title="Refresh Live Feeds"
          aria-label="Refresh Live Feeds"
          data-focusable
          data-focus-row="row-top-bar"
          data-focus-id="top-refresh-btn"
          onclick="window.__refreshFeeds()"
        >
          ${ICONS.refresh}
        </button>

        <button
          class="icon-glass-btn"
          title="${hasPendingAppUpdate() ? `Settings • Update v${escapeAttr(state.ota.latestRelease.version)} Available` : "Settings & App Updates"}"
          aria-label="Settings & App Updates"
          data-focusable
          data-focus-row="row-top-bar"
          data-focus-id="top-settings-btn"
          onclick="window.__openSettingsDrawer()"
        >
          ${ICONS.settings}
          ${hasPendingAppUpdate() ? `<span class="settings-update-dot" aria-label="Update available"></span>` : ""}
        </button>

        <button
          class="pill-action-btn live-pill"
          data-focusable
          data-focus-row="row-top-bar"
          data-focus-id="top-live-btn"
          onclick="window.__playLive24x7()"
        >
          <span class="live-dot"></span>
          <span>24/7 Live</span>
        </button>
      </div>
    </header>
  `;
}

function computeCrowdSlotStyle(char, idx, activeChar) {
  const isFocused = idx === state.heroIndex;
  const isBackRow = char.stageRow === 0;
  const activeLeft = activeChar ? activeChar.leftPct : 46;
  const charLeft = char.leftPct ?? 50;

  if (isFocused) {
    const stepY = isBackRow ? 10 : 0;
    return {
      zIdx: 30,
      partX: 0,
      stepY,
      scale: 1.05,
      mode: "focused",
      cls: "focused",
    };
  }

  // Gentle crowd-parting (+/-16px) so the group shifts naturally without breaking formation
  let partX = 0;
  if (charLeft < activeLeft) partX = -16;
  else if (charLeft > activeLeft) partX = 16;

  const dist = Math.abs(charLeft - activeLeft);
  const scale = isBackRow ? 0.9 : 1.0;
  const mode = dist <= 19 ? "idle" : "paused";

  return {
    zIdx: isBackRow ? 10 : 20,
    partX,
    stepY: 0,
    scale,
    mode,
    cls: "dimmed",
  };
}

function centerEnsembleCastTrack() {
  const viewport = document.getElementById("ensemble-stage-viewport");
  const track = document.getElementById("ensemble-cast-track");
  if (!viewport || !track) return;
  const vpWidth = viewport.clientWidth || window.innerWidth;
  const trackWidth = track.offsetWidth || track.scrollWidth;
  if (trackWidth <= vpWidth + 4) {
    track.style.transform = "translate3d(0px, 0, 0)";
    return;
  }
  const activeChar = HERO_CHARACTERS[state.heroIndex] || HERO_CHARACTERS[7];
  const targetX = (trackWidth * (activeChar.leftPct ?? 50)) / 100;
  const desiredShift = vpWidth / 2 - targetX;
  const minShift = vpWidth - trackWidth - 8;
  const maxShift = 8;
  const clamped = Math.max(minShift, Math.min(maxShift, desiredShift));
  track.style.transform = `translate3d(${Math.round(clamped)}px, 0, 0)`;
}

function getHeroPrimaryActionLabel(char) {
  if (!char) return "Open Show";
  if (char.isCustomLibraryNode) return "Open Custom Library";
  if (char.targetTab === "movies") return "Browse Movies";
  return "Open Show";
}

function getHeroEyebrow(char) {
  if (!char) return "RASAGULLA · TAMIL TV";
  if (char.isCustomLibraryNode) return "CUSTOM LIBRARY · EXTRACTED SHOWS";
  if (char.targetTab === "movies") return "1080P HD · THALAPATHY VIJAY";
  const meta = SHOW_METADATA[char.targetShow];
  if (meta?.eyebrow) return meta.eyebrow;
  return (char.subtitle || "TAMIL TV").replace(/\s*[•|]\s*/g, " · ").toUpperCase();
}

function renderEnsembleInterleavedMarkup(activeChar) {
  const visuals = HERO_CHARACTERS.map((char, idx) => {
    const st = computeCrowdSlotStyle(char, idx, activeChar);
    const rowBottom = char.stageRow === 0 ? "5%" : "0%";
    return `
      <div
        id="hero-cutout-${idx}"
        class="ensemble-char-slot ${st.cls}"
        style="z-index:${st.zIdx}; --slot-left:${char.leftPct}%; --row-bottom:${rowBottom}; --part-x:${st.partX}px; --step-y:${st.stepY}px; --char-scale:${st.scale};"
        aria-hidden="true"
      >
        <div class="ensemble-floor-rim-glow" style="background: radial-gradient(ellipse at center, ${char.accentHex}88 0%, ${char.accentHex}28 52%, transparent 78%);"></div>
        ${renderSpriteLoop(char.spriteUrl, st.mode, char.rimGlow)}
      </div>
    `;
  }).join("");

  // Render interactive slim silhouette hitboxes in strict visual left-to-right order (0..9)
  // so deterministic Focus Zone traversal steps cleanly left-to-right across all 10 characters.
  const hitboxes = ENSEMBLE_VISUAL_LR_ORDER.map((idx, visualOrder) => {
    const char = HERO_CHARACTERS[idx];
    if (!char) return "";
    const st = computeCrowdSlotStyle(char, idx, activeChar);
    const isBackRow = char.stageRow === 0;
    const rowBottom = isBackRow ? "5%" : "0%";
    const safeTitle = escapeAttr(char.title);
    const handlers = `
      data-hold-quickplay="cluster"
      data-hold-index="${idx}"
      onpointerdown="window.__beginHoldPointer(event, 'cluster', ${idx})"
      onpointermove="window.__moveHoldPointer(event)"
      onpointerup="window.__endHoldPointer(event, 'cluster', ${idx})"
      onpointerleave="window.__cancelHoldQuickPlay()"
      onpointercancel="window.__cancelHoldQuickPlay()"
      title="${safeTitle}"
      aria-label="${safeTitle}"
      role="button"
    `;
    const bodySlot = `
      <div
        id="hero-hitbox-body-slot-${idx}"
        class="ensemble-hitbox-slot ${isBackRow ? "back-body-layer" : "front-body-layer"}"
        style="--slot-left:${char.leftPct}%; --row-bottom:${rowBottom}; --part-x:${st.partX}px; --step-y:${st.stepY}px;"
      >
        <div
          class="ensemble-hitbox-body ${isBackRow ? "back" : "front"}"
          tabindex="0"
          data-focusable
          data-focus-row="row-ensemble"
          data-focus-id="ensemble-char-${idx}"
          data-ensemble-order="${visualOrder}"
          ${handlers}
        ></div>
      </div>
    `;
    const headSlot = isBackRow
      ? `
      <div
        id="hero-hitbox-head-slot-${idx}"
        class="ensemble-hitbox-slot back-head-layer"
        style="--slot-left:${char.leftPct}%; --row-bottom:5%; --part-x:${st.partX}px; --step-y:${st.stepY}px;"
      >
        <div class="ensemble-hitbox-head" ${handlers}></div>
      </div>
    `
      : "";
    return bodySlot + headSlot;
  }).join("");

  return visuals + hitboxes;
}

function renderClusterPortalHero() {
  const focusedChar = HERO_CHARACTERS[state.heroIndex] || HERO_CHARACTERS[7];
  const primaryLabel = getHeroPrimaryActionLabel(focusedChar);
  const eyebrow = getHeroEyebrow(focusedChar);
  // Subtle ambient wash capped at ~9% opacity so it never washes out neighboring characters
  const washGrad = `radial-gradient(ellipse 52% 48% at 50% 60%, ${focusedChar.accentHex}17 0%, ${focusedChar.accentHex}06 46%, transparent 74%)`;
  const hasNewEp = hasNewEpisodeForShow(focusedChar.targetShow);
  const webMode = isWebPlatformRuntime();
  const showHoldHint = !state.hasCompletedHoldOk && (isNativePlatformRuntime() || state.webInputMode === "dpad");

  return `
    <section class="ensemble-stage-section" aria-label="Interleaved 2-Row 10-Character Tamil Ensemble Stage">
      <div id="hero-wash-a" class="ensemble-ambient-wash-layer active" style="background: ${washGrad};"></div>
      <div id="hero-wash-b" class="ensemble-ambient-wash-layer" style="background: ${washGrad};"></div>

      ${
        showHoldHint
          ? `
        <div class="ensemble-top-strip" id="hero-hold-hint-strip">
          <span class="cluster-top-pill">
            ${ICONS.sparkle}
            <span>Hold OK 1.2s for Quick-Play</span>
          </span>
        </div>
      `
          : ""
      }

      ${
        webMode
          ? `
        <button
          class="ensemble-edge-arrow left"
          aria-label="Previous Character"
          data-focusable
          data-focus-row="row-hero"
          data-focus-id="hero-prev-btn"
          data-hero-stage="true"
          onclick="window.__cycleHero(-1)"
        >
          ${ICONS.chevronLeft}
        </button>
        <button
          class="ensemble-edge-arrow right"
          aria-label="Next Character"
          data-focusable
          data-focus-row="row-hero"
          data-focus-id="hero-next-btn"
          data-hero-stage="true"
          onclick="window.__cycleHero(1)"
        >
          ${ICONS.chevronRight}
        </button>
      `
          : ""
      }

      <div
        class="ensemble-stage-viewport"
        id="ensemble-stage-viewport"
        onpointerdown="window.__onStagePanDown(event)"
        onpointermove="window.__onStagePanMove(event)"
        onpointerup="window.__onStagePanUp(event)"
        onpointercancel="window.__onStagePanCancel()"
      >
        <div class="ensemble-floor-shadow"></div>
        <div class="ensemble-2row-track" id="ensemble-cast-track">
          ${renderEnsembleInterleavedMarkup(focusedChar)}
        </div>
        <div class="ensemble-bottom-vignette"></div>
      </div>

      <!-- Tight Floating Hero Overlay (Cast Dock + Merged Eyebrow + Title + Action Pills) -->
      <div class="ensemble-hero-overlay">
        <div class="ensemble-quickjump-dock" id="hero-dots" role="tablist" aria-label="Jump to Show">
          ${HERO_CHARACTERS.map((c, idx) => {
            const dotHasNew = hasNewEpisodeForShow(c.targetShow);
            return `<button
              type="button"
              class="quickjump-dot ${idx === state.heroIndex ? "active" : ""} ${dotHasNew ? "has-new" : ""}"
              style="--dot-accent:${c.accentHex};"
              aria-label="${escapeAttr(c.title)}"
              onclick="window.__selectHeroChar(${idx}, false)"
            ></button>`;
          }).join("")}
        </div>

        <div class="ensemble-hero-meta" id="hero-hud-header">
          <div class="ensemble-hero-meta-left">
            <div class="ensemble-eyebrow">
              <span id="hero-title-dot" class="ensemble-eyebrow-dot" style="background:${focusedChar.accentHex}; box-shadow: 0 0 10px ${focusedChar.accentHex};"></span>
              <span id="hero-hud-eyebrow">${escapeHtml(eyebrow)}</span>
            </div>
            <div class="ensemble-hero-title-row">
              <h1 id="hero-hud-title" class="ensemble-hero-title">${escapeHtml(focusedChar.title)}</h1>
              <span id="hero-new-ep-pill" class="new-ep-pulse-pill" style="${hasNewEp ? "" : "display:none;"}">
                <span class="new-ep-pulse-dot"></span>
                <span>New Episode</span>
              </span>
            </div>
          </div>

          <div class="ensemble-hero-actions">
            ${
              !webMode
                ? `<button
              class="cluster-arrow-btn"
              aria-label="Previous Character"
              data-focusable
              data-focus-row="row-hero"
              data-focus-id="hero-prev-btn"
              data-hero-stage="true"
              onclick="window.__cycleHero(-1)"
            >
              ${ICONS.chevronLeft}
            </button>`
                : ""
            }

            <button
              class="ensemble-primary-cta"
              data-focusable
              data-focus-row="row-hero"
              data-focus-id="hero-primary-btn"
              data-hero-stage="true"
              data-hold-quickplay="cluster-primary"
              onpointerdown="window.__beginHoldPointer(event, 'cluster-primary', state.heroIndex)"
              onpointerup="window.__endHoldPointer(event, 'cluster-primary', state.heroIndex)"
              onpointerleave="window.__cancelHoldQuickPlay()"
              onpointercancel="window.__cancelHoldQuickPlay()"
            >
              ${ICONS.play}
              <span id="hero-primary-label">${escapeHtml(primaryLabel)}</span>
            </button>

            <button
              class="cluster-secondary-btn"
              data-focusable
              data-focus-row="row-hero"
              data-focus-id="hero-secondary-btn"
              data-hero-stage="true"
              onclick="window.__quickPlayClusterIndex(state.heroIndex)"
            >
              ${focusedChar.targetShow === "Bigg Boss Tamil" ? `<span class="live-dot"></span><span>24/7 Live</span>` : `${ICONS.sparkle}<span>Quick-Play</span>`}
            </button>

            ${
              !webMode
                ? `<button
              class="cluster-arrow-btn"
              aria-label="Next Character"
              data-focusable
              data-focus-row="row-hero"
              data-focus-id="hero-next-btn"
              data-hero-stage="true"
              onclick="window.__cycleHero(1)"
            >
              ${ICONS.chevronRight}
            </button>`
                : ""
            }
          </div>
        </div>
      </div>
    </section>
  `;
}

function renderResumeFloatingPill() {
  // Never duplicate the red RESUME pill above a visible Continue Watching carousel on Home
  const historyCount = Object.keys(state.watchHistory || {}).length;
  if (state.activeTab === "home" && historyCount > 0) return "";
  const item = getLatestUnfinishedItem();
  if (!item) return "";
  const pct = Math.min(99, Math.max(4, Math.round((item.progressRatio || 0) * 100)));
  const remainingSec = Math.max(0, (item.durationSec || 0) - (item.positionSec || 0));
  const timeHint =
    remainingSec > 60
      ? `${Math.ceil(remainingSec / 60)}m left • ${formatTime(item.positionSec)}`
      : `At ${formatTime(item.positionSec)}`;

  return `
    <div class="resume-floating-wrap">
      <button
        class="resume-floating-pill"
        data-focusable
        data-focus-row="row-resume-pill"
        data-focus-id="home-resume-pill"
        onclick="window.__resumeUnfinishedItem('${escapeAttr(item.id)}')"
      >
        <div class="resume-pill-info">
          <div class="resume-pill-line">
            <span class="resume-pill-show">${escapeHtml(item.showName || "Continue Watching")}</span>
            <span style="color:rgba(255,255,255,0.35);">•</span>
            <span class="resume-pill-ep">${escapeHtml(item.title || item.date || "Latest Episode")}</span>
            <span class="resume-pill-time tabular-nums">${escapeHtml(timeHint)}</span>
          </div>
          <div class="resume-progress-track">
            <div class="resume-progress-fill" style="width:${pct}%;"></div>
          </div>
        </div>
        <span class="resume-pill-cta">
          ${ICONS.play}
          <span>Resume</span>
        </span>
      </button>
    </div>
  `;
}

function updateHeroStageInPlace() {
  const focusedChar = HERO_CHARACTERS[state.heroIndex] || HERO_CHARACTERS[7];
  const primaryLabel = getHeroPrimaryActionLabel(focusedChar);
  const eyebrow = getHeroEyebrow(focusedChar);
  const hasNewEp = hasNewEpisodeForShow(focusedChar.targetShow);

  // Smooth GPU-composited opacity crossfade between wash-a and wash-b (subtle <= 9% intensity)
  const washA = document.getElementById("hero-wash-a");
  const washB = document.getElementById("hero-wash-b");
  if (washA && washB) {
    const nextGrad = `radial-gradient(ellipse 52% 48% at 50% 60%, ${focusedChar.accentHex}17 0%, ${focusedChar.accentHex}06 46%, transparent 74%)`;
    const nextLayer = state.ambientWashLayer === 0 ? washB : washA;
    const prevLayer = state.ambientWashLayer === 0 ? washA : washB;
    nextLayer.style.background = nextGrad;
    nextLayer.classList.add("active");
    prevLayer.classList.remove("active");
    state.ambientWashLayer = state.ambientWashLayer === 0 ? 1 : 0;
  }

  const titleDot = document.getElementById("hero-title-dot");
  if (titleDot) {
    titleDot.style.background = focusedChar.accentHex;
    titleDot.style.boxShadow = `0 0 10px ${focusedChar.accentHex}`;
  }
  const hudTitle = document.getElementById("hero-hud-title");
  if (hudTitle) hudTitle.textContent = focusedChar.title;
  const hudEyebrow = document.getElementById("hero-hud-eyebrow");
  if (hudEyebrow) hudEyebrow.textContent = eyebrow;
  const newEpPill = document.getElementById("hero-new-ep-pill");
  if (newEpPill) newEpPill.style.display = hasNewEp ? "" : "none";
  const priLabel = document.getElementById("hero-primary-label");
  if (priLabel) priLabel.textContent = primaryLabel;
  const secBtn = document.querySelector('[data-focus-id="hero-secondary-btn"]');
  if (secBtn) {
    secBtn.innerHTML =
      focusedChar.targetShow === "Bigg Boss Tamil"
        ? `<span class="live-dot"></span><span>24/7 Live</span>`
        : `${ICONS.sparkle}<span>Quick-Play</span>`;
  }

  const dotsWrap = document.getElementById("hero-dots");
  if (dotsWrap) {
    Array.from(dotsWrap.children).forEach((dot, idx) => {
      dot.classList.toggle("active", idx === state.heroIndex);
    });
  }

  HERO_CHARACTERS.forEach((char, idx) => {
    const node = document.getElementById(`hero-cutout-${idx}`);
    if (!node) return;
    const st = computeCrowdSlotStyle(char, idx, focusedChar);
    node.style.zIndex = String(st.zIdx);
    node.style.setProperty("--part-x", `${st.partX}px`);
    node.style.setProperty("--step-y", `${st.stepY}px`);
    node.style.setProperty("--char-scale", String(st.scale));
    node.classList.toggle("focused", st.cls === "focused");
    node.classList.toggle("dimmed", st.cls === "dimmed");

    const bodySlot = document.getElementById(`hero-hitbox-body-slot-${idx}`);
    if (bodySlot) {
      bodySlot.style.setProperty("--part-x", `${st.partX}px`);
      bodySlot.style.setProperty("--step-y", `${st.stepY}px`);
    }
    const headSlot = document.getElementById(`hero-hitbox-head-slot-${idx}`);
    if (headSlot) {
      headSlot.style.setProperty("--part-x", `${st.partX}px`);
      headSlot.style.setProperty("--step-y", `${st.stepY}px`);
    }

    const viewport = node.querySelector(".sprite-loop-viewport");
    const rowLayer = node.querySelector(".sprite-row-layer");
    const colLayer = node.querySelector(".sprite-col-layer");
    if (viewport) viewport.style.filter = st.cls === "focused" ? char.rimGlow : "";
    if (rowLayer) rowLayer.classList.toggle("row-focused", st.cls === "focused");
    if (colLayer) {
      colLayer.classList.toggle("anim-focused", st.mode === "focused");
      colLayer.classList.toggle("anim-idle", st.mode === "idle");
      colLayer.classList.toggle("anim-paused", st.mode === "paused");
    }
  });

  centerEnsembleCastTrack();

  document.querySelectorAll(".show-pill-btn[data-show-key]").forEach((btn) => {
    btn.classList.toggle("active", btn.getAttribute("data-show-key") === state.selectedShow);
  });
  const featTitle = document.getElementById("featured-show-title");
  if (featTitle && SHOW_METADATA[state.selectedShow] && featTitle.textContent !== state.selectedShow) {
    const sec = document.getElementById("section-featured-show");
    if (sec) sec.outerHTML = renderFeaturedShowSection();
  }
}

function renderQuickShelfModal() {
  const showName = state.shelfOpenForShow;
  const meta = SHOW_METADATA[showName] || SHOW_METADATA["Bigg Boss Tamil"];
  const eps = state.episodes.filter((e) => e.showName === showName).slice(0, 12);

  return `
    <div class="shelf-modal-backdrop" onclick="if(event.target===this) window.__closeShelfModal()">
      <div class="shelf-modal-sheet" role="dialog" aria-modal="true" onclick="event.stopPropagation()">
        <div class="section-header" style="margin-bottom:4px;">
          <div>
            <div style="font-size:11px; font-weight:800; color:${meta.accent}; text-transform:uppercase; letter-spacing:1px;">
              ${escapeHtml(meta.badge)}
            </div>
            <div style="font-size:20px; font-weight:900; color:#fff; margin-top:2px;">
              ${escapeHtml(showName)} — Quick Shelf
            </div>
          </div>
          <div style="display:flex; gap:8px; align-items:center;">
            <button
              class="section-link-btn"
              data-focusable
              data-focus-row="shelf-header"
              data-focus-id="shelf-view-all-btn"
              onclick="window.__openShowHub('${escapeAttr(showName)}')"
            >
              <span>All Seasons</span>
              ${ICONS.chevronRight}
            </button>
            <button
              class="icon-glass-btn"
              aria-label="Close Shelf"
              data-focusable
              data-focus-row="shelf-header"
              data-focus-id="shelf-close-btn"
              onclick="window.__closeShelfModal()"
            >
              ${ICONS.close}
            </button>
          </div>
        </div>

        <div class="shelf-episodes-list">
          ${eps
            .map(
              (ep, idx) => `
              <button
                class="shelf-ep-item"
                data-focusable
                data-focus-row="shelf-row-${idx}"
                data-focus-id="shelf-ep-${idx}"
                onclick="window.__playEpisodeById('${escapeAttr(ep.id)}', 'shelf-ep-${idx}')"
              >
                  <div class="shelf-ep-thumb" data-tmdb-key="${escapeAttr(getTmdbCacheKey(ep.showName || showName))}">
                    ${renderTieredThumbnailMarkup({
                      rawUrl: ep.thumbnailUrl,
                      showTitle: ep.showName || showName,
                      channelName: meta.channel || "Tamil TV",
                      episodeBadge: ep.date || "",
                    })}
                  </div>
                  <div style="flex:1; min-width:0;">
                    <div style="font-size:14px; font-weight:700; color:#fff; line-height:1.35; display:flex; align-items:center; gap:7px;">
                      ${isEpisodeWatched(ep.id) ? `<span class="watched-emerald-dot" title="Watched"></span>` : ""}
                      <span style="overflow:hidden; text-overflow:ellipsis; white-space:nowrap;">${escapeHtml(ep.title)}</span>
                    </div>
                    <div style="font-size:11.5px; color:var(--text-secondary); margin-top:4px;">
                      ${escapeHtml(ep.date)} • 1080p HD ${isEpisodeWatched(ep.id) ? "• Watched" : ""}
                    </div>
                  </div>
                  <div class="play-circle-icon" style="width:38px; height:38px; flex-shrink:0;">
                    ${ICONS.play}
                  </div>
                </button>
              `
            )
            .join("")}
        </div>
      </div>
    </div>
  `;
}

function renderActiveTabView() {
  if (state.activeTab === "shows") return renderShowsHubView();
  if (state.activeTab === "movies") return renderMoviesGridView();
  if (state.activeTab === "live") return renderLiveStreamHubView();
  if (state.activeTab === "mylist") return renderMyListView();
  return renderHomeHubView();
}

function renderSkeletonEpisodeCards(count = 4) {
  return Array.from({ length: count })
    .map(
      () => `
      <div class="media-card skeleton-shimmer-card" aria-hidden="true">
        <div class="media-thumb-wrap skeleton-shimmer-box"></div>
        <div class="media-card-body">
          <div class="skeleton-shimmer-line" style="width:84%; height:13px;"></div>
          <div class="skeleton-shimmer-line" style="width:52%; height:10px; margin-top:4px;"></div>
        </div>
      </div>
    `
    )
    .join("");
}

function renderSkeletonMovieCards(count = 8) {
  return Array.from({ length: count })
    .map(
      () => `
      <div class="movie-poster-card skeleton-shimmer-card movie-skeleton" aria-hidden="true">
        <div class="movie-poster-wrap skeleton-shimmer-box poster"></div>
        <div class="media-card-body">
          <div class="skeleton-shimmer-line" style="width:78%; height:13px;"></div>
          <div class="skeleton-shimmer-line short" style="margin-top:4px;"></div>
        </div>
      </div>
    `
    )
    .join("");
}

function renderFeaturedShowSection() {
  const selectedShowEps = state.episodes.filter((e) => e.showName === state.selectedShow);
  const showSkeletonRail = state.loadingCatalog && (!state.catalogSynced || selectedShowEps.length === 0);
  return `
    <section id="section-featured-show">
      <div class="section-header">
        <div class="section-title-group">
          <h2 class="section-title">
            ${ICONS.sparkle}
            <span id="featured-show-title">${escapeHtml(state.selectedShow)}</span>
          </h2>
          <span class="section-badge">${escapeHtml(SHOW_METADATA[state.selectedShow]?.badge || "1080p HD")}</span>
        </div>
        <div class="section-header-actions">
          <button class="rail-scroll-btn" title="Scroll Left" onclick="window.__scrollRail('rail-featured-show', -1)">${ICONS.chevronLeft}</button>
          <button class="rail-scroll-btn" title="Scroll Right" onclick="window.__scrollRail('rail-featured-show', 1)">${ICONS.chevronRight}</button>
          <button
            class="section-link-btn"
            data-focusable
            data-focus-row="row-featured-show-hdr"
            data-focus-id="home-open-show-hub"
            onclick="window.__openShowHub('${escapeAttr(state.selectedShow)}')"
          >
            <span>All Seasons</span>
            ${ICONS.chevronRight}
          </button>
        </div>
      </div>
      <div class="horizontal-rail" id="rail-featured-show">
        ${
          showSkeletonRail
            ? renderSkeletonEpisodeCards(5)
            : selectedShowEps
                .slice(0, 14)
                .map((ep, idx) => renderEpisodeCard(ep, `sel-ep-${idx}`, "row-featured-show"))
                .join("") + (state.loadingCatalog ? renderSkeletonEpisodeCards(2) : "")
        }
      </div>
    </section>
  `;
}

function renderHomeHubView() {
  const showKeys = Object.keys(SHOW_METADATA);
  const historyItems = Object.values(state.watchHistory)
    .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0))
    .slice(0, 10);

  const webMode = isWebPlatformRuntime();
  return `
    <!-- Show Filter Pill Bar -->
    <div class="show-pills-wrap">
      ${webMode ? `<button class="pills-scroll-paddle left" aria-label="Scroll shows left" onclick="window.__scrollRail('home-show-pills-bar', -1)">${ICONS.chevronLeft}</button>` : ""}
      <div class="show-pills-bar" id="home-show-pills-bar" role="tablist" aria-label="Show Filter">
        ${showKeys
          .map((key, idx) => {
            const meta = SHOW_METADATA[key];
            const isActive = state.selectedShow === key;
            return `
              <button
                class="show-pill-btn ${isActive ? "active" : ""}"
                data-show-key="${escapeAttr(key)}"
                data-focusable
                data-focus-row="row-show-pills"
                data-focus-id="show-pill-${idx}"
                onclick="window.__selectShowPill('${escapeAttr(key)}')"
              >
                ${ICONS.tv}
                <span>${escapeHtml(meta.shortTitle)}</span>
              </button>
            `;
          })
          .join("")}
      </div>
      ${webMode ? `<button class="pills-scroll-paddle right" aria-label="Scroll shows right" onclick="window.__scrollRail('home-show-pills-bar', 1)">${ICONS.chevronRight}</button>` : ""}
    </div>

    ${
      historyItems.length > 0
        ? `
      <section>
        <div class="section-header">
          <div class="section-title-group">
            <h2 class="section-title">${ICONS.play}<span>Continue Watching</span></h2>
            <span class="section-badge">Resume Playback</span>
          </div>
          <div class="section-header-actions">
            <button class="rail-scroll-btn" title="Scroll Left" onclick="window.__scrollRail('rail-continue', -1)">${ICONS.chevronLeft}</button>
            <button class="rail-scroll-btn" title="Scroll Right" onclick="window.__scrollRail('rail-continue', 1)">${ICONS.chevronRight}</button>
          </div>
        </div>
        <div class="horizontal-rail" id="rail-continue">
          ${historyItems
            .map((item, idx) =>
              renderEpisodeCard(item, `cont-${idx}`, "row-continue", item.progressRatio)
            )
            .join("")}
        </div>
      </section>
    `
        : ""
    }

    <!-- Selected Show Latest Episodes Rail -->
    ${renderFeaturedShowSection()}

    <!-- All Other Featured Shows Rails -->
    ${showKeys
      .filter((k) => k !== state.selectedShow)
      .map((showKey, sIdx) => {
        const eps = state.episodes.filter((e) => e.showName === showKey).slice(0, 12);
        if (eps.length === 0) return "";
        const meta = SHOW_METADATA[showKey];
        const railDomId = `rail-show-${sIdx}`;
        const rowName = `row-show-${sIdx}`;
        return `
          <section>
            <div class="section-header">
              <div class="section-title-group">
                <h2 class="section-title">${ICONS.tv}<span>${escapeHtml(showKey)}</span></h2>
                <span class="section-badge">${escapeHtml(meta.badge)}</span>
              </div>
              <div class="section-header-actions">
                <button class="rail-scroll-btn" title="Scroll Left" onclick="window.__scrollRail('${railDomId}', -1)">${ICONS.chevronLeft}</button>
                <button class="rail-scroll-btn" title="Scroll Right" onclick="window.__scrollRail('${railDomId}', 1)">${ICONS.chevronRight}</button>
                <button
                  class="section-link-btn"
                  data-focusable
                  data-focus-row="${rowName}-hdr"
                  data-focus-id="home-show-more-${sIdx}"
                  onclick="window.__openShowHub('${escapeAttr(showKey)}')"
                >
                  <span>All Seasons</span>
                  ${ICONS.chevronRight}
                </button>
              </div>
            </div>
            <div class="horizontal-rail" id="${railDomId}">
              ${eps.map((ep, idx) => renderEpisodeCard(ep, `rail-${sIdx}-${idx}`, rowName)).join("")}
            </div>
          </section>
        `;
      })
      .join("")}

    <!-- Latest Tamil Movies (4-in-a-row Grid Preview) -->
    <section>
      <div class="section-header">
        <div class="section-title-group">
          <h2 class="section-title">${ICONS.film}<span>Latest Tamil Movies (1080p HD)</span></h2>
          <span class="section-badge">Multi-Mirror Direct Play</span>
        </div>
        <button
          class="section-link-btn"
          data-focusable
          data-focus-row="row-home-movies-hdr"
          data-focus-id="home-movies-all"
          onclick="window.__switchTab('movies')"
        >
          <span>Full Catalog</span>
          ${ICONS.chevronRight}
        </button>
      </div>
      <div class="movies-grid-4col">
        ${
          state.loadingCatalog && (!state.catalogSynced || state.movies.length === 0)
            ? renderSkeletonMovieCards(8)
            : state.movies
                .slice(0, 8)
                .map((mov, idx) => renderMovieCard(mov, `home-mov-${idx}`, "row-home-movies-grid"))
                .join("")
        }
      </div>
    </section>
  `;
}

function renderShowsHubView() {
  const showKeys = Object.keys(SHOW_METADATA);
  const currentMeta = SHOW_METADATA[state.selectedShow] || SHOW_METADATA["Bigg Boss Tamil"];
  const configuredSeasons = Array.isArray(currentMeta.seasons) ? currentMeta.seasons : [];
  const activeSeasonObj =
    configuredSeasons.find((s) => s.id === state.selectedSeason) || configuredSeasons[0] || null;

  const filteredEps =
    state.seasonEpisodes && state.seasonEpisodesKey === `${state.selectedShow}:${activeSeasonObj?.id}`
      ? state.seasonEpisodes
      : state.episodes.filter((e) => e.showName === state.selectedShow);

  const latestEp = filteredEps.find((e) => !e.isLiveStream) || filteredEps[0] || null;
  const resumeEntry = filteredEps
    .map((e) => ({ ep: e, hist: state.watchHistory[e.id] }))
    .filter((x) => x.hist && x.hist.progressRatio > 0.03 && x.hist.progressRatio < 0.96)
    .sort((a, b) => (b.hist.updatedAt || 0) - (a.hist.updatedAt || 0))[0];
  const primaryPlayEp = resumeEntry ? resumeEntry.ep : latestEp;
  const primaryPlayLabel = resumeEntry ? "Resume" : "Play Latest";

  const tmdbKey = getTmdbCacheKey(state.selectedShow);
  const cachedArt = getCachedTmdbArtwork(state.selectedShow);
  const fallbackCover = resolveEpisodeCoverFallback(state.selectedShow) || latestEp?.thumbnailUrl || "";
  const backdropUrl =
    (cachedArt && (cachedArt.backdropUrl || cachedArt.posterUrl)) || fallbackCover || "";
  const showDescription =
    currentMeta.description ||
    currentMeta.tagline ||
    `Watch full HD episodes of ${state.selectedShow} from ${currentMeta.channel || "Tamil TV"} with instant season switching and zero ads.`;
  const isSavedInWatchlist = Boolean(
    latestEp && state.myList.some((m) => m.showName === state.selectedShow || m.id === latestEp.id)
  );
  const displaySeasons =
    configuredSeasons.length > 0
      ? configuredSeasons
      : [{ id: "1", label: "Season 01" }];

  return `
    <section class="netflix-detail-stage" aria-label="${escapeAttr(state.selectedShow)} Details">
      <div class="netflix-detail-backdrop-wrap" data-tmdb-key="${escapeAttr(tmdbKey)}" data-tmdb-shape="backdrop">
        ${
          backdropUrl
            ? `<img
                src="${escapeAttr(backdropUrl)}"
                alt=""
                class="netflix-detail-backdrop-img"
                loading="eager"
                decoding="async"
                onerror="this.style.display='none'"
              />`
            : ""
        }
        <div class="netflix-detail-vignette-left"></div>
        <div class="netflix-detail-vignette-bottom"></div>
      </div>

      <div class="netflix-detail-upper">
        <div class="netflix-detail-info">
          <div class="netflix-detail-kicker-row">
            <button
              type="button"
              class="netflix-back-pill"
              tabindex="0"
              data-focusable
              data-focus-row="detail-actions"
              data-focus-id="detail-back-btn"
              onclick="window.__returnFromShowDetail()"
            >
              ${ICONS.back}
              <span>Back</span>
            </button>
            <span class="netflix-channel-badge">${escapeHtml(currentMeta.channel || "Tamil TV")}</span>
            <span class="netflix-meta-dot netflix-meta-dot-primary" aria-hidden="true">•</span>
            <span class="netflix-meta-text">${escapeHtml(currentMeta.badge || "1080p HD")}</span>
            <span class="netflix-meta-dot" aria-hidden="true">•</span>
            <span class="netflix-meta-text">${
              state.loadingSeason ? "Syncing..." : `${filteredEps.length} Episodes`
            }</span>
          </div>

          <h1 class="netflix-detail-title">${escapeHtml(state.selectedShow)}</h1>
          <p class="netflix-detail-desc">${escapeHtml(showDescription)}</p>

          <div class="netflix-detail-cta-row">
            <button
              type="button"
              class="netflix-play-btn"
              tabindex="0"
              data-focusable
              data-focus-row="detail-actions"
              data-focus-id="detail-play-latest"
              ${primaryPlayEp ? `data-prefetch-url="${escapeAttr(primaryPlayEp.episodePageUrl || primaryPlayEp.url || "")}"` : ""}
              onclick="window.__playShowDetailPrimary()"
            >
              ${ICONS.play}
              <span>${escapeHtml(primaryPlayLabel)}</span>
            </button>

            <button
              type="button"
              class="netflix-glass-btn ${isSavedInWatchlist ? "active" : ""}"
              tabindex="0"
              data-focusable
              data-focus-row="detail-actions"
              data-focus-id="detail-watchlist-btn"
              onclick="window.__toggleShowDetailWatchlist()"
            >
              ${isSavedInWatchlist ? ICONS.bookmarkFilled : ICONS.bookmark}
              <span>${isSavedInWatchlist ? "In Watchlist" : "+ Watchlist"}</span>
            </button>

            <button
              type="button"
              class="netflix-glass-btn icon-only"
              title="Refresh Episodes"
              aria-label="Refresh Episodes"
              tabindex="0"
              data-focusable
              data-focus-row="detail-actions"
              data-focus-id="detail-refresh-btn"
              onclick="window.__refreshCurrentShowDetail()"
            >
              ${ICONS.refresh}
            </button>
          </div>

          <!-- D-Pad Focusable Multi-Source Switcher Pill -->
          <div class="source-switcher-pill-bar" role="radiogroup" aria-label="TV Show Source" style="margin-top:8px;">
            ${[
              { id: "tamildhool", label: "TamilDhool (Primary)" },
              { id: "tamilsiragu", label: "TamilSiragu" },
              { id: "backup", label: "Backup" },
            ]
              .map(
                (srcOpt) => `
              <button
                type="button"
                class="source-switcher-btn ${(state.selectedTvSource || "tamildhool") === srcOpt.id ? "active" : ""}"
                tabindex="0"
                data-focusable
                data-focus-row="detail-source-switcher"
                data-focus-id="detail-source-${srcOpt.id}"
                onclick="window.__selectTvSource('${srcOpt.id}')"
              >
                <span>${srcOpt.label}</span>
              </button>
            `
              )
              .join("")}
          </div>
        </div>

        <!-- Netflix-Style Right-Side Vertical Season Selector (TV/Desktop) & Pill Strip (Mobile) -->
        <nav class="netflix-detail-seasons" aria-label="Seasons">
          ${displaySeasons
            .map((sObj, sIdx) => {
              const isSelected = activeSeasonObj ? activeSeasonObj.id === sObj.id : sIdx === 0;
              const isEmpty = Boolean(state.emptySeasonIds[`${state.selectedShow}:${sObj.id}`]);
              const cleanLabel = String(sObj.label || `Season ${sObj.id}`).replace(/\s*\(.*?\)\s*/g, "").trim();
              return `
                <button
                  type="button"
                  class="netflix-season-btn ${isSelected ? "active" : ""} ${isEmpty ? "season-empty" : ""}"
                  ${isEmpty ? 'disabled aria-disabled="true"' : 'tabindex="0" data-focusable'}
                  data-focus-row="detail-seasons"
                  data-focus-id="season-pill-${escapeAttr(sObj.id)}"
                  onclick="window.__selectSeason('${escapeAttr(sObj.id)}')"
                >
                  <span>${escapeHtml(cleanLabel)}</span>
                  <span class="netflix-season-dash" aria-hidden="true"></span>
                </button>
              `;
            })
            .join("")}
        </nav>
      </div>

      <!-- Lower ~45% Viewport: Immediate Horizontal Scrollable Episode Rail (TV) / Compact List (Mobile) -->
      <div class="netflix-detail-episodes-zone">
        <div class="netflix-episodes-toolbar">
          <div class="netflix-episodes-heading">
            <span>${escapeHtml(activeSeasonObj?.label || "Latest Episodes")}</span>
            <span class="netflix-episodes-count">${
              state.loadingSeason ? "Loading episodes..." : `${filteredEps.length} Available`
            }</span>
          </div>
          <div class="netflix-rail-arrows">
            <button
              type="button"
              class="netflix-rail-arrow"
              aria-label="Previous Episodes"
              onclick="window.__scrollRail('netflix-detail-episodes-rail', -1)"
            >${ICONS.chevronLeft}</button>
            <button
              type="button"
              class="netflix-rail-arrow"
              aria-label="Next Episodes"
              onclick="window.__scrollRail('netflix-detail-episodes-rail', 1)"
            >${ICONS.chevronRight}</button>
          </div>
        </div>

        ${
          state.loadingSeason
            ? `
          <div class="netflix-detail-episodes-rail" id="netflix-detail-episodes-rail">
            ${Array.from({ length: 5 })
              .map(
                () => `
              <div class="netflix-ep-skeleton">
                <div class="skeleton-thumb"></div>
                <div class="skeleton-line wide"></div>
                <div class="skeleton-line short"></div>
              </div>
            `
              )
              .join("")}
          </div>
        `
            : filteredEps.length === 0
            ? `
          <div class="netflix-empty-episodes">
            <div>No episodes cached for this season yet.</div>
            <button
              type="button"
              class="netflix-glass-btn"
              tabindex="0"
              data-focusable
              data-focus-row="detail-episodes"
              data-focus-id="hub-ep-0"
              onclick="window.__refreshCurrentShowDetail()"
            >${ICONS.refresh}<span>Sync Episodes</span></button>
          </div>
        `
            : `
          <div class="netflix-detail-episodes-rail" id="netflix-detail-episodes-rail">
            ${filteredEps
              .map((ep, idx) =>
                renderEpisodeCard(ep, `hub-ep-${idx}`, "detail-episodes", undefined, false)
              )
              .join("")}
            ${
              state.seasonPagination?.nextPageUrl
                ? `
              <button
                type="button"
                class="netflix-load-older-card"
                tabindex="0"
                data-focusable
                data-focus-row="detail-episodes"
                data-focus-id="hub-load-older-btn"
                onclick="window.__loadOlderSeasonEpisodes()"
              >
                ${ICONS.refresh}
                <span>${state.loadingOlderSeason ? "Loading..." : "Load Older Episodes"}</span>
              </button>
            `
                : ""
            }
          </div>
        `
        }
      </div>
    </section>

    <!-- Compact Show Switcher Strip below the main viewport -->
    <section class="netflix-more-shows-strip" aria-label="Switch Tamil TV Show">
      <div class="section-header" style="margin-bottom:10px;">
        <div class="section-title-group">
          <h2 class="section-title" style="font-size:15px;">${ICONS.tv}<span>More Tamil TV Shows</span></h2>
        </div>
      </div>
      <div class="show-pills-wrap">
        ${isWebPlatformRuntime() ? `<button class="pills-scroll-paddle left" aria-label="Scroll shows left" onclick="window.__scrollRail('shows-show-pills-bar', -1)">${ICONS.chevronLeft}</button>` : ""}
        <div class="show-pills-bar" id="shows-show-pills-bar" role="tablist" aria-label="All Shows">
          ${showKeys
            .map(
              (key, idx) => `
            <button
              class="show-pill-btn ${state.selectedShow === key ? "active" : ""}"
              data-show-key="${escapeAttr(key)}"
              tabindex="0"
              data-focusable
              data-focus-row="row-shows-pills"
              data-focus-id="shows-tab-pill-${idx}"
              onclick="window.__selectShowPill('${escapeAttr(key)}')"
            >
              ${ICONS.tv}
              <span>${escapeHtml(SHOW_METADATA[key]?.shortTitle || key)}</span>
            </button>
          `
            )
            .join("")}
        </div>
        ${isWebPlatformRuntime() ? `<button class="pills-scroll-paddle right" aria-label="Scroll shows right" onclick="window.__scrollRail('shows-show-pills-bar', 1)">${ICONS.chevronRight}</button>` : ""}
      </div>
    </section>
  `;
}

function renderMoviesGridView() {
  return `
    <div class="section-header">
      <div class="section-title-group">
        <h1 class="section-title" style="font-size:22px;">${ICONS.film}<span>Tamil Blockbuster Movies</span></h1>
        <span class="section-badge">Multi-Mirror Adaptive HLS</span>
      </div>
    </div>
    <div class="movies-grid-4col">
      ${
        state.loadingCatalog && (!state.catalogSynced || state.movies.length === 0)
          ? renderSkeletonMovieCards(8)
          : state.movies
              .map((mov, idx) => renderMovieCard(mov, `grid-mov-${idx}`, "row-movies-grid"))
              .join("")
      }
    </div>
  `;
}

function renderLiveStreamHubView() {
  const liveEps = state.episodes.filter((e) => e.isLiveStream);
  return `
    <div class="section-header">
      <div class="section-title-group">
        <h1 class="section-title" style="font-size:22px;">${ICONS.live}<span>24/7 Live Broadcast Channels</span></h1>
        <span class="section-badge">Real-Time HLS Feeds</span>
      </div>
    </div>
    <div class="movies-grid-4col live-tv-grid">
      ${liveEps
        .map((ep, idx) =>
          renderEpisodeCard(ep, `live-ep-${idx}`, "row-live-grid", undefined, true)
        )
        .join("")}
    </div>
  `;
}

function renderMyListView() {
  const historyItems = Object.values(state.watchHistory).sort(
    (a, b) => (b.updatedAt || 0) - (a.updatedAt || 0)
  );
  const activeCustomShow = state.activeCustomShowId
    ? state.customLibrary.find((s) => s.id === state.activeCustomShowId)
    : null;

  return `
    <!-- DEDICATED SEPARATE CUSTOM LIBRARY SECTION -->
    <section>
      <div class="section-header">
        <div class="section-title-group">
          <h1 class="section-title" style="font-size:22px;">${ICONS.tv}<span>Custom Library</span></h1>
          <span class="section-badge">${state.customLibrary.length} Extracted Shows</span>
        </div>
        <div style="display:flex; gap:8px; flex-wrap:wrap;">
          ${
            state.customLibrary.length > 0
              ? `<button
                  class="section-link-btn"
                  data-focusable
                  data-focus-row="row-custom-header"
                  data-focus-id="custom-sync-all-btn"
                  onclick="window.__syncAllCustomShows()"
                >
                  ${ICONS.refresh}
                  <span>${state.syncingAllCustom ? "Syncing..." : "Sync All"}</span>
                </button>`
              : ""
          }
          <button
            class="pill-action-btn live-pill"
            data-focusable
            data-focus-row="row-custom-header"
            data-focus-id="custom-add-links-btn"
            onclick="window.__openAddLinksModal()"
          >
            <span>+ Add Show Links</span>
          </button>
        </div>
      </div>

      ${
        activeCustomShow
          ? `
        <div style="margin-bottom:18px;">
          <div style="display:flex; align-items:center; justify-content:space-between; gap:12px; margin-bottom:14px; flex-wrap:wrap;">
            <div style="display:flex; align-items:center; gap:10px;">
              <button
                class="section-link-btn"
                data-focusable
                data-focus-row="row-custom-detail-hdr"
                data-focus-id="custom-detail-back"
                onclick="window.__closeCustomShowDetail()"
              >
                ${ICONS.back}
                <span>All Custom Shows</span>
              </button>
              <div>
                <div style="font-size:18px; font-weight:900; color:#fff;">${escapeHtml(activeCustomShow.title)}</div>
                <div style="font-size:12px; color:#38bdf8; font-weight:700;">
                  ${escapeHtml(activeCustomShow.channel || "Custom Source")} • ${(activeCustomShow.episodes || []).length} Episodes
                </div>
              </div>
            </div>
            <div style="display:flex; gap:8px;">
              <button
                class="section-link-btn"
                data-focusable
                data-focus-row="row-custom-detail-hdr"
                data-focus-id="custom-detail-refresh"
                onclick="window.__refreshCustomShow('${escapeAttr(activeCustomShow.id)}')"
              >
                ${ICONS.refresh}
                <span>Refresh</span>
              </button>
              ${
                activeCustomShow.pagination?.nextPageUrl
                  ? `<button
                      class="pill-action-btn"
                      data-focusable
                      data-focus-row="row-custom-detail-hdr"
                      data-focus-id="custom-detail-older"
                      onclick="window.__loadOlderCustomEpisodes('${escapeAttr(activeCustomShow.id)}')"
                    >
                      <span>Load Older Episodes</span>
                    </button>`
                  : ""
              }
            </div>
          </div>
          <div class="movies-grid-4col">
            ${(activeCustomShow.episodes || [])
              .map((ep, idx) =>
                renderEpisodeCard(
                  ep,
                  `custom-ep-${idx}`,
                  "row-custom-ep-grid",
                  undefined,
                  true
                )
              )
              .join("")}
          </div>
        </div>
      `
          : state.customLibrary.length === 0
          ? `<div style="padding:28px; border-radius:16px; background:rgba(255,255,255,0.04); border:1px solid rgba(255,255,255,0.12); color:var(--text-secondary); text-align:center;">
              Paste any TamilDhool or compatible show URL using <strong>+ Add Show Links</strong> to extract and keep your own custom shows separate from built-in catalogs.
            </div>`
          : `<div class="movies-grid-4col">
              ${state.customLibrary
                .map((cShow, idx) => {
                  const epCount = (cShow.episodes || []).length;
                  const isSyncing = Boolean(state.syncingCustomIds[cShow.id]);
                  const tmdbKey = getTmdbCacheKey(cShow.title);
                  return `
                    <div class="custom-library-card">
                      <button
                        class="media-card"
                        style="width:100%; border:none; border-radius:0;"
                        data-focusable
                        data-focus-row="row-custom-grid"
                        data-focus-id="custom-show-${escapeAttr(cShow.id)}"
                        data-hold-quickplay="custom-show"
                        data-hold-id="${escapeAttr(cShow.id)}"
                        onpointerdown="window.__beginHoldPointer(event, 'custom-show', '${escapeAttr(cShow.id)}')"
                        onpointerup="window.__endHoldPointer(event, 'custom-show', '${escapeAttr(cShow.id)}')"
                        onpointerleave="window.__cancelHoldQuickPlay()"
                        onpointercancel="window.__cancelHoldQuickPlay()"
                      >
                        <div class="media-thumb-wrap" data-tmdb-key="${escapeAttr(tmdbKey)}" data-tmdb-shape="backdrop">
                          ${renderTieredThumbnailMarkup({
                            rawUrl: cShow.coverArtwork,
                            showTitle: cShow.title,
                            channelName: cShow.channel || "Custom Library",
                          })}
                          <span class="media-badge-top">${escapeHtml(cShow.channel || "Custom")} • ${epCount} Eps</span>
                        </div>
                        <div class="media-card-body">
                          <div class="media-card-title">${escapeHtml(cShow.title)}</div>
                        </div>
                      </button>
                      <div class="custom-library-actions">
                        <button
                          class="section-link-btn"
                          style="flex:1; justify-content:center;"
                          data-focusable
                          data-focus-row="row-custom-act-${Math.floor(idx / 4)}"
                          data-focus-id="custom-refresh-${escapeAttr(cShow.id)}"
                          onclick="window.__refreshCustomShow('${escapeAttr(cShow.id)}')"
                        >
                          <span>${isSyncing ? "Syncing..." : "Refresh"}</span>
                        </button>
                        <button
                          class="section-link-btn"
                          title="Rename Show"
                          aria-label="Rename Show"
                          data-focusable
                          data-focus-row="row-custom-act-${Math.floor(idx / 4)}"
                          data-focus-id="custom-rename-${escapeAttr(cShow.id)}"
                          onclick="window.__renameCustomShow('${escapeAttr(cShow.id)}')"
                        >
                          ${ICONS.edit}
                          <span>Rename</span>
                        </button>
                        <button
                          class="section-link-btn"
                          style="color:#f87171;"
                          data-focusable
                          data-focus-row="row-custom-act-${Math.floor(idx / 4)}"
                          data-focus-id="custom-del-${escapeAttr(cShow.id)}"
                          onclick="window.__deleteCustomShow('${escapeAttr(cShow.id)}')"
                        >
                          <span>Delete</span>
                        </button>
                      </div>
                    </div>
                  `;
                })
                .join("")}
            </div>`
      }
    </section>

    <section style="margin-top:26px;">
      <div class="section-header">
        <div class="section-title-group">
          <h2 class="section-title">${ICONS.bookmark}<span>My Saved List</span></h2>
          <span class="section-badge">${state.myList.length} Saved</span>
        </div>
      </div>
      ${
        state.myList.length === 0
          ? `<div style="padding:26px; border-radius:16px; background:rgba(255,255,255,0.04); border:1px solid rgba(255,255,255,0.1); color:var(--text-secondary); text-align:center;">
              No saved episodes or movies yet. Select the bookmark button inside the player to save titles here.
            </div>`
          : `<div class="movies-grid-4col">
              ${state.myList
                .map((ep, idx) =>
                  renderEpisodeCard(
                    ep,
                    `mylist-${idx}`,
                    "row-mylist-grid",
                    undefined,
                    true
                  )
                )
                .join("")}
            </div>`
      }
    </section>

    ${
      historyItems.length > 0
        ? `
      <section style="margin-top:24px;">
        <div class="section-header">
          <div class="section-title-group">
            <h2 class="section-title">${ICONS.play}<span>Watch History</span></h2>
          </div>
          <button
            class="section-link-btn"
            data-focusable
            data-focus-row="row-hist-header"
            data-focus-id="clear-hist-btn"
            onclick="window.__clearHistory()"
          >
            <span>Clear History</span>
          </button>
        </div>
        <div class="movies-grid-4col">
          ${historyItems
            .map((item, idx) =>
              renderEpisodeCard(
                item,
                `hist-${idx}`,
                `row-hist-grid-${Math.floor(idx / 4)}`,
                item.progressRatio,
                true
              )
            )
            .join("")}
        </div>
      </section>
    `
        : ""
    }
  `;
}

function renderAddShowLinksModal() {
  const readyItems = (state.extractionStatuses || []).filter(
    (st) => st.phase === "ready" && st.extractedShow
  );
  const hasPendingSave = readyItems.length > 0 && !state.isExtractingLinks;

  return `
    <div class="juicy-modal-backdrop" onclick="if(event.target===this) window.__closeAddLinksModal()">
      <div class="juicy-modal-panel" role="dialog" aria-modal="true" aria-label="Add Show and Stream Links" onclick="event.stopPropagation()">
        <div style="display:flex; align-items:center; justify-content:space-between; gap:12px;">
          <div>
            <div style="font-size:11px; font-weight:800; color:#38bdf8; letter-spacing:1px; text-transform:uppercase;">
              Universal Stream &amp; Show Extractor
            </div>
            <div style="font-size:20px; font-weight:900; color:#fff; margin-top:2px;">
              + Add Show &amp; Stream Links
            </div>
          </div>
          <button
            class="icon-glass-btn"
            aria-label="Close Add Show Links"
            data-focusable
            data-focus-row="addlinks-top"
            data-focus-id="addlinks-close-btn"
            onclick="window.__closeAddLinksModal()"
          >
            ${ICONS.close}
          </button>
        </div>

        <div style="font-size:12.5px; color:rgba(255,255,255,0.72);">
          Paste one or multiple URLs (one per line): <b>luplaylu.com/e/...</b>, embed hosts, TamilDhool shows, direct <b>.m3u8/.mp4</b> streams, or <b>.m3u</b> IPTV live playlists.
        </div>

        <textarea
          id="add-links-textarea"
          class="juicy-textarea"
          placeholder="https://luplaylu.com/e/...&#10;https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/&#10;https://example.com/live/channel.m3u8"
          oninput="state.addLinksDraft = this.value"
        >${escapeHtml(state.addLinksDraft)}</textarea>

        ${
          readyItems.length >= 2
            ? `
          <div class="extract-batch-box">
            <div class="extract-batch-toggle">
              <button
                type="button"
                class="extract-mode-chip ${!state.addLinksGroupIntoSingleShow ? "active" : ""}"
                onclick="window.__setAddLinksGroupMode(false)"
              >Save Separately (${readyItems.length})</button>
              <button
                type="button"
                class="extract-mode-chip ${state.addLinksGroupIntoSingleShow ? "active" : ""}"
                onclick="window.__setAddLinksGroupMode(true)"
              >Combine into 1 Show</button>
            </div>
            ${
              state.addLinksGroupIntoSingleShow
                ? `
              <input
                type="text"
                class="extract-inline-input"
                placeholder="Combined Show Title"
                value="${escapeAttr(state.addLinksGroupTitle || "My Custom Show")}"
                oninput="state.addLinksGroupTitle = this.value"
              />
            `
                : ""
            }
          </div>
        `
            : ""
        }

        <div style="display:flex; gap:10px; justify-content:flex-end;">
          <button
            class="section-link-btn"
            data-focusable
            data-focus-row="addlinks-actions"
            data-focus-id="addlinks-cancel-btn"
            onclick="window.__closeAddLinksModal()"
          >
            <span>Close</span>
          </button>
          ${
            hasPendingSave
              ? `
            <button
              class="pill-action-btn live-pill"
              style="background:#10b981; color:#03140d;"
              data-focusable
              data-focus-row="addlinks-actions"
              data-focus-id="addlinks-save-btn"
              onclick="window.__commitExtractedLinks()"
            >
              <span>${
                state.addLinksGroupIntoSingleShow && readyItems.length >= 2
                  ? `Save Show (${readyItems.length} links)`
                  : `Save to Library (${readyItems.length})`
              }</span>
            </button>
          `
              : `
            <button
              class="pill-action-btn live-pill"
              data-focusable
              data-focus-row="addlinks-actions"
              data-focus-id="addlinks-submit-btn"
              ${state.isExtractingLinks ? "disabled" : ""}
              onclick="window.__submitAddShowLinks()"
            >
              <span>${state.isExtractingLinks ? "Extracting..." : "Extract Links"}</span>
            </button>
          `
          }
        </div>

        ${
          state.extractionStatuses.length > 0
            ? `
          <div class="extract-status-list">
            ${state.extractionStatuses
              .map((st, idx) => {
                const rawBadge = st.statusBadge || "";
                let badgeClass = "fetching";
                let label = "Extracting...";
                if (st.phase === "parsing") {
                  badgeClass = "parsing";
                  label = "Parsing...";
                } else if (st.phase === "error") {
                  badgeClass = "error";
                  label = rawBadge || "Failed";
                } else if (st.phase === "ready") {
                  label = rawBadge || "Direct HD";
                  badgeClass = /live/i.test(label)
                    ? "live"
                    : /embed/i.test(label)
                    ? "embed"
                    : "added";
                } else if (st.phase === "added") {
                  label = rawBadge ? `Saved • ${rawBadge}` : `Added (${st.count || 1})`;
                  badgeClass = "added";
                }
                return `
                  <div class="extract-status-row extract-status-row-col">
                    <div style="display:flex; align-items:center; justify-content:space-between; gap:8px; width:100%;">
                      <span style="overflow:hidden; text-overflow:ellipsis; white-space:nowrap; color:${
                        st.phase === "ready" ? "rgba(255,255,255,0.62)" : "#e2e8f0"
                      }; font-size:12px;">
                        ${escapeHtml(st.phase === "ready" ? st.url : st.title || st.url)}
                      </span>
                      <span class="extract-badge ${badgeClass}">${escapeHtml(label)}</span>
                    </div>
                    ${
                      st.phase === "ready"
                        ? `
                      <input
                        type="text"
                        class="extract-inline-input ${st.needsUserTitle ? "needs-title" : ""}"
                        placeholder="${st.needsUserTitle ? "Name this video before saving..." : "Editable title"}"
                        value="${escapeAttr(st.editableTitle || st.title || `Custom Video ${idx + 1}`)}"
                        oninput="window.__updateExtractionItemTitle(${idx}, this.value)"
                      />
                    `
                        : st.phase === "error" && st.error
                        ? `<div style="font-size:11px; color:#f87171;">${escapeHtml(st.error)}</div>`
                        : ""
                    }
                  </div>
                `;
              })
              .join("")}
          </div>
        `
            : ""
        }
      </div>
    </div>
  `;
}

function renderEpisodeCard(ep, focusId, rowName = "row-featured-show", progressRatio, fluidWidth = false) {
  const historyEntry = state.watchHistory[ep.id];
  const ratio =
    typeof progressRatio === "number"
      ? progressRatio
      : historyEntry
      ? historyEntry.progressRatio
      : 0;
  const watched = isEpisodeWatched(ep.id);
  const showName = ep.showName || "Tamil Series";
  const meta = SHOW_METADATA[showName];
  const channelLabel = meta?.channel || "Tamil TV";
  const topPillLabel = ep.isLiveStream ? "● LIVE" : channelLabel;
  const tmdbKey = getTmdbCacheKey(showName);
  const prefetchUrl = ep.episodePageUrl || ep.url || "";

  return `
    <button
      class="media-card"
      style="${fluidWidth ? "width:100%;" : ""}"
      data-focusable
      data-focus-row="${escapeAttr(rowName)}"
      data-focus-id="${escapeAttr(focusId)}"
      data-prefetch-url="${escapeAttr(prefetchUrl)}"
      data-prefetch-title="${escapeAttr(ep.title)}"
      onmouseenter="window.__prefetchEl(this)"
      onclick="window.__playEpisodeById('${escapeAttr(ep.id)}', '${escapeAttr(focusId)}')"
    >
      <div class="media-thumb-wrap" data-tmdb-key="${escapeAttr(tmdbKey)}" data-tmdb-shape="backdrop">
        ${renderTieredThumbnailMarkup({
          rawUrl: ep.thumbnailUrl,
          showTitle: showName,
          channelName: channelLabel,
          episodeBadge: ep.isLiveStream ? "" : ep.date || `S${ep.seasonNumber || 1}`,
        })}
        <span class="media-badge-top ${ep.isLiveStream ? "media-badge-live" : ""}">
          ${escapeHtml(topPillLabel)}
        </span>
        <div class="media-play-badge-center">
          <div class="play-circle-icon">${ICONS.play}</div>
        </div>
        ${
          ratio > 0.02
            ? `<div class="media-progress-track"><div class="media-progress-fill" style="width:${Math.round(
                ratio * 100
              )}%;"></div></div>`
            : ""
        }
      </div>
      <div class="media-card-body">
        <div class="media-card-title ${ep.isLiveStream ? "live-feed-title" : ""}">${escapeHtml(formatEpisodeDisplayTitle(ep))}</div>
        <div class="media-card-meta">
          <span class="media-card-date">${escapeHtml(ep.date || "Latest Broadcast")}</span>
          ${
            watched
              ? `<span class="watched-pill-badge" title="Completed"><span class="watched-emerald-dot"></span>Watched</span>`
              : historyEntry?.started && ratio <= 0.02
              ? `<span class="watched-pill-badge" title="Started"><span class="watched-emerald-dot" style="background:#38bdf8;"></span>Started</span>`
              : `<span class="card-play-hd-cta">Play HD</span>`
          }
        </div>
      </div>
    </button>
  `;
}

function renderMovieCard(mov, focusId, rowName = "row-movies-grid-0") {
  const watched = isEpisodeWatched(mov.id);
  const displayTitle = formatMovieDisplayTitle(mov);
  const tmdbKey = getTmdbCacheKey(mov.title, true);
  return `
    <button
      class="movie-poster-card"
      data-focusable
      data-focus-row="${escapeAttr(rowName)}"
      data-focus-id="${escapeAttr(focusId)}"
      data-prefetch-url="${escapeAttr(mov.moviePageUrl || "")}"
      data-prefetch-title="${escapeAttr(displayTitle)}"
      onmouseenter="window.__prefetchEl(this)"
      onclick="window.__playMovieById('${escapeAttr(mov.id)}', '${escapeAttr(focusId)}')"
    >
      <div class="movie-poster-wrap" data-tmdb-key="${escapeAttr(tmdbKey)}" data-tmdb-shape="poster" data-tmdb-type="movie">
        ${renderTieredThumbnailMarkup({
          rawUrl: mov.posterUrl,
          showTitle: displayTitle,
          channelName: "Tamil Cinema",
          preferPortrait: true,
          isMovie: true,
        })}
        <span class="media-badge-top">${escapeHtml(mov.qualityBadge || "1080p HD")}</span>
        <div class="media-play-badge-center">
          <div class="play-circle-icon">${ICONS.play}</div>
        </div>
      </div>
      <div class="media-card-body">
        <div class="media-card-title">${escapeHtml(displayTitle)}</div>
        <div class="media-card-meta">
          <span class="media-card-date">${escapeHtml(mov.languageAndYear || "Tamil • 2026")}</span>
          ${watched ? `<span class="watched-emerald-dot" title="Watched"></span>` : `<span class="card-play-hd-cta">Play HD</span>`}
        </div>
      </div>
    </button>
  `;
}

function renderMobileBottomNav() {
  const items = [
    { id: "home", label: "Home", icon: ICONS.home },
    { id: "shows", label: "Shows", icon: ICONS.tv },
    { id: "movies", label: "Movies", icon: ICONS.film },
    { id: "live", label: "Live", icon: ICONS.live },
    { id: "mylist", label: "My Library", icon: ICONS.bookmark },
  ];
  return `
    <nav class="mobile-bottom-nav" aria-label="Mobile Navigation">
      ${items
        .map(
          (it) => `
        <button
          class="mobile-nav-btn ${state.activeTab === it.id ? "active" : ""}"
          onclick="window.__switchTab('${it.id}')"
        >
          ${it.icon}
          <span>${it.label}</span>
        </button>
      `
        )
        .join("")}
    </nav>
  `;
}

function renderSearchResultsMarkup() {
  const q = state.searchQuery.trim().toLowerCase();

  const matchedShows = Object.values(SHOW_METADATA).filter((m) =>
    !q ? true : m.id.toLowerCase().includes(q) || (m.channel || "").toLowerCase().includes(q)
  );

  const matchedCustomShows = (state.customLibrary || []).filter((c) =>
    !q
      ? true
      : (c.title || "").toLowerCase().includes(q) ||
        (c.channel || "").toLowerCase().includes(q) ||
        (c.episodes || []).some((e) => (e.title || "").toLowerCase().includes(q))
  );

  const matchedEps = q
    ? [
        ...state.episodes,
        ...(state.customLibrary || []).flatMap((c) => c.episodes || []),
      ].filter(
        (e) =>
          (e.title || "").toLowerCase().includes(q) ||
          (e.showName && e.showName.toLowerCase().includes(q)) ||
          (e.date && e.date.toLowerCase().includes(q))
      )
    : state.episodes.slice(0, 6);

  const matchedMovies = q
    ? state.movies.filter(
        (m) =>
          (m.title || "").toLowerCase().includes(q) ||
          formatMovieDisplayTitle(m).toLowerCase().includes(q)
      )
    : state.movies.slice(0, 4);

  const totalMatches =
    matchedCustomShows.length +
    (q ? matchedShows.length : 0) +
    matchedEps.length +
    matchedMovies.length;

  if (q && totalMatches === 0) {
    return `
      <div class="search-empty-state">
        <div class="search-empty-title">No matches for &ldquo;${escapeHtml(state.searchQuery.trim())}&rdquo;</div>
        <div class="search-empty-sub">Try searching by show title (Bigg Boss, Second Love, Super Singer), episode date, or movie name.</div>
        <button
          type="button"
          class="section-link-btn"
          data-focusable
          data-focus-row="search-empty"
          data-focus-id="search-clear-empty-btn"
          onclick="window.__clearSearchQuery()"
        >
          <span>Clear Search</span>
        </button>
      </div>
    `;
  }

  return `
    ${
      matchedCustomShows.length > 0
        ? `
      <div>
        <div style="font-size:11.5px; font-weight:800; color:#34d399; text-transform:uppercase; margin-bottom:8px;">
          Custom Library (${matchedCustomShows.length})
        </div>
        <div class="shelf-episodes-list">
          ${matchedCustomShows
            .slice(0, 6)
            .map(
              (cShow, idx) => `
            <button
              class="shelf-ep-item"
              data-focusable
              data-focus-row="search-custom-row-${idx}"
              data-focus-id="search-custom-${idx}"
              onclick="window.__closeSearch(); window.__openCustomShowDetail('${escapeAttr(cShow.id)}')"
            >
              <div class="shelf-ep-thumb" data-tmdb-key="${escapeAttr(getTmdbCacheKey(cShow.title))}">
                ${renderTieredThumbnailMarkup({
                  rawUrl: cShow.coverArtwork,
                  showTitle: cShow.title,
                  channelName: cShow.channel || "Custom Library",
                })}
              </div>
              <div style="flex:1; min-width:0;">
                <div style="font-size:13.5px; font-weight:800; color:#fff;">${escapeHtml(cShow.title)}</div>
                <div style="font-size:11px; color:#34d399; margin-top:2px;">Custom Library • ${(cShow.episodes || []).length} Episodes</div>
              </div>
            </button>
          `
            )
            .join("")}
        </div>
      </div>
    `
        : ""
    }

    ${
      q && matchedShows.length > 0
        ? `
      <div>
        <div style="font-size:11.5px; font-weight:800; color:#f472b6; text-transform:uppercase; margin-bottom:8px;">
          Tamil TV Shows (${matchedShows.length})
        </div>
        <div class="shelf-episodes-list">
          ${matchedShows
            .slice(0, 5)
            .map(
              (m, idx) => `
            <button
              class="shelf-ep-item"
              data-focusable
              data-focus-row="search-show-row-${idx}"
              data-focus-id="search-show-${idx}"
              onclick="window.__closeSearch(); window.__openShowHub('${escapeAttr(m.id)}')"
            >
              <div class="shelf-ep-thumb" data-tmdb-key="${escapeAttr(getTmdbCacheKey(m.id))}">
                ${renderTieredThumbnailMarkup({
                  rawUrl: m.poster,
                  showTitle: m.id,
                  channelName: m.channel,
                })}
              </div>
              <div style="flex:1; min-width:0;">
                <div style="font-size:13.5px; font-weight:800; color:#fff;">${escapeHtml(m.id)}</div>
                <div style="font-size:11px; color:var(--text-secondary); margin-top:2px;">${escapeHtml(m.channel)} • ${(m.seasons || []).length} Seasons</div>
              </div>
            </button>
          `
            )
            .join("")}
        </div>
      </div>
    `
        : ""
    }

    ${
      matchedEps.length > 0
        ? `
      <div>
        <div style="font-size:11.5px; font-weight:800; color:var(--accent-cyan); text-transform:uppercase; margin-bottom:8px;">
          Episodes (${matchedEps.length})
        </div>
        <div class="shelf-episodes-list">
          ${matchedEps
            .slice(0, 8)
            .map(
              (ep, idx) => `
            <button
              class="shelf-ep-item"
              data-focusable
              data-focus-row="search-ep-row-${idx}"
              data-focus-id="search-ep-${idx}"
              onclick="window.__closeSearch(); window.__playEpisodeById('${escapeAttr(ep.id)}')"
            >
              <div class="shelf-ep-thumb" data-tmdb-key="${escapeAttr(getTmdbCacheKey(ep.showName || ep.title))}">
                ${renderTieredThumbnailMarkup({
                  rawUrl: ep.thumbnailUrl,
                  showTitle: ep.showName || ep.title,
                  channelName: SHOW_METADATA[ep.showName]?.channel || "Tamil TV",
                  episodeBadge: ep.date || "",
                  eager: idx < 6,
                })}
              </div>
              <div style="flex:1; min-width:0;">
                <div style="font-size:13.5px; font-weight:800; color:#fff;">${escapeHtml(formatEpisodeDisplayTitle(ep))}</div>
                <div style="font-size:11px; color:var(--text-secondary); margin-top:2px;">${escapeHtml(ep.showName || "Tamil TV")} • ${escapeHtml(ep.date || "1080p HD")}</div>
              </div>
            </button>
          `
            )
            .join("")}
        </div>
      </div>
    `
        : ""
    }

    ${
      matchedMovies.length > 0
        ? `
      <div>
        <div style="font-size:11.5px; font-weight:800; color:var(--accent-gold); text-transform:uppercase; margin-bottom:8px;">
          Movies (${matchedMovies.length})
        </div>
        <div class="shelf-episodes-list">
          ${matchedMovies
            .slice(0, 6)
            .map(
              (mov, idx) => {
                const movTitle = formatMovieDisplayTitle(mov);
                return `
            <button
              class="shelf-ep-item"
              data-focusable
              data-focus-row="search-mov-row-${idx}"
              data-focus-id="search-mov-${idx}"
              onclick="window.__closeSearch(); window.__playMovieById('${escapeAttr(mov.id)}')"
            >
              <div class="shelf-ep-thumb" data-tmdb-key="${escapeAttr(getTmdbCacheKey(mov.title, true))}" data-tmdb-shape="poster" data-tmdb-type="movie">
                ${renderTieredThumbnailMarkup({
                  rawUrl: mov.posterUrl,
                  showTitle: movTitle,
                  channelName: "Tamil Cinema",
                  preferPortrait: true,
                  isMovie: true,
                  eager: idx < 6,
                })}
              </div>
              <div style="flex:1; min-width:0;">
                <div style="font-size:13.5px; font-weight:800; color:#fff;">${escapeHtml(movTitle)}</div>
                <div style="font-size:11px; color:var(--text-secondary); margin-top:2px;">${escapeHtml(mov.languageAndYear)} • ${escapeHtml(mov.qualityBadge)}</div>
              </div>
            </button>
          `;
              }
            )
            .join("")}
        </div>
      </div>
    `
        : ""
    }
  `;
}

function renderSearchModal() {
  return `
    <div class="modal-backdrop" onclick="if(event.target===this) window.__closeSearch()">
      <div class="modal-card" style="max-width:740px; max-height:86dvh; overflow:hidden;" onclick="event.stopPropagation()">
        <div style="display:flex; align-items:center; justify-content:space-between; gap:12px;">
          <div style="font-size:18px; font-weight:900;">Search Shows, Episodes &amp; Movies</div>
          <button
            class="icon-glass-btn"
            aria-label="Close Search"
            data-focusable
            data-focus-row="search-top"
            data-focus-id="search-close-btn"
            onclick="window.__closeSearch()"
          >
            ${ICONS.close}
          </button>
        </div>

        <div class="search-input-wrap">
          <input
            id="rasagulla-search-input"
            type="text"
            placeholder="Search shows, episodes & movies..."
            value="${escapeAttr(state.searchQuery)}"
            oninput="window.__updateSearchQuery(this.value)"
            style="width:100%; padding:13px 40px 13px 16px; border-radius:12px; border:1.5px solid var(--border-bright); background:#070a12; color:#fff; font-size:14.5px; outline:none;"
          />
          <button
            type="button"
            id="rasagulla-search-clear-btn"
            class="search-clear-btn ${state.searchQuery ? "visible" : ""}"
            aria-label="Clear search query"
            onclick="window.__clearSearchQuery()"
          >
            ${ICONS.close}
          </button>
        </div>

        <div id="rasagulla-search-results" class="search-results-scroll" style="overflow-y:auto; display:flex; flex-direction:column; gap:14px; padding-right:4px;">
          ${renderSearchResultsMarkup()}
        </div>
      </div>
    </div>
  `;
}

// ============================================================================
// NETFLIX / APPLE TV+ / PRIME VIDEO GRADE FULLSCREEN VIDEO PLAYER
// Keeps <video id="rasagulla-video-el"> persistently mounted so user-gesture
// autoplay works synchronously on TV & mobile browsers.
// ============================================================================

function formatResolutionLabel(height) {
  const h = Number(height || 0);
  if (h >= 2160) return "4K UHD";
  if (h >= 1080) return "1080p HD";
  if (h >= 720) return "720p HD";
  if (h >= 480) return "480p SD";
  if (h > 0) return `${h}p SD`;
  return "";
}

function renderPlayerHudMarkup() {
  const p = state.player;
  const ep = p.episode || {};
  const activeSource = p.sources[p.activeSourceIndex] || null;
  const saved = isInMyList(ep.id);
  const isIframe = activeSource && activeSource.type === "iframe";
  const isLive = Boolean(
    p.isLive ||
      ep.isLiveStream ||
      activeSource?.isLive ||
      (activeSource?.url && /live1channel|live2channel|watch-live-stream/i.test(activeSource.url))
  );
  const detectedResLabel = formatResolutionLabel(p.activeStreamHeight);
  const qualityLevels = Array.isArray(p.availableQualityLevels) ? p.availableQualityLevels : [];
  const hasMultiQuality = qualityLevels.length > 1;
  const subtitleQualityText = isIframe
    ? "Web Embed"
    : detectedResLabel
    ? hasMultiQuality && p.selectedQuality === "Auto"
      ? `Auto (${detectedResLabel})`
      : detectedResLabel
    : hasMultiQuality
    ? p.selectedQuality
    : "Direct Stream";
  const liveHealthLabel = p.liveHealthNotice
    ? p.liveHealthNotice
    : p.offlineBanner
    ? "Offline — Waiting for Network"
    : p.isBuffering
    ? "Buffering Feed"
    : "Live Signal OK";
  const liveHealthClass = p.liveHealthNotice || p.offlineBanner ? "degraded" : p.isBuffering ? "buffering" : "healthy";

  return `
    <!-- Top Bar -->
    <div class="player-top-bar">
      <div class="player-top-left">
        <button
          class="player-icon-btn"
          title="Back to Catalog (Esc / Back)"
          aria-label="Back"
          data-focusable
          data-focus-row="player-row-top"
          data-focus-id="player-back-btn"
          onclick="window.__confirmClosePlayer()"
        >
          ${ICONS.back}
        </button>
        <div class="player-title-meta">
          <div class="player-title-text">${escapeHtml(ep.title || "Rasagulla Stream")}</div>
          <div class="player-subtitle-text" id="rasagulla-player-subtitle">
            ${escapeHtml(activeSource ? activeSource.label : "Connecting Stream...")} • ${escapeHtml(subtitleQualityText)}
          </div>
        </div>
      </div>

      <div class="player-top-right">
        ${
          !isLive && (ep.isMovie || ep.category === "movie" || /5movierulz/i.test(String(ep.episodePageUrl || ep.url || ""))) && p.sources.length > 1
            ? `
          <div class="source-switcher-pill-bar compact" role="radiogroup" aria-label="Movie Server Switcher">
            ${p.sources
              .slice(0, 4)
              .map(
                (srv, sIdx) => `
              <button
                type="button"
                class="source-switcher-btn ${sIdx === p.activeSourceIndex ? "active" : ""}"
                tabindex="0"
                data-focusable
                data-focus-row="player-row-top"
                data-focus-id="player-top-server-${sIdx}"
                title="${escapeAttr(srv.label || `Server ${sIdx + 1}`)}"
                onclick="window.__selectStreamMirror(${sIdx})"
              >
                <span>Server ${sIdx + 1}</span>
              </button>
            `
              )
              .join("")}
          </div>
        `
            : !isLive && SHOW_METADATA[ep.showName]
            ? `
          <div class="source-switcher-pill-bar compact" role="radiogroup" aria-label="TV Source Switcher">
            ${[
              { id: "tamildhool", label: "TamilDhool" },
              { id: "tamilsiragu", label: "TamilSiragu" },
              { id: "backup", label: "Backup" },
            ]
              .map(
                (srcOpt) => `
              <button
                type="button"
                class="source-switcher-btn ${(p.activeTvSource || state.selectedTvSource || "tamildhool") === srcOpt.id ? "active" : ""}"
                tabindex="0"
                data-focusable
                data-focus-row="player-row-top"
                data-focus-id="player-top-src-${srcOpt.id}"
                onclick="window.__switchPlayerTvSource('${srcOpt.id}')"
              >
                <span>${srcOpt.label}</span>
              </button>
            `
              )
              .join("")}
          </div>
        `
            : ""
        }
        ${
          !isIframe && !isLive
            ? `
          <button
            class="player-aspect-pill"
            title="Cycle Playback Speed (1x / 1.25x / 1.5x)"
            aria-label="Cycle Playback Speed"
            data-focusable
            data-focus-row="player-row-top"
            data-focus-id="player-speed-btn"
            onclick="window.__playerCycleSpeed()"
          >
            ${ICONS.speed}
            <span id="rasagulla-speed-label">${p.playbackRate || 1}x</span>
          </button>
        `
            : ""
        }

        ${
          !isIframe
            ? `
          <button
            class="player-aspect-pill ${p.sleepTimerMode && p.sleepTimerMode !== "off" ? "sleep-active" : ""}"
            title="Sleep Timer (Off / 30m / 60m / End of Episode)"
            aria-label="Sleep Timer"
            data-focusable
            data-focus-row="player-row-top"
            data-focus-id="player-sleep-btn"
            onclick="window.__playerCycleSleepTimer()"
          >
            ${ICONS.moon}
            <span id="rasagulla-sleep-label">${getSleepTimerLabel()}</span>
          </button>
        `
            : ""
        }

        <button
          class="player-icon-btn"
          title="${saved ? "Saved in My List" : "Add to My List"}"
          aria-label="Toggle My List"
          data-focusable
          data-focus-row="player-row-top"
          data-focus-id="player-bookmark-btn"
          onclick="window.__toggleCurrentEpisodeMyList()"
        >
          ${saved ? ICONS.bookmarkFilled : ICONS.bookmark}
        </button>

        ${
          !isIframe
            ? `
          <div class="player-volume-wrap">
            <button
              class="player-icon-btn"
              id="rasagulla-mute-btn"
              title="Toggle Mute (M)"
              aria-label="Toggle Mute"
              data-focusable
              data-focus-row="player-row-top"
              data-focus-id="player-mute-btn"
              onclick="window.__playerToggleMute()"
            >
              ${p.isMuted || p.volume === 0 ? ICONS.volumeMuted : ICONS.volumeOn}
            </button>
            ${
              isWebPlatformRuntime()
                ? `<input
                    id="rasagulla-volume-slider"
                    class="player-volume-slider"
                    type="range"
                    min="0"
                    max="1"
                    step="0.05"
                    value="${p.isMuted ? 0 : typeof p.volume === "number" ? p.volume : 1}"
                    aria-label="Volume"
                    title="Volume"
                    oninput="window.__playerSetVolume(this.value)"
                  />`
                : ""
            }
          </div>

          <button
            class="player-aspect-pill"
            title="Cycle Aspect Ratio (Fit / Fill / Zoom)"
            aria-label="Cycle Aspect Ratio"
            data-focusable
            data-focus-row="player-row-top"
            data-focus-id="player-fit-btn"
            onclick="window.__playerToggleFit()"
          >
            ${ICONS.fitScreen}
            <span id="rasagulla-aspect-label">${p.aspectMode === "fill" ? "Fill" : p.aspectMode === "zoom" ? "Zoom" : "Fit"}</span>
          </button>
        `
            : ""
        }

        ${
          isWebPlatformRuntime() && !isIframe && typeof document !== "undefined" && document.pictureInPictureEnabled
            ? `
          <button
            class="player-icon-btn"
            title="Picture-in-Picture"
            aria-label="Picture-in-Picture"
            data-focusable
            data-focus-row="player-row-top"
            data-focus-id="player-pip-btn"
            onclick="window.__playerTogglePiP()"
          >
            ${ICONS.pip}
          </button>
        `
            : ""
        }

        <button
          class="player-icon-btn"
          title="Fullscreen (F)"
          aria-label="Fullscreen"
          data-focusable
          data-focus-row="player-row-top"
          data-focus-id="player-fullscreen-btn"
          onclick="window.__playerToggleFullscreen()"
        >
          ${ICONS.fullscreen}
        </button>
      </div>
    </div>

    <!-- Center Transport Overlay -->
    ${
      !isIframe && !p.loadingStream
        ? `
      <div class="player-center-transport">
        ${
          !isLive
            ? `
          <button
            class="transport-circle-btn"
            aria-label="Rewind 10 seconds"
            data-focusable
            data-focus-row="player-row-center"
            data-focus-id="player-rw-btn"
            onclick="window.__playerSeekRelative(-10)"
          >
            ${ICONS.rewind10}
          </button>
        `
            : ""
        }

        <button
          class="transport-circle-btn main-play-pause"
          id="rasagulla-play-pause-btn"
          aria-label="Play or Pause"
          data-focusable
          data-focus-row="player-row-center"
          data-focus-id="player-play-btn"
          onclick="window.__playerTogglePlay()"
        >
          ${p.isPlaying ? ICONS.pause : ICONS.play}
        </button>

        ${
          !isLive
            ? `
          <button
            class="transport-circle-btn"
            aria-label="Forward 10 seconds"
            data-focusable
            data-focus-row="player-row-center"
            data-focus-id="player-ff-btn"
            onclick="window.__playerSeekRelative(10)"
          >
            ${ICONS.forward10}
          </button>
        `
            : ""
        }
      </div>
    `
        : `<div></div>`
    }

    <!-- Bottom Controls Dock -->
    <div class="player-bottom-controls">
      ${
        !isIframe
          ? isLive
            ? `
          <div class="live-broadcast-bar">
            <div style="display:flex; align-items:center; gap:8px; flex-wrap:wrap;">
              <span class="live-dot"></span>
              <span style="font-size:12px; font-weight:900; letter-spacing:0.6px; color:#fff;">
                LIVE BROADCAST • ${escapeHtml(detectedResLabel ? detectedResLabel.toUpperCase() : "REAL-TIME STREAM")}
              </span>
              <span class="live-health-badge ${liveHealthClass}">${escapeHtml(liveHealthLabel)}</span>
            </div>
            <button
              class="player-chip-btn crimson-chip"
              style="height:28px; padding:0 10px; font-size:11px;"
              data-focusable
              data-focus-row="player-row-seek"
              data-focus-id="player-sync-live-btn"
              onclick="window.__syncLiveEdge()"
            >
              <span>Jump to Live</span>
            </button>
          </div>
        `
            : `
          <div class="player-seek-row">
            <span class="player-time-badge" id="rasagulla-time-current">${formatTime(p.currentTime)}</span>
            <div class="player-progress-track-wrap">
              <div class="player-progress-rail">
                <div class="player-progress-buffered" id="rasagulla-seek-buffered" style="width:0%;"></div>
                <div class="player-progress-played" id="rasagulla-seek-played" style="width:${p.duration > 0 ? Math.min(100, (p.currentTime / p.duration) * 100).toFixed(2) : 0}%;"></div>
              </div>
              <input
                id="rasagulla-seek-slider"
                class="player-seek-slider"
                type="range"
                min="0"
                max="${Math.max(1, Math.floor(p.duration || 100))}"
                value="${Math.floor(p.currentTime || 0)}"
                aria-label="Video Progress Scrubber"
                tabindex="0"
                data-focusable
                data-focus-row="player-row-seek"
                data-focus-id="player-seek-bar"
                oninput="window.__playerScrubPreview(this.value)"
                onchange="window.__playerScrubCommit(this.value)"
              />
            </div>
            <span class="player-time-badge" id="rasagulla-time-badge">${formatTime(p.duration)}</span>
          </div>
        `
          : ""
      }

      <!-- Single-Line Horizontal Scrollable Strip for Mirrors, Quality & Proxy -->
      <div class="player-pills-dock">
        ${
          isIframe
            ? `<div class="iframe-fallback-hint" role="note">
                <span>If this embed blocks playback, tap a backup mirror below or retry direct HD.</span>
              </div>`
            : ""
        }
        <div class="player-scroll-strip" role="toolbar" aria-label="Stream Mirrors and Quality">
          ${p.sources
            .map(
              (src, idx) => `
            <button
              class="player-chip-btn ${idx === p.activeSourceIndex ? "active-chip" : ""}"
              data-focusable
              data-focus-row="player-row-bottom"
              data-focus-id="player-mirror-${idx}"
              onclick="window.__selectStreamMirror(${idx})"
            >
              ${ICONS.server}
              <span>${escapeHtml(src.label)}</span>
            </button>
          `
            )
            .join("")}

          ${
            !isIframe
              ? hasMultiQuality
                ? [...qualityLevels, "Auto"]
                    .map(
                      (q) => `
              <button
                class="player-chip-btn ${p.selectedQuality === q ? "crimson-chip" : ""}"
                data-focusable
                data-focus-row="player-row-bottom"
                data-focus-id="player-q-${escapeAttr(q)}"
                onclick="window.__selectQuality('${escapeAttr(q)}')"
              >
                <span>${q === "Auto" ? "Auto" : escapeHtml(formatResolutionLabel(parseInt(q, 10)) || q)}</span>
              </button>
            `
                    )
                    .join("")
                : `<span
                    class="player-chip-btn player-quality-readonly"
                    aria-label="Stream Resolution"
                    title="Single-variant stream resolution"
                  >
                    <span>${escapeHtml(detectedResLabel || (p.loadingStream ? "Detecting..." : "Direct Stream"))}</span>
                  </span>`
              : ""
          }

          ${
            !isIframe && Array.isArray(p.subtitleTracks) && p.subtitleTracks.length > 0
              ? `
            <button
              class="player-chip-btn ${p.activeSubtitleTrack >= 0 ? "active-chip" : ""}"
              data-focusable
              data-focus-row="player-row-bottom"
              data-focus-id="player-cc-btn"
              onclick="window.__playerCycleSubtitles()"
            >
              ${ICONS.subtitles}
              <span>${
                p.activeSubtitleTrack >= 0
                  ? escapeHtml(p.subtitleTracks[p.activeSubtitleTrack]?.name || "CC On")
                  : "CC: Off"
              }</span>
            </button>
          `
              : ""
          }

          ${
            !isIframe && Array.isArray(p.audioTracks) && p.audioTracks.length > 1
              ? `
            <button
              class="player-chip-btn active-chip"
              data-focusable
              data-focus-row="player-row-bottom"
              data-focus-id="player-audio-btn"
              onclick="window.__playerCycleAudioTrack()"
            >
              ${ICONS.audioTrack}
              <span>${escapeHtml(
                p.audioTracks[p.activeAudioTrack]?.name || `Audio ${(p.activeAudioTrack || 0) + 1}`
              )}</span>
            </button>
          `
              : ""
          }

          ${
            !isIframe
              ? `
            <button
              class="player-chip-btn ${p.useProxy ? "active-chip" : ""}"
              data-focusable
              data-focus-row="player-row-bottom"
              data-focus-id="player-proxy-btn"
              onclick="window.__toggleProxyMode()"
            >
              ${ICONS.shield}
              <span>${p.useProxy ? "Proxy Boost: ON" : "Proxy Boost"}</span>
            </button>
          `
              : ""
          }
        </div>
      </div>
    </div>
  `;
}

function renderFailoverTelemetryPillMarkup() {
  const fState = state.player.failoverState || "hidden";
  const visible = fState === "switching" || fState === "locked";
  const isLocked = fState === "locked";
  return `
    <div id="rasagulla-failover-pill" class="failover-telemetry-pill ${visible ? "visible" : ""}" role="status" aria-live="polite">
      <span class="failover-signal-dot ${isLocked ? "emerald" : "amber"}"></span>
      <span>${isLocked ? "Stream locked" : "Switching backup feed"}</span>
    </div>
  `;
}

function updateFailoverTelemetryPill(nextState) {
  clearTimeout(state.player.failoverTimer);
  state.player.failoverState = nextState;
  const pill = document.getElementById("rasagulla-failover-pill");
  if (pill) {
    pill.outerHTML = renderFailoverTelemetryPillMarkup();
  }
  if (nextState === "locked") {
    state.player.failoverTimer = setTimeout(() => {
      state.player.failoverState = "hidden";
      const cur = document.getElementById("rasagulla-failover-pill");
      if (cur) cur.classList.remove("visible");
    }, 1500);
  }
}

function findShowCharacterForEpisode(ep) {
  const showName = String(ep?.showName || "").toLowerCase();
  const title = String(ep?.title || "").toLowerCase();
  const found =
    HERO_CHARACTERS.find((c) => showName && c.targetShow.toLowerCase() === showName) ||
    HERO_CHARACTERS.find((c) => title && title.includes(c.targetShow.toLowerCase().split(" ")[0])) ||
    HERO_CHARACTERS.find((c) => c.isCustomLibraryNode) ||
    HERO_CHARACTERS[0];
  return found;
}

function findNextSequentialEpisode(currentEp) {
  if (!currentEp || currentEp.isLiveStream) return null;
  const targetUrl = currentEp.episodePageUrl || currentEp.url;
  const pools = [];
  if (Array.isArray(state.seasonEpisodes) && state.seasonEpisodes.length > 1) {
    pools.push(state.seasonEpisodes);
  }
  for (const cShow of state.customLibrary || []) {
    if (Array.isArray(cShow.episodes) && cShow.episodes.length > 1) {
      pools.push(cShow.episodes);
    }
  }
  const sameShow = state.episodes.filter(
    (e) => !e.isLiveStream && e.showName === currentEp.showName
  );
  if (sameShow.length > 1) pools.push(sameShow);

  for (const list of pools) {
    const idx = list.findIndex(
      (e) => e.id === currentEp.id || (targetUrl && (e.episodePageUrl === targetUrl || e.url === targetUrl))
    );
    if (idx >= 0) {
      // Episode lists are newest-first: next sequential episode chronologically is idx - 1 if watching older ep, else idx + 1
      if (idx > 0 && !list[idx - 1].isLiveStream) return list[idx - 1];
      if (idx + 1 < list.length && !list[idx + 1].isLiveStream) return list[idx + 1];
    }
  }
  return null;
}

function renderUpNextCardMarkup() {
  const up = state.player.upNext;
  if (!up || !up.visible || !up.episode) return "";
  const nextEp = up.episode;
  const char = findShowCharacterForEpisode(nextEp);
  const r = 18;
  const circ = 2 * Math.PI * r;
  const pct = Math.max(0, Math.min(1, up.countdown / 10));
  const offset = circ * (1 - pct);

  return `
    <div class="upnext-binge-card" id="rasagulla-upnext-card" role="dialog" aria-label="Up Next Episode">
      <div class="upnext-cameo-box">
        ${renderSpriteLoop(char.spriteUrl, "focused", char.rimGlow)}
      </div>
      <div class="upnext-meta">
        <div class="upnext-kicker">Up Next • ${escapeHtml(nextEp.showName || char.title)}</div>
        <div class="upnext-title">${escapeHtml(nextEp.title)}</div>
        <div class="upnext-actions">
          <button
            class="player-chip-btn crimson-chip"
            style="height:30px; padding:0 12px; font-size:11.5px;"
            data-focusable
            data-focus-row="player-row-upnext"
            data-focus-id="player-upnext-play"
            onclick="window.__playUpNextNow()"
          >
            ${ICONS.play}
            <span>Play Now</span>
          </button>
          <button
            class="player-chip-btn"
            style="height:30px; padding:0 12px; font-size:11.5px;"
            data-focusable
            data-focus-row="player-row-upnext"
            data-focus-id="player-upnext-dismiss"
            onclick="window.__dismissUpNext()"
          >
            <span>Dismiss</span>
          </button>
        </div>
      </div>
      <div class="upnext-radial-wrap">
        <svg width="44" height="44" viewBox="0 0 44 44">
          <circle cx="22" cy="22" r="${r}" fill="none" stroke="rgba(255,255,255,0.16)" stroke-width="3.5" />
          <circle cx="22" cy="22" r="${r}" fill="none" stroke="#38bdf8" stroke-width="3.5" stroke-linecap="round"
            stroke-dasharray="${circ.toFixed(1)}" stroke-dashoffset="${offset.toFixed(1)}" />
        </svg>
        <span class="upnext-countdown-num tabular-nums" id="rasagulla-upnext-sec">${up.countdown}</span>
      </div>
    </div>
  `;
}

function updateUpNextDom() {
  const slot = document.getElementById("rasagulla-upnext-slot");
  if (!slot) return;
  slot.innerHTML = renderUpNextCardMarkup();
}

function clearUpNextEngine() {
  const up = state.player.upNext;
  if (!up) return;
  clearInterval(up.timerId);
  up.timerId = null;
  up.visible = false;
  up.countdown = 10;
  updateUpNextDom();
}

function triggerUpNextCountdown(nextEp) {
  const up = state.player.upNext;
  if (!nextEp || !up || up.visible || up.dismissed) return;
  up.episode = nextEp;
  up.visible = true;
  up.countdown = 10;
  updateUpNextDom();
  clearInterval(up.timerId);
  up.timerId = setInterval(() => {
    if (!state.player.open || !up.visible) {
      clearUpNextEngine();
      return;
    }
    up.countdown -= 1;
    if (up.countdown <= 0) {
      const target = up.episode;
      clearUpNextEngine();
      if (target) startPlayback(target, state.lastLaunchedCardFocusId);
      return;
    }
    updateUpNextDom();
  }, 1000);
}

window.__playUpNextNow = function () {
  const target = state.player.upNext?.episode;
  clearUpNextEngine();
  if (target) startPlayback(target, state.lastLaunchedCardFocusId);
};

window.__dismissUpNext = function () {
  if (state.player.upNext) {
    state.player.upNext.dismissed = true;
  }
  clearUpNextEngine();
};

function getAspectStageClass(mode) {
  if (mode === "fill") return "fit-cover";
  if (mode === "zoom") return "fit-zoom";
  return "fit-contain";
}

function renderPlayerModal() {
  const p = state.player;
  const veilOpacity = Math.max(0, Math.min(0.68, 1 - (p.brightness || 1)));
  const isIframe = p.sources[p.activeSourceIndex]?.type === "iframe";
  const showBufferingClass = Boolean((p.isBuffering || p.offlineBanner) && !p.loadingStream && !p.error);
  return `
    <div class="player-modal ${showBufferingClass ? "is-buffering" : ""}" id="rasagulla-player-modal" onmousemove="window.__onPlayerPointerActivity()">
      <div
        class="player-video-stage ${getAspectStageClass(p.aspectMode)}"
        id="rasagulla-video-stage"
        onclick="window.__onVideoStageTap(event)"
        ontouchstart="window.__onVideoTouchStart(event)"
        ontouchmove="window.__onVideoTouchMove(event)"
        ontouchend="window.__onVideoTouchEnd(event)"
      >
        <video
          id="rasagulla-video-el"
          playsinline
          webkit-playsinline
          autoplay
        ></video>
        <div id="rasagulla-brightness-veil" class="player-brightness-veil" style="opacity:${veilOpacity.toFixed(2)};"></div>
        <div
          id="rasagulla-pause-dim-overlay"
          class="player-pause-dim-overlay ${p.isPauseDimmed ? "visible" : ""}"
          onclick="window.__wakeFromPauseDim()"
        >
          <div class="player-pause-dim-card">
            <div class="player-pause-dim-title">Paused • Screen Sleep Enabled</div>
            <div class="player-pause-dim-sub">Press OK or any key to resume</div>
          </div>
        </div>
        <div id="rasagulla-iframe-slot" style="display:none; position:absolute; inset:0; width:100%; height:100%; z-index:6;"></div>
        <div
          id="rasagulla-iframe-sensor-top"
          class="iframe-hud-sensor top ${isIframe ? "active" : ""}"
          onmouseenter="window.__onPlayerPointerActivity()"
          onpointerenter="window.__onPlayerPointerActivity()"
          onpointermove="window.__onPlayerPointerActivity()"
          ontouchstart="window.__onPlayerPointerActivity()"
        ></div>
        <div
          id="rasagulla-iframe-sensor-bottom"
          class="iframe-hud-sensor bottom ${isIframe ? "active" : ""}"
          onmouseenter="window.__onPlayerPointerActivity()"
          onpointerenter="window.__onPlayerPointerActivity()"
          onpointermove="window.__onPlayerPointerActivity()"
          ontouchstart="window.__onPlayerPointerActivity()"
        ></div>
        <div id="rasagulla-gesture-badge-slot"></div>
        <div id="rasagulla-stage-status" style="position:absolute; inset:0; display:flex; align-items:center; justify-content:center; pointer-events:none; z-index:135;">
          ${renderPlayerStageStatusMarkup()}
        </div>
        <div id="rasagulla-stream-stats-slot">
          ${renderStreamStatsOverlayMarkup()}
        </div>
        ${renderFailoverTelemetryPillMarkup()}
      </div>

      <div class="player-hud-overlay ${p.hudVisible ? "" : "hud-hidden"} ${isIframe ? "iframe-mode" : ""}" id="rasagulla-player-hud">
        ${renderPlayerHudMarkup()}
      </div>

      ${
        isWebPlatformRuntime()
          ? `<div class="player-persistent-controls-group">
              <button
                type="button"
                id="rasagulla-iframe-controls-btn"
                class="player-iframe-controls-toggle ${isIframe ? "visible" : ""}"
                aria-label="Toggle Player Controls"
                title="Show or Hide Player Controls"
                onclick="window.__toggleIframePlayerHud()"
              >
                ${ICONS.server}
                <span>Controls</span>
              </button>
              <button
                type="button"
                class="player-persistent-close"
                aria-label="Close Player"
                title="Close Player (Esc)"
                onclick="window.__confirmClosePlayer()"
              >
                ${ICONS.close}
                <span>Close</span>
              </button>
            </div>`
          : ""
      }

      <div id="rasagulla-upnext-slot">
        ${renderUpNextCardMarkup()}
      </div>
    </div>
  `;
}

function renderPlayerStageStatusMarkup() {
  const p = state.player;
  if (p.loadingStream) {
    const stage = p.extractionStage || 1;
    const isMovieItem = Boolean(
      p.episode?.isMovie ||
        p.episode?.moviePageUrl ||
        p.episode?.category === "movie" ||
        state.activeTab === "movies" ||
        /5movierulz/i.test(String(p.episode?.url || p.episode?.episodePageUrl || "")) ||
        /movie|cinema/i.test(String(p.episode?.showName || ""))
    );
    const steps = [
      { id: 1, label: isMovieItem ? "Fetching movie page" : "Fetching episode page" },
      { id: 2, label: "Resolving primary HD stream" },
      { id: 3, label: "Switching to backup player" },
    ];
    return `
      <div class="extraction-hud-card" role="status" aria-live="polite">
        <div style="display:flex; align-items:center; gap:12px;">
          <div style="width:28px; height:28px; border:3px solid rgba(255,255,255,0.16); border-top-color:#38bdf8; border-radius:50%; animation:spin 0.8s linear infinite; flex-shrink:0;"></div>
          <div style="font-size:14.5px; font-weight:700; color:#fff; letter-spacing:-0.015em;">Preparing HD Stream</div>
        </div>
        <div style="display:flex; flex-direction:column; gap:8px;">
          ${steps
            .map((s) => {
              const cls = stage > s.id ? "done" : stage === s.id ? "active" : "";
              return `<div class="extraction-step-row ${cls}"><span class="extraction-step-dot"></span><span>${s.label}</span></div>`;
            })
            .join("")}
        </div>
        ${
          p.extractionStalled
            ? `
          <button
            class="pill-action-btn live-pill"
            style="justify-content:center; margin-top:4px;"
            data-focusable
            data-focus-row="player-row-center"
            data-focus-id="player-try-backup-btn"
            onclick="window.__tryBackupStreamSource()"
          >
            ${ICONS.server}
            <span>Try Backup Source</span>
          </button>
        `
            : ""
        }
        <style>@keyframes spin { to { transform: rotate(360deg); } }</style>
      </div>
    `;
  }
  if (p.error) {
    const activeSrc = p.sources[p.activeSourceIndex];
    const isIframeErr = activeSrc?.type === "iframe";
    return `
      <div style="max-width:440px; padding:24px; border-radius:18px; background:rgba(15,19,30,0.95); border:1.5px solid var(--border-bright); text-align:center; pointer-events:auto;">
        <div style="font-size:16px; font-weight:700; color:#fff; margin-bottom:6px;">${p.isLive ? "Live Broadcast Unavailable" : "Stream Mirror Busy"}</div>
        <div style="font-size:12.5px; color:var(--text-secondary); margin-bottom:10px;">${escapeHtml(p.error)}</div>
        ${
          isIframeErr
            ? `<div style="font-size:11.5px; color:#bae6fd; margin-bottom:14px;">Third-party embed refused playback — try a backup mirror or tap Retry Stream to extract direct HD.</div>`
            : `<div style="margin-bottom:6px;"></div>`
        }
        <div style="display:flex; gap:10px; justify-content:center; flex-wrap:wrap;">
          <button class="player-chip-btn crimson-chip" tabindex="0" data-focusable data-focus-row="player-row-center" data-focus-id="player-err-retry" onclick="window.__retryStreamExtraction()">
            ${ICONS.refresh}<span>Retry Stream</span>
          </button>
          <button class="player-chip-btn" tabindex="0" data-focusable data-focus-row="player-row-center" data-focus-id="player-err-proxy" onclick="window.__retryWithProxy()">
            ${ICONS.shield}<span>Boost with Proxy</span>
          </button>
          ${
            p.sources.length > 1
              ? `<button class="player-chip-btn" tabindex="0" data-focusable data-focus-row="player-row-center" data-focus-id="player-err-next" onclick="window.__switchNextMirror()">
                  ${ICONS.server}<span>Try Backup Source</span>
                </button>`
              : ""
          }
        </div>
      </div>
    `;
  }
  const isActuallyOffline = typeof navigator !== "undefined" && navigator.onLine === false;
  if (p.offlineBanner && isActuallyOffline) {
    return `
      <div id="rasagulla-buffering-spinner" class="player-buffering-spinner offline-mode" role="status" aria-live="polite">
        <div class="player-buffering-ring"></div>
        <span>Waiting for network...</span>
      </div>
    `;
  }
  if (p.isBuffering) {
    const showMirrorAction = Boolean(
      p.singleVariantMirrorPrompt && !p.singleVariantMirrorPromptDismissed && p.sources.length > 1
    );
    const singleHeight = Number(p.activeStreamHeight || 0) || 720;
    return `
      <div id="rasagulla-buffering-spinner" class="player-buffering-spinner ${showMirrorAction ? "has-action" : ""}" role="status" aria-live="polite">
        <div class="player-buffering-ring"></div>
        <span>Buffering...</span>
        ${
          showMirrorAction
            ? `
          <div class="buffering-sub-hint">${singleHeight}p is the only quality on this server — switch mirror for smoother playback</div>
          <div class="buffering-action-row">
            <button
              type="button"
              class="player-chip-btn crimson-chip"
              data-focusable
              data-focus-row="player-row-center"
              data-focus-id="player-buffering-switch-mirror"
              onclick="window.__switchNextMirror()"
            >
              ${ICONS.server}
              <span>Switch to Backup Mirror</span>
            </button>
            <button
              type="button"
              class="player-chip-btn"
              data-focusable
              data-focus-row="player-row-center"
              data-focus-id="player-buffering-dismiss-mirror"
              onclick="window.__dismissBufferingMirrorPrompt()"
            >
              <span>Stay</span>
            </button>
          </div>
        `
            : ""
        }
      </div>
    `;
  }
  return "";
}

function updatePlayerBufferingUi(isBuffering) {
  state.player.isBuffering = Boolean(isBuffering);
  const modal = document.getElementById("rasagulla-player-modal");
  if (modal) {
    modal.classList.toggle(
      "is-buffering",
      Boolean((state.player.isBuffering || state.player.offlineBanner) && !state.player.loadingStream && !state.player.error)
    );
  }
  if (state.player.loadingStream || state.player.error) return;
  const statusEl = document.getElementById("rasagulla-stage-status");
  if (statusEl) {
    statusEl.innerHTML = renderPlayerStageStatusMarkup();
  }
}

window.__toggleIframePlayerHud = function () {
  if (!state.player.open) return;
  if (state.player.hudVisible) {
    clearTimeout(state.player.hudTimer);
    state.player.hudVisible = false;
    const h = document.getElementById("rasagulla-player-hud");
    if (h) h.classList.add("hud-hidden");
  } else {
    scheduleHudAutoHide();
  }
};

function updatePlayerHudInPlace() {
  const statusEl = document.getElementById("rasagulla-stage-status");
  if (statusEl) {
    statusEl.innerHTML = renderPlayerStageStatusMarkup();
  }
  const activeSrc = state.player.sources[state.player.activeSourceIndex];
  const isIframe = activeSrc?.type === "iframe";
  const topSensor = document.getElementById("rasagulla-iframe-sensor-top");
  const bottomSensor = document.getElementById("rasagulla-iframe-sensor-bottom");
  if (topSensor) topSensor.classList.toggle("active", Boolean(isIframe));
  if (bottomSensor) bottomSensor.classList.toggle("active", Boolean(isIframe));
  const controlsBtn = document.getElementById("rasagulla-iframe-controls-btn");
  if (controlsBtn) controlsBtn.classList.toggle("visible", Boolean(isIframe));
  const modal = document.getElementById("rasagulla-player-modal");
  if (modal) {
    modal.classList.toggle(
      "is-buffering",
      Boolean((state.player.isBuffering || state.player.offlineBanner) && !state.player.loadingStream && !state.player.error)
    );
  }

  const hudEl = document.getElementById("rasagulla-player-hud");
  if (hudEl) {
    const prevFocusId =
      document.activeElement?.getAttribute("data-focus-id") ||
      document.querySelector("#rasagulla-player-hud .tv-focused")?.getAttribute("data-focus-id");
    hudEl.className = `player-hud-overlay ${state.player.hudVisible ? "" : "hud-hidden"} ${isIframe ? "iframe-mode" : ""}`;
    hudEl.innerHTML = renderPlayerHudMarkup();
    if (prevFocusId) {
      const restored = hudEl.querySelector(`[data-focus-id="${CSS.escape(prevFocusId)}"]`);
      if (restored) applyTvFocus(restored, false);
    }
  }
}

// ============================================================================
// VIDEO STREAM RESOLUTION & HLS PLAYBACK CONTROLLER
// ============================================================================

function pushModalHistoryState(modalName) {
  try {
    state.modalHistoryDepth += 1;
    window.history.pushState(
      {
        rasagullaModal: modalName,
        tab: state.activeTab,
        show: state.activeTab === "shows" ? state.selectedShow : null,
      },
      "",
      window.location.hash || "#home"
    );
  } catch (_) {}
}

function popModalHistoryIfNeeded() {
  if (state.modalHistoryDepth > 0) {
    state.modalHistoryDepth -= 1;
    try {
      window.history.back();
    } catch (_) {}
  }
}

async function startPlayback(mediaItem, launchedFromFocusId) {
  if (launchedFromFocusId) {
    state.lastLaunchedCardFocusId = launchedFromFocusId;
  }
  const wasAlreadyOpen = Boolean(state.player.open);
  state.player.sessionSeq = (state.player.sessionSeq || 0) + 1;
  const sessionId = state.player.sessionSeq;

  destroyActiveVideo(false);
  clearTimeout(state.player.extractionWatchdogTimer);

  state.player.open = true;
  state.player.episode = mediaItem;
  state.player.sources = [];
  state.player.activeSourceIndex = 0;
  state.player.loadingStream = true;
  state.player.extractionStage = 1;
  state.player.extractionStalled = false;
  state.player.error = null;
  state.player.isPlaying = true;
  state.player.isBuffering = false;
  state.player.offlineBanner = false;
  state.player.liveHealthNotice = "";
  state.player.lastHlsNonFatalDetail = "";
  state.player.stallEvents = [];
  state.player.activeStallStartTs = 0;
  state.player.steppedDownLevelIdx = -1;
  state.player.manualQualityLocked = false;
  state.player.singleVariantRouteFlipped = false;
  state.player.singleVariantMirrorPrompt = false;
  state.player.singleVariantMirrorPromptDismissed = false;
  state.player.lastRecoveryTriggerTs = 0;
  state.player.firstFrameRendered = false;
  state.player.availableQualityLevels = [];
  state.player.activeStreamHeight = 0;
  state.player.pausedAt = null;
  state.player.pendingSeekSec = 0;
  state.player.isLive = Boolean(mediaItem.isLiveStream);
  state.player.currentTime = 0;
  state.player.duration = 0;
  state.player.lastRenderedSec = -1;
  state.player.hlsRecoveryAttempts = 0;
  state.player.hlsNetworkRetries = 0;
  state.player.subtitleTracks = [];
  state.player.activeSubtitleTrack = -1;
  state.player.audioTracks = [];
  state.player.activeAudioTrack = 0;
  state.player.useProxy = false;
  state.player.useFullProxy = false;
  state.player.transportMode = isNativePlatformRuntime() ? "Direct Native CDN" : "Direct CDN";
  state.player.bufferHealthSec = 0;
  clearInterval(state.player.statsInterval);
  state.player.statsInterval = null;
  const epUrlStr = String(mediaItem.episodePageUrl || mediaItem.url || "");
  state.player.activeTvSource = /tamilsiragu\./i.test(epUrlStr)
    ? "tamilsiragu"
    : /tamildhool\./i.test(epUrlStr)
    ? "tamildhool"
    : /arivumani\.|tamiltvserial\.|youtube\./i.test(epUrlStr)
    ? "backup"
    : state.selectedTvSource || "tamildhool";
  state.player.tvSourceFallbackTried = false;
  state.player.aspectMode = state.defaultAspectMode || "fit";
  state.player.selectedQuality = state.preferredQuality || "1080p";
  state.player.playbackRate = 1;
  state.player.upNextPrefetchedUrl = null;
  state.player.hudVisible = true;
  if (state.player.upNext) {
    clearInterval(state.player.upNext.timerId);
    state.player.upNext = {
      visible: false,
      dismissed: false,
      episode: findNextSequentialEpisode(mediaItem),
      countdown: 10,
      timerId: null,
    };
  }

  if (!wasAlreadyOpen) {
    pushModalHistoryState("player");
  }

  const existingModal = document.getElementById("rasagulla-player-modal");
  if (existingModal) existingModal.remove();
  renderApp();
  scheduleHudAutoHide();

  const videoEl = document.getElementById("rasagulla-video-el");
  if (videoEl) {
    try {
      videoEl.muted = false;
      state.player.isMuted = false;
      videoEl.load();
    } catch (_) {}
  }

  // Advance staged extraction HUD: Stage 1 -> Stage 2 shortly after fetch starts
  const stage2Timer = setTimeout(() => {
    if (sessionId !== state.player.sessionSeq || !state.player.open) return;
    if (state.player.loadingStream && state.player.extractionStage < 2) {
      state.player.extractionStage = 2;
      updatePlayerHudInPlace();
    }
  }, 900);

  // 8-second stall watchdog: automatically advance to Stage 3 and reveal focusable "Try Backup Source"
  state.player.extractionWatchdogTimer = setTimeout(() => {
    if (sessionId !== state.player.sessionSeq || !state.player.open) return;
    if (state.player.loadingStream) {
      state.player.extractionStage = 3;
      state.player.extractionStalled = true;
      updatePlayerHudInPlace();
      setTimeout(() => {
        if (sessionId !== state.player.sessionSeq || !state.player.open) return;
        const btn = document.querySelector('[data-focus-id="player-try-backup-btn"]');
        if (btn) applyTvFocus(btn, false);
      }, 30);
    }
  }, 8000);

  const targetUrl = mediaItem.episodePageUrl || mediaItem.moviePageUrl || mediaItem.url || "";
  const resolved = await resolveStreamWithCache(targetUrl, mediaItem.title || mediaItem.showName || "");
  clearTimeout(stage2Timer);
  clearTimeout(state.player.extractionWatchdogTimer);

  if (sessionId !== state.player.sessionSeq || !state.player.open) return;

  if (Array.isArray(resolved) && resolved.length > 0) {
    state.player.sources = resolved;
  }

  if (state.player.sources.length === 0) {
    state.player.extractionStage = 3;
    if (mediaItem.isLiveStream) {
      state.player.sources = [
        {
          label: "Live Cam 1 • Primary Feed",
          url: "https://newcdn.tamils.click/live1channel/index.m3u8",
          rawUrl: "https://newcdn.tamils.click/live1channel/index.m3u8",
          type: "hls",
          isLive: true,
        },
        {
          label: "Live Cam 2 • Backup Feed",
          url: "https://newcdn.tamils.click/live2channel/index.m3u8",
          rawUrl: "https://newcdn.tamils.click/live2channel/index.m3u8",
          type: "hls",
          isLive: true,
        },
      ];
    } else if (isDedicatedVideoEmbedPlayerUrl(targetUrl)) {
      state.player.sources = [
        {
          label: "Backup Embed Player",
          url: targetUrl,
          rawUrl: targetUrl,
          type: "iframe",
          isLive: false,
        },
      ];
    } else {
      const diagList = STREAM_FAILURE_DIAGNOSTICS.get(targetUrl) || [];
      const diagSummary = diagList.length > 0 ? ` Failed hosts: ${diagList.join(" · ")}` : "";
      state.player.error =
        `Could not extract a direct video stream from this mirror right now.${diagSummary}`;
      if (diagList.length > 0) {
        showToast(`Playback failed: ${diagList[0]}`);
      }
    }
  }

  const wasStalled = state.player.extractionStalled;
  state.player.loadingStream = false;
  state.player.extractionStalled = false;
  state.player.activeSourceIndex = wasStalled && state.player.sources.length > 1 ? 1 : 0;
  updatePlayerHudInPlace();
  if (state.player.sources.length > 0) {
    mountActiveStreamSource();
  }
}

window.__retryStreamExtraction = function () {
  const ep = state.player.episode;
  if (!ep) return;
  const targetUrl = ep.episodePageUrl || ep.moviePageUrl || ep.url || "";
  if (targetUrl) {
    STREAM_PREFETCH_CACHE.delete(targetUrl);
  }
  startPlayback(ep, state.lastLaunchedCardFocusId);
};

window.__tryBackupStreamSource = function () {
  const p = state.player;
  if (!p.open) return;
  clearTimeout(p.extractionWatchdogTimer);
  p.extractionStage = 3;
  p.extractionStalled = false;
  if (p.sources.length > 1) {
    p.loadingStream = false;
    p.activeSourceIndex = (p.activeSourceIndex + 1) % p.sources.length;
    updateFailoverTelemetryPill("switching");
    mountActiveStreamSource();
    return;
  }
  const targetUrl = p.episode?.episodePageUrl || p.episode?.moviePageUrl || "";
  if (p.isLive) {
    p.sources = [
      {
        label: "Live Cam 2 • Backup Feed",
        url: "https://newcdn.tamils.click/live2channel/index.m3u8",
        rawUrl: "https://newcdn.tamils.click/live2channel/index.m3u8",
        type: "hls",
        isLive: true,
      },
    ];
  } else if (isDedicatedVideoEmbedPlayerUrl(targetUrl)) {
    p.sources = [
      {
        label: "Backup Web Player",
        url: targetUrl,
        rawUrl: targetUrl,
        type: "iframe",
        isLive: false,
      },
    ];
  } else {
    p.loadingStream = false;
    p.error =
      "This episode mirror did not return an active video stream yet. Tap Retry Stream or try another episode.";
    updatePlayerHudInPlace();
    return;
  }
  p.loadingStream = false;
  p.activeSourceIndex = 0;
  updateFailoverTelemetryPill("switching");
  mountActiveStreamSource();
};

const PAUSE_IDLE_DIM_MS = 10 * 60 * 1000;
let activeWebWakeLock = null;

async function acquirePlayerWakeLock() {
  try {
    const keepAwakePlugin = window.Capacitor?.Plugins?.KeepAwake;
    if (keepAwakePlugin && typeof keepAwakePlugin.keepAwake === "function") {
      await keepAwakePlugin.keepAwake();
    }
  } catch (_) {}
  try {
    if (
      typeof navigator !== "undefined" &&
      navigator.wakeLock &&
      typeof navigator.wakeLock.request === "function" &&
      !activeWebWakeLock
    ) {
      activeWebWakeLock = await navigator.wakeLock.request("screen");
      activeWebWakeLock.addEventListener?.("release", () => {
        activeWebWakeLock = null;
      });
    }
  } catch (_) {}
}

async function releasePlayerWakeLock() {
  try {
    const keepAwakePlugin = window.Capacitor?.Plugins?.KeepAwake;
    if (keepAwakePlugin && typeof keepAwakePlugin.allowSleep === "function") {
      await keepAwakePlugin.allowSleep();
    }
  } catch (_) {}
  if (activeWebWakeLock) {
    try {
      await activeWebWakeLock.release();
    } catch (_) {}
    activeWebWakeLock = null;
  }
}

function setPauseDimOverlayVisible(visible) {
  state.player.isPauseDimmed = Boolean(visible);
  const el = document.getElementById("rasagulla-pause-dim-overlay");
  if (el) el.classList.toggle("visible", Boolean(visible));
}

function clearPauseIdleTimer() {
  clearTimeout(state.player.pauseDimTimer);
  state.player.pauseDimTimer = null;
  if (state.player.isPauseDimmed) {
    setPauseDimOverlayVisible(false);
  }
}

function resetPauseIdleTimer() {
  clearTimeout(state.player.pauseDimTimer);
  state.player.pauseDimTimer = null;
  if (state.player.isPauseDimmed) {
    setPauseDimOverlayVisible(false);
  }
  if (!state.player.open || state.player.isPlaying) return;
  state.player.pauseDimTimer = setTimeout(() => {
    if (state.player.open && !state.player.isPlaying) {
      releasePlayerWakeLock();
      setPauseDimOverlayVisible(true);
    }
  }, PAUSE_IDLE_DIM_MS);
}

window.__wakeFromPauseDim = function () {
  clearPauseIdleTimer();
  scheduleHudAutoHide();
};

function isExplicitLiveMedia(ep, srcObj) {
  return Boolean(
    ep?.isLiveStream ||
      srcObj?.isLive ||
      /live\d*channel|watch-live-stream/i.test(String(srcObj?.url || srcObj?.rawUrl || ""))
  );
}

function isKnownVodEpisode(ep) {
  if (!ep) return false;
  if (ep.isLiveStream) return false;
  return Boolean(ep.showName || ep.moviePageUrl || ep.episodePageUrl);
}

function destroyActiveVideo(resetDomElement = true) {
  clearInterval(state.player.progressInterval);
  clearInterval(state.player.statsInterval);
  state.player.statsInterval = null;
  clearTimeout(state.player.hudTimer);
  clearTimeout(state.player.extractionWatchdogTimer);
  clearTimeout(state.player.firstFrameWatchdogTimer);
  clearTimeout(state.player.activeStallTimer);
  clearTimeout(state.player.lastStallFreeCheckTimer);
  clearTimeout(state.player.networkRetryTimer);
  clearTimeout(state.player.iframeLoadTimer);
  clearTimeout(state.player.scrubThrottleTimer);
  state.player.firstFrameWatchdogTimer = null;
  state.player.activeStallTimer = null;
  state.player.lastStallFreeCheckTimer = null;
  state.player.activeStallStartTs = 0;
  state.player.networkRetryTimer = null;
  state.player.iframeLoadTimer = null;
  state.player.scrubThrottleTimer = null;
  state.player.pendingScrubSec = null;
  state.player.isBuffering = false;
  state.player.offlineBanner = false;
  state.player.singleVariantMirrorPrompt = false;
  state.player.firstFrameRendered = false;
  const modalEl = document.getElementById("rasagulla-player-modal");
  if (modalEl) modalEl.classList.remove("is-buffering");
  clearPauseIdleTimer();
  if (resetDomElement) {
    releasePlayerWakeLock();
  }
  if (resetDomElement && state.player.sleepTimerInterval) {
    clearInterval(state.player.sleepTimerInterval);
    state.player.sleepTimerInterval = null;
    state.player.sleepTimerMode = "off";
    state.player.sleepTimerEndsAt = null;
  }
  if (state.player.upNext?.timerId) {
    clearInterval(state.player.upNext.timerId);
    state.player.upNext.timerId = null;
  }
  if (state.player.unmuteAbort) {
    try {
      state.player.unmuteAbort.abort();
    } catch (_) {}
    state.player.unmuteAbort = null;
  }
  if (state.player.playerAbort) {
    try {
      state.player.playerAbort.abort();
    } catch (_) {}
    state.player.playerAbort = null;
  }
  if (state.player.hlsInstance) {
    try {
      state.player.hlsInstance.destroy();
    } catch (_) {}
    state.player.hlsInstance = null;
  }
  if (resetDomElement) {
    const iframeEl = document.getElementById("rasagulla-iframe-player");
    if (iframeEl) {
      try {
        iframeEl.src = "about:blank";
      } catch (_) {}
    }
    const iframeSlot = document.getElementById("rasagulla-iframe-slot");
    if (iframeSlot) {
      iframeSlot.innerHTML = "";
    }
  }
  const vid = document.getElementById("rasagulla-video-el");
  if (vid) {
    vid.onplaying = null;
    vid.oncanplay = null;
    vid.onwaiting = null;
    vid.onstalled = null;
    vid.onplay = null;
    vid.onpause = null;
    vid.onprogress = null;
    vid.onended = null;
    vid.ontimeupdate = null;
    vid.onresize = null;
    if (resetDomElement) {
      try {
        vid.pause();
        vid.removeAttribute("src");
        vid.src = "";
        vid.load();
      } catch (_) {}
    }
  }
}

async function recoverExpiredVodStream(resumeAtSec) {
  const p = state.player;
  if (!p.open || !p.episode || p.isLive) return;
  const sessionId = p.sessionSeq;
  const targetUrl = p.episode.episodePageUrl || p.episode.moviePageUrl || p.episode.url || "";
  if (!targetUrl) return;
  const savedPos = Number.isFinite(resumeAtSec) && resumeAtSec > 2 ? resumeAtSec : p.currentTime || 0;
  p.pendingSeekSec = savedPos;
  updatePlayerBufferingUi(true);
  showToast("Refreshing expired stream session...");
  const freshSources = await resolveStreamWithCache(targetUrl, p.episode.title || "", true);
  if (sessionId !== state.player.sessionSeq || !state.player.open) return;
  if (Array.isArray(freshSources) && freshSources.length > 0) {
    p.sources = freshSources;
    p.activeSourceIndex = Math.min(p.activeSourceIndex, freshSources.length - 1);
    p.error = null;
    mountActiveStreamSource();
  } else {
    updatePlayerBufferingUi(false);
  }
}

function safePlayVideo(video) {
  if (!video) return;
  const playPromise = video.play();
  if (playPromise && typeof playPromise.catch === "function") {
    playPromise.catch(() => {
      if (!state.player.open) return;
      video.muted = true;
      state.player.isMuted = true;
      video.play().catch(() => {});
      showToast("Playing — Press OK, M, or Tap to Unmute Audio");
      if (state.player.unmuteAbort) {
        try {
          state.player.unmuteAbort.abort();
        } catch (_) {}
      }
      const abort = new AbortController();
      state.player.unmuteAbort = abort;
      const unmuteOnce = () => {
        video.muted = false;
        state.player.isMuted = false;
        const muteBtn = document.getElementById("rasagulla-mute-btn");
        if (muteBtn) muteBtn.innerHTML = ICONS.volumeOn;
        const volSlider = document.getElementById("rasagulla-volume-slider");
        if (volSlider) volSlider.value = String(video.volume || 1);
        abort.abort();
      };
      window.addEventListener("keydown", unmuteOnce, { once: true, signal: abort.signal });
      window.addEventListener("click", unmuteOnce, { once: true, signal: abort.signal });
    });
  }
}

function mountActiveStreamSource() {
  destroyActiveVideo(false);

  const p = state.player;
  const sessionId = p.sessionSeq;
  const srcObj = p.sources[p.activeSourceIndex];
  if (!srcObj) return;

  p.isLive = isExplicitLiveMedia(p.episode, srcObj);
  p.hlsRecoveryAttempts = 0;
  p.hlsNetworkRetries = 0;
  p.pausedAt = null;
  p.firstFrameRendered = false;
  p.offlineBanner = false;
  p.liveHealthNotice = "";
  p.availableQualityLevels = [];
  p.activeStreamHeight = 0;
  p.lastHlsNonFatalDetail = "";
  p.subtitleTracks = [];
  p.activeSubtitleTrack = -1;
  p.audioTracks = [];
  p.activeAudioTrack = 0;
  p.playerAbort = new AbortController();

  updatePlayerHudInPlace();
  scheduleHudAutoHide();

  setTimeout(() => {
    if (sessionId !== state.player.sessionSeq || !state.player.open) return;
    const seekBar = document.querySelector('[data-focus-id="player-seek-bar"]');
    const liveSyncBtn = document.querySelector('[data-focus-id="player-sync-live-btn"]');
    const playBtn = document.querySelector('[data-focus-id="player-play-btn"]');
    const mirrorBtn = document.querySelector('[data-focus-id="player-mirror-0"]');
    if (seekBar) applyTvFocus(seekBar, false);
    else if (liveSyncBtn) applyTvFocus(liveSyncBtn, false);
    else if (playBtn) applyTvFocus(playBtn, false);
    else if (mirrorBtn) applyTvFocus(mirrorBtn, false);
  }, 40);

  const video = document.getElementById("rasagulla-video-el");
  const iframeSlot = document.getElementById("rasagulla-iframe-slot");

  if (srcObj.type === "iframe") {
    if (isSourceWebpagePortalUrl(srcObj.url)) {
      p.error =
        "Blocked an external source webpage from opening inside the player. Tap Retry Stream to resolve the direct HD stream.";
      updatePlayerHudInPlace();
      return;
    }
    if (video) {
      try {
        video.pause();
        video.removeAttribute("src");
        video.src = "";
        video.load();
      } catch (_) {}
      video.style.display = "none";
    }
    if (iframeSlot) {
      iframeSlot.style.display = "block";
      iframeSlot.innerHTML = `
        <iframe
          id="rasagulla-iframe-player"
          src="${escapeAttr(srcObj.url)}"
          sandbox="allow-scripts allow-same-origin allow-presentation"
          allow="autoplay; fullscreen; encrypted-media; picture-in-picture"
          allowfullscreen
          webkitallowfullscreen
          mozallowfullscreen
          referrerpolicy="no-referrer"
          style="width:100%; height:100%; border:none;"
        ></iframe>
      `;
      const iframeEl = document.getElementById("rasagulla-iframe-player");
      const markIframeLocked = () => {
        clearTimeout(p.iframeLoadTimer);
        p.iframeLoadTimer = null;
        if (sessionId === state.player.sessionSeq && state.player.open && state.player.failoverState === "switching") {
          updateFailoverTelemetryPill("locked");
        }
      };
      if (iframeEl) {
        iframeEl.addEventListener("load", markIframeLocked, { once: true });
      }
      p.iframeLoadTimer = setTimeout(markIframeLocked, 4000);
    }
    // Record iframe-only episodes cleanly as "Started" without fabricating 60/2700 progress
    if (p.episode && p.episode.id && !p.isLive) {
      recordIframeWatchStarted(p.episode, true);
    }
    return;
  }

  if (iframeSlot) {
    const prevIframe = document.getElementById("rasagulla-iframe-player");
    if (prevIframe) {
      try {
        prevIframe.src = "about:blank";
      } catch (_) {}
    }
    iframeSlot.style.display = "none";
    iframeSlot.innerHTML = "";
  }
  if (!video) return;
  video.style.display = "block";
  video.style.visibility = "visible";
  try {
    video.volume = typeof p.volume === "number" ? Math.max(0, Math.min(1, p.volume)) : 1;
    video.muted = Boolean(p.isMuted);
  } catch (_) {}

  const nativeMode = isNativePlatformRuntime();
  const directCandidateUrl = srcObj.rawUrl || srcObj.url || "";
  const fallbackManifestProxyUrl =
    !nativeMode && directCandidateUrl && !String(directCandidateUrl).startsWith("/api/stream")
      ? window.RasagullaExtractor?.wrapWebStreamProxyUrl
        ? window.RasagullaExtractor.wrapWebStreamProxyUrl(
            directCandidateUrl,
            srcObj.headers?.Referer || "",
            srcObj.headers?.Origin || "",
            false
          )
        : `/api/stream?url=${encodeURIComponent(directCandidateUrl)}`
      : "";
  const fallbackFullProxyUrl =
    !nativeMode && directCandidateUrl && !String(directCandidateUrl).startsWith("/api/stream")
      ? window.RasagullaExtractor?.wrapWebStreamProxyUrl
        ? window.RasagullaExtractor.wrapWebStreamProxyUrl(
            directCandidateUrl,
            srcObj.headers?.Referer || "",
            srcObj.headers?.Origin || "",
            true
          )
        : `/api/stream?url=${encodeURIComponent(directCandidateUrl)}&proxySegments=1`
      : "";

  const effectiveProxyUrl = srcObj.proxiedUrl || fallbackManifestProxyUrl;
  const effectiveFullProxyUrl = srcObj.fullProxyUrl || fallbackFullProxyUrl;

  // Native APK ALWAYS streams directly from CDN (never /api/stream).
  // Vercel Web uses 3-tier transport: Direct CDN -> Manifest-only Proxy -> Full Segment Proxy (strict fallback only).
  let rawOrProxiedUrl;
  if (nativeMode) {
    rawOrProxiedUrl = directCandidateUrl;
    p.transportMode = "Direct Native CDN";
  } else if (p.useFullProxy && effectiveFullProxyUrl) {
    rawOrProxiedUrl = effectiveFullProxyUrl;
    p.transportMode = "Full Proxy";
  } else if (p.useProxy && effectiveProxyUrl) {
    rawOrProxiedUrl = effectiveProxyUrl;
    p.transportMode = "Manifest Proxy";
  } else if (p.proxyFailedDirectFallback && directCandidateUrl && !directCandidateUrl.startsWith("/api/stream")) {
    rawOrProxiedUrl = directCandidateUrl;
    p.transportMode = "Direct CDN";
  } else {
    rawOrProxiedUrl = srcObj.url;
    p.transportMode = rawOrProxiedUrl.startsWith("/api/stream")
      ? rawOrProxiedUrl.includes("proxySegments=1")
        ? "Full Proxy"
        : "Manifest Proxy"
      : "Direct CDN";
  }

  const isCurrentlyProxied =
    !nativeMode &&
    (rawOrProxiedUrl.startsWith("/api/stream") ||
      (Boolean(effectiveProxyUrl) && rawOrProxiedUrl === effectiveProxyUrl) ||
      (Boolean(effectiveFullProxyUrl) && rawOrProxiedUrl === effectiveFullProxyUrl));
  const isCurrentlyFullProxied =
    !nativeMode && rawOrProxiedUrl.startsWith("/api/stream") && rawOrProxiedUrl.includes("proxySegments=1");

  // Update live Stream Stats Overlay every 1 second when enabled
  clearInterval(p.statsInterval);
  p.statsInterval = setInterval(() => {
    if (sessionId !== state.player.sessionSeq || !state.player.open) {
      clearInterval(p.statsInterval);
      return;
    }
    try {
      let bufAhead = 0;
      if (video && video.buffered && video.buffered.length > 0) {
        const ct = video.currentTime || 0;
        for (let i = 0; i < video.buffered.length; i++) {
          if (video.buffered.start(i) <= ct + 0.5 && video.buffered.end(i) >= ct) {
            bufAhead = Math.max(0, video.buffered.end(i) - ct);
            break;
          }
        }
      }
      p.bufferHealthSec = bufAhead;
    } catch (_) {}
    updateStreamStatsOverlayInPlace();
  }, 1000);
  updateStreamStatsOverlayInPlace();

  const savedEntry = state.watchHistory[p.episode?.id];
  const pendingSec = Number.isFinite(p.pendingSeekSec) && p.pendingSeekSec > 2 ? p.pendingSeekSec : 0;
  const resumeSec = !p.isLive
    ? pendingSec > 0
      ? pendingSec
      : savedEntry && savedEntry.positionSec > 5
      ? savedEntry.positionSec
      : 0
    : 0;
  p.pendingSeekSec = 0;

  const isHlsStream =
    srcObj.type === "hls" ||
    /\.m3u8(?:$|[?#&])|\/hls\d*\/|playlist\.m3u8|master\.m3u8/i.test(srcObj.rawUrl || rawOrProxiedUrl);
  const canUseHlsJs = Boolean(window.Hls && window.Hls.isSupported() && isHlsStream);
  const canUseNativeSafariHls = Boolean(
    !canUseHlsJs &&
      isHlsStream &&
      typeof video.canPlayType === "function" &&
      (video.canPlayType("application/vnd.apple.mpegurl") || video.canPlayType("audio/mpegurl"))
  );

  const syncVideoElementResolution = () => {
    const vh = Number(video.videoHeight || 0);
    if (vh > 0 && vh !== p.activeStreamHeight) {
      p.activeStreamHeight = vh;
      updatePlayerHudInPlace();
    }
  };

  const clearFirstFrameWatchdog = () => {
    clearTimeout(p.firstFrameWatchdogTimer);
    p.firstFrameWatchdogTimer = null;
  };

  const clearActiveStallWatch = () => {
    clearTimeout(p.activeStallTimer);
    p.activeStallTimer = null;
    p.activeStallStartTs = 0;
  };

  const handleFirstFrameFailover = (reasonText) => {
    if (sessionId !== state.player.sessionSeq || !state.player.open) return;
    const failedHostLabel = srcObj.label || "Upstream mirror";
    p.failedMirrorLogs = Array.isArray(p.failedMirrorLogs) ? p.failedMirrorLogs : [];
    p.failedMirrorLogs.push(`${failedHostLabel} (${reasonText})`);
    // Automatically retry flipping Proxy Boost <-> Direct Stream on stalled streams (e.g. minochinos / dramiyos-cdn)
    if (
      !nativeMode &&
      !isCurrentlyProxied &&
      !p.useProxy &&
      !p.proxyFailedDirectFallback &&
      effectiveProxyUrl &&
      effectiveProxyUrl !== rawOrProxiedUrl
    ) {
      p.useProxy = true;
      showToast("Direct stream stalled — trying Proxy Boost...");
      mountActiveStreamSource();
      return;
    }
    if (
      !nativeMode &&
      isCurrentlyProxied &&
      !p.proxyFailedDirectFallback &&
      directCandidateUrl &&
      !directCandidateUrl.startsWith("/api/stream")
    ) {
      p.useProxy = false;
      p.proxyFailedDirectFallback = true;
      showToast("Proxied stream stalled — trying Direct Stream...");
      mountActiveStreamSource();
      return;
    }
    if (p.activeSourceIndex + 1 < p.sources.length) {
      p.useProxy = false;
      p.proxyFailedDirectFallback = false;
      p.singleVariantRouteFlipped = false;
      p.singleVariantMirrorPrompt = false;
      p.singleVariantMirrorPromptDismissed = false;
      p.activeSourceIndex += 1;
      updateFailoverTelemetryPill("switching");
      mountActiveStreamSource();
      return;
    }
    updatePlayerBufferingUi(false);
    if (p.isLive) {
      p.liveHealthNotice = "Upstream live feed offline or stalled";
      p.error = `Live broadcast feed is currently offline or stalled (${reasonText}). Tap Retry Stream or switch Live Cam.`;
    } else {
      const diag = p.failedMirrorLogs.slice(-3).join(" · ");
      p.error = `Stream stalled at 0:00 (${diag}). Tap Retry Stream, Boost with Proxy, or try another mirror.`;
    }
    showToast(`Stalled: ${failedHostLabel} (${reasonText})`);
    updatePlayerHudInPlace();
  };

  // Two-Tier Adaptive Buffering & Single-Variant Anti-Stall Controller
  const scheduleAutoLevelCapLift = () => {
    clearTimeout(p.lastStallFreeCheckTimer);
    p.lastStallFreeCheckTimer = null;
    if (p.steppedDownLevelIdx < 0 || !p.hlsInstance) return;
    const activeHls = p.hlsInstance;
    p.lastStallFreeCheckTimer = setTimeout(() => {
      if (
        sessionId !== state.player.sessionSeq ||
        !state.player.open ||
        state.player.hlsInstance !== activeHls
      ) {
        return;
      }
      if (p.selectedQuality === "Auto" && !p.manualQualityLocked) {
        try {
          activeHls.autoLevelCapping = -1;
        } catch (_) {}
        p.steppedDownLevelIdx = -1;
      }
    }, 90000);
  };

  const triggerHeavyBufferingRecovery = (reasonText) => {
    if (sessionId !== state.player.sessionSeq || !state.player.open) return;
    if (typeof navigator !== "undefined" && navigator.onLine === false) return;
    const now = Date.now();
    if (now - (p.lastRecoveryTriggerTs || 0) < 4500) return;
    p.lastRecoveryTriggerTs = now;

    const activeHls = p.hlsInstance;
    const levels = activeHls && Array.isArray(activeHls.levels) ? activeHls.levels : [];

    // Case A: Multi-Bitrate HLS Stream -> Automatic Resolution Step-Down
    if (activeHls && levels.length > 1) {
      if (p.manualQualityLocked && p.selectedQuality !== "Auto") {
        return;
      }
      const sortedLevels = levels
        .map((lvl, idx) => ({
          idx,
          height: Number(lvl?.height || 0),
          bitrate: Number(lvl?.bitrate || 0),
        }))
        .sort((a, b) => a.height - b.height || a.bitrate - b.bitrate);

      const currentIdx =
        p.steppedDownLevelIdx >= 0
          ? p.steppedDownLevelIdx
          : activeHls.currentLevel >= 0
          ? activeHls.currentLevel
          : activeHls.nextLevel >= 0
          ? activeHls.nextLevel
          : sortedLevels[sortedLevels.length - 1].idx;

      const curPos = sortedLevels.findIndex((item) => item.idx === currentIdx);
      const effectivePos = curPos >= 0 ? curPos : sortedLevels.length - 1;

      if (effectivePos > 0) {
        const lowerTier = sortedLevels[effectivePos - 1];
        try {
          activeHls.autoLevelCapping = lowerTier.idx;
          activeHls.nextLevel = lowerTier.idx;
        } catch (_) {}
        p.steppedDownLevelIdx = lowerTier.idx;
        const lowerHeight = lowerTier.height || Math.round((lowerTier.bitrate || 480000) / 1000);
        if (lowerTier.height > 0) {
          p.activeStreamHeight = lowerTier.height;
        }
        p.stallEvents = [];
        clearActiveStallWatch();
        updatePlayerHudInPlace();
        showToast(
          lowerTier.height > 0
            ? `Buffering detected — stepped down to ${lowerTier.height}p`
            : `Buffering detected — stepped down to lower bitrate (${lowerHeight}k)`
        );
        scheduleAutoLevelCapLift();
        return;
      }
    }

    // Case B: Single-Variant HLS Stream (or already at lowest tier) -> Transport Flip + Backup Mirror Prompt
    const stallsIn30s = (p.stallEvents || []).filter((ts) => now - ts <= 30000).length;

    // Step 1 (once per stream): flip Proxy Boost <-> Direct Stream seamlessly preserving playback position
    if (!p.singleVariantRouteFlipped) {
      const canFlipToDirect =
        !nativeMode &&
        isCurrentlyProxied &&
        !p.proxyFailedDirectFallback &&
        directCandidateUrl &&
        !directCandidateUrl.startsWith("/api/stream");
      const canFlipToProxy =
        !nativeMode &&
        !isCurrentlyProxied &&
        !p.useProxy &&
        effectiveProxyUrl &&
        effectiveProxyUrl !== rawOrProxiedUrl;

      if (canFlipToDirect || canFlipToProxy) {
        p.singleVariantRouteFlipped = true;
        if (!p.isLive && Number.isFinite(video.currentTime) && video.currentTime > 2) {
          p.pendingSeekSec = video.currentTime;
        }
        p.stallEvents = [];
        clearActiveStallWatch();
        if (canFlipToDirect) {
          p.useProxy = false;
          p.proxyFailedDirectFallback = true;
          showToast("Slow stream route — switching to faster direct path...");
        } else {
          p.useProxy = true;
          showToast("Slow stream route — switching to faster proxy path...");
        }
        mountActiveStreamSource();
        return;
      }
    }

    // Step 2: Stall / Buffer Watchdog — continuous stall > 4.5s OR >= 2 stalls in 15s auto-fails over to a distinct faster mirror or Backup
    const stallsIn15s = (p.stallEvents || []).filter((ts) => now - ts <= 15000).length;
    const isContinuousTrigger = /continuous stall/i.test(String(reasonText || ""));
    if (isContinuousTrigger || stallsIn15s >= 2 || stallsIn30s >= 3) {
      if (!p.isLive && Number.isFinite(video.currentTime) && video.currentTime > 2) {
        p.pendingSeekSec = video.currentTime;
      }
      p.stallEvents = [];
      clearActiveStallWatch();
      const curRawUrl = String(p.sources[p.activeSourceIndex]?.rawUrl || p.sources[p.activeSourceIndex]?.url || "");
      const isSlowDramiyos = /dramiyos-cdn\.com/i.test(curRawUrl);
      if (p.activeSourceIndex + 1 < p.sources.length) {
        const nextIdx = p.sources.findIndex(
          (s, i) => i > p.activeSourceIndex && (!isSlowDramiyos || !/dramiyos-cdn\.com/i.test(s.rawUrl || s.url || ""))
        );
        if (nextIdx >= 0) {
          p.useProxy = false;
          p.useFullProxy = false;
          p.proxyFailedDirectFallback = false;
          p.singleVariantRouteFlipped = false;
          p.singleVariantMirrorPrompt = false;
          p.activeSourceIndex = nextIdx;
          updateFailoverTelemetryPill("switching");
          showToast("Switching to faster mirror...");
          mountActiveStreamSource();
          return;
        }
      }
      // If dramiyos-cdn is stalling on TamilDhool or TamilSiragu, jump directly to Backup (Arivumani/Playallu/Vimeo)
      // instead of switching to the same throttled dramiyos-cdn stream!
      const curProvider = p.activeTvSource || state.selectedTvSource || "tamildhool";
      if (!p.isLive && !p.tvSourceFallbackTried && SHOW_METADATA[p.episode?.showName] && curProvider !== "backup") {
        const targetProvider = isSlowDramiyos ? "backup" : curProvider === "tamildhool" ? "tamilsiragu" : "backup";
        p.tvSourceFallbackTried = true;
        showToast(`Stream slow — switching to ${targetProvider === "backup" ? "Backup" : "TamilSiragu"}...`);
        window.__switchPlayerTvSource(targetProvider, { silentAuto: true });
        return;
      }
    }

    if (p.sources.length > 1 && !p.singleVariantMirrorPromptDismissed && !p.singleVariantMirrorPrompt) {
      p.singleVariantMirrorPrompt = true;
      updatePlayerBufferingUi(true);
    }
  };

  const recordPlaybackStall = (reasonText) => {
    if (sessionId !== state.player.sessionSeq || !state.player.open) return;
    if (video.paused || !p.firstFrameRendered) return;
    if (typeof navigator !== "undefined" && navigator.onLine === false) return;

    const now = Date.now();
    p.stallEvents = (Array.isArray(p.stallEvents) ? p.stallEvents : []).filter((ts) => now - ts <= 30000);
    // Avoid counting burst waiting+stalled callbacks within 1000ms as two separate stalls
    const lastTs = p.stallEvents[p.stallEvents.length - 1] || 0;
    if (now - lastTs >= 1000) {
      p.stallEvents.push(now);
    }

    if (!p.activeStallStartTs) {
      p.activeStallStartTs = now;
    }
    if (!p.activeStallTimer) {
      p.activeStallTimer = setTimeout(() => {
        p.activeStallTimer = null;
        if (
          sessionId === state.player.sessionSeq &&
          state.player.open &&
          !video.paused &&
          p.firstFrameRendered &&
          p.isBuffering &&
          (typeof navigator === "undefined" || navigator.onLine !== false)
        ) {
          triggerHeavyBufferingRecovery("continuous stall > 4.5s");
        }
      }, 4500);
    }

    const recent15s = p.stallEvents.filter((ts) => now - ts <= 15000).length;
    if (recent15s > 2) {
      triggerHeavyBufferingRecovery(reasonText || "more than 2 stalls within 15s");
    }
  };

  if (canUseHlsJs) {
    const hls = new window.Hls({
      startLevel: -1,
      abrEwmaDefaultEstimate: 5000000,
      maxBufferLength: 30,
      maxMaxBufferLength: 60,
      maxBufferSize: 60 * 1000 * 1000,
      backBufferLength: 15,
      enableWorker: true,
      lowLatencyMode: false,
      capLevelToPlayerSize: false,
      abrBandWidthFactor: 0.85,
      maxBufferHole: 0.5,
      highBufferWatchdogPeriod: 2,
      nudgeMaxRetry: 5,
      fragLoadingMaxRetry: 4,
      fragLoadingRetryDelay: 800,
      manifestLoadingTimeOut: 10000,
      fragLoadingTimeOut: 15000,
    });
    p.hlsInstance = hls;
    hls.loadSource(rawOrProxiedUrl);
    hls.attachMedia(video);
    updatePlayerBufferingUi(true);

    let stallMediaRecoverUsed = false;
    const scheduleFirstFrameWatchdog = (delayMs = 6000) => {
      clearFirstFrameWatchdog();
      p.firstFrameWatchdogTimer = setTimeout(() => {
        if (sessionId !== state.player.sessionSeq || !state.player.open || state.player.hlsInstance !== hls) return;
        if (p.firstFrameRendered || (video.currentTime || 0) > 0.5) return;
        if (typeof navigator !== "undefined" && navigator.onLine === false) {
          p.offlineBanner = true;
          updatePlayerBufferingUi(true);
          return;
        }
        p.offlineBanner = false;
        const detail = p.lastHlsNonFatalDetail || "initial segment stall";
        console.warn("[Rasagulla HLS] First-frame stall watchdog triggered:", detail);
        if (!stallMediaRecoverUsed) {
          stallMediaRecoverUsed = true;
          try {
            hls.recoverMediaError();
            hls.startLoad();
          } catch (_) {}
          scheduleFirstFrameWatchdog(4000);
          return;
        }
        handleFirstFrameFailover(detail);
      }, delayMs);
    };
    scheduleFirstFrameWatchdog(6000);

    const syncHlsLevelsAndHeight = () => {
      const levels = Array.isArray(hls.levels) ? hls.levels : [];
      const uniqueHeights = Array.from(
        new Set(levels.map((l) => Number(l?.height || 0)).filter((h) => h > 0))
      ).sort((a, b) => b - a);
      const nextLabels = uniqueHeights.map((h) => `${h}p`);
      const activeIdx = hls.currentLevel >= 0 ? hls.currentLevel : hls.nextLevel >= 0 ? hls.nextLevel : 0;
      const activeHeight =
        Number(levels[activeIdx]?.height || 0) ||
        uniqueHeights[0] ||
        Number(video.videoHeight || 0);
      const changed =
        nextLabels.join(",") !== (p.availableQualityLevels || []).join(",") ||
        activeHeight !== (p.activeStreamHeight || 0);
      p.availableQualityLevels = nextLabels;
      if (activeHeight > 0) p.activeStreamHeight = activeHeight;
      if (changed) updatePlayerHudInPlace();
    };

    const syncHlsTracks = () => {
      const subs = Array.isArray(hls.subtitleTracks) ? hls.subtitleTracks : [];
      const auds = Array.isArray(hls.audioTracks) ? hls.audioTracks : [];
      const changed =
        subs.length !== (p.subtitleTracks?.length || 0) ||
        auds.length !== (p.audioTracks?.length || 0);
      p.subtitleTracks = subs;
      p.activeSubtitleTrack = typeof hls.subtitleTrack === "number" ? hls.subtitleTrack : -1;
      p.audioTracks = auds;
      p.activeAudioTrack = typeof hls.audioTrack === "number" ? hls.audioTrack : 0;
      if (changed) updatePlayerHudInPlace();
    };

    hls.on(window.Hls.Events.MANIFEST_PARSED, () => {
      if (sessionId !== state.player.sessionSeq || !state.player.open) return;
      syncHlsLevelsAndHeight();
      applyHlsQualityPreference(hls, p.selectedQuality);
      syncHlsTracks();
      if (resumeSec > 0) {
        try {
          video.currentTime = resumeSec;
        } catch (_) {}
      }
      safePlayVideo(video);
    });

    if (window.Hls.Events.LEVEL_SWITCHED) {
      hls.on(window.Hls.Events.LEVEL_SWITCHED, () => {
        if (sessionId !== state.player.sessionSeq || !state.player.open) return;
        syncHlsLevelsAndHeight();
      });
    }

    if (window.Hls.Events.SUBTITLE_TRACKS_UPDATED) {
      hls.on(window.Hls.Events.SUBTITLE_TRACKS_UPDATED, syncHlsTracks);
    }
    if (window.Hls.Events.AUDIO_TRACKS_UPDATED) {
      hls.on(window.Hls.Events.AUDIO_TRACKS_UPDATED, syncHlsTracks);
    }

    // Strict VOD vs Live Lock: never flip a known VOD episode/movie into LIVE mode
    hls.on(window.Hls.Events.LEVEL_LOADED, (_ev, data) => {
      if (data?.details?.live && !p.isLive && !isKnownVodEpisode(p.episode)) {
        p.isLive = true;
        if (p.sleepTimerMode === "end") {
          p.sleepTimerMode = "off";
          p.sleepTimerEndsAt = null;
        }
        updatePlayerHudInPlace();
      }
    });

    // Offline / Online auto-recovery: pause failover while offline, resume cleanly when back online
    window.addEventListener(
      "offline",
      () => {
        if (sessionId === state.player.sessionSeq && state.player.open && state.player.hlsInstance === hls) {
          p.offlineBanner = true;
          clearTimeout(p.networkRetryTimer);
          clearActiveStallWatch();
          updatePlayerBufferingUi(true);
        }
      },
      { signal: p.playerAbort.signal }
    );

    window.addEventListener(
      "online",
      () => {
        if (sessionId === state.player.sessionSeq && state.player.open && state.player.hlsInstance === hls) {
          p.offlineBanner = false;
          p.hlsNetworkRetries = 0;
          showToast("Connection restored — resuming stream...");
          updatePlayerBufferingUi(true);
          try {
            hls.startLoad();
            if (video.paused && p.isPlaying) safePlayVideo(video);
          } catch (_) {}
          if (!p.firstFrameRendered) scheduleFirstFrameWatchdog(6000);
        }
      },
      { signal: p.playerAbort.signal }
    );

    hls.on(window.Hls.Events.ERROR, (_ev, data) => {
      if (sessionId !== state.player.sessionSeq || !state.player.open) return;
      const httpCode = Number(data?.response?.code || 0);
      if (data?.details) {
        p.lastHlsNonFatalDetail = httpCode ? `${data.details} (HTTP ${httpCode})` : data.details;
      }

      // Check offline state BEFORE incrementing retries or failing over mirrors
      if (typeof navigator !== "undefined" && navigator.onLine === false) {
        p.offlineBanner = true;
        clearTimeout(p.networkRetryTimer);
        updatePlayerBufferingUi(true);
        return;
      }
      if (p.offlineBanner) {
        p.offlineBanner = false;
      }

      // Post-pause expired token recovery (401 / 403 / 410)
      if (
        !p.isLive &&
        (httpCode === 401 || httpCode === 403 || httpCode === 410) &&
        p.currentTime > 1 &&
        !p.didTokenRefresh
      ) {
        p.didTokenRefresh = true;
        recoverExpiredVodStream(p.currentTime);
        return;
      }

      // Feed non-fatal buffer/fragment stalls into adaptive rebuffer controller
      if (
        !data.fatal &&
        (data.details === "bufferStalledError" || data.details === "fragLoadTimeOut")
      ) {
        recordPlaybackStall(p.lastHlsNonFatalDetail || data.details);
        return;
      }

      if (!data.fatal) return;

      // 1. Recover transient media decode hiccup once before switching mirrors
      if (data.type === window.Hls.ErrorTypes.MEDIA_ERROR && p.hlsRecoveryAttempts < 1) {
        p.hlsRecoveryAttempts += 1;
        hls.recoverMediaError();
        return;
      }

      // 2. If /api/stream proxy returned 5xx, gracefully revert proxy boost & try direct or next mirror
      if (isCurrentlyProxied && httpCode >= 500) {
        p.useProxy = false;
        if (!p.proxyFailedDirectFallback && directCandidateUrl && !directCandidateUrl.startsWith("/api/stream")) {
          p.proxyFailedDirectFallback = true;
          showToast("Proxy unavailable — switching to direct stream...");
          mountActiveStreamSource();
          return;
        }
      }

      // 3. Retry HLS network errors up to 2 attempts with backoff before switching proxies/mirrors
      if (data.type === window.Hls.ErrorTypes.NETWORK_ERROR && p.hlsNetworkRetries < 2) {
        p.hlsNetworkRetries += 1;
        const delayMs = p.hlsNetworkRetries === 1 ? 800 : 1800;
        updatePlayerBufferingUi(true);
        clearTimeout(p.networkRetryTimer);
        p.networkRetryTimer = setTimeout(() => {
          if (sessionId === state.player.sessionSeq && state.player.open && state.player.hlsInstance === hls) {
            if (typeof navigator !== "undefined" && navigator.onLine === false) {
              p.offlineBanner = true;
              updatePlayerBufferingUi(true);
              return;
            }
            try {
              hls.startLoad();
            } catch (_) {}
          }
        }, delayMs);
        return;
      }

      // 4. Smart 3-Tier Bandwidth Failover on Web:
      // Direct CDN -> Manifest-only Proxy -> Full Segment Proxy (only if direct CDN segments are strictly CORS/403 blocked)
      if (
        !nativeMode &&
        !isCurrentlyProxied &&
        !p.useProxy &&
        !p.proxyFailedDirectFallback &&
        effectiveProxyUrl &&
        effectiveProxyUrl !== rawOrProxiedUrl
      ) {
        p.useProxy = true;
        p.useFullProxy = false;
        showToast("Routing manifest via Web proxy (direct CDN segments)...");
        mountActiveStreamSource();
        return;
      }
      if (
        !nativeMode &&
        isCurrentlyProxied &&
        !isCurrentlyFullProxied &&
        !p.useFullProxy &&
        effectiveFullProxyUrl &&
        effectiveFullProxyUrl !== rawOrProxiedUrl
      ) {
        p.useProxy = true;
        p.useFullProxy = true;
        showToast("CDN blocked direct chunks — engaging full proxy relay...");
        mountActiveStreamSource();
        return;
      }

      clearFirstFrameWatchdog();
      const failedHostLabel = srcObj.label || "Upstream mirror";
      const failReason = p.lastHlsNonFatalDetail || data?.details || data?.type || "network error";
      p.failedMirrorLogs = Array.isArray(p.failedMirrorLogs) ? p.failedMirrorLogs : [];
      p.failedMirrorLogs.push(`${failedHostLabel} (${failReason})`);

      // 5. Advance to backup mirror immediately and trigger Failover Telemetry Pill
      if (p.activeSourceIndex + 1 < p.sources.length) {
        p.useProxy = false;
        p.useFullProxy = false;
        p.proxyFailedDirectFallback = false;
        p.singleVariantRouteFlipped = false;
        p.singleVariantMirrorPrompt = false;
        p.singleVariantMirrorPromptDismissed = false;
        p.activeSourceIndex += 1;
        updateFailoverTelemetryPill("switching");
        showToast("Switching to faster mirror...");
        mountActiveStreamSource();
      } else if (
        !p.isLive &&
        !p.tvSourceFallbackTried &&
        SHOW_METADATA[p.episode?.showName] &&
        (p.activeTvSource || state.selectedTvSource) === "tamildhool"
      ) {
        p.tvSourceFallbackTried = true;
        showToast("TamilDhool busy — switching to TamilSiragu...");
        window.__switchPlayerTvSource("tamilsiragu", { silentAuto: true });
      } else {
        updatePlayerBufferingUi(false);
        const diag = p.failedMirrorLogs.slice(-3).join(" · ");
        if (p.isLive) {
          p.liveHealthNotice = "Upstream live feed offline or unreachable";
          p.error = `Live broadcast feed is currently offline or unreachable (${diag}).`;
        } else {
          p.error = `All stream mirrors failed: ${diag}. Tap Retry Stream or select another episode.`;
        }
        showToast(`Failed: ${failedHostLabel} (${failReason})`);
        updatePlayerHudInPlace();
      }
    });
  } else {
    // Native <video> path: handles Safari/iOS native HLS (canUseNativeSafariHls) AND progressive MP4/WebM
    if (isHlsStream && !canUseNativeSafariHls && p.activeSourceIndex + 1 < p.sources.length) {
      p.activeSourceIndex += 1;
      mountActiveStreamSource();
      return;
    }
    updatePlayerBufferingUi(true);
    // Ensure direct MP4 movies preload cleanly and support 206 Partial Content seeking
    video.preload = "auto";
    video.src = rawOrProxiedUrl;
    p.firstFrameWatchdogTimer = setTimeout(() => {
      if (sessionId !== state.player.sessionSeq || !state.player.open) return;
      if (p.firstFrameRendered || (video.currentTime || 0) > 0.5) return;
      if (typeof navigator !== "undefined" && navigator.onLine === false) {
        p.offlineBanner = true;
        updatePlayerBufferingUi(true);
        return;
      }
      p.offlineBanner = false;
      handleFirstFrameFailover("native playback stall");
    }, 10000);

    window.addEventListener(
      "offline",
      () => {
        if (sessionId === state.player.sessionSeq && state.player.open) {
          p.offlineBanner = true;
          updatePlayerBufferingUi(true);
        }
      },
      { signal: p.playerAbort.signal }
    );
    window.addEventListener(
      "online",
      () => {
        if (sessionId === state.player.sessionSeq && state.player.open) {
          p.offlineBanner = false;
          updatePlayerBufferingUi(false);
          safePlayVideo(video);
        }
      },
      { signal: p.playerAbort.signal }
    );

    video.addEventListener(
      "loadedmetadata",
      () => {
        syncVideoElementResolution();
        if (resumeSec > 0) {
          try {
            video.currentTime = resumeSec;
          } catch (_) {}
        }
        safePlayVideo(video);
      },
      { once: true, signal: p.playerAbort.signal }
    );
    video.addEventListener(
      "error",
      () => {
        if (typeof navigator !== "undefined" && navigator.onLine === false) {
          p.offlineBanner = true;
          updatePlayerBufferingUi(true);
          return;
        }
        clearFirstFrameWatchdog();
        if (isCurrentlyProxied && !p.proxyFailedDirectFallback && directCandidateUrl && !directCandidateUrl.startsWith("/api/stream")) {
          p.useProxy = false;
          p.proxyFailedDirectFallback = true;
          showToast("Proxy unavailable — trying direct stream...");
          mountActiveStreamSource();
        } else if (
          !nativeMode &&
          !isCurrentlyProxied &&
          !p.useProxy &&
          !p.proxyFailedDirectFallback &&
          effectiveProxyUrl &&
          effectiveProxyUrl !== rawOrProxiedUrl
        ) {
          p.useProxy = true;
          showToast("Routing protected media via Web stream proxy...");
          mountActiveStreamSource();
        } else if (p.activeSourceIndex + 1 < p.sources.length) {
          p.failedMirrorLogs = Array.isArray(p.failedMirrorLogs) ? p.failedMirrorLogs : [];
          p.failedMirrorLogs.push(`${srcObj.label || "Mirror"} (media load error)`);
          p.useProxy = false;
          p.proxyFailedDirectFallback = false;
          p.activeSourceIndex += 1;
          updateFailoverTelemetryPill("switching");
          mountActiveStreamSource();
        } else {
          updatePlayerBufferingUi(false);
          const failedHostLabel = srcObj.label || "Upstream mirror";
          p.failedMirrorLogs = Array.isArray(p.failedMirrorLogs) ? p.failedMirrorLogs : [];
          p.failedMirrorLogs.push(`${failedHostLabel} (media load error)`);
          p.error = `All stream mirrors failed: ${p.failedMirrorLogs.slice(-3).join(" · ")}.`;
          showToast(`Playback failed on ${failedHostLabel}`);
          updatePlayerHudInPlace();
        }
      },
      { once: true, signal: p.playerAbort.signal }
    );
  }

  video.onresize = () => {
    syncVideoElementResolution();
  };
  video.onwaiting = () => {
    updatePlayerBufferingUi(true);
    recordPlaybackStall("video waiting");
  };
  video.onstalled = () => {
    if (!video.paused) {
      updatePlayerBufferingUi(true);
      recordPlaybackStall("video stalled");
    }
  };
  video.oncanplay = () => {
    syncVideoElementResolution();
    clearActiveStallWatch();
    if (!p.offlineBanner) updatePlayerBufferingUi(false);
  };
  video.onplaying = () => {
    p.firstFrameRendered = true;
    p.offlineBanner = false;
    p.liveHealthNotice = "";
    p.singleVariantMirrorPrompt = false;
    clearFirstFrameWatchdog();
    clearActiveStallWatch();
    scheduleAutoLevelCapLift();
    syncVideoElementResolution();
    updatePlayerBufferingUi(false);
    p.didTokenRefresh = false;
    clearPauseIdleTimer();
    acquirePlayerWakeLock();
    try {
      video.playbackRate = p.playbackRate || 1;
    } catch (_) {}
    if (p.failoverState === "switching") {
      updateFailoverTelemetryPill("locked");
    }
  };
  video.onplay = () => {
    // Pause-resume token recovery when paused > 120s on VOD streams
    if (!p.isLive && p.pausedAt && Date.now() - p.pausedAt > 120000) {
      const resumePos = video.currentTime || p.currentTime || 0;
      p.pausedAt = null;
      destroyActiveVideo(false);
      recoverExpiredVodStream(resumePos);
      return;
    }
    p.pausedAt = null;
    p.isPlaying = true;
    clearPauseIdleTimer();
    acquirePlayerWakeLock();
    try {
      video.playbackRate = p.playbackRate || 1;
    } catch (_) {}
    updatePlayPauseIcon();
  };
  video.onpause = () => {
    p.isPlaying = false;
    p.pausedAt = Date.now();
    updatePlayerBufferingUi(false);
    updatePlayPauseIcon();
    resetPauseIdleTimer();
    if (!p.isLive && p.duration > 30 && video.currentTime > 3) {
      saveWatchProgress(p.episode, video.currentTime, p.duration, true);
    }
  };
  video.onprogress = () => {
    updateSeekDom();
  };
  video.onended = () => {
    updatePlayerBufferingUi(false);
    if (!p.isLive && p.duration > 30) {
      saveWatchProgress(p.episode, p.duration, p.duration, true);
      if (p.sleepTimerMode === "end") {
        p.sleepTimerMode = "off";
        p.sleepTimerEndsAt = null;
        showToast("Sleep timer finished — playback paused");
        updatePlayerHudInPlace();
        return;
      }
      const nextEp = p.upNext?.episode || findNextSequentialEpisode(p.episode);
      if (nextEp) {
        p.upNext.dismissed = false;
        triggerUpNextCountdown(nextEp);
      }
    }
  };
  video.ontimeupdate = () => {
    const cur = video.currentTime || 0;
    const dur = video.duration;
    if (cur > 0.5 && !p.firstFrameRendered) {
      p.firstFrameRendered = true;
      clearFirstFrameWatchdog();
      syncVideoElementResolution();
    }
    p.currentTime = cur;
    if (Number.isFinite(dur) && dur > 0) {
      p.duration = dur;

      // Silent Background Pre-Fetch for Up Next during final 2 minutes (120s)
      if (!p.isLive && dur > 120 && dur - cur <= 120) {
        const nextEp = p.upNext?.episode || findNextSequentialEpisode(p.episode);
        const nextUrl = nextEp?.episodePageUrl || nextEp?.url || "";
        if (nextUrl && p.upNextPrefetchedUrl !== nextUrl) {
          p.upNextPrefetchedUrl = nextUrl;
          resolveStreamWithCache(nextUrl, nextEp.title || nextEp.showName || "").catch(() => {});
        }
      }

      // Trigger Animated Character "Up Next" card in final 30 seconds (unless Sleep Timer is End of Episode)
      if (
        state.autoNextEnabled &&
        p.sleepTimerMode !== "end" &&
        !p.isLive &&
        dur > 60 &&
        dur - cur <= 30 &&
        !p.upNext?.visible &&
        !p.upNext?.dismissed
      ) {
        const nextEp = p.upNext?.episode || findNextSequentialEpisode(p.episode);
        if (nextEp) triggerUpNextCountdown(nextEp);
      }
    }
    const sec = Math.floor(cur);
    if (sec !== p.lastRenderedSec) {
      p.lastRenderedSec = sec;
      updateSeekDom();
    }
  };

  // Save exact timestamp locally + Upstash Redis/KV every 10 seconds during playback
  p.progressInterval = setInterval(() => {
    if (!video.paused && !p.isLive && p.duration > 30) {
      saveWatchProgress(p.episode, video.currentTime, p.duration, true);
    }
  }, 10000);
}

function applyHlsQualityPreference(hls, quality) {
  if (!hls || !Array.isArray(hls.levels) || hls.levels.length === 0) return;

  // True Adaptive Bitrate (ABR) when user selects Auto
  if (quality === "Auto") {
    hls.currentLevel = -1;
    hls.nextLevel = -1;
    return;
  }

  // Find the highest resolution / bitrate variant as baseline
  let highestIdx = hls.levels.length - 1;
  let highestScore = -1;
  hls.levels.forEach((lvl, idx) => {
    const score = (lvl.height || 0) * 1000000 + (lvl.bitrate || 0);
    if (score > highestScore) {
      highestScore = score;
      highestIdx = idx;
    }
  });

  const parsedTarget = parseInt(String(quality || ""), 10);
  if (!Number.isFinite(parsedTarget) || parsedTarget <= 0 || quality === "1080p") {
    hls.startLevel = highestIdx;
    hls.currentLevel = highestIdx;
    hls.nextLevel = highestIdx;
    return;
  }

  let bestIdx = highestIdx;
  let bestDiff = Infinity;
  hls.levels.forEach((lvl, idx) => {
    const h = lvl.height || 720;
    const diff = Math.abs(h - parsedTarget);
    if (diff < bestDiff) {
      bestDiff = diff;
      bestIdx = idx;
    }
  });
  if (bestIdx >= 0) {
    hls.startLevel = bestIdx;
    hls.currentLevel = bestIdx;
    hls.nextLevel = bestIdx;
  }
}

function updatePlayPauseIcon() {
  const btn = document.getElementById("rasagulla-play-pause-btn");
  if (btn) {
    btn.innerHTML = state.player.isPlaying ? ICONS.pause : ICONS.play;
  }
}

function updateSeekDom() {
  const slider = document.getElementById("rasagulla-seek-slider");
  const curBadge = document.getElementById("rasagulla-time-current");
  const durBadge = document.getElementById("rasagulla-time-badge");
  const playedBar = document.getElementById("rasagulla-seek-played");
  const bufferedBar = document.getElementById("rasagulla-seek-buffered");
  const video = document.getElementById("rasagulla-video-el");
  const dur = Math.max(0, state.player.duration || 0);
  const cur = Math.max(0, state.player.currentTime || 0);
  if (slider) {
    slider.max = String(Math.max(1, Math.floor(dur || 100)));
    if (document.activeElement !== slider) {
      slider.value = String(Math.floor(cur));
    }
  }
  if (playedBar) {
    const pct = dur > 0 ? Math.min(100, (cur / dur) * 100) : 0;
    playedBar.style.width = `${pct.toFixed(2)}%`;
  }
  if (bufferedBar && video && dur > 0 && video.buffered && video.buffered.length > 0) {
    try {
      const bufEnd = video.buffered.end(video.buffered.length - 1);
      const bufPct = Math.min(100, Math.max(0, (bufEnd / dur) * 100));
      bufferedBar.style.width = `${bufPct.toFixed(2)}%`;
    } catch (_) {}
  }
  if (curBadge) {
    curBadge.textContent = formatTime(cur);
  }
  if (durBadge) {
    durBadge.textContent = formatTime(dur);
  }
}

// Auto-hide player chrome after 5 seconds of inactivity during active playback
function scheduleHudAutoHide() {
  clearTimeout(state.player.hudTimer);
  if (state.player.isPauseDimmed) {
    setPauseDimOverlayVisible(false);
  }
  if (!state.player.isPlaying) {
    resetPauseIdleTimer();
  }
  state.player.hudVisible = true;
  const hud = document.getElementById("rasagulla-player-hud");
  if (hud) hud.classList.remove("hud-hidden");

  state.player.hudTimer = setTimeout(() => {
    if (state.player.open && state.player.isPlaying && !state.player.loadingStream) {
      state.player.hudVisible = false;
      const h = document.getElementById("rasagulla-player-hud");
      if (h) h.classList.add("hud-hidden");
    }
  }, 5000);
}

let lastMouseRevealTs = 0;
window.__onPlayerPointerActivity = function () {
  const now = Date.now();
  if (now - lastMouseRevealTs < 250) return;
  lastMouseRevealTs = now;
  if (state.player.open) scheduleHudAutoHide();
};

// ============================================================================
// GLOBAL WINDOW ACTIONS (INVOKED BY UI & REMOTE KEYS)
// ============================================================================

window.__prefetchEl = function (el) {
  if (STREAM_INFLIGHT.size >= 2) return;
  scheduleStreamPrefetchForEl(el);
};

function pushWebRouteHistory(tab, showName = null, replace = false) {
  if (!isWebPlatformRuntime()) return;
  try {
    const hash =
      tab === "shows" && showName
        ? `#shows/${encodeURIComponent(showName)}`
        : tab === "home"
        ? "#home"
        : `#${encodeURIComponent(tab)}`;
    const nextState = { rasagullaNav: true, tab, show: showName || null };
    if (replace) {
      window.history.replaceState(nextState, "", hash);
    } else if (window.location.hash !== hash) {
      window.history.pushState(nextState, "", hash);
    }
  } catch (_) {}
}

window.__switchTab = function (tabId, skipHistory = false) {
  state.activeTab = tabId;
  state.shelfOpenForShow = null;
  if (!skipHistory) {
    pushWebRouteHistory(tabId, tabId === "shows" ? state.selectedShow : null);
  }
  renderApp();
  const stageEl = document.querySelector(".main-stage");
  if (stageEl) stageEl.scrollTo({ top: 0, behavior: "smooth" });
  window.scrollTo({ top: 0, behavior: "smooth" });
  setTimeout(() => {
    const firstMain =
      document.querySelector(".main-stage .content-container [data-focusable]") ||
      document.querySelector('[data-focus-id="hero-primary-btn"]');
    if (firstMain) applyTvFocus(firstMain, false);
  }, 30);
};

function triggerMicroHaptic(durationMs = 10) {
  try {
    if (typeof navigator !== "undefined" && typeof navigator.vibrate === "function") {
      navigator.vibrate(durationMs);
    }
  } catch (_) {}
}

window.__selectHeroChar = function (index, triggerAction = false) {
  const nextIdx = (index + HERO_CHARACTERS.length) % HERO_CHARACTERS.length;
  if (nextIdx !== state.heroIndex) triggerMicroHaptic(10);
  state.heroIndex = nextIdx;
  const char = HERO_CHARACTERS[state.heroIndex];
  if (char && char.targetShow && SHOW_METADATA[char.targetShow]) {
    state.selectedShow = char.targetShow;
  }
  if (document.getElementById("hero-hud-header")) {
    updateHeroStageInPlace();
    const btn = document.querySelector('[data-focus-id="hero-primary-btn"]');
    if (btn) applyTvFocus(btn, false);
  } else {
    renderApp();
  }
  if (triggerAction) {
    window.__playHeroFeatured();
  }
};

window.__onEnsembleCharActivate = function (index) {
  const nextIdx = (index + HERO_CHARACTERS.length) % HERO_CHARACTERS.length;
  state.heroIndex = nextIdx;
  const char = HERO_CHARACTERS[nextIdx];
  if (!char) return;
  if (char.targetShow && SHOW_METADATA[char.targetShow]) {
    state.selectedShow = char.targetShow;
  }
  state.homeReturnFocusId = `ensemble-char-${nextIdx}`;
  if (char.targetTab === "movies") {
    window.__switchTab("movies");
    return;
  }
  if (char.isCustomLibraryNode) {
    window.__switchTab("mylist");
    return;
  }
  if (char.targetShow && SHOW_METADATA[char.targetShow]) {
    window.__openShowHub(char.targetShow, `ensemble-char-${nextIdx}`);
    return;
  }
  window.__activateHeroChar();
};

window.__cycleHero = function (delta) {
  const curPos = ENSEMBLE_VISUAL_LR_ORDER.indexOf(state.heroIndex);
  const nextPos =
    ((curPos >= 0 ? curPos : 4) + (delta >= 0 ? 1 : -1) + ENSEMBLE_VISUAL_LR_ORDER.length) %
    ENSEMBLE_VISUAL_LR_ORDER.length;
  const nextCharIdx = ENSEMBLE_VISUAL_LR_ORDER[nextPos];
  window.__selectHeroChar(nextCharIdx, false);
  const el = document.querySelector(`[data-focus-id="ensemble-char-${nextCharIdx}"]`);
  if (el && (isNativePlatformRuntime() || state.webInputMode === "dpad")) {
    applyTvFocus(el, false);
  }
};

window.__moveHero2D = function (dx, _dy) {
  if (dx !== 0) {
    window.__cycleHero(dx);
    return true;
  }
  return false;
};

window.__playHeroFeatured = function () {
  const char = HERO_CHARACTERS[state.heroIndex];
  if (!char) return;
  if (char.targetTab === "movies") {
    window.__switchTab("movies");
    return;
  }
  if (char.targetTab === "shows") {
    window.__switchTab("shows");
    return;
  }
  const showEps = state.episodes.filter((e) => e.showName === char.targetShow);
  const firstVodOrLive = showEps.find((e) => !e.isLiveStream) || showEps[0];
  if (firstVodOrLive) {
    startPlayback(firstVodOrLive, "hero-primary-btn");
  } else {
    window.__activateHeroChar();
  }
};

window.__activateHeroChar = function () {
  const char = HERO_CHARACTERS[state.heroIndex];
  if (!char) return;
  if (char.targetTab === "movies") {
    window.__switchTab("movies");
    return;
  }
  if (char.targetTab === "shows") {
    window.__switchTab("shows");
    return;
  }
  state.selectedShow = char.targetShow;
  state.shelfOpenForShow = char.targetShow;
  pushModalHistoryState("shelf");
  renderApp();
  setTimeout(() => {
    const firstEp = document.querySelector('[data-focus-id="shelf-ep-0"]');
    if (firstEp) applyTvFocus(firstEp, false);
  }, 40);
};

window.__closeShelfModal = function (fromPopstate = false) {
  state.shelfOpenForShow = null;
  if (!fromPopstate) popModalHistoryIfNeeded();
  renderApp();
  const heroBtn = document.querySelector('[data-focus-id="hero-primary-btn"]');
  if (heroBtn) applyTvFocus(heroBtn, false);
};

function getSeasonUrlsForProvider(sObj, provider = state.selectedTvSource || "tamildhool") {
  if (!sObj) return { primary: "", mirrors: [] };
  const map = sObj.sourceUrls || {};
  const tdUrl = map.tamildhool || sObj.categoryUrl || "";
  const tsUrl = map.tamilsiragu || "";
  const bkUrl = map.backup || (Array.isArray(sObj.mirrorUrls) ? sObj.mirrorUrls[0] : "") || "";
  if (provider === "tamilsiragu") {
    return {
      primary: tsUrl || tdUrl,
      mirrors: [tdUrl, bkUrl, ...(sObj.mirrorUrls || [])].filter((u) => u && u !== (tsUrl || tdUrl)),
    };
  }
  if (provider === "backup") {
    return {
      primary: bkUrl || tsUrl || tdUrl,
      mirrors: [tsUrl, tdUrl, ...(sObj.mirrorUrls || [])].filter((u) => u && u !== (bkUrl || tsUrl || tdUrl)),
    };
  }
  // Primary: TamilDhool -> auto-fallback to TamilSiragu -> Backup
  return {
    primary: tdUrl,
    mirrors: [tsUrl, bkUrl, ...(sObj.mirrorUrls || [])].filter((u) => u && u !== tdUrl),
  };
}

async function fetchSeasonWithMirrors(sObj, signal, explicitProvider = null) {
  if (!sObj || !sObj.categoryUrl) return { episodes: [], pagination: null };
  const provider = explicitProvider || state.selectedTvSource || "tamildhool";
  const { primary, mirrors } = getSeasonUrlsForProvider(sObj, provider);
  if (!primary) return { episodes: [], pagination: null };

  if (isNativePlatformRuntime() && window.RasagullaExtractor?.scrapeShowEpisodesPage) {
    const urlsToTry = [primary, ...mirrors];
    let singleFallback = null;
    for (const u of urlsToTry) {
      if (signal?.aborted) return { episodes: [], pagination: null, aborted: true };
      const scraped = await window.RasagullaExtractor.scrapeShowEpisodesPage(u, state.selectedShow || "");
      const eps = Array.isArray(scraped?.episodes) ? scraped.episodes : [];
      if (eps.length >= 2) {
        return { episodes: eps, pagination: scraped.pagination || null };
      }
      if (eps.length === 1 && !singleFallback) {
        singleFallback = { episodes: eps, pagination: scraped.pagination || null };
      }
    }
    return singleFallback || { episodes: [], pagination: null };
  }
  const params = new URLSearchParams({ url: primary });
  if (mirrors.length > 0) {
    params.set("mirrors", mirrors.join("|"));
  }
  const res = await fetch(`/api/catalog?${params.toString()}`, signal ? { signal } : undefined);
  const data = await res.json();
  return {
    episodes: Array.isArray(data.episodes) ? data.episodes : [],
    pagination: data.pagination || null,
  };
}

window.__selectTvSource = async function (providerId) {
  const valid = ["tamildhool", "tamilsiragu", "backup"].includes(providerId) ? providerId : "tamildhool";
  state.selectedTvSource = valid;
  saveJsonStorage("rasagulla_tv_source_v1", valid);
  const label = valid === "tamildhool" ? "TamilDhool (Primary)" : valid === "tamilsiragu" ? "TamilSiragu" : "Backup";
  showToast(`Source switched to ${label}`);
  const currentMeta = SHOW_METADATA[state.selectedShow];
  const activeSeasonId = state.selectedSeason || currentMeta?.seasons?.[0]?.id;
  if (activeSeasonId && state.activeTab === "shows") {
    state.seasonEpisodes = null;
    state.seasonEpisodesKey = null;
    await window.__selectSeason(activeSeasonId);
  } else {
    renderApp();
  }
};

function renderStreamStatsOverlayMarkup() {
  if (!state.showStreamStats || !state.player?.open) return "";
  const p = state.player;
  const activeSrc = p.sources[p.activeSourceIndex];
  const sourceLabel = activeSrc?.label || "Resolving...";
  const resLabel = p.activeStreamHeight > 0 ? `${p.activeStreamHeight}p` : activeSrc?.quality || "Auto";
  const bufSec = Number(p.bufferHealthSec || 0);
  const bufClass = bufSec >= 8 ? "good" : bufSec >= 3 ? "" : "warn";
  const modeLabel = p.transportMode || (isNativePlatformRuntime() ? "Direct Native CDN" : "Direct CDN");
  return `
    <div class="player-stream-stats-overlay" role="status" aria-label="Stream diagnostics">
      <div class="player-stream-stats-row">
        <span class="player-stream-stats-label">Source</span>
        <span class="player-stream-stats-val">${escapeHtml(sourceLabel)}</span>
      </div>
      <div class="player-stream-stats-row">
        <span class="player-stream-stats-label">Resolution</span>
        <span class="player-stream-stats-val">${escapeHtml(resLabel)}</span>
      </div>
      <div class="player-stream-stats-row">
        <span class="player-stream-stats-label">Buffer Health</span>
        <span class="player-stream-stats-val ${bufClass}">${bufSec.toFixed(1)}s</span>
      </div>
      <div class="player-stream-stats-row">
        <span class="player-stream-stats-label">Mode</span>
        <span class="player-stream-stats-val">${escapeHtml(modeLabel)}</span>
      </div>
    </div>
  `;
}

function updateStreamStatsOverlayInPlace() {
  const slot = document.getElementById("rasagulla-stream-stats-slot");
  if (slot) {
    slot.innerHTML = renderStreamStatsOverlayMarkup();
  }
}

window.__switchPlayerTvSource = async function (providerId, { silentAuto = false } = {}) {
  const p = state.player;
  if (!p?.open || !p.episode) return;
  const valid = ["tamildhool", "tamilsiragu", "backup"].includes(providerId) ? providerId : "tamildhool";
  const showName = p.episode.showName || state.selectedShow;
  const meta = SHOW_METADATA[showName];
  if (!meta) {
    showToast("Multi-source switching is available for built-in TV shows");
    return;
  }
  const videoEl = document.getElementById("rasagulla-video-el");
  const preservedSec =
    !p.isLive && videoEl && Number.isFinite(videoEl.currentTime) && videoEl.currentTime > 2
      ? videoEl.currentTime
      : p.currentTime > 2
      ? p.currentTime
      : 0;

  p.activeTvSource = valid;
  state.selectedTvSource = valid;
  saveJsonStorage("rasagulla_tv_source_v1", valid);
  const label = valid === "tamildhool" ? "TamilDhool" : valid === "tamilsiragu" ? "TamilSiragu" : "Backup";
  if (!silentAuto) showToast(`Switching stream to ${label}...`);
  p.loadingStream = true;
  p.error = null;
  updatePlayerHudInPlace();

  try {
    const seasonObj =
      meta.seasons?.find((s) => s.id === state.selectedSeason) || meta.seasons?.[0];
    const fetched = await fetchSeasonWithMirrors(seasonObj, undefined, valid);
    const candidates = (fetched.episodes || []).filter((e) => !e.isLiveStream);
    if (candidates.length === 0) {
      throw new Error(`No episodes found on ${label}`);
    }
    // Match current episode by date (DD-MM-YYYY), Day number, or Episode number, falling back to latest episode
    const curHay = `${p.episode.title || ""} ${p.episode.date || ""} ${p.episode.url || ""}`;
    const curDate = (curHay.match(/(\d{2}-\d{2}-\d{4})/) || [])[1] || "";
    const curDay = (curHay.match(/(?:day|ep|episode)\s*[-_]?(\d+)/i) || [])[1] || "";
    const matchedEp =
      (curDate && candidates.find((c) => `${c.title} ${c.date} ${c.url}`.includes(curDate))) ||
      (curDay &&
        candidates.find((c) =>
          new RegExp(`(?:day|ep|episode)\\s*[-_]?0*${curDay}\\b`, "i").test(`${c.title} ${c.date} ${c.url}`)
        )) ||
      candidates[0];

    const targetUrl = matchedEp.episodePageUrl || matchedEp.url;
    const resolved = await resolveStreamWithCache(targetUrl, matchedEp.title || showName);
    if (!Array.isArray(resolved) || resolved.length === 0) {
      throw new Error(`Could not resolve stream from ${label}`);
    }
    p.episode = { ...p.episode, ...matchedEp, id: p.episode.id };
    p.sources = resolved;
    p.activeSourceIndex = 0;
    p.useProxy = false;
    p.useFullProxy = false;
    p.proxyFailedDirectFallback = false;
    p.pendingSeekSec = preservedSec;
    p.loadingStream = false;
    p.error = null;
    mountActiveStreamSource();
  } catch (err) {
    p.loadingStream = false;
    showToast(`${label} unavailable — keeping current stream`);
    updatePlayerHudInPlace();
  }
};

function beginNewSeasonRequest() {
  if (state.seasonAbortController) {
    try {
      state.seasonAbortController.abort();
    } catch (_) {}
  }
  state.seasonFetchSeq = (state.seasonFetchSeq || 0) + 1;
  const controller = typeof AbortController !== "undefined" ? new AbortController() : null;
  state.seasonAbortController = controller;
  return { reqSeq: state.seasonFetchSeq, signal: controller ? controller.signal : undefined };
}

// Smart Auto-Season Selection: silently probe unified seasons & land on the first season with actual episodes
async function autoSelectFirstPopulatedSeason(showName) {
  const currentMeta = SHOW_METADATA[showName];
  const seasons = currentMeta?.seasons || [];
  if (seasons.length === 0) return;

  const { reqSeq, signal } = beginNewSeasonRequest();
  state.loadingSeason = true;
  state.seasonPagination = null;
  renderApp();

  try {
    for (const sObj of seasons) {
      if (reqSeq !== state.seasonFetchSeq || state.selectedShow !== showName || signal?.aborted) return;
      try {
        const result = await fetchSeasonWithMirrors(sObj, signal);
        if (reqSeq !== state.seasonFetchSeq || state.selectedShow !== showName || signal?.aborted) return;
        if (result.episodes.length > 0) {
          state.selectedSeason = sObj.id;
          state.seasonEpisodes = result.episodes;
          state.seasonEpisodesKey = `${showName}:${sObj.id}`;
          state.seasonPagination = result.pagination;
          delete state.emptySeasonIds[`${showName}:${sObj.id}`];
          const existingIds = new Set(state.episodes.map((e) => e.id));
          result.episodes.forEach((ep) => {
            if (!existingIds.has(ep.id)) {
              existingIds.add(ep.id);
              state.episodes.push(ep);
            }
          });
          return;
        } else {
          state.emptySeasonIds[`${showName}:${sObj.id}`] = true;
        }
      } catch (err) {
        if (err?.name === "AbortError") return;
      }
    }
  } finally {
    if (reqSeq === state.seasonFetchSeq) {
      state.loadingSeason = false;
      renderApp();
    }
  }
}

window.__openShowHub = function (showName, originFocusId = null, skipHistory = false) {
  if (originFocusId) {
    state.homeReturnFocusId = originFocusId;
  } else if (state.activeTab === "home") {
    const currentId =
      document.querySelector(".tv-focused")?.getAttribute("data-focus-id") ||
      document.activeElement?.getAttribute?.("data-focus-id") ||
      state.lastMainStageFocusId;
    if (currentId) state.homeReturnFocusId = currentId;
  }
  state.selectedShow = showName;
  state.selectedSeason = null;
  state.seasonEpisodes = null;
  state.seasonEpisodesKey = null;
  state.shelfOpenForShow = null;
  state.activeTab = "shows";
  if (!skipHistory) {
    pushWebRouteHistory("shows", showName);
  }
  renderApp();
  const stageEl = document.querySelector(".main-stage");
  if (stageEl) stageEl.scrollTo({ top: 0, behavior: "smooth" });
  window.scrollTo({ top: 0, behavior: "smooth" });
  autoSelectFirstPopulatedSeason(showName);
  setTimeout(() => {
    const playBtn =
      document.querySelector('[data-focus-id="detail-play-latest"]') ||
      document.querySelector('[data-focus-id="hub-ep-0"]');
    if (playBtn) applyTvFocus(playBtn, false);
  }, 40);
};

window.__returnFromShowDetail = function (skipHistory = false) {
  const returnId = state.homeReturnFocusId || `ensemble-char-${state.heroIndex}`;
  state.activeTab = "home";
  state.shelfOpenForShow = null;
  if (!skipHistory) {
    pushWebRouteHistory("home", null);
  }
  renderApp();
  setTimeout(() => {
    const target =
      document.querySelector(`[data-focus-id="${CSS.escape(returnId)}"]`) ||
      document.querySelector(`[data-focus-id="ensemble-char-${state.heroIndex}"]`) ||
      document.querySelector('[data-focus-id="hero-primary-btn"]');
    if (target) applyTvFocus(target, true);
  }, 40);
};

window.__playShowDetailPrimary = function () {
  const currentMeta = SHOW_METADATA[state.selectedShow];
  const configuredSeasons = Array.isArray(currentMeta?.seasons) ? currentMeta.seasons : [];
  const activeSeasonObj =
    configuredSeasons.find((s) => s.id === state.selectedSeason) || configuredSeasons[0] || null;
  const filteredEps =
    state.seasonEpisodes && state.seasonEpisodesKey === `${state.selectedShow}:${activeSeasonObj?.id}`
      ? state.seasonEpisodes
      : state.episodes.filter((e) => e.showName === state.selectedShow);
  const resumeEntry = filteredEps
    .map((e) => ({ ep: e, hist: state.watchHistory[e.id] }))
    .filter((x) => x.hist && x.hist.progressRatio > 0.03 && x.hist.progressRatio < 0.96)
    .sort((a, b) => (b.hist.updatedAt || 0) - (a.hist.updatedAt || 0))[0];
  const targetEp = resumeEntry ? resumeEntry.ep : filteredEps.find((e) => !e.isLiveStream) || filteredEps[0];
  if (targetEp) {
    startPlayback(targetEp, "detail-play-latest");
  } else {
    showToast("Syncing latest episodes for this show...");
    autoSelectFirstPopulatedSeason(state.selectedShow);
  }
};

window.__toggleShowDetailWatchlist = function () {
  const filteredEps =
    state.seasonEpisodes && state.seasonEpisodesKey?.startsWith(`${state.selectedShow}:`)
      ? state.seasonEpisodes
      : state.episodes.filter((e) => e.showName === state.selectedShow);
  const sampleEp = filteredEps[0] || {
    id: `show_${state.selectedShow.toLowerCase().replace(/[^a-z0-9]+/g, "_")}`,
    title: state.selectedShow,
    showName: state.selectedShow,
    thumbnailUrl: resolveEpisodeCoverFallback(state.selectedShow),
    episodePageUrl: SHOW_METADATA[state.selectedShow]?.seasons?.[0]?.categoryUrl || "",
  };
  toggleMyList(sampleEp);
  renderApp();
};

window.__refreshCurrentShowDetail = function () {
  showToast(`Refreshing ${state.selectedShow}...`);
  autoSelectFirstPopulatedSeason(state.selectedShow);
};

window.__selectShowPill = function (showName) {
  state.selectedShow = showName;
  state.selectedSeason = null;
  state.seasonEpisodes = null;
  state.seasonEpisodesKey = null;
  const charIdx = HERO_CHARACTERS.findIndex((c) => c.targetShow === showName);
  if (charIdx >= 0) {
    state.heroIndex = charIdx;
  }
  if (state.activeTab === "home" && document.getElementById("hero-hud-header")) {
    updateHeroStageInPlace();
    const activePill = document.querySelector(`.show-pill-btn[data-show-key="${CSS.escape(showName)}"]`);
    if (activePill) applyTvFocus(activePill, false);
  } else {
    renderApp();
    if (state.activeTab === "shows") {
      autoSelectFirstPopulatedSeason(showName);
    }
  }
};

window.__selectSeason = async function (seasonId) {
  const targetShow = state.selectedShow;
  state.selectedSeason = String(seasonId);
  const currentMeta = SHOW_METADATA[targetShow];
  const sObj = currentMeta?.seasons?.find((s) => s.id === state.selectedSeason);
  if (!sObj || !sObj.categoryUrl) {
    renderApp();
    return;
  }
  const { reqSeq, signal } = beginNewSeasonRequest();
  state.loadingSeason = true;
  state.seasonPagination = null;
  renderApp();
  try {
    const result = await fetchSeasonWithMirrors(sObj, signal);
    if (reqSeq !== state.seasonFetchSeq || state.selectedShow !== targetShow || signal?.aborted) return;
    if (result.episodes.length > 0) {
      state.seasonEpisodes = result.episodes;
      state.seasonEpisodesKey = `${targetShow}:${sObj.id}`;
      state.seasonPagination = result.pagination;
      delete state.emptySeasonIds[`${targetShow}:${sObj.id}`];
      const existingIds = new Set(state.episodes.map((e) => e.id));
      result.episodes.forEach((ep) => {
        if (!existingIds.has(ep.id)) {
          existingIds.add(ep.id);
          state.episodes.push(ep);
        }
      });
    } else {
      state.emptySeasonIds[`${targetShow}:${sObj.id}`] = true;
      showToast("No episodes on this season — switching to active season");
      await autoSelectFirstPopulatedSeason(targetShow);
      return;
    }
  } catch (err) {
    if (err?.name === "AbortError") return;
    console.warn("Season fetch fallback:", err);
  } finally {
    if (reqSeq === state.seasonFetchSeq) {
      state.loadingSeason = false;
      renderApp();
      const pill = document.querySelector(`[data-focus-id="season-pill-${CSS.escape(String(state.selectedSeason || seasonId))}"]`);
      if (pill) applyTvFocus(pill, false);
    }
  }
};

window.__loadOlderSeasonEpisodes = async function () {
  const nextUrl = state.seasonPagination?.nextPageUrl;
  if (!nextUrl || state.loadingOlderSeason) return;
  state.loadingOlderSeason = true;
  renderApp();
  try {
    let data = { episodes: [], pagination: null };
    if (isNativePlatformRuntime() && window.RasagullaExtractor?.scrapeShowEpisodesPage) {
      data = await window.RasagullaExtractor.scrapeShowEpisodesPage(nextUrl, state.selectedShow || "");
    } else {
      const res = await fetch(`/api/catalog?url=${encodeURIComponent(nextUrl)}`);
      data = await res.json();
    }
    const newEps = Array.isArray(data.episodes) ? data.episodes : [];
    const targetList = Array.isArray(state.seasonEpisodes) ? state.seasonEpisodes : [];
    const seen = new Set(targetList.map((e) => e.id));
    newEps.forEach((ep) => {
      if (!seen.has(ep.id)) {
        seen.add(ep.id);
        targetList.push(ep);
        state.episodes.push(ep);
      }
    });
    state.seasonEpisodes = targetList;
    state.seasonPagination = data.pagination || null;
  } catch (_) {
    showToast("Could not load older episodes");
  } finally {
    state.loadingOlderSeason = false;
    renderApp();
  }
};

window.__openSearch = function () {
  state.searchModalOpen = true;
  pushModalHistoryState("search");
  renderApp();
  setTimeout(() => {
    const input = document.getElementById("rasagulla-search-input");
    if (input) input.focus();
  }, 40);
};

window.__closeSearch = function (fromPopstate = false) {
  state.searchModalOpen = false;
  if (!fromPopstate) popModalHistoryIfNeeded();
  renderApp();
};

let searchDebounceTimer = null;

window.__updateSearchQuery = function (val) {
  state.searchQuery = val;
  const clearBtn = document.getElementById("rasagulla-search-clear-btn");
  if (clearBtn) {
    clearBtn.classList.toggle("visible", Boolean(val && val.length > 0));
  }
  clearTimeout(searchDebounceTimer);
  searchDebounceTimer = setTimeout(() => {
    const resultsEl = document.getElementById("rasagulla-search-results");
    if (resultsEl) {
      resultsEl.innerHTML = renderSearchResultsMarkup();
    } else if (state.searchModalOpen) {
      renderApp();
    }
  }, 150);
};

window.__clearSearchQuery = function () {
  clearTimeout(searchDebounceTimer);
  state.searchQuery = "";
  const input = document.getElementById("rasagulla-search-input");
  if (input) {
    input.value = "";
    input.focus();
  }
  const clearBtn = document.getElementById("rasagulla-search-clear-btn");
  if (clearBtn) clearBtn.classList.remove("visible");
  const resultsEl = document.getElementById("rasagulla-search-results");
  if (resultsEl) {
    resultsEl.innerHTML = renderSearchResultsMarkup();
  }
};

window.__refreshFeeds = function () {
  showToast("Refreshing live shows & movie feeds...");
  fetchLiveCatalog(false, true);
};

window.__playLive24x7 = function () {
  const liveEp = state.episodes.find((e) => e.isLiveStream) || INITIAL_EPISODES[0];
  startPlayback(liveEp, "top-live-btn");
};

window.__playEpisodeById = function (epId, focusId) {
  state.shelfOpenForShow = null;
  const customEp = (state.customLibrary || [])
    .flatMap((s) => s.episodes || [])
    .find((e) => e.id === epId);
  const found =
    state.episodes.find((e) => e.id === epId) ||
    (state.seasonEpisodes || []).find((e) => e.id === epId) ||
    customEp ||
    state.myList.find((e) => e.id === epId) ||
    state.watchHistory[epId];
  if (found) {
    startPlayback(found, focusId);
  }
};

window.__playMovieById = function (movId, focusId) {
  const mov = state.movies.find((m) => m.id === movId);
  if (mov) {
    const pageUrl = mov.moviePageUrl || mov.url || "";
    startPlayback(
      {
        id: mov.id,
        title: mov.title,
        showName: mov.languageAndYear || "Tamil Cinema",
        date: mov.qualityBadge || "1080p HDRip",
        thumbnailUrl: mov.posterUrl,
        episodePageUrl: pageUrl,
        moviePageUrl: pageUrl,
        url: pageUrl,
        isMovie: true,
        category: "movie",
        isLiveStream: false,
      },
      focusId
    );
  }
};

window.__clearHistory = function () {
  state.watchHistory = {};
  saveJsonStorage("rasagulla_history_v3", {});
  if (!isNativePlatformRuntime()) {
    fetch("/api/progress", { method: "DELETE" }).catch(() => {});
  }
  showToast("Watch history cleared");
  renderApp();
};

window.__resumeUnfinishedItem = function (id) {
  const item = state.watchHistory[id] || getLatestUnfinishedItem();
  if (item) {
    startPlayback(item, "home-resume-pill");
  }
};

// Player Interaction & Mobile Touch Gesture Handlers
let lastStageTapTime = 0;
let playerTouchState = null;

function showPlayerGestureBadge(text) {
  const slot = document.getElementById("rasagulla-gesture-badge-slot");
  if (!slot) return;
  clearTimeout(state.player.gestureTimer);
  slot.innerHTML = `<div class="player-gesture-badge">${escapeHtml(text)}</div>`;
  state.player.gestureTimer = setTimeout(() => {
    const cur = document.getElementById("rasagulla-gesture-badge-slot");
    if (cur) cur.innerHTML = "";
  }, 900);
}

window.__onVideoTouchStart = function (event) {
  if (!event.touches || event.touches.length !== 1) return;
  const t = event.touches[0];
  const rect = event.currentTarget.getBoundingClientRect();
  const relX = (t.clientX - rect.left) / Math.max(1, rect.width);
  const video = document.getElementById("rasagulla-video-el");
  playerTouchState = {
    startX: t.clientX,
    startY: t.clientY,
    side: relX < 0.38 ? "left" : relX > 0.62 ? "right" : "center",
    startBrightness: state.player.brightness ?? 1.0,
    startVolume: video ? video.volume : 1.0,
    dragging: false,
  };
};

window.__onVideoTouchMove = function (event) {
  if (!playerTouchState || !event.touches || event.touches.length !== 1) return;
  if (playerTouchState.side === "center") return;
  const t = event.touches[0];
  const dy = playerTouchState.startY - t.clientY;
  const dx = Math.abs(t.clientX - playerTouchState.startX);
  if (!playerTouchState.dragging && Math.abs(dy) > 16 && Math.abs(dy) > dx * 1.2) {
    playerTouchState.dragging = true;
  }
  if (!playerTouchState.dragging) return;
  event.preventDefault();
  const delta = dy / 220;
  if (playerTouchState.side === "left") {
    const nextB = Math.max(0.32, Math.min(1.0, playerTouchState.startBrightness + delta));
    state.player.brightness = nextB;
    const veil = document.getElementById("rasagulla-brightness-veil");
    if (veil) veil.style.opacity = String((1 - nextB).toFixed(2));
    showPlayerGestureBadge(`Brightness ${Math.round(nextB * 100)}%`);
  } else if (playerTouchState.side === "right") {
    const video = document.getElementById("rasagulla-video-el");
    if (video) {
      const nextV = Math.max(0, Math.min(1, playerTouchState.startVolume + delta));
      video.muted = nextV === 0;
      video.volume = nextV;
      showPlayerGestureBadge(`Volume ${Math.round(nextV * 100)}%`);
    }
  }
};

window.__onVideoTouchEnd = function () {
  playerTouchState = null;
};

window.__onVideoStageTap = function (event) {
  const activeSrc = state.player.sources[state.player.activeSourceIndex];
  if (activeSrc?.type === "iframe") return;
  const now = Date.now();
  const rect = event.currentTarget.getBoundingClientRect();
  const relX = (event.clientX - rect.left) / Math.max(1, rect.width);

  if (now - lastStageTapTime < 280 && !state.player.isLive) {
    if (relX < 0.38) {
      window.__playerSeekRelative(-10);
      showPlayerGestureBadge("-10s");
      lastStageTapTime = 0;
      return;
    } else if (relX > 0.62) {
      window.__playerSeekRelative(10);
      showPlayerGestureBadge("+10s");
      lastStageTapTime = 0;
      return;
    }
  }
  lastStageTapTime = now;

  if (state.player.hudVisible) {
    state.player.hudVisible = false;
    const hud = document.getElementById("rasagulla-player-hud");
    if (hud) hud.classList.add("hud-hidden");
  } else {
    scheduleHudAutoHide();
  }
};

window.__playerTogglePlay = function () {
  scheduleHudAutoHide();
  const video = document.getElementById("rasagulla-video-el");
  if (!video) return;
  if (video.paused) {
    video.play().catch(() => {});
  } else {
    video.pause();
  }
};

window.__playerSeekRelative = function (deltaSec) {
  scheduleHudAutoHide();
  const video = document.getElementById("rasagulla-video-el");
  if (!video || state.player.isLive || !Number.isFinite(video.duration) || video.duration <= 0) return;
  const target = Math.max(0, Math.min(video.duration, (video.currentTime || 0) + deltaSec));
  video.currentTime = target;
  state.player.currentTime = target;
  updateSeekDom();
  showPlayerGestureBadge(deltaSec > 0 ? `+${deltaSec}s` : `${deltaSec}s`);
};

window.__playerScrubPreview = function (val) {
  scheduleHudAutoHide();
  const video = document.getElementById("rasagulla-video-el");
  const sec = Number(val);
  if (!video || !Number.isFinite(sec)) return;
  const dur = Number.isFinite(video.duration) && video.duration > 0 ? video.duration : state.player.duration || 0;
  const clamped = dur > 0 ? Math.max(0, Math.min(dur, sec)) : Math.max(0, sec);
  state.player.currentTime = clamped;
  state.player.pendingScrubSec = clamped;
  updateSeekDom();
  if (!state.player.scrubThrottleTimer) {
    state.player.scrubThrottleTimer = setTimeout(() => {
      state.player.scrubThrottleTimer = null;
      const v = document.getElementById("rasagulla-video-el");
      const target = state.player.pendingScrubSec;
      if (v && Number.isFinite(target) && Number.isFinite(v.duration) && v.duration > 0) {
        v.currentTime = Math.max(0, Math.min(v.duration, target));
      }
    }, 150);
  }
};

window.__playerScrubCommit = function (val) {
  scheduleHudAutoHide();
  clearTimeout(state.player.scrubThrottleTimer);
  state.player.scrubThrottleTimer = null;
  state.player.pendingScrubSec = null;
  const video = document.getElementById("rasagulla-video-el");
  const sec = Number(val);
  if (video && Number.isFinite(sec) && Number.isFinite(video.duration) && video.duration > 0) {
    const clamped = Math.max(0, Math.min(video.duration, sec));
    video.currentTime = clamped;
    state.player.currentTime = clamped;
    updateSeekDom();
  }
};

window.__playerScrub = window.__playerScrubCommit;

window.__syncLiveEdge = function () {
  scheduleHudAutoHide();
  const video = document.getElementById("rasagulla-video-el");
  if (video && Number.isFinite(video.duration) && video.duration > 2) {
    video.currentTime = Math.max(0, video.duration - 1);
    video.play().catch(() => {});
    showToast("Synced to live broadcast edge");
  }
};

window.__selectStreamMirror = function (idx) {
  scheduleHudAutoHide();
  if (idx === state.player.activeSourceIndex && !state.player.error) {
    return;
  }
  const video = document.getElementById("rasagulla-video-el");
  if (video && !state.player.isLive && Number.isFinite(video.currentTime) && video.currentTime > 3) {
    state.player.pendingSeekSec = video.currentTime;
  }
  state.player.activeSourceIndex = idx;
  state.player.useProxy = false;
  state.player.proxyFailedDirectFallback = false;
  state.player.error = null;
  mountActiveStreamSource();
};

window.__switchNextMirror = function () {
  if (state.player.sources.length === 0) return;
  const next = (state.player.activeSourceIndex + 1) % state.player.sources.length;
  window.__selectStreamMirror(next);
};

window.__dismissBufferingMirrorPrompt = function () {
  state.player.singleVariantMirrorPrompt = false;
  state.player.singleVariantMirrorPromptDismissed = true;
  updatePlayerBufferingUi(state.player.isBuffering);
};

window.__selectQuality = function (quality) {
  scheduleHudAutoHide();
  state.player.selectedQuality = quality;
  state.player.manualQualityLocked = quality !== "Auto";
  state.player.steppedDownLevelIdx = -1;
  state.preferredQuality = quality;
  saveJsonStorage("rasagulla_pref_quality_v1", quality);
  if (state.player.hlsInstance) {
    try {
      state.player.hlsInstance.autoLevelCapping = -1;
    } catch (_) {}
    applyHlsQualityPreference(state.player.hlsInstance, quality);
  }
  showToast(`Quality set to ${quality}`);
  updatePlayerHudInPlace();
};

window.__toggleProxyMode = function () {
  scheduleHudAutoHide();
  const video = document.getElementById("rasagulla-video-el");
  if (video && !state.player.isLive && Number.isFinite(video.currentTime) && video.currentTime > 1) {
    state.player.pendingSeekSec = video.currentTime;
  } else if (!state.player.isLive && Number.isFinite(state.player.currentTime) && state.player.currentTime > 1) {
    state.player.pendingSeekSec = state.player.currentTime;
  }
  state.player.useProxy = !state.player.useProxy;
  state.player.error = null;
  showToast(state.player.useProxy ? "Proxy Boost Enabled" : "Direct Stream Mode");
  mountActiveStreamSource();
};

window.__retryWithProxy = function () {
  const video = document.getElementById("rasagulla-video-el");
  if (video && !state.player.isLive && Number.isFinite(video.currentTime) && video.currentTime > 1) {
    state.player.pendingSeekSec = video.currentTime;
  } else if (!state.player.isLive && Number.isFinite(state.player.currentTime) && state.player.currentTime > 1) {
    state.player.pendingSeekSec = state.player.currentTime;
  }
  state.player.useProxy = true;
  state.player.error = null;
  mountActiveStreamSource();
};

function getSleepTimerLabel() {
  const mode = state.player.sleepTimerMode || "off";
  if (mode === "off") return "Sleep";
  if (mode === "end") return "End of Ep";
  if (state.player.sleepTimerEndsAt) {
    const remSec = Math.max(0, Math.ceil((state.player.sleepTimerEndsAt - Date.now()) / 1000));
    const mins = Math.floor(remSec / 60);
    const secs = remSec % 60;
    return `${mins}:${String(secs).padStart(2, "0")}`;
  }
  return mode;
}

window.__playerCycleSpeed = function () {
  scheduleHudAutoHide();
  const speeds = [1, 1.25, 1.5];
  const curIdx = speeds.indexOf(state.player.playbackRate || 1);
  const next = speeds[(curIdx + 1) % speeds.length];
  state.player.playbackRate = next;
  const video = document.getElementById("rasagulla-video-el");
  if (video) {
    try {
      video.playbackRate = next;
    } catch (_) {}
  }
  const lbl = document.getElementById("rasagulla-speed-label");
  if (lbl) lbl.textContent = `${next}x`;
  showPlayerGestureBadge(`Speed ${next}x`);
};

window.__playerCycleSleepTimer = function () {
  scheduleHudAutoHide();
  const order = ["off", "30m", "60m", "end"];
  const curIdx = order.indexOf(state.player.sleepTimerMode || "off");
  const next = order[(curIdx + 1) % order.length];
  state.player.sleepTimerMode = next;
  clearInterval(state.player.sleepTimerInterval);
  state.player.sleepTimerInterval = null;
  state.player.sleepTimerEndsAt = null;

  if (next === "30m" || next === "60m") {
    const durMs = next === "30m" ? 30 * 60 * 1000 : 60 * 60 * 1000;
    state.player.sleepTimerEndsAt = Date.now() + durMs;
    state.player.sleepTimerInterval = setInterval(() => {
      if (!state.player.open || !state.player.sleepTimerEndsAt) {
        clearInterval(state.player.sleepTimerInterval);
        state.player.sleepTimerInterval = null;
        return;
      }
      const rem = state.player.sleepTimerEndsAt - Date.now();
      const lbl = document.getElementById("rasagulla-sleep-label");
      if (rem <= 0) {
        clearInterval(state.player.sleepTimerInterval);
        state.player.sleepTimerInterval = null;
        state.player.sleepTimerMode = "off";
        state.player.sleepTimerEndsAt = null;
        const vid = document.getElementById("rasagulla-video-el");
        if (vid && !vid.paused) vid.pause();
        showToast("Sleep timer reached — playback paused");
        updatePlayerHudInPlace();
        return;
      }
      if (lbl) lbl.textContent = getSleepTimerLabel();
    }, 1000);
    showPlayerGestureBadge(`Sleep: ${next}`);
  } else if (next === "end") {
    showPlayerGestureBadge("Sleep: End of Episode");
  } else {
    showPlayerGestureBadge("Sleep Timer Off");
  }
  updatePlayerHudInPlace();
};

window.__playerToggleFit = function () {
  scheduleHudAutoHide();
  const order = ["fit", "fill", "zoom"];
  const curIdx = order.indexOf(state.player.aspectMode || "fit");
  const nextMode = order[(curIdx + 1) % order.length];
  state.player.aspectMode = nextMode;
  state.defaultAspectMode = nextMode;
  saveJsonStorage("rasagulla_aspect_mode_v1", nextMode);
  const stage = document.getElementById("rasagulla-video-stage");
  if (stage) {
    stage.classList.remove("fit-contain", "fit-cover", "fit-zoom");
    stage.classList.add(getAspectStageClass(nextMode));
  }
  const lbl = document.getElementById("rasagulla-aspect-label");
  const pretty = nextMode === "fill" ? "Fill" : nextMode === "zoom" ? "Zoom" : "Fit";
  if (lbl) lbl.textContent = pretty;
  showPlayerGestureBadge(`Aspect: ${pretty}`);
};

window.__playerToggleMute = function () {
  scheduleHudAutoHide();
  const video = document.getElementById("rasagulla-video-el");
  if (!video) return;
  video.muted = !video.muted;
  if (!video.muted && video.volume === 0) {
    video.volume = 1.0;
    state.player.volume = 1.0;
  }
  state.player.isMuted = video.muted;
  const muteBtn = document.getElementById("rasagulla-mute-btn");
  if (muteBtn) {
    muteBtn.innerHTML = video.muted ? ICONS.volumeMuted : ICONS.volumeOn;
  }
  const volSlider = document.getElementById("rasagulla-volume-slider");
  if (volSlider) {
    volSlider.value = video.muted ? "0" : String(video.volume);
  }
  showPlayerGestureBadge(video.muted ? "Muted" : "Unmuted");
};

window.__playerSetVolume = function (val) {
  scheduleHudAutoHide();
  const video = document.getElementById("rasagulla-video-el");
  const num = Math.max(0, Math.min(1, Number(val)));
  if (!Number.isFinite(num)) return;
  state.player.volume = num;
  state.player.isMuted = num === 0;
  if (video) {
    video.volume = num;
    video.muted = num === 0;
  }
  const muteBtn = document.getElementById("rasagulla-mute-btn");
  if (muteBtn) {
    muteBtn.innerHTML = num === 0 ? ICONS.volumeMuted : ICONS.volumeOn;
  }
};

window.__playerTogglePiP = async function () {
  scheduleHudAutoHide();
  const video = document.getElementById("rasagulla-video-el");
  if (!video || !document.pictureInPictureEnabled) return;
  try {
    if (document.pictureInPictureElement) {
      await document.exitPictureInPicture();
    } else if (typeof video.requestPictureInPicture === "function") {
      await video.requestPictureInPicture();
    }
  } catch (_) {
    showToast("Picture-in-Picture is not available for this stream yet");
  }
};

window.__playerCycleSubtitles = function () {
  scheduleHudAutoHide();
  const p = state.player;
  const hls = p.hlsInstance;
  const tracks = Array.isArray(p.subtitleTracks) ? p.subtitleTracks : [];
  if (!hls || tracks.length === 0) return;
  const next = p.activeSubtitleTrack + 1 >= tracks.length ? -1 : p.activeSubtitleTrack + 1;
  hls.subtitleTrack = next;
  p.activeSubtitleTrack = next;
  showPlayerGestureBadge(next >= 0 ? `CC: ${tracks[next]?.name || "On"}` : "CC: Off");
  updatePlayerHudInPlace();
};

window.__playerCycleAudioTrack = function () {
  scheduleHudAutoHide();
  const p = state.player;
  const hls = p.hlsInstance;
  const tracks = Array.isArray(p.audioTracks) ? p.audioTracks : [];
  if (!hls || tracks.length < 2) return;
  const next = (p.activeAudioTrack + 1) % tracks.length;
  hls.audioTrack = next;
  p.activeAudioTrack = next;
  showPlayerGestureBadge(`Audio: ${tracks[next]?.name || `Track ${next + 1}`}`);
  updatePlayerHudInPlace();
};

window.__playerToggleFullscreen = async function () {
  scheduleHudAutoHide();
  const modal = document.getElementById("rasagulla-player-modal");
  const video = document.getElementById("rasagulla-video-el");
  try {
    if (!document.fullscreenElement) {
      if (modal && modal.requestFullscreen) {
        await modal.requestFullscreen();
      } else if (video && video.webkitEnterFullscreen) {
        video.webkitEnterFullscreen();
      }
      if (screen.orientation && screen.orientation.lock) {
        screen.orientation.lock("landscape").catch(() => {});
      }
    } else {
      await document.exitFullscreen();
      if (screen.orientation && screen.orientation.unlock) {
        screen.orientation.unlock();
      }
    }
  } catch (_) {
    if (video && video.webkitEnterFullscreen) {
      try {
        video.webkitEnterFullscreen();
      } catch (_e) {}
    }
  }
};

window.__toggleCurrentEpisodeMyList = function () {
  scheduleHudAutoHide();
  if (state.player.episode) {
    toggleMyList(state.player.episode);
  }
};

window.__confirmClosePlayer = function (fromPopstate = false) {
  state.player.sessionSeq = (state.player.sessionSeq || 0) + 1;
  const vid = document.getElementById("rasagulla-video-el");
  let historyUpdated = false;
  if (vid && state.player.episode && !state.player.isLive && state.player.duration > 30) {
    saveWatchProgress(state.player.episode, vid.currentTime || state.player.currentTime, state.player.duration, true);
    historyUpdated = true;
  }
  clearUpNextEngine();
  destroyActiveVideo(true);
  if (document.fullscreenElement && document.exitFullscreen) {
    document.exitFullscreen().catch(() => {});
  }
  state.player.open = false;
  if (!fromPopstate) popModalHistoryIfNeeded();
  const modal = document.getElementById("rasagulla-player-modal");
  if (modal) modal.remove();

  // Avoid heavy full-tree re-render on web close when underlying view did not change
  if (!isWebPlatformRuntime() || historyUpdated) {
    renderApp();
  }

  // Restore focus to the exact episode/movie card that opened the player
  setTimeout(() => {
    const restoreId = state.lastLaunchedCardFocusId || state.lastMainStageFocusId;
    const restoredEl = restoreId
      ? document.querySelector(`[data-focus-id="${CSS.escape(restoreId)}"]`)
      : null;
    if (restoredEl) {
      applyTvFocus(restoredEl, true);
    }
  }, 40);
};

// ============================================================================
// DETERMINISTIC ROW-BASED TV D-PAD, REMOTE KEYCODE & POINTER NAVIGATION ENGINE
// ============================================================================

function syncStateFromLocationHash(historyState = null) {
  if (!isWebPlatformRuntime()) return;
  const nav = historyState?.rasagullaNav ? historyState : null;
  if (nav) {
    if (nav.tab === "shows" && nav.show && SHOW_METADATA[nav.show]) {
      if (state.activeTab !== "shows" || state.selectedShow !== nav.show) {
        window.__openShowHub(nav.show, null, true);
      }
      return;
    }
    if (nav.tab && state.activeTab !== nav.tab) {
      window.__switchTab(nav.tab, true);
    }
    return;
  }

  const hash = String(window.location.hash || "").replace(/^#/, "");
  if (hash.startsWith("shows/")) {
    const showName = decodeURIComponent(hash.slice(6));
    if (SHOW_METADATA[showName] && (state.activeTab !== "shows" || state.selectedShow !== showName)) {
      window.__openShowHub(showName, null, true);
    }
    return;
  }
  if (["home", "shows", "movies", "live", "mylist"].includes(hash)) {
    if (state.activeTab !== hash) {
      window.__switchTab(hash, true);
    }
    return;
  }
  if (state.activeTab !== "home") {
    window.__returnFromShowDetail(true);
  }
}

function setupSpatialDpadNavigation() {
  // 0. Flush watch progress cleanly on tab close or backgrounding
  const flushActiveWatchProgress = () => {
    if (!state.player.open || state.player.isLive || !state.player.episode) return;
    const vid = document.getElementById("rasagulla-video-el");
    const pos = vid?.currentTime || state.player.currentTime || 0;
    const dur = vid?.duration || state.player.duration || 0;
    if (Number.isFinite(dur) && dur > 30 && pos > 3) {
      saveWatchProgress(state.player.episode, pos, dur, true);
    }
  };
  window.addEventListener("pagehide", flushActiveWatchProgress);
  document.addEventListener("visibilitychange", () => {
    if (document.visibilityState === "hidden") {
      flushActiveWatchProgress();
    } else if (document.visibilityState === "visible") {
      checkForOtaUpdates({ silent: true, force: false });
    }
  });

  // 1. Hardware Back button on Android TV & deterministic Web Browser Back/Forward sync
  window.addEventListener("popstate", (ev) => {
    if (state.modalHistoryDepth > 0) {
      state.modalHistoryDepth = Math.max(0, state.modalHistoryDepth - 1);
    }
    if (state.player.open) {
      window.__confirmClosePlayer(true);
      return;
    }
    if (state.settingsDrawerOpen) {
      window.__closeSettingsDrawer(true);
      return;
    }
    if (state.addLinksModalOpen) {
      window.__closeAddLinksModal(true);
      return;
    }
    if (state.searchModalOpen) {
      window.__closeSearch(true);
      return;
    }
    if (state.shelfOpenForShow) {
      window.__closeShelfModal(true);
      return;
    }
    syncStateFromLocationHash(ev.state);
  });

  window.addEventListener("hashchange", () => {
    if (state.player.open || state.settingsDrawerOpen || state.addLinksModalOpen || state.searchModalOpen || state.shelfOpenForShow) {
      return;
    }
    syncStateFromLocationHash(window.history.state);
  });

  // 2. Sync pointer vs D-Pad input mode cleanly
  if (isWebPlatformRuntime()) {
    const enterPointerMode = () => {
      if (state.webInputMode !== "pointer") {
        state.webInputMode = "pointer";
        document.documentElement.classList.remove("dpad-active");
        document.querySelectorAll(".tv-focused").forEach((node) => node.classList.remove("tv-focused"));
      }
    };
    document.addEventListener("pointerdown", enterPointerMode, { passive: true });
    document.addEventListener("mousemove", enterPointerMode, { passive: true });
  } else {
    document.addEventListener("mouseover", (e) => {
      const focusable = e.target?.closest?.("[data-focusable]");
      if (focusable) {
        document.querySelectorAll(".tv-focused").forEach((node) => {
          if (node !== focusable) node.classList.remove("tv-focused");
        });
        focusable.classList.add("tv-focused");
      }
    });
  }

  // Pause heavy backdrop-filter recalculations briefly while scrolling on Android TV
  let scrollPerfTimer = null;
  window.addEventListener(
    "scroll",
    () => {
      document.body.classList.add("is-scrolling");
      clearTimeout(scrollPerfTimer);
      scrollPerfTimer = setTimeout(() => document.body.classList.remove("is-scrolling"), 140);
    },
    { passive: true }
  );

  window.addEventListener("resize", () => {
    if (state.activeTab === "home") centerEnsembleCastTrack();
  });

  // 3. TV Remote & Keyboard Keydown Handler (capture phase so Search Escape works unconditionally)
  window.addEventListener(
    "keydown",
    (e) => {
      const activeEl = document.activeElement;
      const tag = (activeEl?.tagName || "").toLowerCase();

      const isUp = e.key === "ArrowUp" || e.key === "Up" || e.keyCode === 38;
      const isDown = e.key === "ArrowDown" || e.key === "Down" || e.keyCode === 40;
      const isLeft = e.key === "ArrowLeft" || e.key === "Left" || e.keyCode === 37;
      const isRight = e.key === "ArrowRight" || e.key === "Right" || e.keyCode === 39;
      if (isWebPlatformRuntime() && (isUp || isDown || isLeft || isRight) && tag !== "input" && tag !== "textarea") {
        if (state.webInputMode !== "dpad") {
          state.webInputMode = "dpad";
          document.documentElement.classList.add("dpad-active");
        }
      }
      const isEnter =
        e.key === "Enter" ||
        e.key === "NumpadEnter" ||
        e.keyCode === 13 ||
        e.keyCode === 23; // Android TV KEYCODE_DPAD_CENTER
      const isBack =
        e.key === "Escape" ||
        e.key === "Backspace" ||
        e.key === "GoBack" ||
        e.key === "BrowserBack" ||
        e.keyCode === 4 ||
        e.keyCode === 27 ||
        e.keyCode === 461 ||
        e.keyCode === 10009;

      // Unconditional Escape dismissal for Search Modal regardless of focused element (capture phase)
      if ((e.key === "Escape" || e.keyCode === 27) && state.searchModalOpen) {
        e.preventDefault();
        e.stopPropagation();
        window.__closeSearch();
        return;
      }

      // Allow typing inside Search Input, Settings Inputs, or Add Show Links Textarea
      if (tag === "textarea") {
        if (isBack && e.key !== "Backspace") {
          e.preventDefault();
          window.__closeAddLinksModal();
        }
        return;
      }
      if (tag === "input" && (activeEl.type === "text" || activeEl.type === "url" || activeEl.type === "password")) {
        if (isBack && e.key !== "Backspace") {
          e.preventDefault();
          if (state.settingsDrawerOpen) window.__closeSettingsDrawer();
          else window.__closeSearch();
        } else if (isDown) {
          e.preventDefault();
          moveFocusByRow("down");
        }
        return;
      }

      // Video Player Remote Keybindings (Android TV 10-foot optimized 2-zone HUD)
      if (state.player.open) {
        const hudWasHidden = !state.player.hudVisible;
        const activeSrc = state.player.sources[state.player.activeSourceIndex];
        const isIframeMode = activeSrc?.type === "iframe";

        if (state.player.isPauseDimmed) {
          setPauseDimOverlayVisible(false);
          resetPauseIdleTimer();
        }

        if (isBack) {
          e.preventDefault();
          if (state.player.upNext?.visible) {
            window.__dismissUpNext();
            return;
          }
          // Web desktop/mobile: single Escape exits fullscreen first, otherwise closes player immediately
          if (isWebPlatformRuntime()) {
            if (document.fullscreenElement && document.exitFullscreen) {
              document.exitFullscreen().catch(() => {});
              return;
            }
            window.__confirmClosePlayer();
            return;
          }
          // Native Android TV remote: 2-step Back (dismiss HUD first, then close player)
          if (state.player.hudVisible && state.player.isPlaying && !state.player.error && !isIframeMode) {
            clearTimeout(state.player.hudTimer);
            state.player.hudVisible = false;
            const h = document.getElementById("rasagulla-player-hud");
            if (h) h.classList.add("hud-hidden");
            return;
          }
          window.__confirmClosePlayer();
          return;
        }
        if (e.key === "MediaPlayPause" || e.key === " " || e.code === "Space") {
          if (isIframeMode) return;
          e.preventDefault();
          scheduleHudAutoHide();
          window.__playerTogglePlay();
          return;
        }
        if ((e.key === "f" || e.key === "F") && !e.ctrlKey && !e.metaKey && !e.altKey) {
          e.preventDefault();
          window.__playerToggleFullscreen();
          return;
        }
        if ((e.key === "m" || e.key === "M") && !e.ctrlKey && !e.metaKey && !e.altKey) {
          if (isIframeMode) return;
          e.preventDefault();
          window.__playerToggleMute();
          return;
        }
        if (e.key === "MediaRewind" || e.key === "[") {
          if (isIframeMode) return;
          e.preventDefault();
          scheduleHudAutoHide();
          window.__playerSeekRelative(-10);
          return;
        }
        if (e.key === "MediaFastForward" || e.key === "]") {
          if (isIframeMode) return;
          e.preventDefault();
          scheduleHudAutoHide();
          window.__playerSeekRelative(10);
          return;
        }

        const focusSeekBar = () => {
          const seekEl =
            document.getElementById("rasagulla-seek-slider") ||
            document.querySelector('[data-focus-id="player-sync-live-btn"]') ||
            document.querySelector('[data-focus-id="player-play-btn"]');
          if (seekEl) applyTvFocus(seekEl, false);
        };

        // Hidden HUD: Up/Down reveals HUD & focuses bottom progress bar
        if (hudWasHidden && (isUp || isDown)) {
          e.preventDefault();
          scheduleHudAutoHide();
          focusSeekBar();
          return;
        }

        const focusedNode = document.querySelector("#rasagulla-player-modal .tv-focused");
        const focusedRow = focusedNode?.getAttribute("data-focus-row") || "";

        // D-pad Left/Right: instant -10s / +10s seek when HUD hidden OR focused on Bottom Progress Bar / Center
        if (
          (isLeft || isRight) &&
          !state.player.isLive &&
          (hudWasHidden || focusedRow === "player-row-seek" || focusedRow === "player-row-center" || !focusedRow)
        ) {
          if (isIframeMode) return;
          e.preventDefault();
          scheduleHudAutoHide();
          window.__playerSeekRelative(isRight ? 10 : -10);
          if (hudWasHidden) focusSeekBar();
          return;
        }

        // D-pad Center/OK:
        // - Hidden HUD or focused on Bottom Progress Bar -> Toggle Play/Pause & reveal HUD
        // - Top Control Bar / Mirrors -> Activate focused button
        if (isEnter) {
          e.preventDefault();
          if ((hudWasHidden || focusedRow === "player-row-seek") && !state.player.upNext?.visible) {
            scheduleHudAutoHide();
            window.__playerTogglePlay();
            focusSeekBar();
            return;
          }
          scheduleHudAutoHide();
          const targetNode = focusedNode || activeEl;
          if (targetNode && targetNode.hasAttribute("data-focusable")) {
            targetNode.click();
            return;
          }
          window.__playerTogglePlay();
          return;
        }

        // Deterministic vertical movement when HUD is visible:
        // player-row-top <-> player-row-center <-> player-row-seek <-> player-row-bottom
        if (!hudWasHidden && (isUp || isDown)) {
          const centerPlay = document.querySelector('#rasagulla-player-modal [data-focus-id="player-play-btn"]');
          const topTarget =
            document.querySelector('[data-focus-id="player-speed-btn"]') ||
            document.querySelector('#rasagulla-player-modal [data-focus-row="player-row-top"]');
          if (isUp && focusedRow === "player-row-seek") {
            e.preventDefault();
            scheduleHudAutoHide();
            if (centerPlay) applyTvFocus(centerPlay, false);
            else if (topTarget) applyTvFocus(topTarget, false);
            return;
          }
          if (isUp && focusedRow === "player-row-center") {
            e.preventDefault();
            scheduleHudAutoHide();
            if (topTarget) applyTvFocus(topTarget, false);
            return;
          }
          if (isDown && focusedRow === "player-row-top") {
            e.preventDefault();
            scheduleHudAutoHide();
            if (centerPlay) applyTvFocus(centerPlay, false);
            else focusSeekBar();
            return;
          }
          if (isDown && focusedRow === "player-row-center") {
            e.preventDefault();
            scheduleHudAutoHide();
            focusSeekBar();
            return;
          }
        }

        if (isUp || isDown || isLeft || isRight) {
          e.preventDefault();
          scheduleHudAutoHide();
          const dir = isUp ? "up" : isDown ? "down" : isLeft ? "left" : "right";
          moveFocusByRow(dir);
          return;
        }
        return;
      }

      // Modal & Drawer Back handling + Double-Back Exit Toast on Home
      if (isBack) {
        if (state.settingsDrawerOpen) {
          e.preventDefault();
          window.__closeSettingsDrawer();
          return;
        }
        if (state.addLinksModalOpen) {
          e.preventDefault();
          window.__closeAddLinksModal();
          return;
        }
        if (state.searchModalOpen) {
          e.preventDefault();
          window.__closeSearch();
          return;
        }
        if (state.shelfOpenForShow) {
          e.preventDefault();
          window.__closeShelfModal();
          return;
        }
        if (state.activeTab !== "home") {
          e.preventDefault();
          window.__returnFromShowDetail();
          return;
        }
        e.preventDefault();
        const now = Date.now();
        if (now - state.lastHomeBackTs < 2200) {
          state.lastHomeBackTs = 0;
          if (window.AndroidBridge && typeof window.AndroidBridge.exitApp === "function") {
            window.AndroidBridge.exitApp();
          }
        } else {
          state.lastHomeBackTs = now;
          showToast("Press Back again to exit");
        }
        return;
      }

      const currentFocused =
        document.querySelector(".tv-focused") ||
        (activeEl?.hasAttribute?.("data-focusable") ? activeEl : null);

      // Enter / Android TV DPAD_CENTER (keyCode 23):
      // Support 1200ms Hold-OK Quick-Play on cluster nodes & custom library items
      if (isEnter && currentFocused) {
        e.preventDefault();
        const holdKind = currentFocused.getAttribute("data-hold-quickplay");
        if (holdKind) {
          if (!e.repeat && !holdEngine.active) {
            const holdArg =
              currentFocused.getAttribute("data-hold-id") ??
              currentFocused.getAttribute("data-hold-index") ??
              String(state.heroIndex);
            startHoldQuickPlay(holdKind, holdArg);
          }
          return;
        }
        if (!e.repeat) {
          currentFocused.click();
        }
        return;
      }

      if (isUp || isDown || isLeft || isRight) {
        e.preventDefault();
        const dir = isUp ? "up" : isDown ? "down" : isLeft ? "left" : "right";
        moveFocusByRow(dir);
      }
    },
    true
  );
}

function getActiveScopeRoot() {
  if (state.player.open) {
    return document.getElementById("rasagulla-player-modal") || document;
  }
  if (state.settingsDrawerOpen) {
    return document.querySelector(".settings-drawer-panel") || document;
  }
  if (state.addLinksModalOpen) {
    return document.querySelector(".juicy-modal-panel") || document;
  }
  if (state.searchModalOpen) {
    return document.querySelector(".modal-backdrop") || document;
  }
  if (state.shelfOpenForShow) {
    return document.querySelector(".shelf-modal-sheet") || document;
  }
  return document;
}

/**
 * Deterministic Row-Based Spatial Navigation (Netflix Android TV Architecture)
 * - Groups visible focusable elements by `data-focus-row` in vertical order.
 * - Left / Right moves strictly along the current row (or into/out of `left-rail`).
 * - Up / Down moves deterministically to the previous / next row, restoring
 *   the remembered item in that row or matching horizontal column index.
 */
function moveFocusByRow(direction) {
  const scopeRoot = getActiveScopeRoot();
  const allNodes = Array.from(scopeRoot.querySelectorAll("[data-focusable]")).filter((el) => {
    if (el.offsetParent === null) return false;
    const rect = el.getBoundingClientRect();
    return rect.width > 0 && rect.height > 0;
  });
  if (allNodes.length === 0) return;

  // Hard Focus-Recovery Fallback: if activeElement is null, detached, or stuck on body
  // and no valid attached .tv-focused exists in scopeRoot, immediately recover focus instead of deadlocking.
  const tvFocusedEl = scopeRoot.querySelector(".tv-focused");
  const validTvFocused =
    tvFocusedEl && document.contains(tvFocusedEl) && allNodes.includes(tvFocusedEl)
      ? tvFocusedEl
      : null;
  const activeValid =
    document.activeElement &&
    document.activeElement !== document.body &&
    document.contains(document.activeElement) &&
    allNodes.includes(document.activeElement)
      ? document.activeElement
      : null;

  let current = activeValid || validTvFocused;

  if (!current || !allNodes.includes(current)) {
    if (isWebPlatformRuntime()) {
      state.webInputMode = "dpad";
      document.documentElement.classList.add("dpad-active");
    }
    const fallback =
      scopeRoot.querySelector('[data-focus-id="hero-primary-btn"]') ||
      scopeRoot.querySelector(`[data-focus-id="ensemble-char-${state.heroIndex}"]`) ||
      allNodes[0];
    applyTvFocus(fallback, true);
    return;
  }

  const currentRowName = current.getAttribute("data-focus-row") || "default";

  // Separate Left Rail from Main Content Rows
  const leftRailNodes = allNodes.filter((el) => el.getAttribute("data-focus-row") === "left-rail");
  const mainNodes = allNodes.filter((el) => el.getAttribute("data-focus-row") !== "left-rail");

  // Case 1: Currently inside Left Rail
  if (currentRowName === "left-rail") {
    const idx = leftRailNodes.indexOf(current);
    if (direction === "up" && idx > 0) {
      applyTvFocus(leftRailNodes[idx - 1], false);
      return;
    }
    if (direction === "down" && idx + 1 < leftRailNodes.length) {
      applyTvFocus(leftRailNodes[idx + 1], false);
      return;
    }
    if (direction === "right") {
      const stageRoot = scopeRoot.querySelector(".main-stage") || scopeRoot;
      const stageNodes = mainNodes.filter((el) => stageRoot.contains(el));
      const candidatePool = stageNodes.length > 0 ? stageNodes : mainNodes;
      if (candidatePool.length > 0) {
        const isElementInViewport = (el) => {
          if (!el || !document.contains(el) || el.offsetParent === null) return false;
          const r = el.getBoundingClientRect();
          return (
            r.width > 0 &&
            r.height > 0 &&
            r.bottom > 0 &&
            r.top < (window.innerHeight || 900) &&
            r.right > 0 &&
            r.left < (window.innerWidth || 1440)
          );
        };
        const remembered = state.lastMainStageFocusId
          ? stageRoot.querySelector(`[data-focus-id="${CSS.escape(state.lastMainStageFocusId)}"]`)
          : null;
        const validRemembered =
          remembered && candidatePool.includes(remembered) && isElementInViewport(remembered)
            ? remembered
            : null;
        const firstVisibleMain = candidatePool.find((el) => isElementInViewport(el)) || candidatePool[0];
        applyTvFocus(validRemembered || firstVisibleMain, true);
      }
      return;
    }
    return;
  }

  // Build ordered list of Main Rows, dynamically clustering multi-row CSS grids via getBoundingClientRect().top
  const rawOrder = [];
  const rawMap = new Map();
  for (const node of mainNodes) {
    const rName = node.getAttribute("data-focus-row") || "default";
    if (!rawMap.has(rName)) {
      rawMap.set(rName, []);
      rawOrder.push(rName);
    }
    rawMap.get(rName).push(node);
  }

  const rowOrder = [];
  const rowMap = new Map();
  const nodeToVisualRow = new Map();
  const DYNAMIC_GRID_ROWS = new Set([
    "row-home-movies-grid",
    "row-movies-grid",
    "row-live-grid",
    "row-custom-grid",
    "row-custom-ep-grid",
    "row-mylist-grid",
  ]);

  for (const rName of rawOrder) {
    const nodes = rawMap.get(rName) || [];
    if (DYNAMIC_GRID_ROWS.has(rName) && nodes.length > 1) {
      const clusters = [];
      for (const n of nodes) {
        const top = Math.round(n.getBoundingClientRect().top);
        let bucket = clusters.find((c) => Math.abs(c.top - top) <= 18);
        if (!bucket) {
          bucket = { top, items: [] };
          clusters.push(bucket);
        }
        bucket.items.push(n);
      }
      clusters.sort((a, b) => a.top - b.top);
      clusters.forEach((c, idx) => {
        const vKey = `${rName}__vrow_${idx}`;
        rowOrder.push(vKey);
        rowMap.set(vKey, c.items);
        c.items.forEach((n) => nodeToVisualRow.set(n, vKey));
      });
    } else {
      rowOrder.push(rName);
      rowMap.set(rName, nodes);
      nodes.forEach((n) => nodeToVisualRow.set(n, rName));
    }
  }

  const currentVisualRowKey = nodeToVisualRow.get(current) || currentRowName;
  const currentRowItems = rowMap.get(currentVisualRowKey) || [current];
  const colIdx = Math.max(0, currentRowItems.indexOf(current));
  const rowIdx = rowOrder.indexOf(currentVisualRowKey);

  // Special vertical Season list navigation on Netflix TV Show Detail (right-hand column)
  if (currentRowName === "detail-seasons") {
    if (direction === "up") {
      if (colIdx > 0) {
        applyTvFocus(currentRowItems[colIdx - 1], true);
        return;
      }
      const topBar = rowMap.get("row-top-bar");
      if (topBar && topBar.length > 0) applyTvFocus(topBar[topBar.length - 1], true);
      return;
    }
    if (direction === "down") {
      if (colIdx + 1 < currentRowItems.length) {
        applyTvFocus(currentRowItems[colIdx + 1], true);
        return;
      }
      const eps = rowMap.get("detail-episodes");
      if (eps && eps.length > 0) applyTvFocus(eps[0], true);
      return;
    }
    if (direction === "left") {
      const actions = rowMap.get("detail-actions");
      if (actions && actions.length > 0) {
        const playBtn =
          actions.find((el) => el.getAttribute("data-focus-id") === "detail-play-latest") ||
          actions[actions.length - 1];
        applyTvFocus(playBtn, true);
      }
      return;
    }
    return;
  }

  // On Netflix TV Show Detail actions: Right at rightmost edge moves cleanly to vertical Season selector
  if (currentRowName === "detail-actions" && direction === "right" && colIdx + 1 >= currentRowItems.length) {
    const seasons = rowMap.get("detail-seasons");
    if (seasons && seasons.length > 0) {
      const activeSeasonBtn = seasons.find((s) => s.classList.contains("active")) || seasons[0];
      applyTvFocus(activeSeasonBtn, true);
      return;
    }
  }

  if (direction === "left") {
    if (colIdx > 0) {
      applyTvFocus(currentRowItems[colIdx - 1], true);
      return;
    }
    // At leftmost edge of a row: jump to active Left Rail item if visible
    if (leftRailNodes.length > 0) {
      const activeRailBtn =
        leftRailNodes.find((b) => b.classList.contains("active")) || leftRailNodes[0];
      applyTvFocus(activeRailBtn, false);
    }
    return;
  }

  if (direction === "right") {
    if (colIdx + 1 < currentRowItems.length) {
      applyTvFocus(currentRowItems[colIdx + 1], true);
    }
    return;
  }

  if (direction === "up" || direction === "down") {
    // Deterministic vertical transition on Show Detail: Actions <-> Episodes (skipping right-hand season column on Down)
    if (currentRowName === "detail-actions" && direction === "down") {
      const eps = rowMap.get("detail-episodes");
      if (eps && eps.length > 0) {
        const rememberedId = state.rowFocusMemory["detail-episodes"];
        const rem = rememberedId
          ? eps.find((el) => el.getAttribute("data-focus-id") === rememberedId)
          : null;
        applyTvFocus(rem || eps[0], true);
        return;
      }
    }
    if (currentRowName === "detail-episodes" && direction === "up") {
      const actions = rowMap.get("detail-actions");
      if (actions && actions.length > 0) {
        const playBtn =
          actions.find((el) => el.getAttribute("data-focus-id") === "detail-play-latest") ||
          actions[0];
        applyTvFocus(playBtn, true);
        return;
      }
    }

    const targetRowIdx = direction === "down" ? rowIdx + 1 : rowIdx - 1;
    if (targetRowIdx < 0 || targetRowIdx >= rowOrder.length) return;

    const targetRowName = rowOrder[targetRowIdx];
    const targetRowItems = rowMap.get(targetRowName) || [];
    if (targetRowItems.length === 0) return;

    // 1. Entering the Home Ensemble Stage always lands cleanly on the currently active character
    if (targetRowName === "row-ensemble") {
      const activeCharNode = targetRowItems.find(
        (el) => el.getAttribute("data-focus-id") === `ensemble-char-${state.heroIndex}`
      );
      applyTvFocus(activeCharNode || targetRowItems[0], true);
      return;
    }

    // 2. Preserve column index across dynamically clustered grid rows
    if (
      (targetRowName.includes("__vrow_") && currentVisualRowKey.includes("__vrow_")) ||
      (targetRowName.includes("-grid-") && currentVisualRowKey.includes("-grid-"))
    ) {
      const clampedIdx = Math.min(colIdx, targetRowItems.length - 1);
      applyTvFocus(targetRowItems[clampedIdx], true);
      return;
    }

    // 3. Check row focus memory for horizontal rails / pill bars
    const rememberedId = state.rowFocusMemory[targetRowName];
    if (rememberedId) {
      const rememberedNode = targetRowItems.find(
        (el) => el.getAttribute("data-focus-id") === rememberedId
      );
      if (rememberedNode) {
        applyTvFocus(rememberedNode, true);
        return;
      }
    }

    // 4. Default to primary hero button on Hero row, or first item in row
    const heroPrimary = targetRowItems.find(
      (el) => el.getAttribute("data-focus-id") === "hero-primary-btn"
    );
    applyTvFocus(heroPrimary || targetRowItems[0], true);
  }
}

// ============================================================================
// 5-TAP LOGO EASTER EGG, HOLD-OK 1200MS QUICK-PLAY & CUSTOM LIBRARY ACTIONS
// ============================================================================

window.__onBrandLogoTap = function () {
  const now = Date.now();
  if (now - state.logoLastTapTs > 2400) {
    state.logoTapCount = 0;
  }
  state.logoLastTapTs = now;
  state.logoTapCount += 1;
  if (state.logoTapCount >= 5) {
    state.logoTapCount = 0;
    let pill = document.getElementById("yuva-easter-pill");
    if (pill) pill.remove();
    pill = document.createElement("div");
    pill.id = "yuva-easter-pill";
    pill.className = "yuva-easter-pill";
    pill.textContent = "✦ Created by Yuva ✦";
    document.body.appendChild(pill);
    setTimeout(() => pill.remove(), 3200);
    return;
  }
  if (state.activeTab !== "home") {
    window.__switchTab("home");
  }
};

// Hold-OK 1200ms Quick-Play Engine (Cluster nodes, built-in shows, Custom Library)
const HOLD_DURATION_MS = 1200;
let holdEngine = {
  active: false,
  completed: false,
  startTs: 0,
  rafId: null,
  kind: null,
  arg: null,
};

function renderHoldRingFrame(progress, snapped) {
  const host = document.getElementById("hold-quickplay-ring");
  if (!host) return;
  const r = 48;
  const circ = 2 * Math.PI * r;
  const offset = circ * (1 - Math.min(1, Math.max(0, progress)));
  const armDeg = snapped ? 0 : -26 * (1 - progress * 0.35);
  host.classList.add("visible");
  host.innerHTML = `
    <div class="hold-ring-bubble ${snapped ? "snapped" : ""}">
      <svg class="hold-ring-svg" viewBox="0 0 112 112">
        <circle cx="56" cy="56" r="${r}" fill="none" stroke="rgba(255,255,255,0.16)" stroke-width="4.5" />
        <circle cx="56" cy="56" r="${r}" fill="none" stroke="${snapped ? "#10b981" : "#ff4d4f"}" stroke-width="5"
          stroke-linecap="round" stroke-dasharray="${circ.toFixed(1)}" stroke-dashoffset="${offset.toFixed(1)}" />
      </svg>
      <svg class="hold-clapper-svg" viewBox="0 0 36 36" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
        <rect x="6" y="14" width="24" height="16" rx="2.5" fill="rgba(255,255,255,0.12)" />
        <g class="hold-clapper-arm" style="transform: rotate(${armDeg.toFixed(1)}deg);">
          <rect x="6" y="9" width="24" height="5" rx="1.5" fill="currentColor" />
        </g>
        <polygon points="15,18.5 15,25.5 22,22" fill="currentColor" stroke="none" />
      </svg>
      <div class="hold-ring-label">${snapped ? "Playing!" : "Hold OK"}</div>
    </div>
  `;
}

function hideHoldRing() {
  const host = document.getElementById("hold-quickplay-ring");
  if (host) {
    host.classList.remove("visible");
    setTimeout(() => {
      if (!holdEngine.active && host) host.innerHTML = "";
    }, 180);
  }
}

window.__cancelHoldQuickPlay = function () {
  if (holdEngine.rafId) cancelAnimationFrame(holdEngine.rafId);
  holdEngine = { active: false, completed: false, startTs: 0, rafId: null, kind: null, arg: null };
  hideHoldRing();
};

function startHoldQuickPlay(kind, arg) {
  window.__cancelHoldQuickPlay();
  holdEngine.active = true;
  holdEngine.completed = false;
  holdEngine.startTs = performance.now();
  holdEngine.kind = kind;
  holdEngine.arg = arg;

  const tick = (now) => {
    if (!holdEngine.active) return;
    const elapsed = now - holdEngine.startTs;
    const progress = Math.min(1, elapsed / HOLD_DURATION_MS);
    if (elapsed > 140) {
      renderHoldRingFrame(progress, progress >= 1);
    }
    if (progress >= 1) {
      holdEngine.completed = true;
      holdEngine.active = false;
      triggerMicroHaptic(25);
      renderHoldRingFrame(1, true);
      setTimeout(() => hideHoldRing(), 260);
      executeHoldQuickPlay(kind, arg);
      return;
    }
    holdEngine.rafId = requestAnimationFrame(tick);
  };
  holdEngine.rafId = requestAnimationFrame(tick);
}

function executeHoldQuickPlay(kind, arg) {
  if (!state.hasCompletedHoldOk) {
    state.hasCompletedHoldOk = true;
    saveJsonStorage("rasagulla_hold_ok_done_v1", true);
    const hint = document.getElementById("hero-hold-hint-strip");
    if (hint) hint.remove();
  }
  if (kind === "cluster" || kind === "cluster-primary") {
    const idx = Number(arg);
    const node = document.getElementById(`hero-cutout-${idx}`);
    if (node) {
      node.classList.add("quickplay-pulse");
      setTimeout(() => node.classList.remove("quickplay-pulse"), 320);
    }
    window.__quickPlayClusterIndex(idx);
  } else if (kind === "custom-show") {
    const cShow = state.customLibrary.find((s) => s.id === arg);
    const newest = cShow?.episodes?.[0];
    if (newest) {
      startPlayback(newest, `custom-show-${arg}`);
    } else if (cShow) {
      window.__openCustomShowDetail(arg);
    }
  }
}

const HOLD_DRAG_THRESHOLD_PX = 10;
let stagePanState = {
  active: false,
  startX: 0,
  startY: 0,
  baseShift: 0,
  moved: false,
};

window.__onStagePanDown = function (e) {
  if (e && e.button && e.button !== 0) return;
  const track = document.getElementById("ensemble-cast-track");
  let baseShift = 0;
  if (track && track.style.transform) {
    const m = track.style.transform.match(/translate3d\(\s*([-\d.]+)px/);
    if (m) baseShift = parseFloat(m[1]) || 0;
  }
  stagePanState = {
    active: true,
    startX: e ? e.clientX : 0,
    startY: e ? e.clientY : 0,
    baseShift,
    moved: false,
  };
};

window.__onStagePanMove = function (e) {
  if (!stagePanState.active || !e) return;
  const dx = e.clientX - stagePanState.startX;
  const dy = e.clientY - stagePanState.startY;
  if (Math.hypot(dx, dy) > HOLD_DRAG_THRESHOLD_PX) {
    if (!stagePanState.moved) {
      stagePanState.moved = true;
      window.__cancelHoldQuickPlay();
    }
    const viewport = document.getElementById("ensemble-stage-viewport");
    const track = document.getElementById("ensemble-cast-track");
    if (viewport && track) {
      const vpWidth = viewport.clientWidth || window.innerWidth;
      const trackWidth = track.offsetWidth || track.scrollWidth;
      if (trackWidth > vpWidth + 4) {
        const minShift = vpWidth - trackWidth - 8;
        const maxShift = 8;
        const nextShift = Math.max(minShift, Math.min(maxShift, stagePanState.baseShift + dx));
        track.style.transition = "none";
        track.style.transform = `translate3d(${Math.round(nextShift)}px, 0, 0)`;
      }
    }
  }
};

window.__onStagePanUp = function (e) {
  if (!stagePanState.active) return;
  const dx = e ? e.clientX - stagePanState.startX : 0;
  const wasMoved = stagePanState.moved;
  stagePanState.active = false;
  const track = document.getElementById("ensemble-cast-track");
  if (track) track.style.transition = "";
  if (wasMoved && Math.abs(dx) > 42) {
    window.__cycleHero(dx < 0 ? 1 : -1);
  } else if (wasMoved) {
    centerEnsembleCastTrack();
  }
};

window.__onStagePanCancel = function () {
  stagePanState.active = false;
  const track = document.getElementById("ensemble-cast-track");
  if (track) track.style.transition = "";
  centerEnsembleCastTrack();
};

window.__beginHoldPointer = function (e, kind, arg) {
  if (e && e.button && e.button !== 0) return;
  startHoldQuickPlay(kind, arg);
  holdEngine.startX = e ? e.clientX : 0;
  holdEngine.startY = e ? e.clientY : 0;
  holdEngine.dragCancelled = false;
};

window.__moveHoldPointer = function (e) {
  if (!holdEngine.active || !e) return;
  const dist = Math.hypot(e.clientX - (holdEngine.startX || 0), e.clientY - (holdEngine.startY || 0));
  if (dist > HOLD_DRAG_THRESHOLD_PX) {
    holdEngine.dragCancelled = true;
    window.__cancelHoldQuickPlay();
  }
};

window.__endHoldPointer = function (e, kind, arg) {
  const wasCompleted = holdEngine.completed;
  const wasActive = holdEngine.active;
  const dist = e
    ? Math.hypot(e.clientX - (holdEngine.startX || 0), e.clientY - (holdEngine.startY || 0))
    : 0;
  const dragCancelled = Boolean(holdEngine.dragCancelled) || dist > HOLD_DRAG_THRESHOLD_PX;
  window.__cancelHoldQuickPlay();
  if (wasCompleted || !wasActive || dragCancelled) return;

  // Released before 1200ms without dragging -> select / open normally
  if (kind === "cluster") {
    const idx = Number(arg);
    if (idx === state.heroIndex) {
      window.__openClusterIndexNormally(idx);
    } else {
      window.__selectHeroChar(idx, false);
    }
  } else if (kind === "cluster-primary") {
    window.__openClusterIndexNormally(Number(arg));
  } else if (kind === "custom-show") {
    window.__openCustomShowDetail(arg);
  }
};

window.__openClusterIndexNormally = function (idx) {
  const char = HERO_CHARACTERS[idx] || HERO_CHARACTERS[state.heroIndex];
  if (!char) return;
  state.homeReturnFocusId = `ensemble-char-${idx}`;
  if (char.isCustomLibraryNode || char.targetTab === "mylist") {
    state.activeCustomShowId = null;
    window.__switchTab("mylist");
    return;
  }
  if (char.targetTab === "movies") {
    window.__switchTab("movies");
    return;
  }
  window.__openShowHub(char.targetShow, `ensemble-char-${idx}`);
};

window.__quickPlayClusterIndex = async function (idx) {
  const char = HERO_CHARACTERS[idx] || HERO_CHARACTERS[state.heroIndex];
  if (!char) return;
  // Rasagulla node: quick-play newest Custom Library episode or open + Add Show Links modal if empty
  if (char.isCustomLibraryNode) {
    const newestCustomEp = (state.customLibrary || [])
      .flatMap((s) => s.episodes || [])
      .find((e) => e && (e.episodePageUrl || e.url));
    if (newestCustomEp) {
      startPlayback(newestCustomEp, "hero-primary-btn");
    } else {
      showToast("Add a show link to your Custom Library first");
      window.__openAddLinksModal();
    }
    return;
  }
  if (char.targetTab === "movies") {
    const topMovie = state.movies[0];
    if (topMovie) {
      startPlayback(topMovie, "hero-primary-btn");
    } else {
      window.__switchTab("movies");
    }
    return;
  }
  const existing = state.episodes.find((e) => e.showName === char.targetShow && !e.isLiveStream) ||
    state.episodes.find((e) => e.showName === char.targetShow);
  if (existing) {
    startPlayback(existing, "hero-primary-btn");
    return;
  }
  const meta = SHOW_METADATA[char.targetShow];
  const catUrl = meta?.seasons?.[0]?.categoryUrl;
  if (catUrl) {
    showToast(`Loading newest ${char.title} episode...`);
    try {
      let data = { episodes: [] };
      if (isNativePlatformRuntime() && window.RasagullaExtractor?.scrapeShowEpisodesPage) {
        data = await window.RasagullaExtractor.scrapeShowEpisodesPage(catUrl, char.targetShow);
      } else {
        const s0 = meta?.seasons?.[0];
        const params = new URLSearchParams({ url: catUrl });
        if (Array.isArray(s0?.mirrorUrls) && s0.mirrorUrls.length > 0) {
          params.set("mirrors", s0.mirrorUrls.join("|"));
        }
        const res = await fetch(`/api/catalog?${params.toString()}`);
        data = await res.json();
      }
      const ep = Array.isArray(data.episodes) ? data.episodes[0] : null;
      if (ep) {
        startPlayback(ep, "hero-primary-btn");
        return;
      }
    } catch (_) {}
  }
  window.__openShowHub(char.targetShow);
};

// Dynamic Custom Library Actions
function persistCustomLibraryLocalAndCloud() {
  saveJsonStorage("rasagulla_custom_library_v1", state.customLibrary);
  if (isNativePlatformRuntime()) return;
  fetch("/api/custom-library", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ shows: state.customLibrary }),
  }).catch(() => {});
}

async function hydrateCustomLibraryFromCloud() {
  if (isNativePlatformRuntime()) return;
  try {
    const res = await fetch("/api/custom-library");
    const data = await res.json();
    if (data?.ok && data.storage === "upstash" && Array.isArray(data.shows) && data.shows.length > 0) {
      const byId = new Map(state.customLibrary.map((s) => [s.id, s]));
      data.shows.forEach((s) => {
        if (s?.id) byId.set(s.id, s);
      });
      state.customLibrary = Array.from(byId.values()).sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0));
      saveJsonStorage("rasagulla_custom_library_v1", state.customLibrary);
      renderApp();
    }
  } catch (_) {}
}

window.__openAddLinksModal = function () {
  state.addLinksModalOpen = true;
  state.extractionStatuses = [];
  pushModalHistoryState("addlinks");
  renderApp();
  setTimeout(() => {
    const ta = document.getElementById("add-links-textarea");
    if (ta) ta.focus();
  }, 40);
};

window.__closeAddLinksModal = function (fromPopstate = false) {
  state.addLinksModalOpen = false;
  if (!fromPopstate) popModalHistoryIfNeeded();
  renderApp();
};

window.__setAddLinksGroupMode = function (groupMode) {
  state.addLinksGroupIntoSingleShow = Boolean(groupMode);
  renderApp();
};

window.__updateExtractionItemTitle = function (idx, val) {
  if (state.extractionStatuses[idx]) {
    state.extractionStatuses[idx].editableTitle = val;
  }
};

window.__submitAddShowLinks = async function () {
  const ta = document.getElementById("add-links-textarea");
  const raw = (ta ? ta.value : state.addLinksDraft) || "";
  state.addLinksDraft = raw;
  const urls = Array.from(
    new Set(
      raw
        .split(/\r?\n/)
        .map((u) => u.trim())
        .filter((u) => /^https?:\/\//i.test(u))
    )
  );

  if (urls.length === 0) {
    showToast("Paste at least one valid https:// link");
    return;
  }
  if (state.isExtractingLinks) return;

  state.isExtractingLinks = true;
  state.extractionStatuses = urls.map((u, idx) => ({
    url: u,
    phase: "fetching",
    title: u,
    editableTitle: `Custom Video ${idx + 1}`,
    statusBadge: "",
    needsUserTitle: false,
    count: 0,
    extractedShow: null,
  }));
  renderApp();

  for (let i = 0; i < urls.length; i++) {
    const targetUrl = urls[i];
    state.extractionStatuses[i].phase = "fetching";
    renderApp();
    try {
      state.extractionStatuses[i].phase = "parsing";
      renderApp();
      let extracted = null;
      if (window.RasagullaExtractor && typeof window.RasagullaExtractor.extractUniversalLibraryItem === "function") {
        extracted = await window.RasagullaExtractor.extractUniversalLibraryItem(targetUrl, i + 1);
      } else {
        const resp = await fetch("/api/custom-library?action=extract", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ url: targetUrl, fallbackIndex: i + 1 }),
        });
        const data = await resp.json();
        if (data?.ok && data.show) extracted = data.show;
      }
      if (!extracted) {
        throw new Error("Could not extract link");
      }
      // Seed in-memory stream prefetch cache for instant 0ms playback right after adding
      const firstEp = extracted.episodes?.[0];
      if (firstEp?.resolvedSources?.length > 0) {
        STREAM_PREFETCH_CACHE.set(firstEp.episodePageUrl || targetUrl, {
          ts: Date.now(),
          sources: firstEp.resolvedSources,
        });
      }
      state.extractionStatuses[i] = {
        url: targetUrl,
        phase: "ready",
        title: extracted.title,
        editableTitle: extracted.title,
        statusBadge: extracted.statusBadge || (extracted.isLive ? "Live Stream" : "Direct HD"),
        needsUserTitle: Boolean(extracted.needsUserTitle),
        count: (extracted.episodes || []).length,
        extractedShow: extracted,
      };
    } catch (err) {
      const errMsg = String(err?.message || "Extraction failed");
      state.extractionStatuses[i] = {
        url: targetUrl,
        phase: "error",
        title: targetUrl,
        statusBadge: /unreachable|404|timeout|failed to reach/i.test(errMsg) ? "Unreachable URL" : "Failed",
        error: errMsg,
      };
    }
    renderApp();
  }

  state.isExtractingLinks = false;

  // Smart fast-path: single cleanly-named link saves immediately
  const ready = state.extractionStatuses.filter((st) => st.phase === "ready" && st.extractedShow);
  if (urls.length === 1 && ready.length === 1 && !ready[0].needsUserTitle) {
    window.__commitExtractedLinks();
    return;
  }

  renderApp();
};

window.__commitExtractedLinks = function () {
  const ready = (state.extractionStatuses || []).filter(
    (st) => st.phase === "ready" && st.extractedShow
  );
  if (ready.length === 0) return;

  if (state.addLinksGroupIntoSingleShow && ready.length >= 2) {
    const groupTitle = String(state.addLinksGroupTitle || "").trim() || "Custom Show";
    const mergedEpisodes = [];
    const seen = new Set();
    ready.forEach((st, idx) => {
      const show = st.extractedShow;
      const customLabel = String(st.editableTitle || "").trim() || `Episode ${idx + 1}`;
      (show.episodes || []).forEach((ep) => {
        const key = ep.episodePageUrl || ep.url || ep.id;
        if (seen.has(key)) return;
        seen.add(key);
        mergedEpisodes.push({
          ...ep,
          title: (show.episodes || []).length === 1 ? customLabel : ep.title,
          showName: groupTitle,
        });
      });
    });
    const cover = ready.map((st) => st.extractedShow?.coverArtwork).find(Boolean) || "";
    const hasLive = mergedEpisodes.some((ep) => ep.isLiveStream);
    const groupedShow = {
      id: `custom_group_${groupTitle.toLowerCase().replace(/[^a-z0-9]+/g, "_").slice(0, 32)}_${Date.now() % 10000}`,
      title: groupTitle,
      channel: hasLive ? "Live TV" : "Custom Collection",
      coverArtwork: cover,
      sourceUrl: ready[0].url,
      isLive: hasLive,
      episodes: mergedEpisodes,
      pagination: { currentPage: 1, nextPageUrl: null, pages: [] },
      updatedAt: Date.now(),
    };
    state.customLibrary.unshift(groupedShow);
  } else {
    ready.forEach((st, idx) => {
      const show = st.extractedShow;
      const finalTitle = String(st.editableTitle || "").trim() || `Custom Video ${idx + 1}`;
      const updatedEps = (show.episodes || []).map((ep) => ({
        ...ep,
        title: (show.episodes || []).length === 1 ? finalTitle : ep.title,
        showName: finalTitle,
      }));
      const finalShow = {
        ...show,
        title: finalTitle,
        episodes: updatedEps,
        updatedAt: Date.now(),
      };
      const existingIdx = state.customLibrary.findIndex((s) => s.id === finalShow.id);
      if (existingIdx >= 0) state.customLibrary[existingIdx] = finalShow;
      else state.customLibrary.unshift(finalShow);
    });
  }

  persistCustomLibraryLocalAndCloud();
  state.extractionStatuses = state.extractionStatuses.map((st) =>
    st.phase === "ready" && st.extractedShow
      ? { ...st, phase: "added", title: String(st.editableTitle || "").trim() || st.title }
      : st
  );
  renderApp();
  showToast("Saved to Custom Library");
};

window.__openCustomShowDetail = function (showId) {
  state.activeCustomShowId = showId;
  state.activeTab = "mylist";
  renderApp();
};

window.__closeCustomShowDetail = function () {
  state.activeCustomShowId = null;
  renderApp();
};

window.__refreshCustomShow = async function (showId) {
  const show = state.customLibrary.find((s) => s.id === showId);
  if (!show) return;
  state.syncingCustomIds[showId] = true;
  renderApp();
  try {
    let refreshedShow = null;
    if (window.RasagullaExtractor && typeof window.RasagullaExtractor.extractUniversalLibraryItem === "function") {
      refreshedShow = await window.RasagullaExtractor.extractUniversalLibraryItem(show.sourceUrl, 1);
    } else {
      const resp = await fetch("/api/custom-library?action=extract", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ url: show.sourceUrl }),
      });
      const data = await resp.json();
      if (data?.ok && data.show) refreshedShow = data.show;
    }
    if (refreshedShow) {
      const idx = state.customLibrary.findIndex((s) => s.id === showId);
      if (idx >= 0) {
        state.customLibrary[idx] = {
          ...refreshedShow,
          id: show.id,
          title: show.needsUserTitle === false && show.title ? show.title : refreshedShow.title,
        };
      }
      persistCustomLibraryLocalAndCloud();
      showToast(`Refreshed ${state.customLibrary[idx]?.title || refreshedShow.title}`);
    }
  } catch (_) {
    showToast("Unable to refresh custom show");
  } finally {
    delete state.syncingCustomIds[showId];
    renderApp();
  }
};

window.__syncAllCustomShows = async function () {
  if (state.syncingAllCustom || state.customLibrary.length === 0) return;
  state.syncingAllCustom = true;
  renderApp();
  for (const show of [...state.customLibrary]) {
    await window.__refreshCustomShow(show.id);
  }
  state.syncingAllCustom = false;
  showToast("All Custom Library shows synced");
  renderApp();
};

window.__renameCustomShow = function (showId) {
  const show = state.customLibrary.find((s) => s.id === showId);
  if (!show) return;
  const nextTitle = window.prompt("Rename Custom Library Show:", show.title || "");
  if (nextTitle === null) return;
  const cleaned = nextTitle.trim();
  if (!cleaned) return;
  show.title = cleaned;
  show.updatedAt = Date.now();
  persistCustomLibraryLocalAndCloud();
  showToast(`Renamed to ${cleaned}`);
  renderApp();
};

window.__deleteCustomShow = function (showId) {
  state.customLibrary = state.customLibrary.filter((s) => s.id !== showId);
  if (state.activeCustomShowId === showId) state.activeCustomShowId = null;
  saveJsonStorage("rasagulla_custom_library_v1", state.customLibrary);
  if (!isNativePlatformRuntime()) {
    fetch(`/api/custom-library?id=${encodeURIComponent(showId)}`, { method: "DELETE" }).catch(() => {});
  }
  showToast("Removed from Custom Library");
  renderApp();
};

window.__loadOlderCustomEpisodes = async function (showId) {
  const show = state.customLibrary.find((s) => s.id === showId);
  const nextUrl = show?.pagination?.nextPageUrl;
  if (!show || !nextUrl) return;
  try {
    let data = { episodes: [], pagination: null };
    if (window.RasagullaExtractor && typeof window.RasagullaExtractor.scrapeShowEpisodesPage === "function") {
      data = await window.RasagullaExtractor.scrapeShowEpisodesPage(nextUrl, show.title || "");
    } else {
      const resp = await fetch(`/api/catalog?url=${encodeURIComponent(nextUrl)}`);
      data = await resp.json();
    }
    const newEps = Array.isArray(data.episodes) ? data.episodes : [];
    const seen = new Set((show.episodes || []).map((e) => e.url || e.episodePageUrl));
    newEps.forEach((ep) => {
      const k = ep.url || ep.episodePageUrl;
      if (!seen.has(k)) {
        seen.add(k);
        show.episodes.push(ep);
      }
    });
    show.pagination = data.pagination || null;
    persistCustomLibraryLocalAndCloud();
    renderApp();
  } catch (_) {
    showToast("Could not load older episodes");
  }
};

// D-Pad Hold-OK keyup listener (complements keydown in setupSpatialDpadNavigation)
window.addEventListener("keyup", (e) => {
  const isEnter = e.key === "Enter" || e.key === "NumpadEnter" || e.keyCode === 13 || e.keyCode === 23;
  if (!isEnter || (!holdEngine.active && !holdEngine.completed)) return;
  const wasCompleted = holdEngine.completed;
  const kind = holdEngine.kind;
  const arg = holdEngine.arg;
  window.__cancelHoldQuickPlay();
  if (!wasCompleted && kind) {
    if (kind === "cluster-primary" || kind === "cluster") window.__openClusterIndexNormally(Number(arg));
    else if (kind === "custom-show") window.__openCustomShowDetail(arg);
  }
});

// ============================================================================
// OLED SETTINGS DRAWER & PROACTIVE GITHUB OTA UPDATE ENGINE
// ============================================================================

const OTA_LAST_CHECK_KEY = "rasagulla_ota_last_check_v1";
const OTA_DISMISSED_VERSION_KEY = "rasagulla_ota_dismissed_version_v1";
const OTA_CHECK_THROTTLE_MS = 30 * 60 * 1000;

function compareSemver(a, b) {
  const pa = String(a || "0.0.0").replace(/^v/i, "").split(".").map((n) => parseInt(n, 10) || 0);
  const pb = String(b || "0.0.0").replace(/^v/i, "").split(".").map((n) => parseInt(n, 10) || 0);
  for (let i = 0; i < 3; i++) {
    if ((pa[i] || 0) > (pb[i] || 0)) return 1;
    if ((pa[i] || 0) < (pb[i] || 0)) return -1;
  }
  return 0;
}

function hasPendingAppUpdate() {
  return Boolean(state.ota?.latestRelease?.hasUpdate && state.ota?.latestRelease?.version);
}

function shouldShowUpdateBanner() {
  // Auto-update launch modal is strictly Android / TV APK only — completely disabled on Vercel Web!
  if (!isNativePlatformRuntime()) return false;
  if (!hasPendingAppUpdate()) return false;
  if (state.player?.open || state.settingsDrawerOpen) return false;
  const relVer = String(state.ota.latestRelease.version || "");
  if (!relVer) return false;
  if (String(state.ota.dismissedVersion || "") === relVer) return false;
  return true;
}

function formatOneLineReleaseNotes(notes) {
  const cleaned = String(notes || "")
    .replace(/[#*_`>~]+/g, "")
    .replace(/\s+/g, " ")
    .trim();
  return cleaned || "New playback improvements, bug fixes & performance updates.";
}

function formatReleasePublishedAt(isoString) {
  const raw = String(isoString || "").trim();
  if (!raw) return "";
  try {
    const dt = new Date(raw);
    if (Number.isNaN(dt.getTime())) return "";
    return new Intl.DateTimeFormat(undefined, {
      month: "short",
      day: "numeric",
      hour: "numeric",
      minute: "2-digit",
    }).format(dt);
  } catch (_) {
    return "";
  }
}

function formatReleaseDisplayLabel(rel) {
  if (!rel) return `v${APP_VERSION}`;
  const cleanVer = String(rel.version || "0.0.0").replace(/^v/i, "");
  const formattedTime = rel.publishedAtFormatted || formatReleasePublishedAt(rel.publishedAtIso);
  return formattedTime ? `v${cleanVer} • ${formattedTime}` : `v${cleanVer}`;
}

function renderUpdateToastBanner() {
  if (!shouldShowUpdateBanner()) return "";
  const ota = state.ota;
  const rel = ota.latestRelease;
  const cleanVer = String(rel.version || "").replace(/^v/i, "");
  const busy = Boolean(ota.downloading);
  const busyLabel = ota.downloading ? `Downloading ${ota.downloadProgress}%...` : "Update Now";
  const releaseNotes = String(rel.notes || "").trim() || "Faster streaming, TamilDhool + TamilSiragu support & stability improvements.";

  setTimeout(() => {
    const btn = document.querySelector('[data-focus-id="update-banner-apply-btn"]');
    if (btn && !document.activeElement?.closest?.(".ota-launch-modal-card")) {
      applyTvFocus(btn, false);
    }
  }, 50);

  return `
    <div class="ota-launch-modal-backdrop" role="dialog" aria-modal="true" aria-label="Update Available">
      <div class="ota-launch-modal-card" onclick="event.stopPropagation()">
        <div style="display:flex; align-items:center; justify-content:space-between; gap:10px;">
          <div style="font-size:19px; font-weight:800; color:#fff; letter-spacing:-0.015em;" class="tabular-nums">
            Update Available — v${escapeHtml(cleanVer)}
          </div>
          <span class="update-toast-badge-dot" aria-hidden="true"></span>
        </div>

        <div class="ota-launch-version-pill tabular-nums">
          <span>Installed v${escapeHtml(APP_VERSION)}</span>
          <span>→</span>
          <span>New v${escapeHtml(cleanVer)}</span>
          ${rel.publishedAtFormatted ? `<span>• ${escapeHtml(rel.publishedAtFormatted)}</span>` : ""}
        </div>

        <div class="ota-launch-notes-box">${escapeHtml(releaseNotes)}</div>

        ${
          ota.downloading
            ? `
          <div style="display:flex; flex-direction:column; gap:5px;">
            <div class="ota-progress-track">
              <div class="ota-progress-fill" style="width:${ota.downloadProgress}%;"></div>
            </div>
            <div style="font-size:11.5px; color:#34d399; text-align:right;" class="tabular-nums">
              ${ota.downloadProgress}% downloaded
            </div>
          </div>
        `
            : ""
        }

        <div class="ota-launch-actions">
          <button
            type="button"
            class="pill-action-btn live-pill"
            style="flex:1;"
            tabindex="0"
            data-focusable="true"
            data-focus-row="update-banner"
            data-focus-id="update-banner-apply-btn"
            onclick="window.__applyAppUpdate()"
            ${busy ? "disabled" : ""}
          >
            ${ICONS.download}
            <span>${escapeHtml(busyLabel)}</span>
          </button>
          <button
            type="button"
            class="section-link-btn"
            style="min-width:110px;"
            tabindex="0"
            data-focusable="true"
            data-focus-row="update-banner"
            data-focus-id="update-banner-dismiss-btn"
            onclick="window.__dismissUpdateBanner()"
          >
            <span>Later</span>
          </button>
        </div>
      </div>
    </div>
  `;
}

function renderSettingsDrawer() {
  const ota = state.ota;
  const rel = ota.latestRelease;
  const aspectLabel =
    state.defaultAspectMode === "fill" ? "Fill" : state.defaultAspectMode === "zoom" ? "Zoom" : "Fit";

  const webMode = isWebPlatformRuntime();
  const busyUpdate = Boolean(ota.applyingWebUpdate || ota.downloading);

  const webUpdateCardHtml = `
    <div class="settings-section-card">
      <div style="display:flex; align-items:center; justify-content:space-between; gap:10px;">
        <div style="font-size:15px; font-weight:700; color:#fff;">App Updates (OTA)</div>
        <span class="settings-version-pill tabular-nums">v${escapeHtml(APP_VERSION)}</span>
      </div>

      <div style="display:flex; gap:8px; flex-wrap:wrap;">
        <button
          class="pill-action-btn live-pill"
          style="flex:1; justify-content:center;"
          data-focusable="true"
          data-focus-row="settings-row-1"
          data-focus-id="settings-check-updates-btn"
          onclick="window.__checkForOtaUpdates()"
        >
          ${ICONS.refresh}
          <span>${ota.checking ? "Checking..." : "Check for Updates"}</span>
        </button>
      </div>

      ${
        ota.statusText
          ? `<div style="font-size:12.5px; color:#e2e8f0; line-height:1.45;">${escapeHtml(ota.statusText)}</div>`
          : ""
      }

      ${
        rel
          ? `
        <div style="padding:12px; border-radius:14px; background:rgba(255,255,255,0.04); border:1px solid rgba(255,255,255,0.12); display:flex; flex-direction:column; gap:8px;">
          <div style="display:flex; align-items:center; justify-content:space-between; gap:8px;">
            <span style="font-size:13.5px; font-weight:700; color:${rel.hasUpdate ? "#34d399" : "#fff"};" class="tabular-nums">
              ${
                rel.hasUpdate
                  ? `Update Available • ${escapeHtml(formatReleaseDisplayLabel(rel))}`
                  : `You're up to date (${escapeHtml(formatReleaseDisplayLabel(rel))})`
              }
            </span>
          </div>
          ${
            rel.notes
              ? `<div style="font-size:12px; color:var(--text-secondary); max-height:84px; overflow-y:auto; white-space:pre-line;">${escapeHtml(rel.notes)}</div>`
              : ""
          }
          ${
            rel.hasUpdate
              ? `
            <button
              class="pill-action-btn"
              style="background:rgba(16,185,129,0.22); border-color:rgba(16,185,129,0.7); color:#fff; justify-content:center;"
              data-focusable="true"
              data-focus-row="settings-row-2"
              data-focus-id="settings-download-update-btn"
              onclick="window.__applyAppUpdate()"
              ${busyUpdate ? "disabled" : ""}
            >
              ${ICONS.download}
              <span>${busyUpdate ? `Updating to v${escapeHtml(rel.version)}...` : "Update Now"}</span>
            </button>
          `
              : ""
          }
        </div>
      `
          : ""
      }
    </div>
  `;

  return `
    <div class="settings-drawer-backdrop" onclick="if(event.target===this) window.__closeSettingsDrawer()">
      <aside class="settings-drawer-panel" role="dialog" aria-modal="true" aria-label="Settings" onclick="event.stopPropagation()">
        <div style="display:flex; align-items:center; justify-content:space-between; gap:12px;">
          <div>
            <div style="font-size:11px; font-weight:600; color:#38bdf8; letter-spacing:0.08em; text-transform:uppercase;">
              ${webMode ? "Rasagulla" : "Rasagulla • Android & TV"}
            </div>
            <h2 style="font-size:22px; font-weight:700; color:#fff; margin-top:2px;">Settings</h2>
          </div>
          <button
            class="icon-glass-btn"
            aria-label="Close Settings"
            data-focusable="true"
            data-focus-row="settings-top"
            data-focus-id="settings-close-btn"
            onclick="window.__closeSettingsDrawer()"
          >
            ${ICONS.close}
          </button>
        </div>

        <div class="settings-grid-2col">
          <!-- Left Column: App Updates OTA (Web + Native) & Consumer Shortcuts (Web) -->
          <div class="settings-col">
            ${
              webMode
                ? `
              ${webUpdateCardHtml}
              <div class="settings-section-card settings-card-fill">
                <div style="display:flex; align-items:center; justify-content:space-between; gap:10px; flex-wrap:wrap;">
                  <div style="font-size:15px; font-weight:700; color:#fff;">Playback Controls &amp; Shortcuts</div>
                  <span class="settings-version-pill" style="background:${
                    state.progressStorage === "upstash" ? "rgba(16,185,129,0.16)" : "rgba(148,163,184,0.14)"
                  }; border-color:${
                    state.progressStorage === "upstash" ? "rgba(16,185,129,0.45)" : "rgba(148,163,184,0.35)"
                  }; color:${state.progressStorage === "upstash" ? "#6ee7b7" : "#cbd5e1"};">
                    ${state.progressStorage === "upstash" ? "Cloud Synced" : "Local Device Only"}
                  </span>
                </div>

                <div style="font-size:12.5px; color:var(--text-secondary); line-height:1.55;">
                  Control playback effortlessly on desktop or mobile. Swipe left/right on the Home stage to browse shows, or tap any character to preview episodes.
                </div>

                <div class="settings-shortcuts-list">
                  <div class="settings-shortcut-row">
                    <span>Play / Pause</span>
                    <kbd>Space</kbd>
                  </div>
                  <div class="settings-shortcut-row">
                    <span>Seek ±10 seconds</span>
                    <kbd>← / →</kbd>
                  </div>
                  <div class="settings-shortcut-row">
                    <span>Fullscreen / Mute</span>
                    <kbd>F / M</kbd>
                  </div>
                  <div class="settings-shortcut-row">
                    <span>Close Player or Modal</span>
                    <kbd>Esc</kbd>
                  </div>
                </div>

                <div style="padding:12px 14px; border-radius:14px; background:rgba(255,255,255,0.04); border:1px solid rgba(255,255,255,0.1); font-size:12px; color:#cbd5e1; line-height:1.5; margin-top:auto;">
                  <strong style="color:#fff;">Install as App:</strong> Use your browser&apos;s Share or Install menu → <em>Add to Home Screen</em> for a distraction-free fullscreen theater experience.
                </div>
              </div>
            `
                : `
              <div class="settings-section-card">
                <div style="display:flex; align-items:center; justify-content:space-between; gap:10px;">
                  <div style="font-size:15px; font-weight:700; color:#fff;">App Updates (OTA)</div>
                  <span class="settings-version-pill tabular-nums">v${escapeHtml(APP_VERSION)}</span>
                </div>

                <label style="font-size:11.5px; color:var(--text-secondary); display:flex; flex-direction:column; gap:6px;">
                  <span>GitHub Update Source (owner/repo)</span>
                  <input
                    id="settings-ota-repo-input"
                    class="settings-input"
                    type="text"
                    value="${escapeAttr(ota.repo)}"
                    placeholder="${escapeAttr(DEFAULT_OTA_REPO)}"
                    oninput="window.__updateOtaRepo(this.value)"
                  />
                </label>

                <div style="display:flex; gap:8px; flex-wrap:wrap;">
                  <button
                    class="pill-action-btn live-pill"
                    style="flex:1;"
                    data-focusable="true"
                    data-focus-row="settings-row-1"
                    data-focus-id="settings-check-updates-btn"
                    onclick="window.__checkForOtaUpdates()"
                  >
                    ${ICONS.refresh}
                    <span>${ota.checking ? "Checking..." : "Check for Updates"}</span>
                  </button>

                  <button
                    class="section-link-btn"
                    data-focusable="true"
                    data-focus-row="settings-row-1"
                    data-focus-id="settings-reset-ota-btn"
                    onclick="window.__resetOtaSource()"
                  >
                    <span>Reset</span>
                  </button>
                </div>

                ${
                  ota.statusText
                    ? `<div style="font-size:12.5px; color:#e2e8f0; line-height:1.45;">${escapeHtml(ota.statusText)}</div>`
                    : ""
                }

                ${
                  rel
                    ? `
                  <div style="padding:12px; border-radius:14px; background:rgba(255,255,255,0.04); border:1px solid rgba(255,255,255,0.12); display:flex; flex-direction:column; gap:8px;">
                    <div style="display:flex; align-items:center; justify-content:space-between; gap:8px;">
                      <span style="font-size:13.5px; font-weight:700; color:${rel.hasUpdate ? "#34d399" : "#fff"};" class="tabular-nums">
                        ${
                          rel.hasUpdate
                            ? `Update Available • ${escapeHtml(formatReleaseDisplayLabel(rel))}`
                            : `You're up to date (${escapeHtml(formatReleaseDisplayLabel(rel))})`
                        }
                      </span>
                    </div>
                    ${
                      rel.notes
                        ? `<div style="font-size:12px; color:var(--text-secondary); max-height:90px; overflow-y:auto; white-space:pre-line;">${escapeHtml(rel.notes)}</div>`
                        : ""
                    }
                    ${
                      rel.hasUpdate && rel.apkUrl
                        ? `
                      <button
                        class="pill-action-btn"
                        style="background:rgba(16,185,129,0.22); border-color:rgba(16,185,129,0.7); color:#fff; justify-content:center;"
                        data-focusable="true"
                        data-focus-row="settings-row-2"
                        data-focus-id="settings-download-update-btn"
                        onclick="window.__applyAppUpdate()"
                      >
                        ${ICONS.download}
                        <span>${ota.downloading ? `Downloading ${ota.downloadProgress}%...` : "Update Now"}</span>
                      </button>
                    `
                        : ""
                    }
                  </div>
                `
                    : ""
                }

                ${
                  ota.downloading
                    ? `
                  <div style="display:flex; flex-direction:column; gap:5px;">
                    <div class="ota-progress-track">
                      <div class="ota-progress-fill" style="width:${ota.downloadProgress}%;"></div>
                    </div>
                    <div style="font-size:11.5px; color:#34d399; text-align:right;" class="tabular-nums">
                      ${ota.downloadProgress}% downloaded
                    </div>
                  </div>
                `
                    : ""
                }

                <button
                  class="section-link-btn"
                  style="justify-content:center;"
                  data-focusable="true"
                  data-focus-row="settings-row-3"
                  data-focus-id="settings-manual-toggle-btn"
                  onclick="window.__toggleManualOtaInput()"
                >
                  <span>${ota.showManualInput ? "Hide Manual Update URL" : "Manual Update URL"}</span>
                </button>

                ${
                  ota.showManualInput
                    ? `
                  <div style="display:flex; flex-direction:column; gap:8px;">
                    <input
                      id="settings-manual-url-input"
                      class="settings-input"
                      type="url"
                      value="${escapeAttr(ota.manualUrl)}"
                      placeholder="https://example.com/Rasagulla_v2.1.0.apk"
                      oninput="window.__updateManualOtaUrl(this.value)"
                    />
                    <button
                      class="pill-action-btn"
                      data-focusable="true"
                      data-focus-row="settings-row-4"
                      data-focus-id="settings-manual-download-btn"
                      onclick="window.__downloadFromManualUrl()"
                    >
                      ${ICONS.download}
                      <span>Download &amp; Install from Link</span>
                    </button>
                  </div>
                `
                    : ""
                }
              </div>
            `
            }
          </div>

          <!-- Right Column: My Library Backup, Cache Utilities + Playback Preferences -->
          <div class="settings-col">
            <div class="settings-section-card">
              <div style="font-size:15px; font-weight:700; color:#fff;">My Library &amp; Cache</div>

              <button
                class="pill-action-btn"
                style="justify-content:center;"
                data-focusable
                data-focus-row="settings-row-1"
                data-focus-id="settings-sync-custom-btn"
                onclick="window.__syncAllCustomShows()"
              >
                ${ICONS.refresh}
                <span>${state.syncingAllCustom ? "Syncing Custom Library..." : "Sync All Custom Library Shows"}</span>
              </button>

              <div style="display:flex; gap:8px; flex-wrap:wrap;">
                <button
                  class="pill-action-btn"
                  style="flex:1; justify-content:center;"
                  data-focusable
                  data-focus-row="settings-row-2"
                  data-focus-id="settings-export-backup-btn"
                  onclick="window.__exportLibraryBackupJson()"
                >
                  ${ICONS.download}
                  <span>Export Backup (JSON)</span>
                </button>

                <button
                  class="pill-action-btn"
                  style="flex:1; justify-content:center;"
                  data-focusable
                  data-focus-row="settings-row-2"
                  data-focus-id="settings-import-backup-btn"
                  onclick="window.__triggerImportLibraryBackupJson()"
                >
                  ${ICONS.upload}
                  <span>Import Backup (JSON)</span>
                </button>
                <input
                  id="rasagulla-import-backup-input"
                  type="file"
                  accept="application/json,.json"
                  style="display:none;"
                  onchange="window.__handleImportLibraryBackupFile(this)"
                />
              </div>

              <button
                class="pill-action-btn"
                style="justify-content:center;"
                data-focusable
                data-focus-row="settings-row-2b"
                data-focus-id="settings-clear-cache-btn"
                onclick="window.__clearThumbnailAndScraperCache()"
              >
                ${ICONS.shield}
                <span>Clear Thumbnail &amp; Scraper Cache</span>
              </button>
            </div>

            <div class="settings-section-card">
              <div style="font-size:15px; font-weight:700; color:#fff;">Playback &amp; Metadata</div>

              <div class="settings-pref-row">
                <div>
                  <div style="font-size:13px; font-weight:600; color:#fff;">Default Aspect Ratio</div>
                  <div style="font-size:11px; color:var(--text-secondary);">Fit (16:9), Fill, or Zoom</div>
                </div>
                <button
                  class="section-link-btn"
                  data-focusable
                  data-focus-row="settings-row-3"
                  data-focus-id="settings-aspect-pref-btn"
                  onclick="window.__cycleDefaultAspectMode()"
                >
                  <span>${aspectLabel}</span>
                </button>
              </div>

              <div class="settings-pref-row">
                <div>
                  <div style="font-size:13px; font-weight:600; color:#fff;">Auto-Next Binge Card</div>
                  <div style="font-size:11px; color:var(--text-secondary);">10s countdown before episode ends</div>
                </div>
                <button
                  class="section-link-btn"
                  data-focusable
                  data-focus-row="settings-row-4"
                  data-focus-id="settings-autonext-pref-btn"
                  onclick="window.__toggleAutoNextPref()"
                >
                  <span>${state.autoNextEnabled ? "On" : "Off"}</span>
                </button>
              </div>

              <div class="settings-pref-row">
                <div>
                  <div style="font-size:13px; font-weight:600; color:#fff;">Preferred Stream Quality</div>
                  <div style="font-size:11px; color:var(--text-secondary);">Applies to direct HLS streams</div>
                </div>
                <button
                  class="section-link-btn"
                  data-focusable
                  data-focus-row="settings-row-5"
                  data-focus-id="settings-quality-pref-btn"
                  onclick="window.__cyclePreferredQuality()"
                >
                  <span>${escapeHtml(state.preferredQuality || "1080p")}</span>
                </button>
              </div>

              <div class="settings-pref-row">
                <div>
                  <div style="font-size:13px; font-weight:600; color:#fff;">Show Stream Stats Overlay</div>
                  <div style="font-size:11px; color:var(--text-secondary);">Active source, resolution, buffer health &amp; mode</div>
                </div>
                <button
                  class="section-link-btn"
                  data-focusable
                  data-focus-row="settings-row-5b"
                  data-focus-id="settings-stream-stats-btn"
                  onclick="window.__toggleShowStreamStats()"
                >
                  <span>${state.showStreamStats ? "On" : "Off"}</span>
                </button>
              </div>

              <label style="font-size:11.5px; color:var(--text-secondary); display:flex; flex-direction:column; gap:6px; margin-top:4px;">
                <span>TMDB API Key / Read Access Token</span>
                <input
                  id="settings-tmdb-cred-input"
                  class="settings-input"
                  type="password"
                  value="${escapeAttr(state.tmdbCredential || "")}"
                  placeholder="Optional TMDB v3 key or v4 read token"
                  onchange="window.__updateTmdbCredential(this.value)"
                />
              </label>

              <div style="display:flex; align-items:center; gap:10px; margin-top:8px; flex-wrap:wrap;">
                <button
                  type="button"
                  class="section-link-btn"
                  data-focusable
                  data-focus-row="settings-row-6"
                  data-focus-id="settings-test-tmdb-btn"
                  onclick="window.__testTmdbConnection()"
                  ${tmdbTestState.testing ? "disabled" : ""}
                >
                  <span>${tmdbTestState.testing ? "Testing…" : "Test TMDB Connection"}</span>
                </button>
                ${
                  tmdbTestState.message
                    ? `<span style="font-size:11.5px; font-weight:600; color:${
                        tmdbTestState.ok ? "#34d399" : "#f87171"
                      };">${escapeHtml(tmdbTestState.message)}</span>`
                    : ""
                }
              </div>
            </div>
          </div>
        </div>
      </aside>
    </div>
  `;
}

window.__cycleDefaultAspectMode = function () {
  const order = ["fit", "fill", "zoom"];
  const next = order[(order.indexOf(state.defaultAspectMode || "fit") + 1) % order.length];
  state.defaultAspectMode = next;
  state.player.aspectMode = next;
  saveJsonStorage("rasagulla_aspect_mode_v1", next);
  renderApp();
};

window.__toggleAutoNextPref = function () {
  state.autoNextEnabled = !state.autoNextEnabled;
  saveJsonStorage("rasagulla_autonext_v1", state.autoNextEnabled);
  renderApp();
};

window.__cyclePreferredQuality = function () {
  const order = ["1080p", "720p", "480p", "Auto"];
  const next = order[(order.indexOf(state.preferredQuality || "1080p") + 1) % order.length];
  state.preferredQuality = next;
  state.player.selectedQuality = next;
  saveJsonStorage("rasagulla_pref_quality_v1", next);
  renderApp();
};

window.__toggleShowStreamStats = function () {
  state.showStreamStats = !state.showStreamStats;
  saveJsonStorage("rasagulla_show_stream_stats_v1", state.showStreamStats);
  updateStreamStatsOverlayInPlace();
  renderApp();
};

window.__openSettingsDrawer = function () {
  state.settingsDrawerOpen = true;
  pushModalHistoryState("settings");
  renderApp();
  setTimeout(() => {
    const btn =
      document.querySelector('[data-focus-id="settings-check-updates-btn"]') ||
      document.querySelector('[data-focus-id="settings-sync-custom-btn"]') ||
      document.querySelector('[data-focus-id="settings-close-btn"]');
    if (btn) applyTvFocus(btn, false);
  }, 40);
};

window.__closeSettingsDrawer = function (fromPopstate = false) {
  state.settingsDrawerOpen = false;
  if (!fromPopstate) popModalHistoryIfNeeded();
  renderApp();
};

window.__updateOtaRepo = function (val) {
  state.ota.repo = String(val || "").trim();
  saveJsonStorage("rasagulla_ota_repo_v1", state.ota.repo || DEFAULT_OTA_REPO);
};

window.__updateManualOtaUrl = function (val) {
  state.ota.manualUrl = String(val || "").trim();
  saveJsonStorage("rasagulla_ota_manual_url_v1", state.ota.manualUrl);
};

window.__toggleManualOtaInput = function () {
  state.ota.showManualInput = !state.ota.showManualInput;
  renderApp();
};

window.__resetOtaSource = function () {
  state.ota.repo = DEFAULT_OTA_REPO;
  state.ota.manualUrl = "";
  state.ota.latestRelease = null;
  state.ota.statusText = "Reset to default GitHub update source.";
  saveJsonStorage("rasagulla_ota_repo_v1", DEFAULT_OTA_REPO);
  saveJsonStorage("rasagulla_ota_manual_url_v1", "");
  renderApp();
};

async function checkForOtaUpdates({ silent = false, force = false } = {}) {
  if (state.ota.checking) return;
  if (!force) {
    try {
      const lastCheck = Number(localStorage.getItem(OTA_LAST_CHECK_KEY) || 0);
      if (lastCheck && Date.now() - lastCheck < OTA_CHECK_THROTTLE_MS) {
        return;
      }
    } catch (_) {}
  }
  if (typeof navigator !== "undefined" && navigator.onLine === false) {
    if (!silent) {
      state.ota.statusText = "Offline — connect to the internet to check for updates.";
      renderApp();
    }
    return;
  }

  const repo = (state.ota.repo || DEFAULT_OTA_REPO)
    .replace(/^https?:\/\/github\.com\//i, "")
    .replace(/\/+$/, "");
  if (!repo || !repo.includes("/")) {
    if (!silent) {
      state.ota.statusText = "Enter a valid GitHub repository in owner/repo format.";
      renderApp();
    }
    return;
  }

  state.ota.checking = true;
  if (!silent) {
    state.ota.statusText = `Checking ${repo} for latest release...`;
    renderApp();
  }

  try {
    try {
      localStorage.setItem(OTA_LAST_CHECK_KEY, String(Date.now()));
    } catch (_) {}

    let data = null;
    const resp = await fetch(`https://api.github.com/repos/${repo}/releases/latest`, {
      headers: { Accept: "application/vnd.github+json" },
    });
    if (resp.ok) {
      data = await resp.json();
    } else if (resp.status === 404) {
      const listResp = await fetch(`https://api.github.com/repos/${repo}/releases?per_page=10`, {
        headers: { Accept: "application/vnd.github+json" },
      });
      if (listResp.ok) {
        const list = await listResp.json();
        if (Array.isArray(list)) {
          data =
            list.find(
              (r) =>
                !r?.draft &&
                Array.isArray(r?.assets) &&
                r.assets.some((a) => /\.apk$/i.test(String(a?.name || "")))
            ) ||
            list.find((r) => !r?.draft) ||
            null;
        }
      }
      if (!data) {
        throw new Error("No published releases found yet.");
      }
    } else {
      throw new Error(`GitHub API HTTP ${resp.status}`);
    }

    const version = String(data.tag_name || data.name || "0.0.0").replace(/^v/i, "").trim();
    const assets = Array.isArray(data.assets) ? data.assets : [];
    const apkAsset =
      assets.find((a) => /^rasagulla.*\.apk$/i.test(String(a.name || ""))) ||
      assets.find((a) => /\.apk$/i.test(String(a.name || ""))) ||
      null;
    const publishedAtIso = String(data.published_at || data.created_at || "").trim();
    const publishedAtFormatted = formatReleasePublishedAt(publishedAtIso);
    const hasUpdate = compareSemver(version, APP_VERSION) > 0;
    const releaseObj = {
      version,
      hasUpdate,
      notes: String(data.body || "").slice(0, 600),
      apkUrl: apkAsset ? apkAsset.browser_download_url : "",
      apkName: apkAsset ? apkAsset.name : "",
      publishedAtIso,
      publishedAtFormatted,
      htmlUrl: data.html_url || "",
    };
    state.ota.latestRelease = releaseObj;
    const releaseLabel = formatReleaseDisplayLabel(releaseObj);
    if (hasUpdate) {
      state.ota.statusText = isNativePlatformRuntime()
        ? apkAsset
          ? `Update Available: ${releaseLabel}`
          : `Update ${releaseLabel} found, but no .apk asset was attached.`
        : `Update Available: ${releaseLabel}`;
    } else if (!silent) {
      state.ota.statusText = `You're up to date (v${APP_VERSION}).`;
    }
  } catch (err) {
    if (!silent) {
      state.ota.statusText = `Could not check updates: ${err?.message || "Network error"}`;
    }
  } finally {
    state.ota.checking = false;
    renderApp();
  }
}

window.__checkForOtaUpdates = function () {
  return checkForOtaUpdates({ silent: false, force: true });
};

window.__dismissUpdateBanner = function () {
  const ver = String(state.ota?.latestRelease?.version || "");
  if (ver) {
    state.ota.dismissedVersion = ver;
    saveJsonStorage(OTA_DISMISSED_VERSION_KEY, ver);
  }
  renderApp();
  setTimeout(() => {
    const homeTarget =
      document.querySelector(`[data-focus-id="ensemble-char-${state.heroIndex}"]`) ||
      document.querySelector('[data-focus-id="hero-primary-btn"]') ||
      document.querySelector("[data-focusable]");
    if (homeTarget) applyTvFocus(homeTarget, false);
  }, 40);
};

window.__applyAppUpdate = async function () {
  const rel = state.ota?.latestRelease;
  const targetVer = String(rel?.version || "latest");

  if (isNativePlatformRuntime()) {
    if (rel?.apkUrl) {
      return window.__downloadAndInstallApk(
        rel.apkUrl,
        rel.apkName || `Rasagulla-v${targetVer}.apk`
      );
    }
    showToast("No APK asset attached to this release — use Manual Update URL");
    return;
  }

  if (state.ota.applyingWebUpdate) return;
  state.ota.applyingWebUpdate = true;
  state.ota.statusText = `Updating to v${targetVer}...`;
  showToast(`Updating to v${targetVer}...`);
  renderApp();

  try {
    if ("serviceWorker" in navigator) {
      const regs = await navigator.serviceWorker.getRegistrations();
      await Promise.all(
        regs.map(async (reg) => {
          try {
            await reg.update();
          } catch (_) {}
          try {
            if (reg.waiting) {
              reg.waiting.postMessage({ type: "SKIP_WAITING" });
            }
          } catch (_) {}
        })
      );
    }
    if (typeof caches !== "undefined" && typeof caches.keys === "function") {
      const keys = await caches.keys();
      await Promise.all(keys.map((k) => caches.delete(k).catch(() => false)));
    }
  } catch (_) {}

  const nextUrl = new URL(window.location.href);
  nextUrl.searchParams.set("_updated", targetVer);
  nextUrl.searchParams.set("t", String(Date.now()));
  window.location.replace(nextUrl.toString());
};

window.__downloadAndInstallApk = async function (apkUrl, filename = "Rasagulla-Update.apk") {
  if (!apkUrl || !/^https?:\/\//i.test(apkUrl)) {
    showToast("Invalid APK download URL");
    return;
  }
  state.ota.downloading = true;
  state.ota.downloadProgress = 12;
  state.ota.statusText = `Downloading ${filename}...`;
  renderApp();

  try {
    if (window.AndroidBridge && typeof window.AndroidBridge.installApk === "function") {
      try {
        window.AndroidBridge.installApk(apkUrl, filename);
        state.ota.downloadProgress = 100;
        state.ota.statusText = "Android installer launched.";
        return;
      } catch (_) {}
    }

    const resp = await fetch(apkUrl);
    if (!resp.ok || !resp.body) throw new Error("Direct browser redirect");
    const total = Number(resp.headers.get("content-length") || 0);
    const reader = resp.body.getReader();
    const chunks = [];
    let received = 0;
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      chunks.push(value);
      received += value.length;
      if (total > 0) {
        state.ota.downloadProgress = Math.min(99, Math.round((received / total) * 100));
        renderApp();
      }
    }
    const blob = new Blob(chunks, { type: "application/vnd.android.package-archive" });
    const blobUrl = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = blobUrl;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(blobUrl), 15000);
    state.ota.downloadProgress = 100;
    state.ota.statusText = "APK downloaded! Open the downloaded file to install.";
    if (window.AndroidBridge && typeof window.AndroidBridge.installApk === "function") {
      try {
        window.AndroidBridge.installApk(apkUrl, filename);
      } catch (_) {}
    }
  } catch (_) {
    // CORS-protected GitHub release asset -> trigger native browser direct download
    const a = document.createElement("a");
    a.href = apkUrl;
    a.download = filename;
    a.rel = "noopener";
    document.body.appendChild(a);
    a.click();
    a.remove();
    state.ota.downloadProgress = 100;
    state.ota.statusText = "Download started in your browser.";
  } finally {
    state.ota.downloading = false;
    renderApp();
  }
};

window.__downloadFromManualUrl = function () {
  const url = (state.ota.manualUrl || "").trim();
  if (!/^https?:\/\//i.test(url)) {
    showToast("Enter a valid https:// APK URL");
    return;
  }
  const fname = url.split("/").pop()?.split("?")[0] || "Rasagulla-Manual-Update.apk";
  window.__downloadAndInstallApk(url, fname.endsWith(".apk") ? fname : `${fname}.apk`);
};

window.__updateTmdbCredential = function (val) {
  state.tmdbCredential = String(val || "").trim();
  saveJsonStorage("rasagulla_tmdb_cred_v1", state.tmdbCredential);
  tmdbTestState = { testing: false, ok: null, message: "" };
  tmdbLocalCache = {};
  try {
    localStorage.removeItem(TMDB_CACHE_KEY);
  } catch (_) {}
  showToast(state.tmdbCredential ? "TMDB key saved — refreshing artwork" : "TMDB override cleared");
  renderApp();
};

window.__testTmdbConnection = async function () {
  if (tmdbTestState.testing) return;
  const inputEl = document.getElementById("settings-tmdb-cred-input");
  if (inputEl && String(inputEl.value || "").trim() !== String(state.tmdbCredential || "").trim()) {
    state.tmdbCredential = String(inputEl.value || "").trim();
    saveJsonStorage("rasagulla_tmdb_cred_v1", state.tmdbCredential);
  }
  tmdbTestState = { testing: true, ok: null, message: "Testing Bigg Boss Tamil lookup…" };
  renderApp();
  try {
    const res = await fetchTmdbArtworkDirectOrProxy("Bigg Boss Tamil");
    if (res.configured === false) {
      tmdbTestState = {
        testing: false,
        ok: false,
        message: "No TMDB key configured. Enter your TMDB API key above to enable artwork lookups.",
      };
    } else if (res.found) {
      persistTmdbCacheEntry("Bigg Boss Tamil", {
        found: true,
        backdropUrl: res.backdropUrl,
        posterUrl: res.posterUrl,
      });
      tmdbTestState = {
        testing: false,
        ok: true,
        message: `Connected (${res.count || 1} matches, e.g. ${res.matchedName || "Bigg Boss Tamil"})`,
      };
    } else {
      tmdbTestState = {
        testing: false,
        ok: false,
        message: "Connected, but 0 matches returned for Bigg Boss Tamil.",
      };
    }
  } catch (err) {
    tmdbTestState = {
      testing: false,
      ok: false,
      message: String(err?.message || "TMDB request failed"),
    };
  }
  renderApp();
};

window.__exportLibraryBackupJson = function () {
  try {
    const stamp = new Date().toISOString().replace(/[:.]/g, "-").slice(0, 19);
    const backupPayload = {
      app: "Rasagulla",
      schemaVersion: 1,
      exportedAt: Date.now(),
      platform: isNativePlatformRuntime() ? "capacitor-apk" : "vercel-web",
      customLibrary: Array.isArray(state.customLibrary) ? state.customLibrary : [],
      myList: Array.isArray(state.myList) ? state.myList : [],
      watchHistory: state.watchHistory && typeof state.watchHistory === "object" ? state.watchHistory : {},
      preferences: {
        defaultAspectMode: state.defaultAspectMode || "fit",
        autoNextEnabled: Boolean(state.autoNextEnabled),
        preferredQuality: state.preferredQuality || "1080p",
      },
    };
    const jsonText = JSON.stringify(backupPayload, null, 2);
    const blob = new Blob([jsonText], { type: "application/json;charset=utf-8" });
    const dlUrl = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = dlUrl;
    a.download = `Rasagulla_Library_Backup_${stamp}.json`;
    document.body.appendChild(a);
    a.click();
    setTimeout(() => {
      URL.revokeObjectURL(dlUrl);
      a.remove();
    }, 300);
    showToast(`Exported ${backupPayload.customLibrary.length} custom shows & watch history`);
  } catch (err) {
    showToast(`Backup export failed: ${err?.message || "Unknown error"}`);
  }
};

window.__triggerImportLibraryBackupJson = function () {
  const input = document.getElementById("rasagulla-import-backup-input");
  if (input) {
    input.value = "";
    input.click();
  }
};

window.__handleImportLibraryBackupFile = function (inputEl) {
  const file = inputEl?.files?.[0];
  if (!file) return;
  const reader = new FileReader();
  reader.onload = () => {
    try {
      const parsed = JSON.parse(String(reader.result || "{}"));
      if (!parsed || typeof parsed !== "object") {
        throw new Error("Invalid JSON backup");
      }

      // 1. Merge Custom Library (supports both Web customLibrary & Android APK CustomLibraryShow format)
      const incomingShows = Array.isArray(parsed.customLibrary) ? parsed.customLibrary : [];
      const showMap = new Map((state.customLibrary || []).map((s) => [s.id || s.sourceUrl, s]));
      incomingShows.forEach((rawShow) => {
        if (!rawShow || typeof rawShow !== "object" || !rawShow.sourceUrl) return;
        const normalizedEpisodes = Array.isArray(rawShow.episodes)
          ? rawShow.episodes.map((ep, idx) => ({
              id: ep.id || `ep_${idx}_${Date.now()}`,
              title: ep.title || rawShow.title || `Episode ${idx + 1}`,
              episodePageUrl: ep.episodePageUrl || ep.url || rawShow.sourceUrl,
              url: ep.url || ep.episodePageUrl || rawShow.sourceUrl,
              date: ep.date || ep.dateStr || "1080p HD",
              thumbnailUrl: ep.thumbnailUrl || rawShow.coverArtwork || "",
              showName: ep.showName || ep.showTitle || rawShow.title || "Custom Show",
              isLiveStream: Boolean(ep.isLiveStream),
            }))
          : [];
        const normShow = {
          id: rawShow.id || `custom_${Math.abs(String(rawShow.sourceUrl).length)}_${Date.now()}`,
          title: rawShow.title || "Custom Show",
          needsUserTitle: Boolean(rawShow.needsUserTitle),
          channel: rawShow.channel || "Custom Library",
          coverArtwork: rawShow.coverArtwork || normalizedEpisodes[0]?.thumbnailUrl || "",
          sourceUrl: rawShow.sourceUrl,
          isLive: Boolean(rawShow.isLive),
          statusBadge: rawShow.statusBadge || (rawShow.isLive ? "Live Stream" : "Direct HD"),
          episodes: normalizedEpisodes,
          pagination: rawShow.pagination || {
            currentPage: 1,
            nextPageUrl: rawShow.nextPageUrl || null,
            pages: [],
          },
          updatedAt: Number(rawShow.updatedAt || Date.now()),
        };
        showMap.set(normShow.id, normShow);
      });
      state.customLibrary = Array.from(showMap.values()).sort(
        (a, b) => (b.updatedAt || 0) - (a.updatedAt || 0)
      );
      persistCustomLibraryLocalAndCloud();

      // 2. Merge My List / Watchlist
      const incomingList = Array.isArray(parsed.myList)
        ? parsed.myList
        : Array.isArray(parsed.watchlist)
        ? parsed.watchlist
        : [];
      const listIds = new Set((state.myList || []).map((x) => x.id));
      incomingList.forEach((item) => {
        if (!item || !item.id || listIds.has(item.id)) return;
        listIds.add(item.id);
        state.myList.push({
          id: item.id,
          title: item.title || "Saved Video",
          showName: item.showName || item.subtitle || "Tamil Cinema",
          date: item.date || "1080p HD",
          thumbnailUrl: item.thumbnailUrl || "",
          episodePageUrl: item.episodePageUrl || item.url || "",
          isLiveStream: Boolean(item.isLiveStream),
        });
      });
      saveJsonStorage("rasagulla_mylist_v3", state.myList);

      // 3. Merge Watch History (supports Web object map OR Android WatchHistoryItem[] array)
      if (Array.isArray(parsed.watchHistory)) {
        parsed.watchHistory.forEach((h) => {
          if (!h) return;
          const id = h.id || h.episodeUrl;
          if (!id) return;
          const durSec = h.durationSec || Math.floor((h.durationMs || 0) / 1000);
          const posSec = h.positionSec || Math.floor((h.positionMs || 0) / 1000);
          const ratio = durSec > 0 ? Math.min(1, posSec / durSec) : 0;
          const existing = state.watchHistory[id];
          if (!existing || (h.updatedAt || 0) >= (existing.updatedAt || 0)) {
            state.watchHistory[id] = {
              id,
              title: h.title || "Episode",
              showName: h.showName || h.showTitle || "Tamil TV",
              date: h.date || "1080p HD",
              thumbnailUrl: h.thumbnailUrl || "",
              episodePageUrl: h.episodePageUrl || h.episodeUrl || "",
              isLiveStream: false,
              positionSec: posSec,
              durationSec: durSec,
              progressRatio: ratio,
              watched: Boolean(h.watched || h.isWatched || ratio >= 0.9),
              updatedAt: Number(h.updatedAt || Date.now()),
            };
          }
        });
      } else if (parsed.watchHistory && typeof parsed.watchHistory === "object") {
        Object.entries(parsed.watchHistory).forEach(([id, entry]) => {
          if (!entry || !id) return;
          const existing = state.watchHistory[id];
          if (!existing || (entry.updatedAt || 0) >= (existing.updatedAt || 0)) {
            state.watchHistory[id] = entry;
          }
        });
      }
      saveJsonStorage("rasagulla_history_v3", state.watchHistory);

      // 4. Restore Preferences if present
      if (parsed.preferences && typeof parsed.preferences === "object") {
        const aspect = String(parsed.preferences.defaultAspectMode || "").toLowerCase();
        if (["fit", "fill", "zoom"].includes(aspect)) {
          state.defaultAspectMode = aspect;
          saveJsonStorage("rasagulla_aspect_mode_v1", aspect);
        }
        if (typeof parsed.preferences.autoNextEnabled === "boolean") {
          state.autoNextEnabled = parsed.preferences.autoNextEnabled;
          saveJsonStorage("rasagulla_autonext_v1", state.autoNextEnabled);
        }
        if (parsed.preferences.preferredQuality) {
          state.preferredQuality = parsed.preferences.preferredQuality;
          saveJsonStorage("rasagulla_pref_quality_v1", state.preferredQuality);
        }
      }

      renderApp();
      showToast(`Imported backup (${incomingShows.length} custom shows merged)`);
    } catch (err) {
      showToast(`Import failed: ${err?.message || "Invalid backup JSON"}`);
    }
  };
  reader.readAsText(file);
};

window.__clearThumbnailAndScraperCache = async function () {
  STREAM_PREFETCH_CACHE.clear();
  tmdbLocalCache = {};
  try {
    localStorage.removeItem(TMDB_CACHE_KEY);
  } catch (_) {}
  if (!isNativePlatformRuntime()) {
    try {
      await fetch("/api/catalog?clearCache=1&refresh=1");
    } catch (_) {}
  }
  showToast("Thumbnail, TMDB & scraper cache cleared — refreshing feeds...");
  fetchLiveCatalog(false, true);
};

// ============================================================================
// BOOTSTRAP APPLICATION
// ============================================================================

document.addEventListener("DOMContentLoaded", () => {
  syncWebModeClasses();
  if (isWebPlatformRuntime()) {
    try {
      const bootUrl = new URL(window.location.href);
      const updatedVer = bootUrl.searchParams.get("_updated");
      if (updatedVer) {
        bootUrl.searchParams.delete("_updated");
        bootUrl.searchParams.delete("t");
        window.history.replaceState(window.history.state, "", bootUrl.toString());
        setTimeout(() => showToast(`Updated to v${updatedVer}`), 500);
      }
    } catch (_) {}

    const hash = String(window.location.hash || "").replace(/^#/, "");
    if (hash.startsWith("shows/")) {
      const showName = decodeURIComponent(hash.slice(6));
      if (SHOW_METADATA[showName]) {
        state.activeTab = "shows";
        state.selectedShow = showName;
      }
    } else if (["home", "shows", "movies", "live", "mylist"].includes(hash)) {
      state.activeTab = hash;
    }
    pushWebRouteHistory(state.activeTab, state.activeTab === "shows" ? state.selectedShow : null, true);
    if ("serviceWorker" in navigator) {
      navigator.serviceWorker.register("/sw.js").catch(() => {});
    }
  }
  preloadAllSprites();
  renderApp();
  setupSpatialDpadNavigation();
  if (state.activeTab === "shows" && state.selectedShow) {
    autoSelectFirstPopulatedSeason(state.selectedShow);
  }
  hydrateCustomLibraryFromCloud();
  hydrateProgressFromCloud();
  fetchLiveCatalog(true);
  // Auto-update launch check strictly on Android / TV APK only (2 seconds after startup, once per session)
  if (isNativePlatformRuntime()) {
    setTimeout(() => {
      checkForOtaUpdates({ silent: true, force: true });
    }, 2000);
  }
});
