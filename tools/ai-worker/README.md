# Posely AI Worker (NOT USED)

The app now calls Runware directly with the key from Remote Config, so this Worker is not part of the app. It is kept as a
server-side alternative (key off the phone, real daily limits, our own checks). Safe to delete.

Cloudflare Worker that sits between the app and Runware. The Runware key lives only here.
Plan: `docs/ai-templates-plan.md`.

## Endpoints
| Method and path | What it does |
|---|---|
| `POST /v1/generate` | multipart: `photo`, `template_id`, `device_id`, optional `model` (Remote Config hint), optional `tweak`. Returns the JPEG; headers `X-Generation-Id`, `X-Model`, `X-Tries-Left`, `X-AI-Generated`. |
| `POST /v1/report` | multipart: `generation_id`, `reason` (`sexual`, `hateful_or_harassing`, `misleading`, `other`), optional `image`. |
| `GET /v1/config` | daily tries, allowed models, default model (for display in the app). |
| `GET /v1/admin/reports` | bearer `ADMIN_TOKEN`. Lists reports. |
| `GET /v1/health` | health check. |

Errors the app should handle: `blocked_input` (422), `blocked_output` (422), `blocked_text` and `too_long` (422), `no_tries_left` (429), `slow_down` (429), `generation_failed` (502/503).

## Models
Registry in `src/models.js`. Default `flux3-klein`; also `flux2-klein-4b`, `nano-banana-2.1`, `seedream-5.5` (check it is live on Runware first).
Order tried: the app's hint if allowed, then `DEFAULT_MODEL`, then `FALLBACK_MODELS`. The Worker's allow-list and `MAX_COST_PER_IMAGE` decide what is accepted, so the app cannot force an expensive model.
To add FLUX 3 Image, Qwen and others: copy the AIR id from the model's page on runware.ai and add it to `EXTRA_MODELS` and `ALLOWED_MODELS`.

## Safety
- Runware `blockContent` (prompt and input photos) and `checkContent` (result) on every request. Minors checks always apply.
- First-layer text filter for the edit box (`src/moderation.js`). `imageLooksUnsafe()` is the hook for a second image-moderation service (not wired yet).
- Flagged results are never returned and do not use up a try.
- Photos are not stored. Only metadata (template, model, cost) is kept for 30 days, and the result image only if the user reports it.

## Setup (not done yet)
```bash
cd tools/ai-worker
npm install
npx wrangler kv namespace create LIMITS      # paste the id into wrangler.toml
npx wrangler kv namespace create REPORTS     # paste the id into wrangler.toml
npx wrangler secret put RUNWARE_API_KEY
npx wrangler secret put ADMIN_TOKEN
npx wrangler deploy
```
Scene images must be reachable at `scene_base_url` in `src/templates.json` (default `https://posely-poses.pages.dev/templates/`).
Copy `tools/template_thumbs/*` to `tools/pages/templates/` and deploy Pages.

## Tests and face test
```bash
npm test                                     # 15 tests, no network, no key
RUNWARE_API_KEY=... node scripts/compare.mjs ~/photo.jpg lx_old_money_villa_m,ci_noir_m flux3-klein,nano-banana-2.1
```

## Not done yet
- App Check or another real app-attest check (right now only the optional `APP_TOKEN`).
- A real second image-moderation service.
- Deploy, KV ids and secrets.
- Confirm the exact reference-image limit for Klein, and that Seedream 5.5 is live.
