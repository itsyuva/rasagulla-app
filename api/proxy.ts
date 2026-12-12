// ============================================================================
// Rasagulla Vercel Serverless Function: /api/proxy
// Delegates cleanly to /api/fetch so both endpoints share identical SSRF
// validation, Node 20 CJS safety, HEAD probe support, and structured errors.
// ============================================================================

import fetchHandler from "./fetch";
export default fetchHandler;
