const API = "https://api.runware.ai/v1";

export function toBase64(bytes) {
  let bin = "";
  const chunk = 0x8000;
  for (let i = 0; i < bytes.length; i += chunk) {
    bin += String.fromCharCode(...bytes.subarray(i, i + chunk));
  }
  return btoa(bin);
}

export function fromBase64(b64) {
  const bin = atob(b64);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

// One imageInference task. referenceImages: [user photo (data URI), scene (https URL)].
export function buildTask(model, prompt, references, taskUUID = crypto.randomUUID()) {
  const task = {
    taskType: "imageInference",
    taskUUID,
    model: model.air,
    positivePrompt: prompt,
    inputs: { referenceImages: references },
    outputType: "base64Data",
    outputFormat: "JPG",
    includeCost: true,
    // blockContent: checks the prompt and the input photos before generating (blocked requests are not charged).
    // checkContent: checks the finished image and returns NSFWContent. Minors checks always apply.
    safety: { blockContent: true, checkContent: true },
  };
  if (model.resolution) task.resolution = model.resolution;
  else if (model.size) { task.width = model.size.width; task.height = model.size.height; }
  return task;
}

// Returns { ok:true, bytes, cost, nsfw } or { ok:false, kind, detail }.
// kind: blocked_input | credits | rate_limited | unavailable | bad_response
export async function generate(env, model, prompt, references, fetchImpl = fetch) {
  const task = buildTask(model, prompt, references);
  for (let attempt = 1; attempt <= 2; attempt++) {
    let res;
    try {
      res = await fetchImpl(API, {
        method: "POST",
        headers: { "Content-Type": "application/json", Authorization: `Bearer ${env.RUNWARE_API_KEY}` },
        body: JSON.stringify([task]),
      });
    } catch (e) {
      if (attempt === 2) return { ok: false, kind: "unavailable", detail: String(e) };
      continue;
    }
    const body = await res.json().catch(() => ({}));
    const err = body.errors && body.errors[0];
    if (err) {
      if (err.code === "sensitiveContentDetected") return { ok: false, kind: "blocked_input", detail: err.message };
      if (err.code === "temporarilyUnavailable" && attempt === 1) continue;
      if (res.status === 402) return { ok: false, kind: "credits", detail: err.message };
      if (res.status === 429) return { ok: false, kind: "rate_limited", detail: err.message };
      return { ok: false, kind: "unavailable", detail: `${err.code}: ${err.message}` };
    }
    const item = body.data && body.data[0];
    if (!item) return { ok: false, kind: "bad_response", detail: "no data" };
    const b64 = item.imageBase64Data || (item.imageDataURI ? item.imageDataURI.split(",")[1] : null);
    let bytes = b64 ? fromBase64(b64) : null;
    if (!bytes && item.imageURL) {
      const img = await fetchImpl(item.imageURL);
      if (img.ok) bytes = new Uint8Array(await img.arrayBuffer());
    }
    if (!bytes) return { ok: false, kind: "bad_response", detail: "no image in response" };
    return { ok: true, bytes, cost: item.cost ?? null, nsfw: item.NSFWContent === true };
  }
  return { ok: false, kind: "unavailable", detail: "retries exhausted" };
}
