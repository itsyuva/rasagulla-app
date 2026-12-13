import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import vm from "node:vm";
import { createRequire } from "node:module";
import { fileURLToPath } from "node:url";
import { isPrivateOrReservedIp, validatePublicTargetUrl } from "../api/fetch.ts";
import { rewriteHlsManifest, validatePublicStreamUrl } from "../api/stream.ts";

const require = createRequire(import.meta.url);
const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const catalogHandler = require("../api/catalog.js");
const devServer = require("../dev-server.js");

const ROOT = path.resolve(__dirname, "..");

test("SSRF guard blocks private, loopback, and cloud metadata IPs", () => {
  assert.equal(isPrivateOrReservedIp("127.0.0.1"), true);
  assert.equal(isPrivateOrReservedIp("10.0.0.5"), true);
  assert.equal(isPrivateOrReservedIp("169.254.169.254"), true);
  assert.equal(isPrivateOrReservedIp("192.168.1.1"), true);
  assert.equal(isPrivateOrReservedIp("::1"), true);
  assert.equal(isPrivateOrReservedIp("fe80::1"), true);
  assert.equal(isPrivateOrReservedIp("1.1.1.1"), false);
  assert.equal(isPrivateOrReservedIp("8.8.8.8"), false);
});

test("validatePublicTargetUrl & validatePublicStreamUrl reject localhost, metadata, and non-http schemes", async () => {
  for (const blocked of [
    "http://127.0.0.1:3000/secret",
    "http://localhost/admin",
    "http://169.254.169.254/latest/meta-data/",
    "file:///etc/passwd",
    "ftp://example.com/file.m3u8",
  ]) {
    const fetchCheck = await validatePublicTargetUrl(blocked);
    assert.equal(fetchCheck.ok, false, `Expected fetch SSRF block for ${blocked}`);
    const streamCheck = await validatePublicStreamUrl(blocked);
    assert.equal(streamCheck.ok, false, `Expected stream SSRF block for ${blocked}`);
  }
});

test("rewriteHlsManifest proxies keys/maps while streaming standard segments directly by default, and proxies segments when proxySegments=true", () => {
  const manifest = [
    "#EXTM3U",
    "#EXT-X-VERSION:3",
    '#EXT-X-KEY:METHOD=AES-128,URI="keys/enc.key"',
    '#EXT-X-MAP:URI="init.mp4"',
    "#EXTINF:6.0,",
    "seg-001.ts",
    "#EXTINF:6.0,",
    "https://cdn.example.com/hls/seg-002.ts?token=abc",
  ].join("\n");

  // Default zero-hop mode: keys/maps stay proxied, normal .ts segments load directly from CDN
  const directMode = rewriteHlsManifest(
    manifest,
    "https://cdn.example.com/hls/index.m3u8",
    "https://player.example.com/",
    "https://player.example.com",
    false
  );

  assert.match(directMode, /URI="\/api\/stream\?url=https%3A%2F%2Fcdn\.example\.com%2Fhls%2Fkeys%2Fenc\.key/);
  assert.match(directMode, /URI="\/api\/stream\?url=https%3A%2F%2Fcdn\.example\.com%2Fhls%2Finit\.mp4/);
  assert.match(directMode, /\nhttps:\/\/cdn\.example\.com\/hls\/seg-001\.ts\n/);
  assert.match(directMode, /\nhttps:\/\/cdn\.example\.com\/hls\/seg-002\.ts\?token=abc$/);

  // Explicit proxySegments=true fallback mode: all segments route through /api/stream
  const proxiedMode = rewriteHlsManifest(
    manifest,
    "https://cdn.example.com/hls/index.m3u8",
    "https://player.example.com/",
    "https://player.example.com",
    true
  );

  assert.match(proxiedMode, /\/api\/stream\?url=https%3A%2F%2Fcdn\.example\.com%2Fhls%2Fseg-001\.ts&referer=/);
  assert.match(proxiedMode, /\/api\/stream\?url=https%3A%2F%2Fcdn\.example\.com%2Fhls%2Fseg-002\.ts%3Ftoken%3Dabc/);
});

test("parseTamilDhoolEpisodeTitle preserves Second Love episode numbers and dates bare Super Singer titles", () => {
  const { parseTamilDhoolEpisodeTitle } = catalogHandler._internals;

  const sl13 = parseTamilDhoolEpisodeTitle(
    "Second Love 09-08-2026 | Episode 13 Vijay Tv Show",
    "Second Love"
  );
  assert.equal(sl13.dateStr, "09-08-2026");
  assert.match(sl13.displayTitle, /Episode 13/i);
  assert.doesNotMatch(sl13.displayTitle, /Vijay Tv Show/i);

  const sl01 = parseTamilDhoolEpisodeTitle(
    "Second Love 28-06-2026 | Episode 01 Vijay Tv Show",
    "Second Love"
  );
  assert.match(sl01.displayTitle, /Episode 01/i);

  const ss12 = parseTamilDhoolEpisodeTitle(
    "Super Singer Season 12 06-12-2026 Vijay Tv Show",
    "Super Singer Season 12"
  );
  assert.equal(ss12.dateStr, "06-12-2026");
  assert.equal(ss12.displayTitle, "Super Singer Season 12 — 06-12-2026");

  const ssj11 = parseTamilDhoolEpisodeTitle(
    "Super Singer Junior 11 10-05-2026 Vijay Tv Show",
    "Super Singer"
  );
  assert.equal(ssj11.displayTitle, "Super Singer Junior 11 — 10-05-2026");
});

test("extractPaginationUrls normalizes www prefix across category pages", () => {
  const { extractPaginationUrls } = catalogHandler._internals;
  const html = `
    <div class="nav-links">
      <a class="page-numbers" href="https://www.arivumani.net/categories/super-singer-junior-11/page/2/">2</a>
      <a class="page-numbers" href="https://www.arivumani.net/categories/super-singer-junior-11/page/3/">3</a>
      <a class="next page-numbers" href="https://www.arivumani.net/categories/super-singer-junior-11/page/2/">Next</a>
    </div>
  `;
  const pg = extractPaginationUrls(
    html,
    "https://arivumani.net/categories/super-singer-junior-11/"
  );
  assert.equal(pg.currentPage, 1);
  assert.equal(
    pg.nextPageUrl,
    "https://www.arivumani.net/categories/super-singer-junior-11/page/2/"
  );
  assert.equal(pg.pages.some((p: { page: number }) => p.page === 3), true);
});

test("mergeWithLastGoodSnapshot protects rich catalog from degraded fallback overwrites", () => {
  const { mergeWithLastGoodSnapshot } = catalogHandler._internals;
  const cacheKey = "__test_snapshot_guard__";

  const richEps = Array.from({ length: 12 }, (_, i) => ({
    id: `ep-${i}`,
    showName: "Second Love",
    title: `Ep ${i}`,
  }));
  const richPayload = {
    ok: true,
    shows: [],
    items: richEps,
    episodes: richEps,
    movies: Array.from({ length: 6 }, (_, i) => ({ id: `mov-${i}`, title: `Movie ${i}` })),
  };
  const first = mergeWithLastGoodSnapshot(cacheKey, richPayload);
  assert.equal(first.movies.length, 6);

  const degradedEps = [{ id: "fallback-1", showName: "Second Love", title: "Fallback" }];
  const degradedPayload = {
    ok: true,
    shows: [],
    items: degradedEps,
    episodes: degradedEps,
    movies: [{ id: "fallback-mov-1", title: "Fallback Movie" }],
  };
  const guarded = mergeWithLastGoodSnapshot(cacheKey, degradedPayload);
  assert.equal(guarded.movies.length, 6);
  assert.equal(guarded.episodes.length >= 12, true);
});

test("rasagulla-core.js loads cleanly in browser-like sandbox and exports networkProbeUrl", () => {
  const code = fs.readFileSync(path.join(ROOT, "public/rasagulla-core.js"), "utf8");
  const sandbox: Record<string, unknown> = {
    window: {},
    navigator: { userAgent: "Mozilla/5.0" },
    URL,
    URLSearchParams,
    DOMParser: undefined,
    console,
    setTimeout,
    clearTimeout,
  };
  (sandbox.window as Record<string, unknown>).window = sandbox.window;
  vm.runInNewContext(code, sandbox, { filename: "public/rasagulla-core.js" });
  const win = sandbox.window as Record<string, Record<string, unknown>>;
  assert.equal(typeof win.RasagullaPlatform?.isNativeApp, "function");
  assert.equal(typeof win.RasagullaNetwork?.networkProbeUrl, "function");
  assert.equal(typeof win.RasagullaExtractor?.extractUniversalLibraryItem, "function");
  assert.equal(typeof win.RasagullaExtractor?.resolveUniversalStreams, "function");
});

test("dedupeEpisodes removes duplicate show+title+date entries while preserving distinct live streams", () => {
  const { dedupeEpisodes } = catalogHandler._internals;
  assert.equal(typeof dedupeEpisodes, "function");
  const sample = [
    { id: "djd-1", showName: "Dance Jodi Dance", title: "Dance Jodi Dance — 20-09-2026", date: "20-09-2026", isLiveStream: false },
    { id: "djd-2", showName: "Dance Jodi Dance", title: "Dance Jodi Dance — 20-09-2026", date: "20-09-2026", isLiveStream: false },
    { id: "sl-1", showName: "Second Love", title: "Second Love — Episode 10", date: "18-08-2026", isLiveStream: false },
    { id: "sl-2", showName: "Second Love", title: "Second Love — Episode 10", date: "18-08-2026", isLiveStream: false },
    { id: "live-1", showName: "Bigg Boss Tamil", title: "Live Cam 1", date: "LIVE", isLiveStream: true },
    { id: "live-2", showName: "Bigg Boss Tamil", title: "Live Cam 2", date: "LIVE", isLiveStream: true },
  ];
  const deduped = dedupeEpisodes(sample);
  assert.equal(deduped.length, 4);
  assert.equal(deduped.filter((e: { showName: string }) => e.showName === "Dance Jodi Dance").length, 1);
  assert.equal(deduped.filter((e: { showName: string }) => e.showName === "Second Love").length, 1);
  assert.equal(deduped.filter((e: { isLiveStream: boolean }) => e.isLiveStream).length, 2);
});

test("app.js, styles.css, sw.js, stream.ts, and index.html pass v13 production QA invariants", () => {
  const appJs = fs.readFileSync(path.join(ROOT, "public/app.js"), "utf8");
  const stylesCss = fs.readFileSync(path.join(ROOT, "public/styles.css"), "utf8");
  const indexHtml = fs.readFileSync(path.join(ROOT, "public/index.html"), "utf8");
  const swJs = fs.readFileSync(path.join(ROOT, "public/sw.js"), "utf8");
  const streamTs = fs.readFileSync(path.join(ROOT, "api/stream.ts"), "utf8");

  // No leaked internal Secrets copy
  assert.doesNotMatch(appJs, /configure in Secrets panel|AI Studio Secrets/i);
  // Part 1.1: Iframe fullscreen + no-referrer + direct HLS prioritization + fallback hint
  assert.match(appJs, /id="rasagulla-iframe-player"[\s\S]{0,420}allowfullscreen[\s\S]{0,80}webkitallowfullscreen[\s\S]{0,80}mozallowfullscreen[\s\S]{0,120}referrerpolicy="no-referrer"/);
  assert.match(appJs, /iframe-fallback-hint/);
  assert.match(appJs, /if\s*\(state\.player\?\.open\s*\|\|\s*state\.settingsDrawerOpen\)/);
  assert.doesNotMatch(appJs, /existingDur\s*=\s*prev\?\.durationSec\s*\|\|\s*2700/);
  assert.match(appJs, /recordIframeWatchStarted\(p\.episode,\s*true\)/);
  // No transient Infinity -> LIVE bug
  assert.doesNotMatch(appJs, /if\s*\(\s*dur\s*===\s*Infinity\s*&&\s*!p\.isLive\s*\)/);

  // Part 1.2: Movie isMovieItem detection, strict offline banner guard, tightened 6s+4s stall watchdog, non-fatal detail capture
  assert.match(appJs, /isMovie:\s*true/);
  assert.match(appJs, /\/5movierulz\/i\.test/);
  assert.match(appJs, /const isActuallyOffline = typeof navigator !== "undefined" && navigator\.onLine === false;[\s\S]{0,80}if \(p\.offlineBanner && isActuallyOffline\)/);
  assert.match(appJs, /scheduleFirstFrameWatchdog\(6000\)/);
  assert.match(appJs, /lastHlsNonFatalDetail/);

  // Part 1.3: Capture-phase keydown, fresh #home hero fallback, left-rail Settings + data-focusable, row-custom-ep-grid
  assert.match(appJs, /window\.addEventListener\(\s*"keydown",[\s\S]*?true\s*\);/);
  assert.match(appJs, /rail-nav-settings/);
  assert.match(appJs, /row-custom-ep-grid/);

  // Part 1.4: Catalog skeleton loaders + scroll restoration
  assert.match(appJs, /state\.catalogSynced/);
  assert.match(appJs, /prevStageTop/);

  // Real ABR Auto level (-1), 5Mbps initial estimate, offline guard, dynamic resolution badge
  assert.match(appJs, /if\s*\(\s*quality\s*===\s*"Auto"\s*\)\s*\{\s*hls\.currentLevel\s*=\s*-1;\s*hls\.nextLevel\s*=\s*-1;/);
  assert.match(appJs, /abrEwmaDefaultEstimate:\s*5000000/);
  assert.match(appJs, /navigator\.onLine\s*===\s*false/);
  assert.match(appJs, /player-quality-readonly/);
  assert.match(appJs, /formatResolutionLabel/);

  // Deterministic history sync, async race-condition guards, iframe cleanup, honest storage label, SW registration
  assert.match(appJs, /function syncStateFromLocationHash/);
  assert.doesNotMatch(appJs, /ignoreNextPopstate/);
  assert.match(appJs, /state\.player\.sessionSeq/);
  assert.match(appJs, /state\.seasonFetchSeq/);
  assert.match(appJs, /iframeEl\.src\s*=\s*"about:blank"/);
  assert.match(appJs, /Local Device Only/);
  assert.match(appJs, /serviceWorker\.register\("\/sw\.js"\)/);

  // Part 2: Proactive GitHub update notifier, throttle, dismissal, floating banner, __applyAppUpdate & SW SKIP_WAITING
  assert.match(appJs, /rasagulla_ota_last_check_v1/);
  assert.match(appJs, /rasagulla_ota_dismissed_version_v1/);
  assert.match(appJs, /function renderUpdateToastBanner/);
  assert.match(appJs, /window\.__applyAppUpdate\s*=\s*async function/);
  assert.match(appJs, /window\.__dismissUpdateBanner\s*=\s*function/);
  assert.match(appJs, /type:\s*"SKIP_WAITING"/);
  assert.match(appJs, /AndroidBridge/);
  assert.match(swJs, /SKIP_WAITING/);
  assert.match(swJs, /rasagulla-shell-v14/);

  // Part 3: Adaptive resolution step-down, VOD HLS buffer tuning, zero-buffer segment pipeTo + 1h cache
  assert.match(appJs, /autoLevelCapping\s*=\s*lowerTier\.idx/);
  assert.match(appJs, /maxBufferLength:\s*30/);
  assert.match(appJs, /maxMaxBufferLength:\s*60/);
  assert.match(appJs, /fragLoadingMaxRetry:\s*4/);
  assert.match(appJs, /Switch to Backup Mirror/);
  assert.match(streamTs, /public,\s*max-age=3600/);
  assert.match(streamTs, /upstream\.body\.pipeTo/);

  // CSS invariants: v12 + v13 (64px pills padding, truncation, #38bdf8 dpad ring, update toast z-index 160)
  assert.match(stylesCss, /\.ensemble-stage-section\s*\{[\s\S]*?flex-shrink:\s*0;/);
  assert.match(stylesCss, /html\.web-mode\s+\.settings-grid-2col\s*\{\s*align-items:\s*start;/);
  assert.match(stylesCss, /\.failover-telemetry-pill\s*\{[\s\S]*?top:\s*68px;/);
  assert.match(stylesCss, /\.player-seek-slider::-moz-range-thumb/);
  assert.match(stylesCss, /@media\s*\(min-width:\s*821px\)/);
  assert.match(stylesCss, /\.player-gesture-badge\s*\{[\s\S]*?top:\s*76px;/);
  assert.match(stylesCss, /\.iframe-hud-sensor\s*\{[\s\S]*?position:\s*fixed;[\s\S]*?z-index:\s*140;/);
  assert.match(stylesCss, /\.skeleton-shimmer-card/);
  assert.match(stylesCss, /padding-right:\s*64px/);
  assert.match(stylesCss, /scroll-padding-right:\s*64px/);
  assert.match(stylesCss, /#38bdf8/);
  assert.match(stylesCss, /\.update-toast-banner\s*\{[\s\S]*?z-index:\s*160;/);

  // Viewport zoom unlocked & cache-busted v=14 static assets
  assert.doesNotMatch(indexHtml, /user-scalable=no|maximum-scale=1\.0/);
  assert.match(indexHtml, /\/styles\.css\?v=14/);
  assert.match(indexHtml, /\/rasagulla-core\.js\?v=14/);
  assert.match(indexHtml, /\/app\.js\?v=14/);
});

test("Live HTTP server endpoints return structured JSON, 405 on GET POST-only routes, static PWA files, and zero 500 crashes", async () => {
  await new Promise<void>((resolve) => devServer.listen(0, resolve));
  const addr = devServer.address() as { port: number };
  const base = `http://127.0.0.1:${addr.port}`;

  try {
    // 1. Static files, index.html, favicon.ico, robots.txt, sw.js
    const idxRes = await fetch(`${base}/`);
    assert.equal(idxRes.status, 200);
    const idxHtml = await idxRes.text();
    assert.match(idxHtml, /Rasagulla/);
    assert.match(idxHtml, /\?v=14/);

    const favRes = await fetch(`${base}/favicon.ico`);
    assert.equal(favRes.status, 200);
    assert.ok((await favRes.arrayBuffer()).byteLength > 22);

    const robotsRes = await fetch(`${base}/robots.txt`);
    assert.equal(robotsRes.status, 200);
    assert.match(await robotsRes.text(), /User-agent:/i);

    const swRes = await fetch(`${base}/sw.js`);
    assert.equal(swRes.status, 200);
    assert.match(await swRes.text(), /rasagulla-shell-v14/);

    // 2. GET on POST-only routes (/api/fetch, /api/proxy) returns 405 structured JSON (never 500)
    for (const route of ["/api/fetch", "/api/proxy"]) {
      const res405 = await fetch(`${base}${route}`, { method: "GET" });
      assert.equal(res405.status, 405, `Expected 405 on GET ${route}`);
      const json405 = (await res405.json()) as { ok: boolean; error: string };
      assert.equal(json405.ok, false);
      assert.match(json405.error, /Method not allowed/i);
    }

    // 3. /api/fetch SSRF guard returns 403 structured JSON (never 500)
    const fetchSsrf = await fetch(`${base}/api/fetch`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ url: "http://127.0.0.1:3000/" }),
    });
    assert.equal(fetchSsrf.status, 403);
    const fetchSsrfJson = (await fetchSsrf.json()) as { ok: boolean; code: string };
    assert.equal(fetchSsrfJson.ok, false);
    assert.equal(fetchSsrfJson.code, "SSRF_IP_BLOCKED");

    // 4. /api/stream SSRF guard & omitted referer/origin handling (never 500)
    const streamSsrf = await fetch(
      `${base}/api/stream?url=${encodeURIComponent("http://169.254.169.254/latest/meta-data/")}`
    );
    assert.equal(streamSsrf.status, 403);
    const streamSsrfJson = (await streamSsrf.json()) as { ok: boolean; code: string };
    assert.equal(streamSsrfJson.ok, false);
    assert.equal(streamSsrfJson.code, "SSRF_IP_BLOCKED");

    const streamMissingUrl = await fetch(`${base}/api/stream`);
    assert.equal(streamMissingUrl.status, 400);

    // 5. /api/tmdb returns clean 200 JSON without crashing even if key is unset
    const tmdbRes = await fetch(`${base}/api/tmdb?title=Bigg+Boss+Tamil`);
    assert.equal(tmdbRes.status, 200);
    const tmdbJson = (await tmdbRes.json()) as { ok: boolean };
    assert.equal(tmdbJson.ok, true);

    // 6. /api/catalog omits duplicate items array, sets proper Cache-Control, and scrapes cleanly
    const slRes = await fetch(
      `${base}/api/catalog?url=${encodeURIComponent("https://arivumani.net/categories/second-love/")}`
    );
    assert.equal(slRes.status, 200);
    assert.match(String(slRes.headers.get("cache-control") || ""), /s-maxage=300/);
    const slJson = (await slRes.json()) as { episodes: Array<{ title: string }>; items?: unknown };
    assert.equal(slJson.items, undefined, "Expected duplicate 'items' key to be omitted from /api/catalog");
    assert.ok(slJson.episodes.length >= 15, `Expected >=15 Second Love episodes, got ${slJson.episodes.length}`);
    assert.ok(
      slJson.episodes.some((e) => /Episode 0?1\b/i.test(e.title)),
      "Expected Second Love Episode 01 to be present"
    );

    const ssjRes = await fetch(
      `${base}/api/catalog?url=${encodeURIComponent("https://arivumani.net/categories/super-singer-junior-11/")}`
    );
    assert.equal(ssjRes.status, 200);
    const ssjJson = (await ssjRes.json()) as { episodes: Array<{ title: string }> };
    assert.ok(ssjJson.episodes.length >= 30, `Expected >=30 SSJ11 episodes, got ${ssjJson.episodes.length}`);
    assert.ok(
      ssjJson.episodes.some((e) => /Grand Launch|Episode 0?1\b/i.test(e.title)),
      "Expected Super Singer Jr 11 Grand Launch / Episode 1 to be loaded"
    );
    assert.equal(
      ssjJson.episodes.some((e) => e.title.trim() === "Super Singer Junior 11"),
      false,
      "Expected zero bare duplicate 'Super Singer Junior 11' titles without dates"
    );
  } finally {
    await new Promise<void>((resolve) => devServer.close(() => resolve()));
  }
});
