// ============================================================================
// Rasagulla Platform-Aware Network Adapter
// - Native APK Mode (isNativeApp()): Uses CapacitorHttp.get() directly on-device
//   with custom User-Agent, Referer, and Origin headers.
// - Vercel Web Mode (isWebApp()): Routes scraping requests through POST /api/fetch
//   to bypass browser CORS cleanly.
// - TMDB Direct Guard: api.themoviedb.org & image.tmdb.org ALWAYS stay direct HTTPS
//   on BOTH Web and Native APK (never routed through /api/fetch).
// ============================================================================

import { isNativeApp } from "../utils/platform";

export const DESKTOP_USER_AGENT =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36";

export interface NetworkFetchOptions {
  headers?: Record<string, string>;
  referer?: string;
  origin?: string;
  timeoutMs?: number;
}

export interface NetworkFetchResult {
  ok: boolean;
  status: number;
  text: string;
  finalUrl: string;
  contentType: string;
}

/**
 * Returns true for TMDB v3 API and TMDB image CDN hosts, which MUST remain
 * direct HTTPS requests on both Web and Android APK.
 */
export function isTmdbDirectUrl(targetUrl: string): boolean {
  try {
    const host = new URL(targetUrl).hostname.toLowerCase();
    return (
      host === "api.themoviedb.org" ||
      host.endsWith(".themoviedb.org") ||
      host === "image.tmdb.org" ||
      host.endsWith(".tmdb.org")
    );
  } catch {
    return false;
  }
}

function getOriginSafe(targetUrl: string): string {
  try {
    return new URL(targetUrl).origin;
  } catch {
    return "";
  }
}

function isCloudflareChallengeHtml(text: string): boolean {
  if (!text) return false;
  return text.includes("<title>Just a moment") || text.includes("cf-browser-verification");
}

/**
 * Fetches text/HTML/JSON using CapacitorHttp on Native APK or POST /api/fetch on Vercel Web.
 * Direct HTTPS is enforced automatically for TMDB URLs.
 */
export async function networkFetchText(
  targetUrl: string,
  options: NetworkFetchOptions = {}
): Promise<NetworkFetchResult> {
  const cleanUrl = String(targetUrl || "").trim();
  if (!cleanUrl || !/^https?:\/\//i.test(cleanUrl)) {
    return { ok: false, status: 0, text: "", finalUrl: cleanUrl, contentType: "" };
  }

  const timeoutMs = Math.max(1500, Math.min(15000, Number(options.timeoutMs || 6500)));

  // 1. TMDB Guard: ALWAYS execute direct HTTPS fetch on BOTH Web & APK (never route through /api/fetch)
  if (isTmdbDirectUrl(cleanUrl)) {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs);
    try {
      const resp = await fetch(cleanUrl, {
        method: "GET",
        headers: options.headers ? { ...options.headers } : undefined,
        referrerPolicy: "no-referrer",
        signal: controller.signal,
      });
      const text = await resp.text();
      return {
        ok: resp.ok,
        status: resp.status,
        text,
        finalUrl: resp.url || cleanUrl,
        contentType: resp.headers.get("content-type") || "",
      };
    } catch {
      return { ok: false, status: 0, text: "", finalUrl: cleanUrl, contentType: "" };
    } finally {
      clearTimeout(timer);
    }
  }

  const referer = options.referer || options.headers?.Referer || options.headers?.referer || "";
  const origin =
    options.origin ||
    options.headers?.Origin ||
    options.headers?.origin ||
    (referer ? getOriginSafe(referer) : "");

  const mergedHeaders: Record<string, string> = {
    "User-Agent": DESKTOP_USER_AGENT,
    Accept: "text/html,application/xhtml+xml,application/xml;q=0.9,application/json,*/*;q=0.8",
    "Accept-Language": "en-US,en;q=0.9",
    ...(options.headers || {}),
  };
  if (referer) mergedHeaders.Referer = referer;
  if (origin) mergedHeaders.Origin = origin;

  // 2. Native APK Mode: Use CapacitorHttp.get() directly on the device
  if (isNativeApp()) {
    const capHttp = typeof window !== "undefined" ? window.Capacitor?.Plugins?.CapacitorHttp : undefined;
    if (capHttp && typeof capHttp.get === "function") {
      try {
        const res = await capHttp.get({
          url: cleanUrl,
          headers: mergedHeaders,
          connectTimeout: timeoutMs,
          readTimeout: timeoutMs,
          responseType: "text",
        });
        const rawData = res?.data;
        const text =
          typeof rawData === "string"
            ? rawData
            : rawData !== null && rawData !== undefined
            ? JSON.stringify(rawData)
            : "";
        const status = Number(res?.status || 0);
        const ok = status >= 200 && status < 300 && !isCloudflareChallengeHtml(text);
        const contentType =
          res?.headers?.["content-type"] || res?.headers?.["Content-Type"] || "";
        return {
          ok,
          status: isCloudflareChallengeHtml(text) ? 403 : status,
          text: ok ? text : "",
          finalUrl: res?.url || cleanUrl,
          contentType,
        };
      } catch {
        return { ok: false, status: 0, text: "", finalUrl: cleanUrl, contentType: "" };
      }
    }

    // Native WebView fallback when CapacitorHttp plugin object is absent
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs);
    try {
      const resp = await fetch(cleanUrl, {
        method: "GET",
        signal: controller.signal,
      });
      const text = await resp.text();
      const blocked = isCloudflareChallengeHtml(text);
      return {
        ok: resp.ok && !blocked,
        status: blocked ? 403 : resp.status,
        text: resp.ok && !blocked ? text : "",
        finalUrl: resp.url || cleanUrl,
        contentType: resp.headers.get("content-type") || "",
      };
    } catch {
      return { ok: false, status: 0, text: "", finalUrl: cleanUrl, contentType: "" };
    } finally {
      clearTimeout(timer);
    }
  }

  // 3. Vercel Web Mode: Route through POST /api/fetch serverless proxy (fallback /api/proxy)
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs + 1500);
  const postPayload = JSON.stringify({
    url: cleanUrl,
    headers: mergedHeaders,
    timeoutMs,
  });
  try {
    let resp = await fetch("/api/fetch", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: postPayload,
      signal: controller.signal,
    });
    if (resp.status === 404 || resp.status === 405) {
      resp = await fetch("/api/proxy", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: postPayload,
        signal: controller.signal,
      });
    }
    const finalUrl = resp.headers.get("x-final-url") || cleanUrl;
    const upstreamStatus = Number(resp.headers.get("x-upstream-status") || resp.status || 0);
    const contentType = resp.headers.get("content-type") || "";
    if (!resp.ok) {
      return { ok: false, status: upstreamStatus || resp.status, text: "", finalUrl, contentType };
    }
    const text = await resp.text();
    if (isCloudflareChallengeHtml(text)) {
      return { ok: false, status: 403, text: "", finalUrl, contentType };
    }
    return {
      ok: true,
      status: upstreamStatus || resp.status,
      text,
      finalUrl,
      contentType,
    };
  } catch {
    return { ok: false, status: 0, text: "", finalUrl: cleanUrl, contentType: "" };
  } finally {
    clearTimeout(timer);
  }
}

export async function networkFetchJson<T = unknown>(
  targetUrl: string,
  options: NetworkFetchOptions = {}
): Promise<{ ok: boolean; status: number; data: T | null; finalUrl: string }> {
  const res = await networkFetchText(targetUrl, {
    ...options,
    headers: {
      Accept: "application/json,text/plain,*/*",
      ...(options.headers || {}),
    },
  });
  if (!res.ok || !res.text) {
    return { ok: false, status: res.status, data: null, finalUrl: res.finalUrl };
  }
  try {
    return {
      ok: true,
      status: res.status,
      data: JSON.parse(res.text) as T,
      finalUrl: res.finalUrl,
    };
  } catch {
    return { ok: false, status: res.status, data: null, finalUrl: res.finalUrl };
  }
}

/**
 * Lightweight reachability check (HEAD with Range-GET fallback) for validating
 * direct media URLs before saving them to Custom Library.
 */
export async function networkProbeUrl(
  targetUrl: string,
  options: NetworkFetchOptions = {}
): Promise<{ ok: boolean; status: number; contentType: string; finalUrl: string; error?: string }> {
  const cleanUrl = String(targetUrl || "").trim();
  if (!cleanUrl || !/^https?:\/\//i.test(cleanUrl)) {
    return { ok: false, status: 0, contentType: "", finalUrl: cleanUrl, error: "Invalid URL" };
  }
  const timeoutMs = Math.max(1500, Math.min(8000, Number(options.timeoutMs || 5000)));
  const origin = options.origin || getOriginSafe(cleanUrl);
  const referer = options.referer || (origin ? `${origin}/` : "");
  const headers: Record<string, string> = {
    "User-Agent": DESKTOP_USER_AGENT,
    Accept: "*/*",
    ...(options.headers || {}),
  };
  if (referer) headers.Referer = referer;
  if (origin) headers.Origin = origin;

  if (isNativeApp()) {
    const capHttp = typeof window !== "undefined" ? window.Capacitor?.Plugins?.CapacitorHttp : undefined;
    if (capHttp && typeof capHttp.get === "function") {
      try {
        const res = await capHttp.get({
          url: cleanUrl,
          headers: { ...headers, Range: "bytes=0-63" },
          connectTimeout: timeoutMs,
          readTimeout: timeoutMs,
          responseType: "text",
        });
        const status = Number(res?.status || 0);
        const ok = status >= 200 && status < 400;
        const ct = res?.headers?.["content-type"] || res?.headers?.["Content-Type"] || "";
        return { ok, status, contentType: ct, finalUrl: res?.url || cleanUrl, error: ok ? undefined : `HTTP ${status}` };
      } catch (err) {
        return {
          ok: false,
          status: 0,
          contentType: "",
          finalUrl: cleanUrl,
          error: err instanceof Error ? err.message : "Host unreachable",
        };
      }
    }
  }

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs + 1000);
  try {
    const resp = await fetch("/api/fetch", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        url: cleanUrl,
        method: "HEAD",
        headOnly: true,
        headers,
        timeoutMs,
      }),
      signal: controller.signal,
    });
    const upstreamStatus = Number(resp.headers.get("x-upstream-status") || resp.status || 0);
    const finalUrl = resp.headers.get("x-final-url") || cleanUrl;
    const contentType = resp.headers.get("content-type") || "";
    const ok = resp.ok && upstreamStatus >= 200 && upstreamStatus < 400;
    let errorMsg: string | undefined;
    if (!ok) {
      try {
        const body = await resp.json();
        errorMsg = body?.error || `HTTP ${upstreamStatus || resp.status}`;
      } catch {
        errorMsg = `HTTP ${upstreamStatus || resp.status}`;
      }
    }
    return { ok, status: upstreamStatus || resp.status, contentType, finalUrl, error: errorMsg };
  } catch (err) {
    return {
      ok: false,
      status: 0,
      contentType: "",
      finalUrl: cleanUrl,
      error: err instanceof Error ? err.message : "Host unreachable",
    };
  } finally {
    clearTimeout(timer);
  }
}

