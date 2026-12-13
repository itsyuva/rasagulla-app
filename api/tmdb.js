// ============================================================================
// Rasagulla TMDB v3 Artwork Lookup Proxy with 7-Day Upstash / Memory Cache
// Resolves high-resolution TV show backdrops & posters for missing thumbnails.
// Credentials are read strictly from environment variables (Secrets panel) or
// optional runtime header from Settings > Playback & Metadata.
// ============================================================================

const TTL_SECONDS = 7 * 24 * 60 * 60; // 7 days
const TTL_MS = TTL_SECONDS * 1000;
const TMDB_BACKDROP_BASE = "https://image.tmdb.org/t/p/w1280";
const TMDB_POSTER_BASE = "https://image.tmdb.org/t/p/w500";
const MAX_MEMORY_CACHE = 250;
const memoryCache = new Map();

function setMemoryCache(key, value) {
  if (memoryCache.has(key)) memoryCache.delete(key);
  memoryCache.set(key, value);
  while (memoryCache.size > MAX_MEMORY_CACHE) {
    const oldest = memoryCache.keys().next().value;
    if (oldest === undefined) break;
    memoryCache.delete(oldest);
  }
}

function getUpstashConfig() {
  const url = process.env.UPSTASH_REDIS_REST_URL || process.env.KV_REST_API_URL || "";
  const token = process.env.UPSTASH_REDIS_REST_TOKEN || process.env.KV_REST_API_TOKEN || "";
  return url && token ? { url: url.replace(/\/+$/, ""), token } : null;
}

async function upstashCommand(args) {
  const cfg = getUpstashConfig();
  if (!cfg) return null;
  try {
    const resp = await fetch(cfg.url, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${cfg.token}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify(args),
    });
    if (!resp.ok) return null;
    const data = await resp.json();
    return data ? data.result : null;
  } catch (_) {
    return null;
  }
}

const TMDB_SHOW_ALIASES = {
  "saregamapa seniors": "Sa Re Ga Ma Pa",
  "super singer season 12": "Super Singer",
  "tamizha tamizha s3": "Tamizha Tamizha",
  "bigg boss tamil": "Bigg Boss Tamil",
  "cooku with comali": "Cooku with Comali",
  "neeya naana": "Neeya Naana",
  "tamil idol": "Tamil Idol",
};

function normalizeTmdbMovieQuery(raw) {
  let clean = String(raw || "").trim();
  if (!clean) return "";
  clean = clean
    .replace(/\[[^\]]*\]/g, " ")
    .replace(/\(\s*(?:19|20)\d{2}\s*\)/g, " ")
    .replace(
      /\b(?:19|20)\d{2}\b|\b(?:hdrip|web-dl|webrip|bluray|dvdscr|pre-?dvd|hdtc|camrip|1080p|720p|480p|x264|x265|hevc|aac|esub|hq|full|movie|watch|online|free|tamil|telugu|hindi|malayalam|kannada|dubbed)\b/gi,
      " "
    )
    .replace(/[|•–—:()[\]]+/g, " ")
    .replace(/\s+/g, " ")
    .trim();
  return clean;
}

function normalizeTmdbQuery(raw, searchType = "tv") {
  if (searchType === "movie") return normalizeTmdbMovieQuery(raw);
  let clean = String(raw || "").trim();
  if (!clean) return "";
  clean = clean
    // Strip dates like 10-12-2026, 2026-12-10, 10/12/2026
    .replace(/\b\d{1,4}[-/]\d{1,2}[-/]\d{2,4}\b/g, " ")
    // Strip season numbers: Season 12, S12, S03, Part 2
    .replace(/\b(?:season|series|s)\s*\d+\b/gi, " ")
    .replace(/\b(?:ep|episode)\s*\d+\b/gi, " ")
    // Strip channel names & suffixes
    .replace(
      /\b(?:vijay\s*tv|star\s*vijay|zee\s*tamil|sun\s*tv|sony\s*vizha|colors\s*tamil|kalaignar\s*tv|tamil\s*dhool|tamildhool|live\s*24\/?7|watch\s*online|full\s*episode|show|promo)\b/gi,
      " "
    )
    // Strip punctuation & collapse whitespace
    .replace(/[|•–—:()[\]]+/g, " ")
    .replace(/\s+/g, " ")
    .trim();
  return clean;
}

function resolveTmdbQueryAlias(raw, searchType = "tv") {
  if (searchType === "movie") {
    return normalizeTmdbMovieQuery(raw);
  }
  const lowered = String(raw || "").trim().toLowerCase().replace(/\s+/g, " ");
  if (TMDB_SHOW_ALIASES[lowered]) return TMDB_SHOW_ALIASES[lowered];
  const normalized = normalizeTmdbQuery(raw, "tv");
  const normLower = normalized.toLowerCase();
  if (TMDB_SHOW_ALIASES[normLower]) return TMDB_SHOW_ALIASES[normLower];
  if (normLower.includes("saregamapa") || normLower.includes("sa re ga ma pa")) return "Sa Re Ga Ma Pa";
  if (normLower.includes("super singer")) return "Super Singer";
  if (normLower.includes("tamizha tamizha")) return "Tamizha Tamizha";
  return normalized;
}

function toCacheSlug(normalized) {
  return normalized
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "")
    .slice(0, 80);
}

function isPlaceholderCredential(val) {
  const s = String(val || "").trim();
  if (!s) return true;
  if (s.endsWith("_DEFAULT_VALUE") || s === "YOUR_TMDB_API_KEY" || s === "placeholder") return true;
  return false;
}

function resolveTmdbCredential(req) {
  const headerToken = String(req.headers["x-tmdb-token"] || "").trim();
  const headerKey = String(req.headers["x-tmdb-key"] || "").trim();
  if (!isPlaceholderCredential(headerToken)) {
    const looksJwt = headerToken.includes(".") || headerToken.length > 48;
    return looksJwt ? { bearer: headerToken, apiKey: "" } : { bearer: "", apiKey: headerToken };
  }
  if (!isPlaceholderCredential(headerKey)) {
    const looksJwt = headerKey.includes(".") || headerKey.length > 48;
    return looksJwt ? { bearer: headerKey, apiKey: "" } : { bearer: "", apiKey: headerKey };
  }
  const envBearer = String(
    process.env.TMDB_READ_ACCESS_TOKEN || process.env.TMDB_READ_TOKEN || ""
  ).trim();
  const envKey = String(
    process.env.TMDB_API_KEY ||
      process.env.VITE_TMDB_API_KEY ||
      process.env.NEXT_PUBLIC_TMDB_API_KEY ||
      ""
  ).trim();
  if (!isPlaceholderCredential(envBearer)) {
    return { bearer: envBearer, apiKey: "" };
  }
  if (!isPlaceholderCredential(envKey)) {
    const looksJwt = envKey.includes(".") || envKey.length > 48;
    return looksJwt ? { bearer: envKey, apiKey: "" } : { bearer: "", apiKey: envKey };
  }
  return { bearer: "", apiKey: "" };
}

function pickBestIndianOrTamilMatch(results, requireRegional) {
  if (!Array.isArray(results) || results.length === 0) return null;
  const withArt = results.filter((r) => r && (r.backdrop_path || r.poster_path));
  if (withArt.length === 0) return null;

  const tamilExact = withArt.find((r) => String(r.original_language || "").toLowerCase() === "ta");
  if (tamilExact) return tamilExact;

  const indianOrigin = withArt.find(
    (r) => Array.isArray(r.origin_country) && r.origin_country.includes("IN")
  );
  if (indianOrigin) return indianOrigin;

  if (requireRegional) return null;
  return withArt[0] || null;
}

async function queryTmdbSearch(cleanQuery, { bearer, apiKey }, languageParam, searchType = "tv") {
  const pathSegment = searchType === "movie" ? "movie" : "tv";
  const params = new URLSearchParams({
    query: cleanQuery,
    include_adult: "false",
    page: "1",
  });
  if (languageParam) params.set("language", languageParam);
  if (!bearer && apiKey) {
    params.set("api_key", apiKey);
  }
  const endpoint = `https://api.themoviedb.org/3/search/${pathSegment}?${params.toString()}`;
  const headers = { Accept: "application/json" };
  if (bearer) headers.Authorization = `Bearer ${bearer}`;

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 7000);
  try {
    const resp = await fetch(endpoint, { headers, signal: controller.signal });
    const data = await resp.json().catch(() => ({}));
    return { ok: resp.ok, status: resp.status, results: Array.isArray(data?.results) ? data.results : [] };
  } finally {
    clearTimeout(timer);
  }
}

module.exports = async function tmdbHandler(req, res) {
  res.setHeader("Access-Control-Allow-Origin", "*");
  res.setHeader("Access-Control-Allow-Methods", "GET, OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type, X-TMDB-Token, X-TMDB-Key");
  res.setHeader("Cache-Control", "public, max-age=3600");

  if (req.method === "OPTIONS") {
    return res.status(200).end();
  }

  const rawTitle = String(req.query?.title || req.query?.query || "").trim();
  const rawType = String(req.query?.type || "").trim().toLowerCase();
  const isMovieFlag =
    rawType === "movie" ||
    String(req.query?.isMovie || "").trim() === "1" ||
    String(req.query?.isMovie || "").trim().toLowerCase() === "true";
  const searchType = isMovieFlag ? "movie" : "tv";
  const cleanQuery = resolveTmdbQueryAlias(rawTitle, searchType);
  if (!cleanQuery) {
    return res.status(400).json({ ok: false, found: false, error: "Missing title parameter" });
  }

  const slug = toCacheSlug(cleanQuery);
  const cacheKey = `rasagulla:tmdb:v3:${searchType}:${slug}`;
  const bypassCache = req.query?.refresh === "1";

  // 1. Check in-memory cache first
  if (!bypassCache && memoryCache.has(cacheKey)) {
    const entry = memoryCache.get(cacheKey);
    if (entry && Date.now() - entry.cachedAt < TTL_MS) {
      return res.status(200).json({ ...entry.payload, cached: "memory" });
    }
    memoryCache.delete(cacheKey);
  }

  // 2. Check Upstash Redis/KV cache (7-day TTL)
  if (!bypassCache) {
    const remoteRaw = await upstashCommand(["GET", cacheKey]);
    if (typeof remoteRaw === "string" && remoteRaw.startsWith("{")) {
      try {
        const parsed = JSON.parse(remoteRaw);
        setMemoryCache(cacheKey, { cachedAt: Date.now(), payload: parsed });
        return res.status(200).json({ ...parsed, cached: "upstash" });
      } catch (_) {}
    }
  }

  // 3. Resolve TMDB credentials from env or Settings header
  const creds = resolveTmdbCredential(req);
  if (!creds.bearer && !creds.apiKey) {
    return res.status(200).json({
      ok: true,
      found: false,
      configured: false,
      type: searchType,
      query: cleanQuery,
      backdropUrl: null,
      posterUrl: null,
    });
  }

  try {
    // Pass 1: Tamil / Indian prioritized lookup
    const pass1 = await queryTmdbSearch(cleanQuery, creds, "ta-IN", searchType);
    if (!pass1.ok) {
      return res.status(200).json({
        ok: false,
        found: false,
        configured: true,
        type: searchType,
        query: cleanQuery,
        status: pass1.status,
        backdropUrl: null,
        posterUrl: null,
      });
    }

    let match = pickBestIndianOrTamilMatch(pass1.results, true);
    // Pass 2: Relaxed retry without language/regional filter if Pass 1 had 0 valid image matches
    if (!match) {
      const pass2 = await queryTmdbSearch(cleanQuery, creds, "", searchType);
      if (pass2.ok) {
        match = pickBestIndianOrTamilMatch(pass2.results, false);
      }
      if (!match) {
        match = pickBestIndianOrTamilMatch(pass1.results, false);
      }
    }

    const backdropUrl = match?.backdrop_path ? `${TMDB_BACKDROP_BASE}${match.backdrop_path}` : null;
    const posterUrl = match?.poster_path ? `${TMDB_POSTER_BASE}${match.poster_path}` : null;

    const payload = {
      ok: true,
      configured: true,
      type: searchType,
      found: Boolean(backdropUrl || posterUrl),
      query: cleanQuery,
      tmdbId: match?.id || null,
      matchedName: match?.title || match?.original_title || match?.name || match?.original_name || null,
      backdropUrl,
      posterUrl,
      isPosterFallback: !backdropUrl && Boolean(posterUrl),
      cachedAt: Date.now(),
    };

    // Persist both positive AND negative results for 7 days
    setMemoryCache(cacheKey, { cachedAt: Date.now(), payload });
    await upstashCommand(["SET", cacheKey, JSON.stringify(payload), "EX", String(TTL_SECONDS)]);

    return res.status(200).json({ ...payload, cached: "live" });
  } catch (err) {
    return res.status(200).json({
      ok: false,
      found: false,
      configured: true,
      type: searchType,
      query: cleanQuery,
      error: String(err?.message || "TMDB lookup failed"),
      backdropUrl: null,
      posterUrl: null,
    });
  }
};
