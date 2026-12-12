// ============================================================================
// Rasagulla Vercel Serverless Function: /api/proxy
// Delegates cleanly to /api/fetch so both endpoints share identical SSRF
// validation, Node 20 CJS safety, HEAD probe support, and structured errors.
// ============================================================================

import type { IncomingMessage, ServerResponse } from "node:http";
import fetchHandler from "./fetch";

type VercelReq = IncomingMessage & {
  query?: Record<string, string | string[] | undefined>;
  body?: unknown;
};

type VercelRes = ServerResponse & {
  status?: (code: number) => VercelRes;
  json?: (payload: unknown) => VercelRes;
  send?: (payload: string | Buffer) => VercelRes;
};

export default async function handler(req: VercelReq, res: VercelRes): Promise<void> {
  try {
    await fetchHandler(req, res);
  } catch (err) {
    if (!res.writableEnded) {
      if (!res.headersSent) {
        res.statusCode = 502;
        res.setHeader("Content-Type", "application/json; charset=utf-8");
      }
      const msg = err instanceof Error ? err.message : "Unexpected proxy handler error";
      res.end(JSON.stringify({ ok: false, code: "PROXY_HANDLER_ERROR", error: msg }));
    }
  }
}
