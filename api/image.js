const USER_AGENT =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36";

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
    <text x="32" y="280" fill="rgba(255,255,255,0.58)" font-family="-apple-system, BlinkMacSystemFont, Inter, sans-serif" font-size="13" font-weight="500" letter-spacing="1.2">RASAGULLA STREAMING</text>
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
  if (/5movierulz/i.test(rawUrl)) return "https://www.5movierulz.green/";
  if (/1tamilcrow/i.test(rawUrl)) return "https://www.1tamilcrow.net/";
  if (/arivumani/i.test(rawUrl)) return "https://www.arivumani.net/";
  try {
    return `${new URL(rawUrl).origin}/`;
  } catch {
    return "https://www.tamildhool.tech/";
  }
}

module.exports = async function handler(req, res) {
  res.setHeader("Access-Control-Allow-Origin", "*");
  const rawUrl = String(req.query.url || "").trim();
  const explicitRef = String(req.query.ref || "").trim();
  const title = req.query.title || "Rasagulla";
  const show = req.query.show || "1080P HD";

  if (!rawUrl || !/^https?:\/\//i.test(rawUrl)) {
    res.setHeader("Content-Type", "image/svg+xml; charset=utf-8");
    res.setHeader("Cache-Control", "public, max-age=86400");
    return res.status(200).send(generateJuicyGlassTileSvg(title, show));
  }

  const referer = resolveReferer(rawUrl, explicitRef);
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 5500);

  try {
    // Attempt 1: Direct upstream fetch with accurate Referer + modern Chrome User-Agent
    let upstream = await fetch(rawUrl, {
      headers: {
        "User-Agent": USER_AGENT,
        Referer: referer,
        Accept: "image/avif,image/webp,image/apng,image/*,*/*;q=0.8",
      },
      redirect: "follow",
      signal: controller.signal,
    }).catch(() => null);

    const directCt = upstream?.headers?.get("content-type") || "";
    if (!upstream || !upstream.ok || !directCt.startsWith("image/")) {
      // Attempt 2: wsrv.nl edge image relay
      upstream = await fetch(`https://wsrv.nl/?url=${encodeURIComponent(rawUrl)}&w=640&q=82`, {
        headers: { "User-Agent": USER_AGENT },
        redirect: "follow",
        signal: controller.signal,
      }).catch(() => null);
    }

    const contentType = upstream?.headers?.get("content-type") || "";
    if (!upstream || !upstream.ok || !contentType.startsWith("image/")) {
      res.setHeader("Content-Type", "image/svg+xml; charset=utf-8");
      res.setHeader("Cache-Control", "public, max-age=3600");
      return res.status(200).send(generateJuicyGlassTileSvg(title, show));
    }

    const arrayBuffer = await upstream.arrayBuffer();
    if (!arrayBuffer || arrayBuffer.byteLength < 64) {
      res.setHeader("Content-Type", "image/svg+xml; charset=utf-8");
      res.setHeader("Cache-Control", "public, max-age=3600");
      return res.status(200).send(generateJuicyGlassTileSvg(title, show));
    }

    res.setHeader("Content-Type", contentType);
    res.setHeader("Cache-Control", "public, max-age=86400, s-maxage=86400");
    return res.status(200).send(Buffer.from(arrayBuffer));
  } catch {
    res.setHeader("Content-Type", "image/svg+xml; charset=utf-8");
    res.setHeader("Cache-Control", "public, max-age=3600");
    return res.status(200).send(generateJuicyGlassTileSvg(title, show));
  } finally {
    clearTimeout(timer);
  }
};
