const http = require("http");
const fs = require("fs");
const path = require("path");
const url = require("url");
const Module = require("module");
const vm = require("vm");

function loadTsHandler(relPath) {
  const absPath = path.join(__dirname, relPath);
  const tsSource = fs.readFileSync(absPath, "utf8");
  const stripped = Module.stripTypeScriptTypes(tsSource, {
    mode: "strip",
    sourceUrl: absPath,
  });
  // Convert ESM import/export syntax for lightweight local CommonJS execution
  const cjsCode = stripped
    .replace(
      /^\s*import\s+([A-Za-z0-9_$]+)\s+from\s+["']([^"']+)["'];?\s*$/gm,
      'const $1 = require("$2");'
    )
    .replace(
      /^\s*import\s+\{([^}]+)\}\s+from\s+["']([^"']+)["'];?\s*$/gm,
      (_m, spec, modPath) => `const {${spec.replace(/\bas\b/g, ":")}} = require("${modPath}");`
    )
    .replace(/^\s*export\s+default\s+/gm, "module.exports = ")
    .replace(/^\s*export\s+(async\s+function|function|const|let|var)\s+/gm, "$1 ");

  const mod = { exports: {} };
  const wrapper = Module.wrap(cjsCode);
  const compiled = vm.runInThisContext(wrapper, { filename: absPath });
  compiled(mod.exports, require, mod, absPath, path.dirname(absPath));
  return typeof mod.exports === "function" ? mod.exports : mod.exports.default;
}

const catalogHandler = require("./api/catalog");
const fetchHandler = loadTsHandler("./api/fetch.ts");
const proxyHandler = fetchHandler;
const streamHandler = loadTsHandler("./api/stream.ts");
const imageHandler = require("./api/image");
const cutoutHandler = require("./api/cutout");
const customLibraryHandler = require("./api/custom-library");
const progressHandler = require("./api/progress");
const tmdbHandler = require("./api/tmdb");

const requestedPort = Number(process.env.DEV_PORT || process.env.PORT);
const PORT = requestedPort && requestedPort !== 8080 ? requestedPort : 3000;
const PUBLIC_DIR = path.join(__dirname, "public");

const MIME_TYPES = {
  ".html": "text/html; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".js": "application/javascript; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".png": "image/png",
  ".jpg": "image/jpeg",
  ".jpeg": "image/jpeg",
  ".webp": "image/webp",
  ".svg": "image/svg+xml",
  ".ico": "image/x-icon",
  ".txt": "text/plain; charset=utf-8",
};

function createVercelRes(res) {
  res.status = (code) => {
    res.statusCode = code;
    return res;
  };
  res.json = (obj) => {
    if (!res.headersSent) {
      res.setHeader("Content-Type", "application/json; charset=utf-8");
    }
    res.end(JSON.stringify(obj));
    return res;
  };
  res.send = (body) => {
    if (Buffer.isBuffer(body) || typeof body === "string") {
      res.end(body);
    } else {
      res.end(String(body));
    }
    return res;
  };
  return res;
}

const server = http.createServer(async (req, res) => {
  try {
    const parsed = url.parse(req.url || "/", true);
    req.query = parsed.query || {};
    const vRes = createVercelRes(res);

    if (parsed.pathname === "/api/proxy") {
      return await proxyHandler(req, vRes);
    }
    if (parsed.pathname === "/api/fetch") {
      return await fetchHandler(req, vRes);
    }
    if (parsed.pathname === "/api/stream") {
      return await streamHandler(req, vRes);
    }
    if (parsed.pathname === "/api/catalog") {
      return await catalogHandler(req, vRes);
    }
    if (parsed.pathname === "/api/image") {
      return await imageHandler(req, vRes);
    }
    if (parsed.pathname === "/api/cutout") {
      return await cutoutHandler(req, vRes);
    }
    if (parsed.pathname === "/api/custom-library") {
      return await customLibraryHandler(req, vRes);
    }
    if (parsed.pathname === "/api/progress") {
      return await progressHandler(req, vRes);
    }
    if (parsed.pathname === "/api/tmdb") {
      return await tmdbHandler(req, vRes);
    }
    if (parsed.pathname && parsed.pathname.startsWith("/assets/cutouts/")) {
      req.query.file = path.basename(parsed.pathname);
      return await cutoutHandler(req, vRes);
    }

    let filePath = path.join(PUBLIC_DIR, parsed.pathname === "/" ? "index.html" : parsed.pathname);
    if (!filePath.startsWith(PUBLIC_DIR + path.sep) && filePath !== path.join(PUBLIC_DIR, "index.html")) {
      res.statusCode = 403;
      return res.end("Forbidden");
    }

    if (!fs.existsSync(filePath) || fs.statSync(filePath).isDirectory()) {
      filePath = path.join(PUBLIC_DIR, "index.html");
    }

    const ext = path.extname(filePath).toLowerCase();
    res.setHeader("Content-Type", MIME_TYPES[ext] || "application/octet-stream");
    if (ext === ".png" || ext === ".jpg" || ext === ".jpeg" || ext === ".webp") {
      res.setHeader("Cache-Control", "public, max-age=31536000, immutable");
    } else if (ext === ".css" || ext === ".js") {
      res.setHeader("Cache-Control", "public, max-age=60");
    }
    const stream = fs.createReadStream(filePath);
    stream.on("error", (err) => {
      console.error("[dev-server] Static stream error:", err.message);
      if (!res.headersSent) {
        res.statusCode = 500;
        res.end("Internal Server Error");
      } else {
        res.end();
      }
    });
    stream.pipe(res);
  } catch (err) {
    console.error("[dev-server] Unhandled request error:", err);
    if (!res.headersSent) {
      res.statusCode = 500;
      res.setHeader("Content-Type", "application/json; charset=utf-8");
      res.end(JSON.stringify({ error: "Internal server error", code: "DEV_SERVER_ERROR" }));
    } else if (!res.writableEnded) {
      res.end();
    }
  }
});

if (require.main === module) {
  server.on("error", (err) => {
    console.error(`[dev-server] Failed to listen on http://0.0.0.0:${PORT}:`, err.message);
    process.exitCode = 1;
  });
  server.listen(PORT, "0.0.0.0", () => {
    console.log(`Rasagulla Web & TV server listening on http://0.0.0.0:${PORT}`);
  });
}

module.exports = server;
