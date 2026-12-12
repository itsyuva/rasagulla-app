import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import vm from "node:vm";
import { isPrivateOrReservedIp, validatePublicTargetUrl } from "../api/fetch";
import { rewriteHlsManifest, validatePublicStreamUrl } from "../api/stream";
// eslint-disable-next-line @typescript-eslint/no-var-requires
const catalogHandler = require("../api/catalog.js");
// eslint-disable-next-line @typescript-eslint/no-var-requires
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

test("rewriteHlsManifest rewrites relative/absolute segments and EXT-X-KEY/MAP URIs through /api/stream", () => {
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

  const rewritten = rewriteHlsManifest(
    manifest,
    "https://cdn.example.com/hls/index.m3u8",
    "https://player.example.com/",
    "https://player.example.com"
  );

  assert.match(rewritten, /URI="\/api\/stream\?url=https%3A%2F%2Fcdn\.example\.com%2Fhls%2Fkeys%2Fenc\.key/);
  assert.match(rewritten, /URI="\/api\/stream\?url=https%3A%2F%2Fcdn\.example\.com%2Fhls%2Finit\.mp4/);
  assert.match(rewritten, /\/api\/stream\?url=https%3A%2F%2Fcdn\.example\.com%2Fhls%2Fseg-001\.ts&referer=/);
  assert.match(rewritten, /\/api\/stream\?url=https%3A%2F%2Fcdn\.example\.com%2Fhls%2Fseg-002\.ts%3Ftoken%3Dabc/);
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

test("app.js, styles.css, and index.html pass production QA invariants", () => {
  const appJs = fs.readFileSync(path.join(ROOT, "public/app.js"), "utf8");
  const stylesCss = fs.readFileSync(path.join(ROOT, "public/styles.css"), "utf8");
  const indexHtml = fs.readFileSync(path.join(ROOT, "public/index.html"), "utf8");

  // No leaked internal Secrets copy
  assert.doesNotMatch(appJs, /configure in Secrets panel|AI Studio Secrets/i);
  // No redundant allowfullscreen attribute on iframe player
  assert.doesNotMatch(appJs, /id="rasagulla-iframe-player"[\s\S]{0,300}\ballowfullscreen\b/);
  // No transient Infinity -> LIVE bug
  assert.doesNotMatch(appJs, /if\s*\(\s*dur\s*===\s*Infinity\s*&&\s*!p\.isLive\s*\)/);
  // Real ABR Auto level (-1) and 480p quality support
  assert.match(appJs, /if\s*\(\s*quality\s*===\s*"Auto"\s*\)\s*\{\s*hls\.currentLevel\s*=\s*-1;\s*hls\.nextLevel\s*=\s*-1;/);
  assert.match(appJs, /\["1080p",\s*"720p",\s*"480p",\s*"Auto"\]/);
  // Ensemble hero flex-shrink: 0 & Settings 2-col align-items: start & Telemetry pill clearance
  assert.match(stylesCss, /\.ensemble-stage-section\s*\{[\s\S]*?flex-shrink:\s*0;/);
  assert.match(stylesCss, /html\.web-mode\s+\.settings-grid-2col\s*\{\s*align-items:\s*start;/);
  assert.match(stylesCss, /\.failover-telemetry-pill\s*\{[\s\S]*?top:\s*68px;/);
  // Cache-busted v=11 static assets
  assert.match(indexHtml, /\/styles\.css\?v=11/);
  assert.match(indexHtml, /\/rasagulla-core\.js\?v=11/);
  assert.match(indexHtml, /\/app\.js\?v=11/);
});

test("Live HTTP server endpoints return structured JSON and zero 500 crashes", async () => {
  await new Promise<void>((resolve) => devServer.listen(0, resolve));
  const addr = devServer.address() as { port: number };
  const base = `http://127.0.0.1:${addr.port}`;

  try {
    // 1. Static files & index.html
    const idxRes = await fetch(`${base}/`);
    assert.equal(idxRes.status, 200);
    const idxHtml = await idxRes.text();
    assert.match(idxHtml, /Rasagulla/);

    // 2. /api/fetch SSRF guard returns 403 structured JSON (never 500)
    const fetchSsrf = await fetch(`${base}/api/fetch`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ url: "http://127.0.0.1:3000/" }),
    });
    assert.equal(fetchSsrf.status, 403);
    const fetchSsrfJson = (await fetchSsrf.json()) as { ok: boolean; code: string };
    assert.equal(fetchSsrfJson.ok, false);
    assert.equal(fetchSsrfJson.code, "SSRF_IP_BLOCKED");

    // 3. /api/stream SSRF guard returns 403 structured JSON (never 500)
    const streamSsrf = await fetch(
      `${base}/api/stream?url=${encodeURIComponent("http://169.254.169.254/latest/meta-data/")}`
    );
    assert.equal(streamSsrf.status, 403);
    const streamSsrfJson = (await streamSsrf.json()) as { ok: boolean; code: string };
    assert.equal(streamSsrfJson.ok, false);
    assert.equal(streamSsrfJson.code, "SSRF_IP_BLOCKED");

    // 4. /api/tmdb returns clean 200 JSON without crashing even if key is unset
    const tmdbRes = await fetch(`${base}/api/tmdb?title=Bigg+Boss+Tamil`);
    assert.equal(tmdbRes.status, 200);
    const tmdbJson = (await tmdbRes.json()) as { ok: boolean };
    assert.equal(tmdbJson.ok, true);

    // 5. /api/catalog Second Love & Super Singer Jr 11 live scrapes
    const slRes = await fetch(
      `${base}/api/catalog?url=${encodeURIComponent("https://arivumani.net/categories/second-love/")}`
    );
    assert.equal(slRes.status, 200);
    const slJson = (await slRes.json()) as { episodes: Array<{ title: string }> };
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
