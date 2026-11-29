// Model registry. The Runware key reaches every model; a model is just its AIR id plus
// how to size the output. To add a model (FLUX 3 Image, Qwen, ...): read its page on
// runware.ai/docs/models, copy its AIR id here (or into the EXTRA_MODELS secret), then
// allow it. Nothing else changes.
export const MODELS = {
  "flux3-klein": {
    air: "bfl:flux@3-image-klein",
    size: { width: 768, height: 1024 },
    estCost: 0.01, // rough guess per image; real cost is logged from Runware's response
  },
  "flux2-klein-4b": {
    air: "runware:400@4",
    size: { width: 768, height: 1024 },
    estCost: 0.01,
  },
  "nano-banana-2.1": {
    air: "google:nano-banana@2.1",
    resolution: "1K",
    estCost: 0.065,
  },
  "seedream-5.5": {
    // Runware's own launch page says "coming soon" while a docs page lists it live. Verify with a test call.
    air: "bytedance:seedream@5.5",
    size: { width: 1024, height: 1280 },
    estCost: 0.043,
    experimental: true,
  },
};

export function registry(env) {
  const extra = parseJson(env.EXTRA_MODELS, {});
  return { ...MODELS, ...extra };
}

export function allowedKeys(env) {
  const reg = registry(env);
  const list = (env.ALLOWED_MODELS || "flux3-klein,nano-banana-2.1,seedream-5.5,flux2-klein-4b")
    .split(",").map((s) => s.trim()).filter(Boolean);
  const maxCost = Number(env.MAX_COST_PER_IMAGE || 0.1);
  return list.filter((k) => reg[k] && (reg[k].estCost ?? 0) <= maxCost);
}

// Order to try: the app's hint (only if allowed), then the server default, then fallbacks.
// Remote Config picks the hint in the app; the server still has the last word.
export function modelOrder(env, requested) {
  const allowed = new Set(allowedKeys(env));
  const def = env.DEFAULT_MODEL || "flux3-klein";
  const fallbacks = (env.FALLBACK_MODELS || "seedream-5.5,nano-banana-2.1").split(",").map((s) => s.trim());
  const order = [];
  for (const k of [requested, def, ...fallbacks]) {
    if (k && allowed.has(k) && !order.includes(k)) order.push(k);
  }
  return order;
}

function parseJson(text, fallback) {
  try { return text ? JSON.parse(text) : fallback; } catch { return fallback; }
}
