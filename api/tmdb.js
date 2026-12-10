// ============================================================================
// Rasagulla TMDB v3 Artwork Lookup Proxy with 7-Day Upstash / Memory Cache
// Resolves high-resolution TV show backdrops & posters for missing thumbnails.
// Credentials are read strictly from environment variables (Secrets panel) or
// optional runtime header from Settings > Playback & Metadata.
// ============================================================================

const TTL_SECONDS = 7 * 24 * 60 * 60; // 7 days
const TTL_MS = TTL_SECONDS * 1000;
const TMDB_IMAGE_BASE = "https://image.tmdb.org/t/p/w780";
const memoryCache = new Map();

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

function normalizeTmdbQuery(raw) {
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
  const envBearer = String(process.env.TMDB_READ_ACCESS_TOKEN || "").trim();
  const envKey = String(process.env.TMDB_API_KEY || "").trim();
  if (!isPlaceholderCredential(envBearer)) {
    return { bearer: envBearer, apiKey: "" };
  }
  if (!isPlaceholderCredential(envKey)) {
    const looksJwt = envKey.includes(".") || envKey.length > 48;
    return looksJwt ? { bearer: envKey, apiKey: "" } : { bearer: "", apiKey: envKey };
  }
  return { bearer: "", apiKey: "" };
}

function pickBestIndianOrTamilMatch(results) {
  if (!Array.isArray(results) || results.length === 0) return null;
  const withArt = results.filter((r) => r && (r.backdrop_path || r.poster_path));
  const pool = withArt.length > 0 ? withArt : results;

  const tamilExact = pool.find((r) => r.original_language === "ta");
  if (tamilExact) return tamilExact;

  const indianOrigin = pool.find(
    (r) => Array.isArray(r.origin_country) && r.origin_country.includes("IN")
  );
  if (indianOrigin) return indianOrigin;

  return pool[0] || null;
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
  const cleanQuery = normalizeTmdbQuery(rawTitle);
  if (!cleanQuery) {
    return res.status(400).json({ ok: false, found: false, error: "Missing title parameter" });
  }

  const slug = toCacheSlug(cleanQuery);
  const cacheKey = `rasagulla:tmdb:v1:${slug}`;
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
        memoryCache.set(cacheKey, { cachedAt: Date.now(), payload: parsed });
        return res.status(200).json({ ...parsed, cached: "upstash" });
      } catch (_) {}
    }
  }

  // 3. Resolve TMDB credentials from env or Settings header
  const { bearer, apiKey } = resolveTmdbCredential(req);
  if (!bearer && !apiKey) {
    return res.status(200).json({
      ok: true,
      found: false,
      configured: false,
      query: cleanQuery,
      backdropUrl: null,
      posterUrl: null,
    });
  }

  try {
    const params = new URLSearchParams({
      query: cleanQuery,
      include_adult: "false",
      page: "1",
    });
    if (!bearer && apiKey) {
      params.set("api_key", apiKey);
    }

    const endpoint = `https://api.themoviedb.org/3/search/tv?${params.toString()}`;
    const headers = { Accept: "application/json" };
    if (bearer) {
      headers.Authorization = `Bearer ${bearer}`;
    }

    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 7000);
    const resp = await fetch(endpoint, { headers, signal: controller.signal });
    clearTimeout(timer);

    if (!resp.ok) {
      return res.status(200).json({
        ok: false,
        found: false,
        configured: true,
        query: cleanQuery,
        status: resp.status,
        backdropUrl: null,
        posterUrl: null,
      });
    }

    const data = await resp.json();
    const match = pickBestIndianOrTamilMatch(data?.results);
    const backdropUrl = match?.backdrop_path ? `${TMDB_IMAGE_BASE}${match.backdrop_path}` : null;
    const posterUrl = match?.poster_path ? `${TMDB_IMAGE_BASE}${match.poster_path}` : null;

    const payload = {
      ok: true,
      configured: true,
      found: Boolean(backdropUrl || posterUrl),
      query: cleanQuery,
      tmdbId: match?.id || null,
      matchedName: match?.name || match?.original_name || null,
      backdropUrl,
      posterUrl,
      cachedAt: Date.now(),
    };

    // Persist both positive AND negative results for 7 days
    memoryCache.set(cacheKey, { cachedAt: Date.now(), payload });
    await upstashCommand(["SET", cacheKey, JSON.stringify(payload), "EX", String(TTL_SECONDS)]);

    return res.status(200).json({ ...payload, cached: "live" });
  } catch (err) {
    return res.status(200).json({
      ok: false,
      found: false,
      configured: true,
      query: cleanQuery,
      error: String(err?.message || "TMDB lookup failed"),
      backdropUrl: null,
      posterUrl: null,
    });
  }
};
