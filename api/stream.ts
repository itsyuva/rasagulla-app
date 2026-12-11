// ============================================================================
// Rasagulla Vercel Serverless Function: /api/stream
// HLS Manifest (.m3u8) Rewriter & Binary/MP4 Byte-Range Header Proxy for Web.
// - Rewrites relative & absolute HLS segments, variant sub-playlists, and
//   #EXT-X-KEY / #EXT-X-MAP URI="..." attributes to route through /api/stream.
// - Streams .mp4, .ts, .m4s, and direct video chunks with HTTP Range (206)
//   support directly without buffering whole files in memory.
// ============================================================================

import dns from "node:dns/promises";
import net from "node:net";
import { Readable, Transform } from "node:stream";
import type { ReadableStream as WebReadableStream } from "node:stream/web";
import type { IncomingMessage, ServerResponse } from "node:http";

const DEFAULT_USER_AGENT =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36";

type VercelReq = IncomingMessage & {
  query?: Record<string, string | string[] | undefined>;
};

function isPrivateOrReservedIp(ip: string): boolean {
  const clean = ip.trim().toLowerCase().replace(/^\[|\]$/g, "");
  if (!clean) return true;
  if (clean.startsWith("::ffff:")) {
    const v4Part = clean.slice(7);
    if (net.isIPv4(v4Part)) return isPrivateOrReservedIp(v4Part);
  }
  if (net.isIPv4(clean)) {
    const parts = clean.split(".").map((n) => parseInt(n, 10));
    if (parts.length !== 4 || parts.some((n) => Number.isNaN(n))) return true;
    const [a, b] = parts;
    if (a === 0 || a === 10 || a === 127) return true;
    if (a === 169 && b === 254) return true;
    if (a === 172 && b >= 16 && b <= 31) return true;
    if (a === 192 && b === 168) return true;
    if (a === 100 && b >= 64 && b <= 127) return true;
    if (a >= 224) return true;
    return false;
  }
  if (net.isIPv6(clean)) {
    if (clean === "::" || clean === "::1") return true;
    if (clean.startsWith("fc") || clean.startsWith("fd")) return true;
    if (/^fe[89ab]/i.test(clean)) return true;
    if (clean.startsWith("ff")) return true;
    return false;
  }
  return true;
}

async function validatePublicStreamUrl(
  rawUrl: string
): Promise<{ ok: boolean; statusCode?: number; parsed?: URL; error?: string }> {
  let parsed: URL;
  try {
    parsed = new URL(rawUrl);
  } catch {
    return { ok: false, statusCode: 400, error: "Invalid stream URL" };
  }

  if (parsed.protocol !== "http:" && parsed.protocol !== "https:") {
    return { ok: false, statusCode: 400, error: "Only http:// and https:// stream URLs are permitted" };
  }
  if (parsed.username || parsed.password) {
    return { ok: false, statusCode: 400, error: "Credentials in stream URL are not allowed" };
  }

  const host = parsed.hostname.toLowerCase().replace(/^\[|\]$/g, "");
  if (
    !host ||
    host === "localhost" ||
    host.endsWith(".localhost") ||
    host.endsWith(".local") ||
    host.endsWith(".internal") ||
    host === "metadata.google.internal"
  ) {
    return { ok: false, statusCode: 403, error: "Blocked private or local stream host" };
  }

  if (host === "api.themoviedb.org" || host.endsWith(".themoviedb.org") || host.endsWith(".tmdb.org")) {
    return { ok: false, statusCode: 403, error: "TMDB endpoints must be requested directly over HTTPS" };
  }

  if (net.isIP(host)) {
    if (isPrivateOrReservedIp(host)) {
      return { ok: false, statusCode: 403, error: "Blocked private or loopback stream IP" };
    }
    return { ok: true, parsed };
  }

  try {
    const records = await dns.lookup(host, { all: true });
    if (!records || records.length === 0) {
      return { ok: false, statusCode: 400, error: "Unable to resolve stream hostname" };
    }
    for (const rec of records) {
      if (isPrivateOrReservedIp(rec.address)) {
        return { ok: false, statusCode: 403, error: "Stream hostname resolves to a blocked private IP" };
      }
    }
  } catch {
    return { ok: false, statusCode: 502, error: "DNS lookup failed for stream hostname" };
  }

  return { ok: true, parsed };
}

function inferHeadersForHost(
  target: URL,
  customReferer: string,
  customOrigin: string
): { referer: string; origin: string } {
  let referer = customReferer;
  let origin = customOrigin;

  if (!referer) {
    const u = target.toString();
    if (/b-cdn\.net/i.test(u)) referer = "https://www.tamildhool.tech/";
    else if (/vibrantpulselab\.com/i.test(u)) referer = "https://player.vibrantpulselab.com/";
    else if (/vimeocdn\.com|vimeo\.com/i.test(u)) referer = "https://player.vimeo.com/";
    else if (/okcdn\.ru|ok\.ru/i.test(u)) referer = "https://ok.ru/";
    else if (/vcdnx\.com/i.test(u)) referer = "https://vcdnlare.com/";
    else referer = `${target.origin}/`;
  }

  if (!origin && referer) {
    try {
      origin = new URL(referer).origin;
    } catch {
      origin = target.origin;
    }
  }

  return { referer, origin };
}

function buildStreamProxyHref(resolvedUrl: string, referer: string, origin: string): string {
  const params = new URLSearchParams({ url: resolvedUrl });
  if (referer) params.set("referer", referer);
  if (origin) params.set("origin", origin);
  return `/api/stream?${params.toString()}`;
}

export function rewriteHlsManifest(
  manifestText: string,
  finalBaseUrl: string,
  referer: string,
  origin: string
): string {
  const resolveAgainstBase = (rawPath: string): string => {
    const trimmed = rawPath.trim();
    if (!trimmed) return trimmed;
    try {
      const abs = new URL(trimmed, finalBaseUrl).toString();
      return buildStreamProxyHref(abs, referer, origin);
    } catch {
      return trimmed;
    }
  };

  return manifestText
    .split(/\r?\n/)
    .map((line) => {
      const trimmed = line.trim();
      if (!trimmed) return line;
      if (trimmed.startsWith("#")) {
        // Rewrite URI="..." inside #EXT-X-KEY, #EXT-X-MAP, #EXT-X-MEDIA, #EXT-X-I-FRAME-STREAM-INF
        if (trimmed.includes('URI="')) {
          return line.replace(/URI="([^"]+)"/g, (_full, uri) => `URI="${resolveAgainstBase(uri)}"`);
        }
        return line;
      }
      return resolveAgainstBase(trimmed);
    })
    .join("\n");
}

/**
 * Lightweight first-chunk MPEG-TS sync-byte transform for disguised HLS segments
 * (e.g. .jpg/.png/.ico wrapper bytes prepended by XFileSharing/luplaylu/streamwish CDNs).
 * Inspects only the initial bytes and pipes all remaining chunks untouched.
 */
function createTsSyncStripperTransform(): Transform {
  let checkedFirstChunk = false;
  let carry: Buffer | null = null;

  return new Transform({
    transform(chunk: Buffer, _enc, cb) {
      if (checkedFirstChunk) {
        cb(null, chunk);
        return;
      }
      const buf = carry ? Buffer.concat([carry, chunk]) : chunk;
      if (buf.length < 380) {
        carry = buf;
        cb();
        return;
      }
      checkedFirstChunk = true;
      carry = null;

      if (buf[0] !== 0x47) {
        const limit = Math.min(buf.length - 189, 512);
        for (let i = 1; i < limit; i++) {
          if (buf[i] === 0x47 && buf[i + 188] === 0x47) {
            cb(null, buf.subarray(i));
            return;
          }
        }
      }
      cb(null, buf);
    },
    flush(cb) {
      if (carry && carry.length > 0) {
        cb(null, carry);
        carry = null;
        return;
      }
      cb();
    },
  });
}

export default async function handler(req: VercelReq, res: ServerResponse): Promise<void> {
  res.setHeader("Access-Control-Allow-Origin", "*");
  res.setHeader("Access-Control-Allow-Methods", "GET,HEAD,OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Range, Content-Type, Accept, Origin");
  res.setHeader(
    "Access-Control-Expose-Headers",
    "Content-Length, Content-Range, Accept-Ranges, Content-Type"
  );

  if (req.method === "OPTIONS") {
    res.statusCode = 200;
    res.end();
    return;
  }

  if (req.method !== "GET" && req.method !== "HEAD") {
    res.statusCode = 405;
    res.setHeader("Content-Type", "application/json; charset=utf-8");
    res.end(JSON.stringify({ error: "Method not allowed" }));
    return;
  }

  const rawUrl = String(
    (Array.isArray(req.query?.url) ? req.query?.url[0] : req.query?.url) || ""
  ).trim();
  const customReferer = String(
    (Array.isArray(req.query?.referer) ? req.query?.referer[0] : req.query?.referer) || ""
  ).trim();
  const customOrigin = String(
    (Array.isArray(req.query?.origin) ? req.query?.origin[0] : req.query?.origin) || ""
  ).trim();

  if (!rawUrl) {
    res.statusCode = 400;
    res.setHeader("Content-Type", "application/json; charset=utf-8");
    res.end(JSON.stringify({ error: "Missing required `url` query parameter" }));
    return;
  }

  const check = await validatePublicStreamUrl(rawUrl);
  if (!check.ok || !check.parsed) {
    res.statusCode = check.statusCode || 400;
    res.setHeader("Content-Type", "application/json; charset=utf-8");
    res.end(JSON.stringify({ error: check.error || "Invalid stream URL" }));
    return;
  }

  const { referer, origin } = inferHeadersForHost(check.parsed, customReferer, customOrigin);
  const outboundHeaders: Record<string, string> = {
    "User-Agent": DEFAULT_USER_AGENT,
    Accept: "*/*",
  };
  if (referer) outboundHeaders.Referer = referer;
  if (origin) outboundHeaders.Origin = origin;

  const clientRange = typeof req.headers.range === "string" ? req.headers.range.trim() : "";
  if (clientRange) {
    outboundHeaders.Range = clientRange;
  }

  const controller = new AbortController();
  // Cancel upstream fetch cleanly if browser disconnects mid-stream
  res.on("close", () => {
    if (!res.writableEnded) controller.abort();
  });

  try {
    let currentUrl = check.parsed.toString();
    let upstream: Response | null = null;
    for (let hop = 0; hop < 5; hop += 1) {
      const hopCheck = await validatePublicStreamUrl(currentUrl);
      if (!hopCheck.ok || !hopCheck.parsed) {
        res.statusCode = hopCheck.statusCode || 403;
        res.setHeader("Content-Type", "application/json; charset=utf-8");
        res.end(JSON.stringify({ error: hopCheck.error || "Blocked unsafe stream redirect" }));
        return;
      }
      upstream = await fetch(hopCheck.parsed.toString(), {
        method: req.method === "HEAD" ? "HEAD" : "GET",
        headers: outboundHeaders,
        redirect: "manual",
        signal: controller.signal,
      });
      if (upstream.status >= 300 && upstream.status < 400) {
        const location = upstream.headers.get("location");
        if (!location) break;
        currentUrl = new URL(location, hopCheck.parsed.toString()).toString();
        continue;
      }
      break;
    }

    if (!upstream) {
      res.statusCode = 502;
      res.setHeader("Content-Type", "application/json; charset=utf-8");
      res.end(JSON.stringify({ error: "No upstream stream response received" }));
      return;
    }

    if (!upstream.ok && upstream.status !== 206) {
      res.statusCode = upstream.status;
      res.setHeader("Content-Type", "application/json; charset=utf-8");
      res.end(JSON.stringify({ error: `Upstream returned HTTP ${upstream.status}` }));
      return;
    }

    const finalUrl = currentUrl || check.parsed.toString();
    const contentType = (upstream.headers.get("content-type") || "").toLowerCase();
    const contentLengthHeader = upstream.headers.get("content-length");
    const contentLengthNum = contentLengthHeader ? parseInt(contentLengthHeader, 10) : NaN;

    const looksLikeM3u8ByUrlOrMime =
      contentType.includes("mpegurl") ||
      contentType.includes("x-mpegurl") ||
      /\.m3u8(?:$|[?#])/i.test(finalUrl) ||
      /\.m3u8(?:$|[?#])/i.test(rawUrl);

    const mayBeTextManifest =
      !looksLikeM3u8ByUrlOrMime &&
      !clientRange &&
      (contentType.startsWith("text/plain") || contentType === "application/octet-stream" || !contentType) &&
      (Number.isNaN(contentLengthNum) || contentLengthNum < 1024 * 1024) &&
      /(?:master|playlist|index|hls|m3u)/i.test(finalUrl);

    // 1. Smart HLS (.m3u8) Manifest Rewriting
    if (looksLikeM3u8ByUrlOrMime || mayBeTextManifest) {
      const text = await upstream.text();
      if (text.trimStart().startsWith("#EXTM3U") || looksLikeM3u8ByUrlOrMime) {
        const rewritten = rewriteHlsManifest(text, finalUrl, referer, origin);
        res.statusCode = 200;
        res.setHeader("Content-Type", "application/vnd.apple.mpegurl; charset=utf-8");
        res.setHeader("Cache-Control", "no-store, max-age=0");
        res.end(rewritten);
        return;
      }
      // Small non-M3U8 fallback payload
      res.statusCode = upstream.status;
      res.setHeader("Content-Type", contentType || "application/octet-stream");
      res.end(Buffer.from(text));
      return;
    }

    // 2. Binary & MP4 Range Streaming (Zero Full-File Memory Buffering)
    const isMp4OrWebmOrM4s =
      /\.(?:mp4|webm|mkv|m4s|mpd)(?:$|[?#])/i.test(finalUrl) ||
      contentType.includes("video/mp4") ||
      contentType.includes("video/webm") ||
      contentType.includes("iso.segment");

    const isDisguisedTsSegment =
      !isMp4OrWebmOrM4s &&
      !clientRange &&
      upstream.status === 200 &&
      (contentType.includes("image/") ||
        /\.(?:ts|jpg|jpeg|png|gif|ico|bmp|webp|bin)(?:$|[?#])/i.test(finalUrl));

    const outContentType = isDisguisedTsSegment
      ? "video/mp2t"
      : contentType || (isMp4OrWebmOrM4s ? "video/mp4" : "video/mp2t");

    res.statusCode = upstream.status; // Preserves 206 Partial Content or 200 OK
    res.setHeader("Content-Type", outContentType);
    res.setHeader("Accept-Ranges", upstream.headers.get("accept-ranges") || "bytes");

    const contentRange = upstream.headers.get("content-range");
    if (contentRange) {
      res.setHeader("Content-Range", contentRange);
    }

    // Preserve exact Content-Length unless TS sync-byte stripping might trim leading disguise bytes
    if (contentLengthHeader && !isDisguisedTsSegment) {
      res.setHeader("Content-Length", contentLengthHeader);
    }

    res.setHeader(
      "Cache-Control",
      isMp4OrWebmOrM4s ? "public, max-age=3600" : "public, max-age=60"
    );

    if (req.method === "HEAD" || !upstream.body) {
      res.end();
      return;
    }

    const nodeStream = Readable.fromWeb(upstream.body as unknown as WebReadableStream);
    nodeStream.on("error", () => {
      if (!res.writableEnded) res.end();
    });

    if (isDisguisedTsSegment) {
      const stripper = createTsSyncStripperTransform();
      stripper.on("error", () => {
        if (!res.writableEnded) res.end();
      });
      nodeStream.pipe(stripper).pipe(res);
    } else {
      nodeStream.pipe(res);
    }
  } catch (err) {
    if (!res.headersSent) {
      res.statusCode = 502;
      res.setHeader("Content-Type", "application/json; charset=utf-8");
      const msg = err instanceof Error ? err.message : "Stream proxy failed";
      res.end(JSON.stringify({ error: msg }));
    } else if (!res.writableEnded) {
      res.end();
    }
  }
}
