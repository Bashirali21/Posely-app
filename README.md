# Posely

Photo poses with a guide on the camera: a see-through ghost of a real
person plus a traced outline you line up with (no pose detection). Jetpack Compose, MVI,
multi-module, Sticker Pop design. Target market: US and Europe.

## What's inside

| Feature | Where |
|---|---|
| Animated splash (picks up from the system splash icon) | `app/splash/AnimatedSplash.kt` |
| Language picker: English, اردو, हिन्दी, العربية (RTL ready) | `feature/onboarding/presentation/language` |
| Onboarding pager + "show me poses for" (women / men / everyone) | `feature/onboarding/presentation/intro` |
| Home: category photo bubbles, For you / Women / Men / No face, Pinterest-style feed | `feature/home` |
| Category grid with filters, save heart, Pro tags | `feature/poses/presentation/list` |
| "Go Pro or watch an ad" unlock dialog | `feature/poses/presentation/unlock` |
| Camera: CameraX + ghost + outline, handwritten hints, Guide and Size sliders, pinch/drag, mirror | `feature/camera/presentation/camera` |
| Photo preview after the shutter: Save or Retake; in-app review after the 2nd/6th/15th save | `feature/camera/presentation/preview` |
| My photos: grid, full view, share, delete | `feature/photos` |
| Settings: language, poses for, my photos, rate (5-star dialog), share, privacy, contact | `feature/settings` |
| Paywall (Play Billing subscription), restore | `feature/paywall` |
| Analytics: Firebase, one plain event name per action, no parameters | `core/analytics`, `app/adapter/FirebaseAnalyticsAdapter.kt` |

## Pose library: where it lives

- **Online**: 25 categories, 192 poses (women's and men's poses are separate poses).
  Photos, outlines and ghosts are hosted free on Cloudflare Pages at
  `https://posely-poses.pages.dev/poses/{images,outlines,ghosts}/<pose>__<variant>`.
- **Catalog**: Firebase Remote Config parameter `poses` (JSON). Every pose lists its own
  image, outline and ghost URL per variant.
- **Offline bundle**: 4 poses ship inside the app (`app/src/main/assets/poses`), so it
  never looks empty without internet. If the first fetch fails, the app fetches again as
  soon as the internet returns, and remembers the last catalog for offline launches.
- **Caching**: Coil keeps photos and ghosts on disk (300 MB), outlines are saved once,
  so everything seen before works offline.

## Remote Config (three parameters, all JSON)

| Parameter | Template | Contents |
|---|---|---|
| `poses` | `remote_config/poses.json` | The full pose catalog |
| `app_plan` | `remote_config/app_plan.json` | Pro rules, ad unlock hours, ads on/off, subscription id, ad unit, and the `ai` section |
| `templates` | `remote_config/templates.json` | The AI template catalog: all 50 launch templates. Only 6 ship inside the app (offline fallback); the rest come from here |

Missing or broken values fall back safely (offline bundle / built-in defaults). Phones pick
up changes within about an hour.

`app_plan` fields:

| Field | Default | Meaning |
|---|---|---|
| `pro_pose_ids` | `[]` | Pose ids that are Pro. Empty = use `free_per_category` |
| `free_per_category` | `4` | First N poses of each category are free |
| `reward_unlock_hours` | `24` | How long one rewarded ad unlocks a pose |
| `ads_enabled` | `true` | Show "Watch ad" at all |
| `subscription_product_id` | `posely_pro` | Play Console subscription id |
| `rewarded_ad_unit_id` | Google test unit | Your AdMob rewarded unit |

`app_plan.ai` fields (AI templates; the app calls Runware directly, there is no server):

| Field | Default | Meaning |
|---|---|---|
| `enabled` | `true` | Master switch for AI templates |
| `runware_key` | empty | Runware API key. Empty = the Templates tab shows "coming soon". **Visible to anyone who inspects the app**, so use a key with a small prepaid balance and rotate it here if it leaks |
| `model` | `flux3-klein` | Default model key |
| `fallback` | `["seedream-5.5","nano-banana-2.1"]` | Tried in order if the default fails |
| `models` | built in | Optional extra or changed models: `{"name": {"air": "...", "width": 768, "height": 1024}}` or `"resolution": "1K"`. Built in: `flux3-klein`, `flux2-klein-4b`, `nano-banana-2.1`, `seedream-5.5` |
| `daily_free_tries` | `5` | Free tries per day, counted on the phone (a reinstall resets it) |
| `disabled_templates` | `[]` | Template ids to hide from generation |

Safety is Runware's: `blockContent` (prompt and input photos, before anything is made) and `checkContent` (the
result) are on for every request. Flagged results are never shown and do not use up a try. Reports are logged as
analytics events (`template_report_<reason>`).

## AI templates

| Part | Where |
|---|---|
| Bottom tabs (Poses, Templates, My photos) | `app/.../navigation/MainShell.kt` |
| Templates tab and template page (photo picker, consent, result, save, share, report) | `feature/templates` |
| Catalog, Runware calls, photo preparation | `data/templates` |
| Template scene images for Pages | `tools/pose_pipeline/export_templates.py` |
| `tools/ai-worker` | Not used. A server-side alternative that keeps the key off the phone. Safe to delete |

## Adding or changing poses

1. Describe poses in `tools/pose_pipeline/categories/<category>.json` (researched on Pinterest).
2. Build the catalog and generate images (Cloudflare Workers AI, FLUX.2 klein 4B, 768x1024):
   ```bash
   cd tools/pose_pipeline
   .venv/bin/python build_catalog.py
   set -a && . ./.env && set +a && .venv/bin/python pipeline.py
   ```
   It generates each photo, cuts the person out (rembg limited to MediaPipe's person
   area), crops to 2:3, traces the outline, places hint anchors and makes the ghost.
   Redo one image: `.venv/bin/python pipeline.py --redo <pose>__<variant>`.
3. Export and upload:
   ```bash
   .venv/bin/python export_remote.py
   cd ../pages && npx wrangler pages deploy ../pose_pipeline/remote/site --project-name posely-poses --branch main
   ```
4. Paste `remote_config/poses.json` into the `poses` parameter and publish.

Files are cached for a year, so after release give a redone image a new file name
instead of replacing one at the same URL.

## Architecture

```
app/                 composition root: Koin app, Navigation 3, splash, consent, Firebase + Coil setup
core/mvi             BaseViewModel, UiState/UiAction/UiEffect, CollectEffect
core/error           AppError + typed exceptions
core/analytics       Analytics port + every event name
core/designsystem    theme, sticker components, outline/ghost renderer, image loading, icons, ALL strings (4 languages)
data/settings        DataStore settings + per-app language
data/poses           catalog (Remote Config + offline bundle), outlines, saved poses
data/photos          captures, saving to the gallery, My photos list
data/monetization    Remote Config app plan, Play Billing, rewarded ads, UMP consent
feature/*            onboarding, home, poses, camera, photos, settings, paywall
```

Rules: features never import each other; cross-feature moves are callbacks the
root maps to keys; every screen has `<Screen>Contract.kt` (UiState, UiAction,
UiEffect), a ViewModel with one `onAction`, a Koin-free Route, a stateless
Screen and its own `components/` package.

## Build

Android Studio's bundled JDK works from a terminal:
```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew assembleDebug
```
AGP 9.3.0, Kotlin 2.4.20, Gradle 9.8.0, minSdk 29 (Android 10+).

## Before release

- Privacy policy URL and support email: `feature/settings/.../SettingsLinks.kt`
- AdMob app id (`app/build.gradle.kts`, `manifestPlaceholders["admobAppId"]`) and the
  rewarded unit in `app_plan`
- Play Console subscription `posely_pro`; verify purchase tokens on a server before scaling
  (see `PlayBillingRepository.kt`)
