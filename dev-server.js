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

const PORT = process.env.PORT || 3000;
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
};

function createVercelRes(res) {
  res.status = (code) => {
    res.statusCode = code;
    return res;
  };
  res.json = (obj) => {
    res.setHeader("Content-Type", "application/json; charset=utf-8");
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
  const parsed = url.parse(req.url, true);
  req.query = parsed.query || {};
  const vRes = createVercelRes(res);

  if (parsed.pathname === "/api/proxy") {
    return proxyHandler(req, vRes);
  }
  if (parsed.pathname === "/api/fetch") {
    return fetchHandler(req, vRes);
  }
  if (parsed.pathname === "/api/stream") {
    return streamHandler(req, vRes);
  }
  if (parsed.pathname === "/api/catalog") {
    return catalogHandler(req, vRes);
  }
  if (parsed.pathname === "/api/image") {
    return imageHandler(req, vRes);
  }
  if (parsed.pathname === "/api/cutout") {
    return cutoutHandler(req, vRes);
  }
  if (parsed.pathname === "/api/custom-library") {
    return customLibraryHandler(req, vRes);
  }
  if (parsed.pathname === "/api/progress") {
    return progressHandler(req, vRes);
  }
  if (parsed.pathname === "/api/tmdb") {
    return tmdbHandler(req, vRes);
  }
  if (parsed.pathname && parsed.pathname.startsWith("/assets/cutouts/")) {
    req.query.file = path.basename(parsed.pathname);
    return cutoutHandler(req, vRes);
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
  fs.createReadStream(filePath).pipe(res);
});

if (require.main === module) {
  server.listen(PORT, () => {
    console.log(`Rasagulla Web & TV server listening on http://localhost:${PORT}`);
  });
}

module.exports = server;
