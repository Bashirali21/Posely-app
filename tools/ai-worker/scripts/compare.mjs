// Face test: runs your photo through chosen templates on chosen models and saves the results,
// so you can compare likeness side by side. Spends real Runware credit (about 1 to 6 cents per image).
//
//   RUNWARE_API_KEY=... node scripts/compare.mjs ~/photo.jpg lx_old_money_villa_m,ci_noir_m flux3-klein,nano-banana-2.1
//
// Reads the scene images from tools/template_thumbs (local), sends them as data URIs, so no hosting needed.
import { readFileSync, mkdirSync, writeFileSync } from "node:fs";
import { homedir } from "node:os";
import { join } from "node:path";
import { registry } from "../src/models.js";
import { bundledTemplates } from "../src/catalog.js";
import { buildPrompt } from "../src/prompt.js";
import { generate, toBase64 } from "../src/runware.js";

const [photoPath, templateList, modelList] = process.argv.slice(2);
if (!process.env.RUNWARE_API_KEY || !photoPath || !templateList || !modelList) {
  console.error("usage: RUNWARE_API_KEY=... node scripts/compare.mjs <photo.jpg> <template_id,...> <model_key,...>");
  process.exit(1);
}
const reg = registry(process.env);
const TEMPLATES = bundledTemplates();
const photo = readFileSync(photoPath.replace(/^~/, homedir()));
const out = join(process.cwd(), "compare_out");
mkdirSync(out, { recursive: true });
let total = 0;
for (const tid of templateList.split(",")) {
  const t = TEMPLATES.get(tid);
  if (!t) { console.log("unknown template", tid); continue; }
  const scene = readFileSync(join(homedir(), "Desktop/project/Posely/tools/template_thumbs", t.scene));
  const refs = [`data:image/jpeg;base64,${toBase64(new Uint8Array(photo))}`, `data:image/jpeg;base64,${toBase64(new Uint8Array(scene))}`];
  for (const key of modelList.split(",")) {
    if (!reg[key]) { console.log("unknown model", key); continue; }
    const r = await generate(process.env, reg[key], buildPrompt(t, ""), refs);
    if (r.ok) {
      writeFileSync(join(out, `${tid}__${key}.jpg`), r.bytes);
      total += r.cost || 0;
      console.log(`${tid} ${key}: ok cost=${r.cost} flagged=${r.nsfw}`);
    } else console.log(`${tid} ${key}: FAILED ${r.kind} ${r.detail}`);
  }
}
console.log(`done. total cost reported: $${total.toFixed(4)}. Images are in ${out}`);
