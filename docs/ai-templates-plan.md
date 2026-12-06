# AI Templates: build plan

Status: the app is built (feature/templates, data/templates). Decision 2026-11-29: no Worker. The app calls Runware
directly with the key in Remote Config (app_plan.ai.runware_key). The Worker and server-side sections below are not used.

## What it is
A new Templates tab. The user picks a ready-made scene (for example "Old money villa"), adds their photo,
and the AI puts them in the scene. They can then tweak it ("make the sweater navy"), save, share or report it.
Screens: see the "Posely Home Screens" design canvas (home, Templates tab, template page, result).

## Scope for now
- Everything is free until the app is live. Pro is built into the config but switched off until we have the subscription product IDs.
- 5 free tries a day per user (Remote Config), to protect our Runware credit.
- First batch: 50 templates in 5 categories (Time Travel, Collectibles and Characters, Lo-fi and Film, Cinematic, Luxury and Glamour). Thumbnails are in `tools/template_thumbs/`.

## Architecture
```
App  ->  Cloudflare Worker  ->  Runware API  ->  Worker  ->  App
          (holds the key, checks limits, runs moderation, picks and validates the model)
```
- The Runware key lives only on the Worker. It is never in the app or in git.
- The app never talks to Runware directly.

## Models
- One Runware key reaches all models. A model is chosen by its ID in the request.
- The Worker has one small adapter per model (settings and reference-photo fields differ).
- Supported from the start: FLUX 3 Image Klein (default), FLUX 3 Image, Seedream 5.5, Nano Banana 2.1, Qwen Image.
- The Worker keeps an allow-list with a price cap per model. The app can ask for a model, but the Worker only accepts allowed ones.
- Klein is the cheapest and the least proven for keeping a face recognizable. Test it before launch. If it fails, change the default in Remote Config.

## Remote Config (extends the `app_plan` JSON)
```json
{
  "ai": {
    "enabled": true,
    "default_model": "flux3-klein",
    "fallback": ["seedream-5.5", "nano-banana-2.1"],
    "by_plan": { "free": "flux3-klein", "pro": "nano-banana-2.1" },
    "by_template": {},
    "daily_free_tries": 5,
    "pro_enabled": false,
    "daily_pro_tries": 30,
    "disabled_templates": []
  }
}
```
- Model order of choice: by_template, then by_plan, then default_model. If a call fails, try `fallback` in order.
- The templates list (names, thumbnails, categories, prompts' public fields) is a second JSON, like `poses`.

## Safety (all of it server-side)
1. Input photo: nudity and sexual content check, minors check. Fail means no generation, the photo is deleted, a plain message is shown.
2. Free-text edit box: text moderation. Block sexual content, hate, impersonating real or famous people.
3. Runware's built-in content-safety option is switched on for every request (confirm the exact setting name in their docs).
4. Output image: same check. If flagged, it is never shown and the try is not used up.
5. Rate limits per device, and a kill switch (`ai.enabled`, `disabled_templates`).
6. No photo storage: delete the upload and the result from the Worker right after delivery. Never use user photos for training.

## Report
- Result screen has a Report action: sexual content, hateful or harassing, misleading, other.
- Sends the generation ID and reason to the Worker. It never leaves the app.
- The reported result is hidden at once. Reports go to a simple review list.

## Google Play compliance checklist
- [ ] In-app reporting for AI-generated content (above).
- [ ] Filtering that stops restricted content being generated (above).
- [ ] Android Photo Picker for uploads, with no gallery permission requested.
- [ ] Consent screen before the first upload: the photo is sent to an AI service and deleted afterwards.
- [ ] Data safety form: photos collected and shared with a processor, not stored, not used for training.
- [ ] Privacy policy updated with the same.
- [ ] Do not target children. Set the audience 13+ or older.
- [ ] Content rating questionnaire answered for AI and user content.
- [ ] AI label on generated images (visible label or file metadata). Also fits the EU AI Act transparency rule.
- [ ] Re-read the current Play policy text before launch. Get a quick legal check on the EU AI Act and biometric laws (for example Illinois BIPA).

## Build order
1. Worker with one model (Klein), the safety checks, and the report endpoint.
2. Compare Klein against Seedream and Nano Banana on real faces. Pick the real default.
3. Remote Config keys and the model allow-list.
4. App: Templates tab, template page, loading and result screens, consent, report.
5. Templates JSON and the thumbnails hosted like the pose library.
6. Play compliance pass and the privacy policy.
7. Later: Pro plan with the subscription IDs, then raise the limits.

## Open items
- Runware API key (store in the Worker secrets, never in git or chat).
- Subscription product IDs for Pro.
- Which second moderation service to use for the server-side check.

## Why results were wrong, and the fix (2026-12-07)
Symptom: the output was the template picture, or the user's own photo unchanged.
Test (same photo, same model family, only the references changed):
- user photo + template picture as two references: the model returns the template's person (long or short prompt);
- user photo as the ONLY reference, the look described fully in words: the output is the user in the new scene.
Fix: a template that has `guidance` sends only the user's photo; the template picture is for display only.
The guidance is written without "Image 1 / Image 2" talk. An output that is nearly identical to the input
(`ImageDiff`, mean colour difference under 6) counts as a failed attempt and the next model is tried.
Older templates without guidance still send the scene picture, because nothing else describes their look.
Needs an app update: the two-reference behaviour is in the app, not in Remote Config.
