# Posely Google Play listing

English (US), December 15, 2026. See [market and keyword research](market-research.md) for positioning and the name overlap to review before launch.

**App name (30 of 30)**

```
Posely: Photo Poses & AI Looks
```

**Short description (79 of 80)**

```
Follow a live camera pose guide for selfies and portraits, or try AI templates.
```

**Full description (1793 of 4,000)**

```
What do I do with my hands? Which way should I turn? Pick a photo pose in Posely and see where to place your hands, angle your shoulders and shift your weight while you’re still in the frame.

Find a pose for the moment

Taking a mirror selfie at home? Trying to get a good photo with a friend at a café? Browse pose ideas by setting, from street photos and beach trips to birthdays and graduation. Explore poses for women and men, find couple poses or choose No face for ideas that keep your face out of the shot.

Follow the guide on your camera

1. Choose a reference photo you like.
2. Line up with the see-through figure and outline on your camera screen. Use the short posing tips to adjust your stance.
3. Move, resize or mirror the guide to fit your shot. Turn down its visibility when you want a clearer view.
4. Take the photo, then save it or try another angle.

You decide when the pose feels right. The guide is a visual reference. It doesn’t track your body or score your pose.

Save ideas for your next shoot

Tap the heart on a pose to find it again. Save a few favorites before a trip or build a shortlist of portrait ideas to show the person taking your photo.

Try a different scene with AI

Start with one photo and choose a look, from a film-inspired portrait to a fashion editorial. You can also try a sample photo first. Save or share your favorite result, or report a problem from the result screen.

AI templates need an internet connection. The photo you select is sent to an AI service to create the image. Use photos of yourself or consenting adults only. Never upload photos of children. AI results may change your appearance.

No account is required. Posely may show ads and offer optional in-app purchases. For help or feedback, open Settings and tap Contact us.
```

**Release notes (first release)**

```
Explore photo poses, line up with a live camera guide and try AI portraits from a single photo.
```

## Store settings

| Field | Value |
|---|---|
| Category | Photography |
| Tags | Photography, Camera, Photo editor (pick the closest offered in the console) |
| Contact email | the support address shown in the privacy policy |
| Privacy policy URL | `https://posely-poses.pages.dev/privacy/` (until you have your own domain) |
| Price | Free (may contain ads and in-app purchases) |
| Target audience | 13 and over (not designed for children) |
| App access | All features work without login |

## Declarations to answer in Play Console

**Ads:** Yes, the app may contain ads (Google AdMob). Answer "Yes, contains ads", because the ads library is in the app.

**Content rating questionnaire (IARC):** answer honestly that the app has user-created or AI-generated images, no violence, no sexual content, no gambling, no drugs. Say AI features create images from a user's own photo. Expect a rating around Everyone 10+ or Teen; the AI feature can raise it.

**Generative AI:** the app has an AI image feature. In the console's AI-generated content section state that it (1) filters unsafe content on upload and on the result, (2) has an in-app Report button, (3) labels results "AI generated".

**Data safety form** (what the app collects or shares; all encrypted in transit, no data sold):

| Data type | Collected | Shared | Purpose | Optional |
|---|---|---|---|---|
| Photos (the one chosen for AI Templates) | Yes (sent for processing, not stored by us) | Yes, with the AI provider (Runware) as a service provider | App functionality | Yes (only if the user uses AI Templates) |
| App interactions (screens, taps) | Yes | Yes, with Google (Firebase) | Analytics | No |
| App info and performance, device or other IDs (advertising ID, app instance ID) | Yes | Yes, with Google (AdMob, Firebase) | Analytics, advertising | No |
| Purchase history | Yes (status via Google Play Billing) | No | App functionality | Yes |
| Approximate location | Derived by ad and analytics SDKs from IP | Yes, with Google | Analytics, advertising | No |

Camera photos taken in the app are stored on the device only and are not collected. Supports Android 8.0 and up; on Android 8 and 9 the app asks for storage permission only to save a photo to the gallery (not collected or shared). Deletion: data on the phone is removed by uninstalling; the app does not hold server-side personal data. Confirm each row against the live Play Console wording before submitting.

## Graphics

| Asset | Size | File |
|---|---|---|
| App icon | 512 x 512 PNG | `docs/store/app-icon-512.png` (rendered from the app's launcher icon) |
| Feature graphic | 1024 x 500 PNG | `docs/store/feature-graphic.png` |
| Phone screenshots | 1080 x 1920 PNG | `docs/store/screenshots/` (6 files, below) |

**Screenshots** (1080 x 1920, upload in this order):
1. `01_camera_guide.png`: "Line up with the see-through guide" (the real camera screen with its guide, outline and hints lined up on the person, plus two callouts)
2. `02_friend_takes_photo.png`: "Hand your phone to a friend. They follow the guide." (a friend photographing someone with the app open, and an enlarged view of the screen)
3. `03_home_poses.png`: "Pick a pose for your photo" (home feed with the AI Templates card)
4. `04_categories.png`: "Poses for cafés, streets and more"
5. `05_ai_templates.png`: "Browse AI templates" (For you grid)
6. `06_template_page.png`: "Add your photo to a template"

How they were made, so the listing stays honest: every phone screen is the real app. In screenshot 1 the person in front of the camera is an AI-generated photo shown where a live camera view would be, with the app's real guide on top, lined up on her. Screenshot 2 is an AI-generated photo (ChatGPT) built around a real screenshot of the app: the café scene, the woman and the friend's hands are generated, and the phone shows the app's real camera screen with her in it. All backgrounds are AI-generated decoration. Nothing shown is a feature the app does not have.

**Still to add once the Runware key works:** a screenshot of a real finished AI result with the "AI generated" label and the Save, Share, Report buttons. Do not use a mock-up for it.

## Policy checklist before you submit
- [ ] Privacy policy opens in a browser and shows a real contact email
- [ ] In-app Privacy policy link points to the same address
- [ ] AI-generated content section answered
- [ ] Data safety form matches the table
- [ ] Ads declaration answered "Yes" (the app may contain ads)
- [ ] Real AdMob app ID and unit ID (not Google's test IDs) in release, once ads are turned on
- [ ] No other brand names in title, descriptions or graphics
