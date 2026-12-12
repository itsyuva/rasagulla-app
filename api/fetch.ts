// ============================================================================
// Rasagulla Vercel Serverless Function: /api/fetch
// Universal HTML / JSON / HEAD Reachability Fetch Proxy for Web Mode.
// Bypasses browser CORS for Universal Extractor & TamilDhool scraping while
// enforcing strict SSRF protection (http/https only + private IP & DNS block).
// Uses named Node builtins + top-level try/catch for Node 20 / Vercel CJS safety.
// ============================================================================

import { lookup } from "node:dns/promises";
import { isIP, isIPv4, isIPv6 } from "node:net";
import type { IncomingMessage, ServerResponse } from "node:http";

const DEFAULT_USER_AGENT =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36";

const MAX_RESPONSE_BYTES = 5 * 1024 * 1024; // 5 MB text cap

type VercelReq = IncomingMessage & {
  query?: Record<string, string | string[] | undefined>;
  body?: unknown;
};

type VercelRes = ServerResponse & {
  status?: (code: number) => VercelRes;
  json?: (payload: unknown) => VercelRes;
  send?: (payload: string | Buffer) => VercelRes;
};

export function isPrivateOrReservedIp(ip: string): boolean {
  const clean = ip.trim().toLowerCase().replace(/^\[|\]$/g, "");
  if (!clean) return true;

  // Handle IPv4-mapped IPv6 addresses (e.g. ::ffff:127.0.0.1)
  if (clean.startsWith("::ffff:")) {
    const v4Part = clean.slice(7);
    if (isIPv4(v4Part)) return isPrivateOrReservedIp(v4Part);
  }

  if (isIPv4(clean)) {
    const parts = clean.split(".").map((n) => parseInt(n, 10));
    if (parts.length !== 4 || parts.some((n) => Number.isNaN(n))) return true;
    const [a, b] = parts;
    if (a === 0 || a === 10 || a === 127) return true; // 0.0.0.0/8, 10.0.0.0/8, 127.0.0.0/8
    if (a === 169 && b === 254) return true; // 169.254.0.0/16 link-local / cloud metadata
    if (a === 172 && b >= 16 && b <= 31) return true; // 172.16.0.0/12
    if (a === 192 && b === 168) return true; // 192.168.0.0/16
    if (a === 100 && b >= 64 && b <= 127) return true; // 100.64.0.0/10 CGNAT
    if (a >= 224) return true; // multicast & reserved
    return false;
  }

  if (isIPv6(clean)) {
    if (clean === "::" || clean === "::1") return true;
    if (clean.startsWith("fc") || clean.startsWith("fd")) return true; // fc00::/7 unique local
    if (/^fe[89ab]/i.test(clean)) return true; // fe80::/10 link-local
    if (clean.startsWith("ff")) return true; // multicast
    return false;
  }

  return true;
}

export async function validatePublicTargetUrl(
  rawUrl: string
): Promise<{ ok: boolean; statusCode?: number; code?: string; parsed?: URL; error?: string }> {
  let parsed: URL;
  try {
    parsed = new URL(rawUrl);
  } catch {
    return { ok: false, statusCode: 400, code: "INVALID_URL", error: "Invalid URL format" };
  }

  if (parsed.protocol !== "http:" && parsed.protocol !== "https:") {
    return {
      ok: false,
      statusCode: 400,
      code: "UNSUPPORTED_PROTOCOL",
      error: "Only http:// and https:// URLs are permitted",
    };
  }
  if (parsed.username || parsed.password) {
    return {
      ok: false,
      statusCode: 400,
      code: "CREDENTIALS_BLOCKED",
      error: "Credentials in URL are not allowed",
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
    return { ok: false, statusCode: 403, code: "SSRF_HOST_BLOCKED", error: "Blocked private or local hostname" };
  }

  // Enforce rule: TMDB must stay direct HTTPS and never route through /api/fetch
  if (
    host === "api.themoviedb.org" ||
    host.endsWith(".themoviedb.org") ||
    host === "image.tmdb.org" ||
    host.endsWith(".tmdb.org")
  ) {
    return { ok: false, statusCode: 403, code: "TMDB_DIRECT_ONLY", error: "TMDB requests must use direct HTTPS" };
  }

  if (isIP(host)) {
    if (isPrivateOrReservedIp(host)) {
      return { ok: false, statusCode: 403, code: "SSRF_IP_BLOCKED", error: "Blocked private or loopback IP address" };
    }
    return { ok: true, parsed };
  }

  try {
    const records = await lookup(host, { all: true });
    if (!records || records.length === 0) {
      return { ok: false, statusCode: 502, code: "DNS_EMPTY", error: "Unable to resolve target hostname" };
    }
    for (const rec of records) {
      if (isPrivateOrReservedIp(rec.address)) {
        return {
          ok: false,
          statusCode: 403,
          code: "SSRF_DNS_BLOCKED",
          error: "Target hostname resolves to a blocked private IP",
        };
      }
    }
  } catch {
    return { ok: false, statusCode: 502, code: "DNS_LOOKUP_FAILED", error: "DNS lookup failed for target hostname" };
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

async function parseJsonBody(req: VercelReq): Promise<Record<string, unknown>> {
  if (req.body && typeof req.body === "object" && !Buffer.isBuffer(req.body)) {
    return req.body as Record<string, unknown>;
  }
  if (typeof req.body === "string") {
    try {
      return JSON.parse(req.body);
    } catch {
      return {};
    }
  }
  return new Promise((resolve) => {
    let raw = "";
    req.on("data", (chunk: Buffer | string) => {
      raw += chunk.toString();
      if (raw.length > 128 * 1024) raw = raw.slice(0, 128 * 1024);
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

function sendJson(res: VercelRes, statusCode: number, payload: unknown): void {
  if (res.writableEnded) return;
  if (!res.headersSent) {
    res.statusCode = statusCode;
    res.setHeader("Content-Type", "application/json; charset=utf-8");
  }
  res.end(JSON.stringify(payload));
}

export default async function handler(req: VercelReq, res: VercelRes): Promise<void> {
  try {
    res.setHeader("Access-Control-Allow-Origin", "*");
    res.setHeader("Access-Control-Allow-Methods", "GET,POST,HEAD,OPTIONS");
    res.setHeader("Access-Control-Allow-Headers", "Content-Type, Accept, X-Requested-With");
    res.setHeader("Access-Control-Expose-Headers", "X-Final-Url, X-Upstream-Status, Content-Type");

    if (req.method === "OPTIONS") {
      res.statusCode = 200;
      res.end();
      return;
    }

    if (req.method !== "POST" && req.method !== "GET" && req.method !== "HEAD") {
      sendJson(res, 405, { ok: false, code: "METHOD_NOT_ALLOWED", error: "Method not allowed" });
      return;
    }

    const body = req.method === "POST" ? await parseJsonBody(req) : {};
    const queryUrl = getQueryParam(req, "url");
    const queryReferer = getQueryParam(req, "referer");
    const targetUrl = String(body.url || queryUrl || "").trim();

    if (!targetUrl) {
      sendJson(res, 400, { ok: false, code: "MISSING_URL", error: "Missing required `url` parameter" });
      return;
    }

    const check = await validatePublicTargetUrl(targetUrl);
    if (!check.ok || !check.parsed) {
      sendJson(res, check.statusCode || 400, {
        ok: false,
        code: check.code || "INVALID_URL",
        error: check.error || "Invalid target URL",
      });
      return;
    }

    const incomingHeaders =
      body.headers && typeof body.headers === "object" ? (body.headers as Record<string, unknown>) : {};

    const pickHeader = (name: string): string => {
      const lower = name.toLowerCase();
      for (const [k, v] of Object.entries(incomingHeaders)) {
        if (k.toLowerCase() === lower && typeof v === "string") return v.trim();
      }
      return "";
    };

    const requestedMethod = String(body.method || (req.method === "HEAD" ? "HEAD" : "GET")).toUpperCase();
    const isHeadProbe = requestedMethod === "HEAD" || Boolean(body.headOnly);

    const referer = pickHeader("referer") || queryReferer || `${check.parsed.origin}/`;
    const origin =
      pickHeader("origin") ||
      (referer
        ? (() => {
            try {
              return new URL(referer).origin;
            } catch {
              return check.parsed.origin;
            }
          })()
        : check.parsed.origin);

    const outboundHeaders: Record<string, string> = {
      "User-Agent": pickHeader("user-agent") || DEFAULT_USER_AGENT,
      Accept:
        pickHeader("accept") ||
        "text/html,application/xhtml+xml,application/xml;q=0.9,application/json,*/*;q=0.8",
      "Accept-Language": pickHeader("accept-language") || "en-US,en;q=0.9",
    };
    const rangeHeader = pickHeader("range");
    if (rangeHeader) outboundHeaders.Range = rangeHeader;
    if (referer) outboundHeaders.Referer = referer;
    if (origin) outboundHeaders.Origin = origin;

    const timeoutMs = Math.max(2000, Math.min(12000, Number(body.timeoutMs || 8000)));
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs);

    try {
      const fetchWithMethod = async (method: "HEAD" | "GET", extraHeaders: Record<string, string> = {}) => {
        let currentUrl = check.parsed!.toString();
        let upstream: Response | null = null;
        for (let hop = 0; hop < 5; hop += 1) {
          const hopCheck = await validatePublicTargetUrl(currentUrl);
          if (!hopCheck.ok || !hopCheck.parsed) {
            return {
              blocked: true,
              statusCode: hopCheck.statusCode || 403,
              code: hopCheck.code || "SSRF_REDIRECT_BLOCKED",
              error: hopCheck.error || "Blocked unsafe redirect target",
              currentUrl,
              upstream: null,
            };
          }
          upstream = await fetch(hopCheck.parsed.toString(), {
            method,
            headers: { ...outboundHeaders, ...extraHeaders },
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
        return { blocked: false, currentUrl, upstream };
      };

      let result = await fetchWithMethod(isHeadProbe ? "HEAD" : "GET");
      // Fallback to small range GET if upstream rejects HEAD with 405/403
      if (!result.blocked && isHeadProbe && result.upstream && (result.upstream.status === 405 || result.upstream.status === 403)) {
        result = await fetchWithMethod("GET", { Range: "bytes=0-63" });
      }

      if (result.blocked) {
        sendJson(res, result.statusCode || 403, {
          ok: false,
          code: result.code || "SSRF_REDIRECT_BLOCKED",
          error: result.error || "Blocked unsafe redirect target",
        });
        return;
      }

      const upstream = result.upstream;
      if (!upstream) {
        sendJson(res, 502, { ok: false, code: "UPSTREAM_NO_RESPONSE", error: "No upstream response received" });
        return;
      }

      const contentType = upstream.headers.get("content-type") || "text/plain; charset=utf-8";
      const finalUrl = result.currentUrl || check.parsed.toString();

      if (isHeadProbe) {
        try {
          await upstream.body?.cancel();
        } catch {
          // ignore cancel errors
        }
        res.statusCode = upstream.status;
        res.setHeader("Content-Type", contentType);
        res.setHeader("X-Final-Url", finalUrl);
        res.setHeader("X-Upstream-Status", String(upstream.status));
        res.setHeader("Cache-Control", "no-store");
        res.end();
        return;
      }

      const reader = upstream.body?.getReader();
      const chunks: Uint8Array[] = [];
      let totalBytes = 0;

      if (reader) {
        while (true) {
          const { done, value } = await reader.read();
          if (done) break;
          if (value) {
            totalBytes += value.byteLength;
            if (totalBytes > MAX_RESPONSE_BYTES) {
              await reader.cancel().catch(() => {});
              break;
            }
            chunks.push(value);
          }
        }
      }

      const buffer = Buffer.concat(chunks.map((c) => Buffer.from(c)));
      res.statusCode = upstream.status;
      res.setHeader("Content-Type", contentType);
      res.setHeader("X-Final-Url", finalUrl);
      res.setHeader("X-Upstream-Status", String(upstream.status));
      res.setHeader("Cache-Control", "public, s-maxage=60, stale-while-revalidate=180");
      res.end(buffer);
    } catch (err) {
      const isTimeout =
        err instanceof Error && (err.name === "AbortError" || /abort|timeout/i.test(err.message));
      const msg = err instanceof Error ? err.message : "Upstream fetch failed";
      sendJson(res, isTimeout ? 504 : 502, {
        ok: false,
        code: isTimeout ? "UPSTREAM_TIMEOUT" : "UPSTREAM_FETCH_ERROR",
        error: msg,
      });
    } finally {
      clearTimeout(timer);
    }
  } catch (err) {
    const msg = err instanceof Error ? err.message : "Unexpected fetch handler error";
    sendJson(res, 502, { ok: false, code: "FETCH_HANDLER_ERROR", error: msg });
  }
}
