const PROGRESS_KEY = "rasagulla:watch_progress:v1";

function getUpstashConfig() {
  const url = process.env.UPSTASH_REDIS_REST_URL || process.env.KV_REST_API_URL || "";
  const token = process.env.UPSTASH_REDIS_REST_TOKEN || process.env.KV_REST_API_TOKEN || "";
  return url && token ? { url: url.replace(/\/+$/, ""), token } : null;
}

async function readUpstashProgress() {
  const cfg = getUpstashConfig();
  if (!cfg) return { storage: "local", history: {} };
  try {
    const resp = await fetch(`${cfg.url}/get/${encodeURIComponent(PROGRESS_KEY)}`, {
      headers: { Authorization: `Bearer ${cfg.token}` },
    });
    if (!resp.ok) return { storage: "local", history: {} };
    const data = await resp.json();
    if (!data?.result) return { storage: "upstash", history: {} };
    const parsed = typeof data.result === "string" ? JSON.parse(data.result) : data.result;
    return {
      storage: "upstash",
      history: parsed && typeof parsed === "object" ? parsed : {},
    };
  } catch {
    return { storage: "local", history: {} };
  }
}

async function writeUpstashProgress(historyObj) {
  const cfg = getUpstashConfig();
  if (!cfg) return { storage: "local", synced: false };
  try {
    const resp = await fetch(`${cfg.url}/set/${encodeURIComponent(PROGRESS_KEY)}`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${cfg.token}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify(historyObj || {}),
    });
    return { storage: "upstash", synced: resp.ok };
  } catch {
    return { storage: "local", synced: false };
  }
}

function readJsonBody(req) {
  if (req.body && typeof req.body === "object") return Promise.resolve(req.body);
  return new Promise((resolve) => {
    let raw = "";
    req.on("data", (c) => (raw += c));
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
  if (req.method === "OPTIONS") return res.status(200).end();

  if (req.method === "GET") {
    const data = await readUpstashProgress();
    return res.status(200).json({ ok: true, ...data });
  }

  if (req.method === "POST") {
    const body = await readJsonBody(req);
    const incoming = body?.history && typeof body.history === "object" ? body.history : null;
    const singleRaw = body?.entry || body?.item;
    const single = singleRaw && typeof singleRaw === "object" ? singleRaw : null;

    const existing = await readUpstashProgress();
    const merged = { ...(existing.history || {}) };

    if (incoming) {
      Object.entries(incoming).forEach(([k, v]) => {
        if (!v || typeof v !== "object") return;
        const prev = merged[k];
        if (!prev || (v.updatedAt || 0) >= (prev.updatedAt || 0)) {
          merged[k] = v;
        }
      });
    } else if (single && single.id) {
      merged[single.id] = single;
    }

    // Keep latest 80 tracked items
    const sortedEntries = Object.entries(merged)
      .sort((a, b) => (b[1]?.updatedAt || 0) - (a[1]?.updatedAt || 0))
      .slice(0, 80);
    const trimmed = Object.fromEntries(sortedEntries);
    const result = await writeUpstashProgress(trimmed);
    return res.status(200).json({ ok: true, ...result, history: trimmed });
  }

  if (req.method === "DELETE") {
    const result = await writeUpstashProgress({});
    return res.status(200).json({ ok: true, ...result, history: {} });
  }

  return res.status(405).json({ ok: false, error: "Method not allowed" });
};
