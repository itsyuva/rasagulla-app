const catalogHandler = require("./catalog");
const { extractUniversalLibraryItem, resolveUniversalStreams } = require("./universalExtractor");

const UPSTASH_URL = process.env.UPSTASH_REDIS_REST_URL || "";
const UPSTASH_TOKEN = process.env.UPSTASH_REDIS_REST_TOKEN || "";
const REDIS_KEY = "rasagulla:custom_library:v1";

function isUpstashConfigured() {
  return Boolean(UPSTASH_URL && UPSTASH_TOKEN);
}

async function redisCommand(commandArgs) {
  if (!isUpstashConfigured()) return null;
  const resp = await fetch(UPSTASH_URL, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${UPSTASH_TOKEN}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify(commandArgs),
  });
  if (!resp.ok) return null;
  const data = await resp.json();
  return data?.result ?? null;
}

async function loadCloudCustomShows() {
  if (!isUpstashConfigured()) return null;
  try {
    const raw = await redisCommand(["GET", REDIS_KEY]);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

async function saveCloudCustomShows(shows) {
  if (!isUpstashConfigured()) return false;
  try {
    await redisCommand(["SET", REDIS_KEY, JSON.stringify(shows)]);
    return true;
  } catch {
    return false;
  }
}

async function parseRequestBody(req) {
  if (req.body && typeof req.body === "object") return req.body;
  if (typeof req.body === "string") {
    try {
      return JSON.parse(req.body);
    } catch {
      return {};
    }
  }
  return new Promise((resolve) => {
    let raw = "";
    req.on("data", (chunk) => {
      raw += chunk;
      if (raw.length > 512 * 1024) raw = raw.slice(0, 512 * 1024);
    });
    req.on("end", () => {
      try {
        resolve(raw ? JSON.parse(raw) : {});
      } catch {
        resolve({});
      }
    });
    req.on("error", () => resolve({}));
  });
}

module.exports = async function handler(req, res) {
  res.setHeader("Access-Control-Allow-Origin", "*");
  res.setHeader("Access-Control-Allow-Methods", "GET,POST,DELETE,OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type");
  if (req.method === "OPTIONS") {
    return res.status(200).end();
  }

  const action = (req.query?.action || "").trim();

  // Fast server-side stream resolver for Web playback fallback
  if (action === "resolve-stream") {
    const body = req.method === "POST" ? await parseRequestBody(req) : {};
    const targetUrl = String(body.url || req.query?.url || "").trim();
    if (!targetUrl || !/^https?:\/\//i.test(targetUrl)) {
      return res.status(400).json({ ok: false, error: "Please provide a valid http(s) URL." });
    }
    try {
      const resolved = await resolveUniversalStreams(targetUrl, {
        referer: String(body.referer || "").trim(),
      });
      return res.status(200).json({
        ok: true,
        sources: Array.isArray(resolved?.sources) ? resolved.sources : [],
        stage: resolved?.stage || "unknown",
        isLive: Boolean(resolved?.isLive),
        title: resolved?.title || "",
        thumbnailUrl: resolved?.thumbnailUrl || "",
      });
    } catch (err) {
      return res.status(500).json({ ok: false, error: String(err?.message || "Stream resolution failed") });
    }
  }

  // Extract a URL dynamically via Universal 5-Stage Extractor
  if (action === "extract") {
    const body = req.method === "POST" ? await parseRequestBody(req) : {};
    const targetUrl = String(body.url || req.query?.url || "").trim();
    const fallbackIndex = Number(body.fallbackIndex || body.index || req.query?.index || 1) || 1;
    if (!targetUrl || !/^https?:\/\//i.test(targetUrl)) {
      return res.status(400).json({ ok: false, error: "Please provide a valid http(s) URL." });
    }
    try {
      const customShow = await extractUniversalLibraryItem(
        targetUrl,
        fallbackIndex,
        (u) => catalogHandler.scrapeDynamicShow(u)
      );
      return res.status(200).json({ ok: true, show: customShow });
    } catch (err) {
      return res.status(500).json({ ok: false, error: String(err?.message || "Extraction failed") });
    }
  }

  // GET: fetch persisted Custom Library from Upstash Redis when configured
  if (req.method === "GET") {
    const cloudShows = await loadCloudCustomShows();
    return res.status(200).json({
      ok: true,
      storage: cloudShows !== null ? "upstash" : "local",
      shows: cloudShows || [],
    });
  }

  // POST: save/upsert Custom Library shows to Upstash Redis when configured
  if (req.method === "POST") {
    const body = await parseRequestBody(req);
    const incomingShows = Array.isArray(body.shows)
      ? body.shows
      : body.show
      ? [body.show]
      : [];
    if (!isUpstashConfigured()) {
      return res.status(200).json({ ok: true, storage: "local", shows: incomingShows });
    }
    const existing = (await loadCloudCustomShows()) || [];
    const byId = new Map(existing.map((s) => [s.id, s]));
    incomingShows.forEach((s) => {
      if (s && s.id) byId.set(s.id, s);
    });
    const merged = Array.from(byId.values()).sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0));
    await saveCloudCustomShows(merged);
    return res.status(200).json({ ok: true, storage: "upstash", shows: merged });
  }

  // DELETE: remove a show by id
  if (req.method === "DELETE") {
    const targetId = String(req.query?.id || "").trim();
    if (!isUpstashConfigured() || !targetId) {
      return res.status(200).json({ ok: true, storage: isUpstashConfigured() ? "upstash" : "local" });
    }
    const existing = (await loadCloudCustomShows()) || [];
    const filtered = existing.filter((s) => s.id !== targetId);
    await saveCloudCustomShows(filtered);
    return res.status(200).json({ ok: true, storage: "upstash", shows: filtered });
  }

  return res.status(405).json({ ok: false, error: "Method not allowed" });
};
