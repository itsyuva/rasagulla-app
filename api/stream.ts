// ============================================================================
// Rasagulla Vercel Serverless Function: /api/stream
// HLS Manifest (.m3u8) Rewriter & Binary/MP4 Byte-Range Header Proxy for Web.
// - Rewrites relative & absolute HLS segments, variant sub-playlists, and
//   #EXT-X-KEY / #EXT-X-MAP / #EXT-X-MEDIA URI="..." attributes to /api/stream.
// - Streams .mp4, .ts, .m4s, and direct video chunks with HTTP Range (206)
//   support directly without buffering whole files in memory.
// - Uses named Node builtins + top-level try/catch for Node 20 / Vercel CJS safety.
// ============================================================================

import { lookup } from "node:dns/promises";
import { isIP, isIPv4, isIPv6 } from "node:net";
import { Readable, Transform } from "node:stream";
import type { ReadableStream as WebReadableStream } from "node:stream/web";
import type { IncomingMessage, ServerResponse } from "node:http";

const DEFAULT_USER_AGENT =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36";

const UPSTREAM_CONNECT_TIMEOUT_MS = 12000;

type VercelReq = IncomingMessage & {
  query?: Record<string, string | string[] | undefined>;
};

export function isPrivateOrReservedIp(ip: string): boolean {
  const clean = ip.trim().toLowerCase().replace(/^\[|\]$/g, "");
  if (!clean) return true;
  if (clean.startsWith("::ffff:")) {
    const v4Part = clean.slice(7);
    if (isIPv4(v4Part)) return isPrivateOrReservedIp(v4Part);
  }
  if (isIPv4(clean)) {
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
  if (isIPv6(clean)) {
    if (clean === "::" || clean === "::1") return true;
    if (clean.startsWith("fc") || clean.startsWith("fd")) return true;
    if (/^fe[89ab]/i.test(clean)) return true;
    if (clean.startsWith("ff")) return true;
    return false;
  }
  return true;
}

export async function validatePublicStreamUrl(
  rawUrl: string
): Promise<{ ok: boolean; statusCode?: number; code?: string; parsed?: URL; error?: string }> {
  let parsed: URL;
  try {
    parsed = new URL(rawUrl);
  } catch {
    return { ok: false, statusCode: 400, code: "INVALID_STREAM_URL", error: "Invalid stream URL" };
  }

  if (parsed.protocol !== "http:" && parsed.protocol !== "https:") {
    return {
      ok: false,
      statusCode: 400,
      code: "UNSUPPORTED_PROTOCOL",
      error: "Only http:// and https:// stream URLs are permitted",
    };
  }
  if (parsed.username || parsed.password) {
    return {
      ok: false,
      statusCode: 400,
      code: "CREDENTIALS_BLOCKED",
      error: "Credentials in stream URL are not allowed",
    };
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
    return { ok: false, statusCode: 403, code: "SSRF_HOST_BLOCKED", error: "Blocked private or local stream host" };
  }

  if (host === "api.themoviedb.org" || host.endsWith(".themoviedb.org") || host.endsWith(".tmdb.org")) {
    return {
      ok: false,
      statusCode: 403,
      code: "TMDB_DIRECT_ONLY",
      error: "TMDB endpoints must be requested directly over HTTPS",
    };
  }

  if (isIP(host)) {
    if (isPrivateOrReservedIp(host)) {
      return { ok: false, statusCode: 403, code: "SSRF_IP_BLOCKED", error: "Blocked private or loopback stream IP" };
    }
    return { ok: true, parsed };
  }

  try {
    const records = await lookup(host, { all: true });
    if (!records || records.length === 0) {
      return { ok: false, statusCode: 502, code: "DNS_EMPTY", error: "Unable to resolve stream hostname" };
    }
    for (const rec of records) {
      if (isPrivateOrReservedIp(rec.address)) {
        return {
          ok: false,
          statusCode: 403,
          code: "SSRF_DNS_BLOCKED",
          error: "Stream hostname resolves to a blocked private IP",
        };
      }
    }
  } catch {
    return { ok: false, statusCode: 502, code: "DNS_LOOKUP_FAILED", error: "DNS lookup failed for stream hostname" };
  }

  return { ok: true, parsed };
}

function getQueryParam(req: VercelReq, key: string): string {
  const fromQuery = req.query?.[key];
  if (Array.isArray(fromQuery)) return String(fromQuery[0] || "").trim();
  if (typeof fromQuery === "string") return fromQuery.trim();
  if (req.url) {
    try {
      const parsed = new URL(req.url, "http://localhost");
      return (parsed.searchParams.get(key) || "").trim();
    } catch {
      return "";
    }
  }
  return "";
}

function sendJsonError(res: ServerResponse, statusCode: number, code: string, error: string): void {
  if (res.writableEnded) return;
  if (!res.headersSent) {
    res.statusCode = statusCode;
    res.setHeader("Content-Type", "application/json; charset=utf-8");
  }
  res.end(JSON.stringify({ ok: false, code, error }));
}

function inferHeadersForHost(
  target: URL,
  customReferer: string,
  customOrigin: string
): { referer: string; origin: string } {
  let targetOrigin = "";
  try {
    targetOrigin = new URL(target.toString()).origin;
  } catch {
    targetOrigin = target?.origin || "";
  }

  let referer = String(customReferer || "").trim();
  let origin = String(customOrigin || "").trim();

  if (!referer) {
    const u = target.toString();
    if (/b-cdn\.net/i.test(u)) referer = "https://www.tamildhool.tech/";
    else if (/vibrantpulselab\.com/i.test(u)) referer = "https://player.vibrantpulselab.com/";
    else if (/vimeocdn\.com|vimeo\.com/i.test(u)) referer = "https://player.vimeo.com/";
    else if (/okcdn\.ru|ok\.ru/i.test(u)) referer = "https://ok.ru/";
    else if (/vcdnx\.com/i.test(u)) referer = "https://vcdnlare.com/";
    else referer = targetOrigin ? `${targetOrigin}/` : "";
  }

  if (!origin) {
    if (referer) {
      try {
        origin = new URL(referer).origin;
      } catch {
        origin = targetOrigin;
      }
    } else {
      origin = targetOrigin;
    }
  }

  return { referer, origin };
}

// Only CDNs that strictly reject direct browser .ts/.m4s segment fetches without Referer/Origin
const STRICT_REFERER_SEGMENT_HOSTS =
  /(?:^|\.)(?:b-cdn\.net|vimeocdn\.com|okcdn\.ru|ok\.ru|vibrantpulselab\.com|tnmr\.org|newcdn\.tamils\.click)$/i;

function isStrictRefererSegmentUrl(absUrl: string): boolean {
  try {
    const host = new URL(absUrl).hostname.toLowerCase();
    return STRICT_REFERER_SEGMENT_HOSTS.test(host);
  } catch {
    return false;
  }
}

function isDisguisedTsExtension(absUrl: string): boolean {
  return /\.(?:jpg|jpeg|png|gif|webp|bmp|ico|bin|css|js|html|txt|woff2?)(?:$|[?#])/i.test(absUrl);
}

function isSubManifestUrl(absUrl: string): boolean {
  return (
    /\.m3u8?(?:$|[?#])|playlist\.m3u8|master\.m3u8|index[^/]*\.m3u8/i.test(absUrl) ||
    (/\/hls\d*\//i.test(absUrl) &&
      !/\.(?:ts|m4s|mp4|aac|vtt|key|jpg|jpeg|png|webp|bin)(?:$|[?#])/i.test(absUrl))
  );
}

function buildStreamProxyHref(
  resolvedUrl: string,
  referer: string,
  origin: string,
  proxySegments = false
): string {
  const params = new URLSearchParams({ url: resolvedUrl });
  if (referer) params.set("referer", referer);
  if (origin) params.set("origin", origin);
  if (proxySegments) params.set("proxySegments", "1");
  return `/api/stream?${params.toString()}`;
}

export function rewriteHlsManifest(
  manifestText: string,
  finalBaseUrl: string,
  referer: string,
  origin: string,
  proxySegments = false
): string {
  const resolveAgainstBase = (rawPath: string, forceProxy = false): string => {
    const trimmed = rawPath.trim();
    if (!trimmed) return trimmed;
    try {
      const abs = new URL(trimmed, finalBaseUrl).toString();
      if (!/^https?:\/\//i.test(abs)) return trimmed;
      // Proxy only sub-manifests (.m3u8), encryption keys/maps, disguised segments (sync-byte strip),
      // strictly Referer-locked CDNs, or when proxySegments=1 is explicitly requested on failover.
      // Standard .ts/.m4s segments load DIRECTLY from CDN to avoid Vercel cold starts & 10s timeouts.
      const mustProxy =
        forceProxy ||
        proxySegments ||
        isSubManifestUrl(abs) ||
        isDisguisedTsExtension(abs) ||
        isStrictRefererSegmentUrl(abs);
      return mustProxy ? buildStreamProxyHref(abs, referer, origin, proxySegments) : abs;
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
          const isKeyOrMap = /#EXT-X-(?:KEY|MAP)/i.test(trimmed);
          return line.replace(
            /URI="([^"]+)"/g,
            (_full, uri) => `URI="${resolveAgainstBase(uri, isKeyOrMap)}"`
          );
        }
        return line;
      }
      return resolveAgainstBase(trimmed, false);
    })
    .join("\n");
}

/**
 * Lightweight first-chunk MPEG-TS sync-byte transform for disguised HLS segments
 * (e.g. .jpg/.png/.ico wrapper bytes prepended by XFileSharing/luplaylu/streamwish CDNs).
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
  try {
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
      sendJsonError(res, 405, "METHOD_NOT_ALLOWED", "Method not allowed");
      return;
    }

    const rawUrl = getQueryParam(req, "url");
    const customReferer = getQueryParam(req, "referer");
    const customOrigin = getQueryParam(req, "origin");
    const proxySegmentsParam = getQueryParam(req, "proxySegments").toLowerCase();
    const proxySegments = proxySegmentsParam === "1" || proxySegmentsParam === "true";

    if (!rawUrl) {
      sendJsonError(res, 400, "MISSING_URL", "Missing required `url` query parameter");
      return;
    }

    const check = await validatePublicStreamUrl(rawUrl);
    if (!check.ok || !check.parsed) {
      sendJsonError(res, check.statusCode || 400, check.code || "INVALID_STREAM_URL", check.error || "Invalid stream URL");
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
    const connectTimer = setTimeout(() => controller.abort(), UPSTREAM_CONNECT_TIMEOUT_MS);
    res.on("close", () => {
      if (!res.writableEnded) controller.abort();
    });

    try {
      let currentUrl = check.parsed.toString();
      let upstream: Response | null = null;
      for (let hop = 0; hop < 5; hop += 1) {
        const hopCheck = await validatePublicStreamUrl(currentUrl);
        if (!hopCheck.ok || !hopCheck.parsed) {
          clearTimeout(connectTimer);
          sendJsonError(
            res,
            hopCheck.statusCode || 403,
            hopCheck.code || "SSRF_REDIRECT_BLOCKED",
            hopCheck.error || "Blocked unsafe stream redirect"
          );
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
      clearTimeout(connectTimer);

      if (!upstream) {
        sendJsonError(res, 502, "UPSTREAM_NO_RESPONSE", "No upstream stream response received");
        return;
      }

      if (!upstream.ok && upstream.status !== 206) {
        sendJsonError(res, upstream.status >= 500 ? 502 : upstream.status, "UPSTREAM_HTTP_ERROR", `Upstream returned HTTP ${upstream.status}`);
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

      // 1. Smart HLS (.m3u8) Manifest Rewriting (manifest-only by default; direct CDN segments)
      if (looksLikeM3u8ByUrlOrMime || mayBeTextManifest) {
        const text = await upstream.text();
        if (text.trimStart().startsWith("#EXTM3U") || looksLikeM3u8ByUrlOrMime) {
          const rewritten = rewriteHlsManifest(text, finalUrl, referer, origin, proxySegments);
          res.statusCode = 200;
          res.setHeader("Content-Type", "application/vnd.apple.mpegurl; charset=utf-8");
          res.setHeader("Cache-Control", "no-store, max-age=0");
          res.setHeader(
            "X-Rasagulla-Stream-Mode",
            proxySegments ? "full-proxy" : "manifest-only-proxy"
          );
          res.end(rewritten);
          return;
        }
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

      const isImmutableMediaSegment =
        isMp4OrWebmOrM4s ||
        /\.ts(?:$|[?#])/i.test(finalUrl) ||
        contentType.includes("video/mp2t");

      const isDisguisedTsSegment =
        !isMp4OrWebmOrM4s &&
        !clientRange &&
        upstream.status === 200 &&
        (contentType.includes("image/") ||
          /\.(?:jpg|jpeg|png|gif|ico|bmp|webp|bin)(?:$|[?#])/i.test(finalUrl));

      const outContentType = isDisguisedTsSegment
        ? "video/mp2t"
        : contentType || (isMp4OrWebmOrM4s ? "video/mp4" : "video/mp2t");

      res.statusCode = upstream.status;
      res.setHeader("Content-Type", outContentType);
      res.setHeader("Accept-Ranges", upstream.headers.get("accept-ranges") || "bytes");

      const contentRange = upstream.headers.get("content-range");
      if (contentRange) {
        res.setHeader("Content-Range", contentRange);
      }

      if (contentLengthHeader && !isDisguisedTsSegment) {
        res.setHeader("Content-Length", contentLengthHeader);
      }

      res.setHeader(
        "Cache-Control",
        isImmutableMediaSegment || isDisguisedTsSegment ? "public, max-age=3600" : "public, max-age=60"
      );

      if (req.method === "HEAD" || !upstream.body) {
        res.end();
        return;
      }

      if (isDisguisedTsSegment) {
        const nodeStream = Readable.fromWeb(upstream.body as unknown as WebReadableStream);
        await new Promise<void>((resolve) => {
          const done = () => {
            if (!res.writableEnded) res.end();
            resolve();
          };
          const stripper = createTsSyncStripperTransform();
          nodeStream.on("error", done);
          stripper.on("error", done);
          res.on("finish", resolve);
          res.on("close", resolve);
          res.on("error", done);
          nodeStream.pipe(stripper).pipe(res);
        });
      } else {
        // Direct zero-buffer Web Streams piping for .ts / .m4s / .mp4 segments
        const writable = new WritableStream<Uint8Array>({
          write(chunk) {
            if (res.writableEnded || res.destroyed) return;
            const ok = res.write(chunk);
            if (!ok) {
              return new Promise<void>((resolve) => {
                res.once("drain", resolve);
                res.once("close", resolve);
                res.once("error", resolve);
              });
            }
          },
          close() {
            if (!res.writableEnded) res.end();
          },
          abort() {
            if (!res.writableEnded) res.end();
          },
        });
        await upstream.body.pipeTo(writable).catch(() => {
          if (!res.writableEnded) res.end();
        });
      }
    } catch (err) {
      clearTimeout(connectTimer);
      const isTimeout =
        err instanceof Error && (err.name === "AbortError" || /abort|timeout/i.test(err.message));
      const msg = err instanceof Error ? err.message : "Stream proxy failed";
      if (!res.headersSent) {
        sendJsonError(res, isTimeout ? 504 : 502, isTimeout ? "STREAM_TIMEOUT" : "STREAM_UPSTREAM_ERROR", msg);
      } else if (!res.writableEnded) {
        res.end();
      }
    }
  } catch (err) {
    const msg = err instanceof Error ? err.message : "Unexpected stream handler error";
    sendJsonError(res, 502, "STREAM_HANDLER_ERROR", msg);
  }
}
