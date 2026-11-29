import test from "node:test";
import assert from "node:assert/strict";
import worker from "../src/index.js";
import { allowedKeys, modelOrder, MODELS } from "../src/models.js";
import { tweakProblem } from "../src/moderation.js";
import { buildTask, generate, toBase64 } from "../src/runware.js";
import { buildPrompt } from "../src/prompt.js";
import { bundledTemplates, flatten, getTemplates, resetCatalogCache } from "../src/catalog.js";

class FakeKV {
  constructor() { this.m = new Map(); }
  async get(k) { return this.m.has(k) ? this.m.get(k) : null; }
  async put(k, v) { this.m.set(k, v); }
  async list({ prefix }) { return { keys: [...this.m.keys()].filter((k) => k.startsWith(prefix)).map((name) => ({ name })) }; }
}
const mkEnv = (extra = {}) => ({
  RUNWARE_API_KEY: "test", DEFAULT_MODEL: "flux3-klein", FALLBACK_MODELS: "seedream-5.5,nano-banana-2.1",
  DAILY_FREE_TRIES: "2", ADMIN_TOKEN: "adm", LIMITS: new FakeKV(), REPORTS: new FakeKV(), ...extra,
});
const DEVICE = "device-abcdefghijklmnop";
const jpg = new Uint8Array([0xff, 0xd8, 0xff, 0xe0, 1, 2, 3]);
const genReq = (over = {}) => {
  const f = new FormData();
  f.set("device_id", over.device_id ?? DEVICE);
  f.set("template_id", over.template_id ?? "lx_old_money_villa_m");
  if (over.model) f.set("model", over.model);
  if (over.tweak) f.set("tweak", over.tweak);
  if (over.photo !== null) f.set("photo", new Blob([over.photo ?? jpg], { type: over.type ?? "image/jpeg" }), "me.jpg");
  return new Request("https://w/v1/generate", { method: "POST", body: f });
};
const okResult = { ok: true, bytes: new Uint8Array([9, 9, 9]), cost: 0.01, nsfw: false };

test("default model is Klein; app hint only works if allowed", () => {
  assert.deepEqual(modelOrder(mkEnv(), null).slice(0, 1), ["flux3-klein"]);
  assert.equal(modelOrder(mkEnv(), "nano-banana-2.1")[0], "nano-banana-2.1");
  assert.ok(!modelOrder(mkEnv(), "evil-model").includes("evil-model"));
});

test("price cap removes expensive models", () => {
  const keys = allowedKeys(mkEnv({ MAX_COST_PER_IMAGE: "0.05" }));
  assert.ok(!keys.includes("nano-banana-2.1"));
  assert.ok(keys.includes("flux3-klein"));
});

test("extra models can be added from config", () => {
  const env = mkEnv({ EXTRA_MODELS: JSON.stringify({ "flux3-image": { air: "x:y@z", size: { width: 768, height: 1024 }, estCost: 0.05 } }), ALLOWED_MODELS: "flux3-image,flux3-klein" });
  assert.deepEqual(modelOrder(env, "flux3-image")[0], "flux3-image");
});

test("text check", () => {
  assert.equal(tweakProblem("make the sweater navy"), null);
  assert.equal(tweakProblem("make her naked"), "blocked_text");
  assert.equal(tweakProblem("x".repeat(141)), "too_long");
});

test("task shape: references under inputs, safety on, sizing by model", () => {
  const klein = buildTask(MODELS["flux3-klein"], "p", ["a", "b"], "uuid-1");
  assert.deepEqual(klein.inputs.referenceImages, ["a", "b"]);
  assert.deepEqual(klein.safety, { blockContent: true, checkContent: true });
  assert.equal(klein.width, 768);
  const nano = buildTask(MODELS["nano-banana-2.1"], "p", ["a"], "uuid-2");
  assert.equal(nano.resolution, "1K");
  assert.equal(nano.width, undefined);
});

test("prompt has the template swap and the tweak", () => {
  const p = buildPrompt(bundledTemplates().get("lx_yacht_m"), "make the blazer navy");
  assert.match(p, /replace its main subject/);
  assert.match(p, /make the blazer navy/);
  assert.match(p, /family-friendly/);
});

test("runware parsing: success, flagged input, flagged output", async () => {
  const mk = (status, body) => async () => ({ status, ok: status < 400, json: async () => body });
  const good = await generate(mkEnv(), MODELS["flux3-klein"], "p", [], mk(200, { data: [{ imageBase64Data: toBase64(jpg), cost: 0.0123, NSFWContent: false }] }));
  assert.equal(good.ok, true); assert.equal(good.cost, 0.0123); assert.equal(good.nsfw, false);
  const blocked = await generate(mkEnv(), MODELS["flux3-klein"], "p", [], mk(400, { errors: [{ code: "sensitiveContentDetected", message: "no" }] }));
  assert.equal(blocked.kind, "blocked_input");
  const flagged = await generate(mkEnv(), MODELS["flux3-klein"], "p", [], mk(200, { data: [{ imageBase64Data: toBase64(jpg), NSFWContent: true }] }));
  assert.equal(flagged.nsfw, true);
  const credits = await generate(mkEnv(), MODELS["flux3-klein"], "p", [], mk(402, { errors: [{ code: "insufficientCredits", message: "x" }] }));
  assert.equal(credits.kind, "credits");
});

test("generate: returns the image, counts tries, stops at the cap", async () => {
  const env = mkEnv(); const used = [];
  const deps = { generate: async (_e, m) => { used.push(m.air); return okResult; } };
  let res = await worker.fetch(genReq(), env, {}, deps);
  assert.equal(res.status, 200);
  assert.equal(res.headers.get("X-Model"), "flux3-klein");
  assert.equal(res.headers.get("X-Tries-Left"), "1");
  assert.ok(res.headers.get("X-Generation-Id"));
  res = await worker.fetch(genReq(), env, {}, deps);
  assert.equal(res.headers.get("X-Tries-Left"), "0");
  res = await worker.fetch(genReq(), env, {}, deps);
  assert.equal(res.status, 429);
  assert.equal((await res.json()).error, "no_tries_left");
});

test("Remote Config hint switches the model", async () => {
  const used = [];
  const deps = { generate: async (_e, m) => { used.push(m.air); return okResult; } };
  const res = await worker.fetch(genReq({ model: "nano-banana-2.1" }), mkEnv(), {}, deps);
  assert.equal(res.headers.get("X-Model"), "nano-banana-2.1");
  assert.equal(used[0], "google:nano-banana@2.1");
});

test("falls back when the first model fails", async () => {
  let n = 0;
  const deps = { generate: async () => (++n === 1 ? { ok: false, kind: "unavailable", detail: "down" } : okResult) };
  const res = await worker.fetch(genReq(), mkEnv(), {}, deps);
  assert.equal(res.status, 200);
  assert.equal(res.headers.get("X-Model"), "seedream-5.5");
});

test("flagged input: refused, no try used, other models not tried", async () => {
  const env = mkEnv(); let calls = 0;
  const deps = { generate: async () => { calls++; return { ok: false, kind: "blocked_input" }; } };
  const res = await worker.fetch(genReq(), env, {}, deps);
  assert.equal(res.status, 422); assert.equal((await res.json()).error, "blocked_input");
  assert.equal(calls, 1);
  assert.equal(await env.LIMITS.get(`u:${DEVICE}:${new Date().toISOString().slice(0, 10)}`), null);
});

test("flagged output: never returned, no try used", async () => {
  const env = mkEnv();
  const res = await worker.fetch(genReq(), env, {}, { generate: async () => ({ ...okResult, nsfw: true }) });
  assert.equal(res.status, 422); assert.equal((await res.json()).error, "blocked_output");
  assert.equal(await env.LIMITS.get(`u:${DEVICE}:${new Date().toISOString().slice(0, 10)}`), null);
});

test("bad requests are rejected before any model call", async () => {
  let calls = 0; const deps = { generate: async () => { calls++; return okResult; } };
  for (const [over, code] of [
    [{ template_id: "nope" }, 400], [{ device_id: "short" }, 400], [{ photo: null }, 400],
    [{ type: "text/plain" }, 400], [{ tweak: "make her naked" }, 422],
    [{ photo: new Uint8Array(3 * 1024 * 1024 + 1) }, 413],
  ]) {
    const res = await worker.fetch(genReq(over), mkEnv(), {}, deps);
    assert.equal(res.status, code, JSON.stringify(Object.keys(over)));
  }
  assert.equal(calls, 0);
});

test("report flow and admin list", async () => {
  const env = mkEnv();
  const gen = await worker.fetch(genReq(), env, {}, { generate: async () => okResult });
  const id = gen.headers.get("X-Generation-Id");
  const f = new FormData(); f.set("generation_id", id); f.set("reason", "sexual");
  f.set("image", new Blob([jpg], { type: "image/jpeg" }), "r.jpg");
  const rep = await worker.fetch(new Request("https://w/v1/report", { method: "POST", body: f }), env, {});
  assert.equal(rep.status, 200);
  const bad = new FormData(); bad.set("generation_id", id); bad.set("reason", "whatever");
  assert.equal((await worker.fetch(new Request("https://w/v1/report", { method: "POST", body: bad }), env, {})).status, 400);
  const nogen = new FormData(); nogen.set("generation_id", "missing"); nogen.set("reason", "other");
  assert.equal((await worker.fetch(new Request("https://w/v1/report", { method: "POST", body: nogen }), env, {})).status, 404);
  const none = await worker.fetch(new Request("https://w/v1/admin/reports"), env, {});
  assert.equal(none.status, 401);
  const list = await worker.fetch(new Request("https://w/v1/admin/reports", { headers: { Authorization: "Bearer adm" } }), env, {});
  const body = await list.json();
  assert.equal(body.reports.length, 1); assert.equal(body.reports[0].reason, "sexual"); assert.equal(body.reports[0].has_image, true);
});

test("app token is enforced when set", async () => {
  const env = mkEnv({ APP_TOKEN: "secret" });
  assert.equal((await worker.fetch(new Request("https://w/v1/config"), env, {})).status, 401);
  const ok = await worker.fetch(new Request("https://w/v1/config", { headers: { "X-Posely-Token": "secret" } }), env, {});
  assert.equal(ok.status, 200);
});

test("catalog is dynamic: a template added on Pages works with no Worker change", async () => {
  resetCatalogCache();
  const remote = { scene_base_url: "https://x.test/templates/", categories: [{ id: "new", title: "New", templates: [{ id: "brand_new_m", name: "Brand new", scene: "new/brand_new_m.jpg" }] }] };
  const fetchImpl = async () => ({ ok: true, json: async () => remote });
  const map = await getTemplates({}, fetchImpl);
  assert.equal(map.get("brand_new_m").sceneUrl, "https://x.test/templates/new/brand_new_m.jpg");
  resetCatalogCache();
});

test("catalog falls back to the bundled list if Pages is down", async () => {
  resetCatalogCache();
  const map = await getTemplates({}, async () => { throw new Error("down"); });
  assert.ok(map.size >= 50);
  assert.equal(flatten({ categories: [] }).size, 0);
  resetCatalogCache();
});
