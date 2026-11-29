import { allowedKeys, modelOrder, registry } from "./models.js";
import { getTemplates } from "./catalog.js";
import { buildPrompt } from "./prompt.js";
import { imageLooksUnsafe, tweakProblem } from "./moderation.js";
import { burstOk, dailyLimit, triesLeft, useTry } from "./limits.js";
import { generate, toBase64 } from "./runware.js";

const MAX_PHOTO = 3 * 1024 * 1024;
const PHOTO_TYPES = ["image/jpeg", "image/png", "image/webp"];
const REASONS = ["sexual", "hateful_or_harassing", "misleading", "other"];
const DEVICE = /^[A-Za-z0-9_-]{16,64}$/;

const json = (obj, status = 200, extra = {}) =>
  new Response(JSON.stringify(obj), { status, headers: { "Content-Type": "application/json", ...extra } });

export default {
  async fetch(request, env, ctx, deps = {}) {
    const url = new URL(request.url);
    try {
      if (url.pathname === "/v1/health") return json({ ok: true });
      if (env.APP_TOKEN && request.headers.get("X-Posely-Token") !== env.APP_TOKEN) {
        return json({ error: "unauthorized" }, 401);
      }
      if (request.method === "GET" && url.pathname === "/v1/config") {
        return json({ daily_free_tries: dailyLimit(env), models: allowedKeys(env), default_model: env.DEFAULT_MODEL || "flux3-klein" });
      }
      if (request.method === "POST" && url.pathname === "/v1/generate") return await handleGenerate(request, env, deps);
      if (request.method === "POST" && url.pathname === "/v1/report") return await handleReport(request, env);
      if (request.method === "GET" && url.pathname === "/v1/admin/reports") return await handleList(request, env);
      return json({ error: "not_found" }, 404);
    } catch (e) {
      console.error("unhandled", e && e.stack ? e.stack : e);
      return json({ error: "server_error" }, 500);
    }
  },
};

async function handleGenerate(request, env, deps) {
  const form = await request.formData();
  const device = String(form.get("device_id") || "");
  const templateId = String(form.get("template_id") || "");
  const requestedModel = form.get("model") ? String(form.get("model")) : null; // hint from Remote Config
  const tweak = (form.get("tweak") ? String(form.get("tweak")) : "").trim();
  const photo = form.get("photo");

  if (!DEVICE.test(device)) return json({ error: "bad_device" }, 400);
  const catalog = await (deps.getTemplates || getTemplates)(env);
  const template = catalog.get(templateId);
  if (!template) return json({ error: "unknown_template" }, 400);
  if (!photo || typeof photo === "string") return json({ error: "photo_required" }, 400);
  if (!PHOTO_TYPES.includes(photo.type)) return json({ error: "bad_photo_type" }, 400);
  if (photo.size > MAX_PHOTO) return json({ error: "photo_too_large" }, 413);
  const problem = tweakProblem(tweak);
  if (problem) return json({ error: problem }, 422);

  if (!(await burstOk(env, device))) return json({ error: "slow_down" }, 429);
  const left = await triesLeft(env, device);
  if (left <= 0) return json({ error: "no_tries_left", tries_left: 0 }, 429);

  const photoBytes = new Uint8Array(await photo.arrayBuffer());
  if (await imageLooksUnsafe(photoBytes, env)) return json({ error: "blocked_input" }, 422);

  const refs = [`data:${photo.type};base64,${toBase64(photoBytes)}`, template.sceneUrl];
  const prompt = buildPrompt(template, tweak);
  const reg = registry(env);
  const run = deps.generate || generate;
  const order = modelOrder(env, requestedModel);
  if (order.length === 0) return json({ error: "no_model_available" }, 503);

  let lastKind = "unavailable";
  for (const key of order) {
    const r = await run(env, reg[key], prompt, refs);
    if (r.ok) {
      if (r.nsfw) return json({ error: "blocked_output" }, 422); // never shown, try not used
      if (await imageLooksUnsafe(r.bytes, env)) return json({ error: "blocked_output" }, 422);
      await useTry(env, device);
      const id = crypto.randomUUID();
      await env.REPORTS.put(`g:${id}`, JSON.stringify({ template: templateId, model: key, cost: r.cost, ts: Date.now() }), {
        expirationTtl: 60 * 60 * 24 * 30,
      });
      console.log(JSON.stringify({ event: "generated", template: templateId, model: key, cost: r.cost }));
      return new Response(r.bytes, {
        headers: {
          "Content-Type": "image/jpeg",
          "X-Generation-Id": id,
          "X-Model": key,
          "X-Tries-Left": String(left - 1),
          "X-AI-Generated": "true",
        },
      });
    }
    lastKind = r.kind;
    console.warn(JSON.stringify({ event: "model_failed", model: key, kind: r.kind, detail: r.detail }));
    if (r.kind === "blocked_input") return json({ error: "blocked_input" }, 422); // same photo would fail on any model
  }
  const status = lastKind === "credits" ? 503 : 502;
  return json({ error: "generation_failed", reason: lastKind }, status);
}

async function handleReport(request, env) {
  const form = await request.formData();
  const id = String(form.get("generation_id") || "");
  const reason = String(form.get("reason") || "");
  const image = form.get("image");
  if (!REASONS.includes(reason)) return json({ error: "bad_reason" }, 400);
  const meta = await env.REPORTS.get(`g:${id}`);
  if (!meta) return json({ error: "unknown_generation" }, 404);
  const record = { ...JSON.parse(meta), reason, reported_at: Date.now() };
  if (image && typeof image !== "string" && image.size <= MAX_PHOTO) {
    record.image_b64 = toBase64(new Uint8Array(await image.arrayBuffer()));
  }
  await env.REPORTS.put(`r:${id}`, JSON.stringify(record), { expirationTtl: 60 * 60 * 24 * 30 });
  return json({ ok: true });
}

async function handleList(request, env) {
  const auth = request.headers.get("Authorization") || "";
  if (!env.ADMIN_TOKEN || auth !== `Bearer ${env.ADMIN_TOKEN}`) return json({ error: "unauthorized" }, 401);
  const list = await env.REPORTS.list({ prefix: "r:" });
  const out = [];
  for (const k of list.keys) {
    const r = JSON.parse((await env.REPORTS.get(k.name)) || "{}");
    out.push({ id: k.name.slice(2), template: r.template, model: r.model, reason: r.reason, reported_at: r.reported_at, has_image: !!r.image_b64 });
  }
  return json({ reports: out });
}
