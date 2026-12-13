const dns = require("node:dns").promises;
const net = require("node:net");

const USER_AGENT =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36";
const MAX_IMAGE_BYTES = 8 * 1024 * 1024;
const MAX_REDIRECTS = 3;

function isPrivateOrReservedIp(ip) {
  if (!ip) return true;
  const cleaned = String(ip).trim().toLowerCase();
  if (cleaned === "::1" || cleaned === "::") return true;
  if (cleaned.startsWith("::ffff:")) {
    return isPrivateOrReservedIp(cleaned.slice(7));
  }
  const ipType = net.isIP(cleaned);
  if (ipType === 4) {
    const parts = cleaned.split(".").map((n) => parseInt(n, 10));
    if (parts.length !== 4 || parts.some((n) => Number.isNaN(n) || n < 0 || n > 255)) return true;
    const [a, b] = parts;
    if (a === 0 || a === 10 || a === 127) return true;
    if (a === 169 && b === 254) return true;
    if (a === 172 && b >= 16 && b <= 31) return true;
    if (a === 192 && b === 168) return true;
    if (a === 100 && b >= 64 && b <= 127) return true;
    if (a >= 224) return true;
    return false;
  }
  if (ipType === 6) {
    if (cleaned.startsWith("fc") || cleaned.startsWith("fd") || cleaned.startsWith("fe80")) return true;
    return false;
  }
  return true;
}

async function assertPublicImageUrl(rawUrl) {
  let parsed;
  try {
    parsed = new URL(rawUrl);
  } catch {
    throw new Error("Invalid URL");
  }
  if (parsed.protocol !== "http:" && parsed.protocol !== "https:") {
    throw new Error("Unsupported protocol");
  }
  const host = parsed.hostname.toLowerCase();
  if (
    !host ||
    host === "localhost" ||
    host.endsWith(".localhost") ||
    host.endsWith(".local") ||
    host.endsWith(".internal") ||
    host === "metadata.google.internal"
  ) {
    throw new Error("Blocked internal hostname");
  }
  if (net.isIP(host)) {
    if (isPrivateOrReservedIp(host)) throw new Error("Blocked private IP");
    return parsed;
  }
  const lookups = await dns.lookup(host, { all: true, verbatim: true }).catch(() => []);
  if (!lookups.length) throw new Error("DNS resolution failed");
  for (const record of lookups) {
    if (isPrivateOrReservedIp(record.address)) {
      throw new Error("Blocked private DNS target");
    }
  }
  return parsed;
}

async function fetchPublicImage(urlStr, headers, timeoutMs) {
  let current = urlStr;
  for (let hop = 0; hop <= MAX_REDIRECTS; hop += 1) {
    await assertPublicImageUrl(current);
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs);
    try {
      const resp = await fetch(current, {
        headers,
        redirect: "manual",
        signal: controller.signal,
      });
      if (resp.status >= 300 && resp.status < 400) {
        const location = resp.headers.get("location");
        if (!location) return resp;
        current = new URL(location, current).toString();
        continue;
      }
      return resp;
    } finally {
      clearTimeout(timer);
    }
  }
  throw new Error("Too many redirects");
}

function generateJuicyGlassTileSvg(title = "Rasagulla", subtitle = "TAMIL HD") {
  const safeTitle = String(title || "Rasagulla")
    .replace(/[&<>'"]/g, "")
    .slice(0, 38);
  const safeSub = String(subtitle || "TAMIL HD")
    .replace(/[&<>'"]/g, "")
    .slice(0, 28);

  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 640 360" width="640" height="360">
    <defs>
      <linearGradient id="bg" x1="0%" y1="0%" x2="100%" y2="100%">
        <stop offset="0%" stop-color="#0E111A"/>
        <stop offset="55%" stop-color="#050609"/>
        <stop offset="100%" stop-color="#190B14"/>
      </linearGradient>
      <radialGradient id="glow" cx="80%" cy="22%" r="65%">
        <stop offset="0%" stop-color="#FF4D4F" stop-opacity="0.28"/>
        <stop offset="100%" stop-color="#000000" stop-opacity="0"/>
      </radialGradient>
    </defs>
    <rect width="640" height="360" fill="url(#bg)"/>
    <rect width="640" height="360" fill="url(#glow)"/>
    <rect x="28" y="28" width="168" height="30" rx="15" fill="rgba(255,255,255,0.10)" stroke="rgba(255,255,255,0.20)"/>
    <text x="112" y="48" fill="#FFFFFF" font-family="-apple-system, BlinkMacSystemFont, Inter, sans-serif" font-size="12" font-weight="600" text-anchor="middle" letter-spacing="0.8">${safeSub}</text>
    <text x="32" y="316" fill="#FFFFFF" font-family="-apple-system, BlinkMacSystemFont, Inter, sans-serif" font-size="25" font-weight="700">${safeTitle}</text>
  </svg>`;
}

function resolveReferer(rawUrl, explicitRef) {
  if (explicitRef && /^https?:\/\//i.test(explicitRef)) {
    try {
      return `${new URL(explicitRef).origin}/`;
    } catch {}
  }
  if (/tamildhool/i.test(rawUrl)) return "https://www.tamildhool.tech/";
  if (/tamilsiragu/i.test(rawUrl)) return "https://tamilsiragu.com/";
  if (/5movierulz/i.test(rawUrl)) return "https://www.5movierulz.mortgage/";
  if (/1tamilcrow/i.test(rawUrl)) return "https://www.1tamilcrow.net/";
  if (/arivumani/i.test(rawUrl)) return "https://arivumani.net/";
  try {
    return `${new URL(rawUrl).origin}/`;
  } catch {
    return "https://arivumani.net/";
  }
}

function sendFailure(res, { allowSvgFallback, title, show, status = 404, error = "Image unavailable" }) {
  if (allowSvgFallback) {
    res.setHeader("Content-Type", "image/svg+xml; charset=utf-8");
    res.setHeader("Cache-Control", "public, max-age=3600");
    return res.status(200).send(generateJuicyGlassTileSvg(title, show));
  }
  res.setHeader("Cache-Control", "public, max-age=300");
  return res.status(status).json({ ok: false, error });
}

module.exports = async function handler(req, res) {
  res.setHeader("Access-Control-Allow-Origin", "*");
  const rawUrl = String(req.query?.url || "").trim();
  const explicitRef = String(req.query?.ref || "").trim();
  const title = req.query?.title || "Rasagulla";
  const show = req.query?.show || "1080P HD";
  const allowSvgFallback = String(req.query?.fallback || "").toLowerCase() === "svg";

  if (!rawUrl || !/^https?:\/\//i.test(rawUrl)) {
    return sendFailure(res, { allowSvgFallback, title, show, status: 400, error: "Invalid image URL" });
  }

  try {
    await assertPublicImageUrl(rawUrl);
  } catch (err) {
    return sendFailure(res, {
      allowSvgFallback,
      title,
      show,
      status: 403,
      error: String(err?.message || "Blocked image URL"),
    });
  }

  const referer = resolveReferer(rawUrl, explicitRef);
  const httpsAttemptUrl = rawUrl.startsWith("http://") ? rawUrl.replace(/^http:\/\//i, "https://") : rawUrl;
  const candidateUrls = httpsAttemptUrl !== rawUrl ? [httpsAttemptUrl, rawUrl] : [rawUrl];

  try {
    let upstream = null;
    for (const candidate of candidateUrls) {
      // Attempt 1: Direct upstream with site Referer
      upstream = await fetchPublicImage(
        candidate,
        {
          "User-Agent": USER_AGENT,
          Referer: referer,
          Accept: "image/avif,image/webp,image/apng,image/*,*/*;q=0.8",
        },
        4500
      ).catch(() => null);

      const ct1 = (upstream?.headers?.get("content-type") || "").toLowerCase();
      if (upstream && upstream.ok && ct1.startsWith("image/")) break;

      // Attempt 2: Retry without Referer for strict origin/hotlink checks
      upstream = await fetchPublicImage(
        candidate,
        {
          "User-Agent": USER_AGENT,
          Accept: "image/avif,image/webp,image/apng,image/*,*/*;q=0.8",
        },
        4000
      ).catch(() => null);

      const ct2 = (upstream?.headers?.get("content-type") || "").toLowerCase();
      if (upstream && upstream.ok && ct2.startsWith("image/")) break;
      upstream = null;
    }

    if (!upstream) {
      // Attempt 3: wsrv.nl edge image relay
      const wsrvResp = await fetchPublicImage(
        `https://wsrv.nl/?url=${encodeURIComponent(rawUrl)}&w=640&q=82`,
        {
          "User-Agent": USER_AGENT,
          Accept: "image/avif,image/webp,image/apng,image/*,*/*;q=0.8",
        },
        4500
      ).catch(() => null);
      const wsrvCt = (wsrvResp?.headers?.get("content-type") || "").toLowerCase();
      if (wsrvResp && wsrvResp.ok && wsrvCt.startsWith("image/")) {
        upstream = wsrvResp;
      }
    }

    const contentType = (upstream?.headers?.get("content-type") || "").toLowerCase();
    if (!upstream || !upstream.ok || !contentType.startsWith("image/")) {
      return sendFailure(res, { allowSvgFallback, title, show, status: 404, error: "Upstream image unavailable" });
    }

    const arrayBuffer = await upstream.arrayBuffer();
    if (!arrayBuffer || arrayBuffer.byteLength < 64 || arrayBuffer.byteLength > MAX_IMAGE_BYTES) {
      return sendFailure(res, { allowSvgFallback, title, show, status: 404, error: "Invalid image payload size" });
    }

    res.setHeader("Content-Type", contentType);
    res.setHeader("Cache-Control", "public, max-age=86400, s-maxage=86400");
    return res.status(200).send(Buffer.from(arrayBuffer));
  } catch {
    return sendFailure(res, { allowSvgFallback, title, show, status: 404, error: "Image proxy fetch failed" });
  }
};
