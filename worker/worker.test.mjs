// Run: node worker/worker.test.mjs
import assert from "node:assert/strict";
import worker from "./worker.js";

const UUID = "b876ec32e396476ba1158438d83c67d4";
const env = { HYPIXEL_API_KEY: "k" };
const call = (path, e = env) => worker.fetch(new Request("https://w.example" + path), e);
let seen;
globalThis.fetch = async (url, init) => { seen = { url, init }; return new Response('{"success":true,"player":{"displayname":"Technoblade"}}', { status: 200 }); };

let r = await call("/player?uuid=" + UUID);
assert.equal(r.status, 200);
assert.equal((await r.json()).player.displayname, "Technoblade");
assert.equal(seen.url, "https://api.hypixel.net/v2/player?uuid=" + UUID);
assert.equal(seen.init.headers["API-Key"], "k");
assert.equal(r.headers.get("Access-Control-Allow-Origin"), "*");

await call("/status?uuid=b876ec32-e396-476b-a115-8438d83c67d4");
assert.equal(seen.url, "https://api.hypixel.net/v2/status?uuid=" + UUID, "dashed uuid is accepted");

assert.equal((await call("/player")).status, 400);
assert.equal((await call("/player?uuid=../../key")).status, 400, "no path tricks into the upstream url");
assert.equal((await call("/guild?uuid=" + UUID)).status, 404);
assert.equal((await call("/player?uuid=" + UUID, {})).status, 503);

globalThis.fetch = async () => new Response('{"success":false,"cause":"Invalid API key"}', { status: 403 });
r = await call("/player?uuid=" + UUID);
assert.equal(r.status, 403);
assert.equal((await r.json()).success, false, "an expired key is reported, never faked");

globalThis.fetch = async () => { throw new Error("down"); };
assert.equal((await call("/player?uuid=" + UUID)).status, 502);
console.log("worker ok");
