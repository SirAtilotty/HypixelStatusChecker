// Forwards /status and /player to the Hypixel API with the key kept in the HYPIXEL_API_KEY secret,
// so neither the desktop app nor the website ships a key.
const HEADERS = { "Content-Type": "application/json", "Access-Control-Allow-Origin": "*" };
const reply = (status, body) => new Response(JSON.stringify(body), { status, headers: HEADERS });

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (url.pathname !== "/status" && url.pathname !== "/player")
      return reply(404, { success: false, cause: "Supported endpoints: /status, /player" });

    const uuid = (url.searchParams.get("uuid") || "").replace(/-/g, "");
    if (!/^[0-9a-f]{32}$/i.test(uuid))
      return reply(400, { success: false, cause: "Missing or invalid 'uuid' parameter." });
    if (!env.HYPIXEL_API_KEY)
      return reply(503, { success: false, cause: "The proxy has no Hypixel API key." });

    try {
      const res = await fetch(`https://api.hypixel.net/v2${url.pathname}?uuid=${uuid}`, {
        headers: { "API-Key": env.HYPIXEL_API_KEY, "User-Agent": "HypixelStatusChecker" },
        // shortcut: Cloudflare may skip this edge cache on workers.dev; on a custom domain it keeps repeat lookups off the key's rate limit
        cf: { cacheEverything: true, cacheTtlByStatus: { "200-299": url.pathname === "/status" ? 30 : 300, "400-599": 0 } },
      });
      // Hypixel's own errors ({"success":false,"cause":"Invalid API key"} etc.) pass through unchanged
      return new Response(res.body, { status: res.status, headers: HEADERS });
    } catch (e) {
      return reply(502, { success: false, cause: "Could not reach Hypixel: " + e.message });
    }
  },
};
