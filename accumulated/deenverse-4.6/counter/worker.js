// Deenverse download counter.
// GET /count -> {"count": N}  (CORS open, read by download.html)
// GET /dl    -> increments count in KV, 302 redirects to the APK on Pages.
//               Android DownloadManager and browsers follow the redirect,
//               so in-app update (version.json apkUrl -> /dl) still works.
// Note: KV is eventually consistent; simultaneous downloads could rarely
// under-count by one. Fine for a download tally.
const APK_URL = "https://deenverse-bkc.pages.dev/Deenverse.apk";
const CORS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, OPTIONS",
};

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") {
      return new Response(null, { headers: CORS });
    }
    if (url.pathname === "/dl") {
      const cur = parseInt((await env.COUNTER.get("count")) || "0", 10) || 0;
      await env.COUNTER.put("count", String(cur + 1));
      return new Response(null, {
        status: 302,
        headers: { Location: APK_URL, "Cache-Control": "no-store", ...CORS },
      });
    }
    if (url.pathname === "/count" || url.pathname === "/") {
      const count = parseInt((await env.COUNTER.get("count")) || "0", 10) || 0;
      return Response.json(
        { count },
        { headers: { "Cache-Control": "no-store", ...CORS } }
      );
    }
    return new Response("not found", { status: 404, headers: CORS });
  },
};
