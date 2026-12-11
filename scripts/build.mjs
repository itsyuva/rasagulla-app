import fs from "node:fs";
import path from "node:path";
import vm from "node:vm";
import Module from "node:module";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, "..");
const checkOnly = process.argv.includes("--check");

const FORBIDDEN_FRONTEND_IMPORTS = [
  /\bfrom\s+["']node:/,
  /\brequire\s*\(\s*["'](?:node:|fs|path|http|https|stream|crypto|os|child_process|net|tls|zlib|url|util|@vercel\/)/,
  /\bfrom\s+["'](?:fs|path|http|https|stream|crypto|os|child_process|net|tls|zlib|url|util|@vercel\/)/,
  /\bprocess\.env\b/,
];

function stripTs(code, filename) {
  if (typeof Module.stripTypeScriptTypes === "function") {
    return Module.stripTypeScriptTypes(code, { mode: "strip", sourceUrl: filename });
  }
  throw new Error("Node 22+ stripTypeScriptTypes is required to compile TypeScript sources.");
}

function validateJsSyntax(jsCode, filename, isEsm = false) {
  if (isEsm) {
    // Convert top-level import/export lines into valid Script statements for syntax verification
    const transformed = jsCode
      .replace(/^\s*import\s+[\s\S]*?from\s+["'][^"']+["'];?\s*$/gm, "")
      .replace(/^\s*export\s+\{[^}]*\};?\s*$/gm, "")
      .replace(/^\s*export\s+default\s+/gm, "const __defaultExport = ")
      .replace(/^\s*export\s+(async\s+function|function|const|let|var|class)\s+/gm, "$1 ");
    new vm.Script(transformed, { filename });
  } else {
    new vm.Script(jsCode, { filename });
  }
}

const frontendSources = [
  { rel: "src/utils/platform.ts", globalName: "RasagullaPlatform" },
  { rel: "src/services/networkAdapter.ts", globalName: "RasagullaNetwork" },
  { rel: "src/services/universalExtractor.ts", globalName: "RasagullaExtractor" },
];

const bundledSections = [];

for (const entry of frontendSources) {
  const abs = path.join(ROOT, entry.rel);
  const tsCode = fs.readFileSync(abs, "utf8");

  // Enforce zero Node.js or Vercel serverless imports in frontend bundle
  for (const forbidden of FORBIDDEN_FRONTEND_IMPORTS) {
    if (forbidden.test(tsCode)) {
      throw new Error(`Forbidden Node/Vercel reference (${forbidden}) detected in frontend module ${entry.rel}`);
    }
  }

  const stripped = stripTs(tsCode, entry.rel);
  validateJsSyntax(stripped, entry.rel, true);

  // Rewrite relative imports to the shared IIFE scope & collect exported identifiers
  const exportedNames = [];
  const moduleBody = stripped
    .replace(/^\s*import\s+\{([^}]+)\}\s+from\s+["'][^"']+["'];?\s*$/gm, (_m, imports) => {
      return `// imported: ${imports.trim().replace(/\s+/g, " ")}`;
    })
    .replace(/^\s*export\s+(?:async\s+)?function\s+([A-Za-z0-9_$]+)/gm, (full, fnName) => {
      exportedNames.push(fnName);
      return full.replace(/^\s*export\s+/, "");
    })
    .replace(/^\s*export\s+(?:const|let|var)\s+([A-Za-z0-9_$]+)/gm, (full, varName) => {
      exportedNames.push(varName);
      return full.replace(/^\s*export\s+/, "");
    });

  bundledSections.push(
    `  // --- ${entry.rel} ---\n${moduleBody}\n  window.${entry.globalName} = Object.freeze({ ${exportedNames.join(", ")} });`
  );
}

// Validate all Vercel serverless API files (.ts and .js) and public/app.js
const apiDir = path.join(ROOT, "api");
if (fs.existsSync(apiDir)) {
  for (const file of fs.readdirSync(apiDir)) {
    const abs = path.join(apiDir, file);
    if (!fs.statSync(abs).isFile()) continue;
    if (file.endsWith(".ts")) {
      const tsCode = fs.readFileSync(abs, "utf8");
      const stripped = stripTs(tsCode, `api/${file}`);
      validateJsSyntax(stripped, `api/${file}`, true);
    } else if (file.endsWith(".js")) {
      const jsCode = fs.readFileSync(abs, "utf8");
      validateJsSyntax(jsCode, `api/${file}`, false);
    }
  }
}

const appJsPath = path.join(ROOT, "public", "app.js");
if (fs.existsSync(appJsPath)) {
  validateJsSyntax(fs.readFileSync(appJsPath, "utf8"), "public/app.js", false);
}

const publicTmdbKey = String(
  process.env.VITE_TMDB_API_KEY || process.env.NEXT_PUBLIC_TMDB_API_KEY || ""
).trim();

const banner = `// ============================================================================
// AUTO-GENERATED STATIC BUNDLE — DO NOT EDIT DIRECTLY
// Built from src/utils/platform.ts, src/services/networkAdapter.ts,
// and src/services/universalExtractor.ts via scripts/build.mjs.
// 100% Static Browser & Capacitor Android/TV APK Compatible (Zero Node Imports).
// ============================================================================
(function () {
  "use strict";
  window.__RASAGULLA_PUBLIC_ENV__ = Object.freeze({
    TMDB_API_KEY: ${JSON.stringify(publicTmdbKey)},
  });
${bundledSections.join("\n\n")}
})();
`;

validateJsSyntax(banner, "public/rasagulla-core.js", false);

if (!checkOnly) {
  const outPath = path.join(ROOT, "public", "rasagulla-core.js");
  fs.writeFileSync(outPath, banner, "utf8");
  console.log(`[Rasagulla Build] Wrote static dual-target core -> public/rasagulla-core.js (${banner.length} bytes)`);
}
console.log("[Rasagulla Build] Type-strip, static bundle & serverless API validation passed with 0 errors.");
