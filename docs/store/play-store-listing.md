# Posely: Google Play listing

Written 2026-11-29. English (US) first. Everything below is written to follow Google Play's policies on metadata
(no misleading claims, no ranking claims, no other companies' trademarks, no keyword stuffing, no emoji spam).

## Text

**App name** (30 of 30 characters)
```
Posely: Photo Poses & AI Looks
```

**Short description** (71 of 80 characters)
```
Pose guides for your camera, plus AI templates that put you in a scene.
```

**Full description**
```
Not sure how to pose? Pick a pose in Posely and line yourself up with a see-through guide on your camera.

POSE GUIDE
• Pick a pose from cafés, streets, travel, birthdays, graduations, nights out and more
• A see-through guide and a simple outline sit on your camera view, with short hints like "hand in pocket" and "weight on one leg"
• You match the guide yourself. Posely does not analyze or score your pose
• Line yourself up, take the shot, and save it to your gallery
• Poses for women, men or everyone, with a "no face" option for faceless photos
• Save your favorite poses and find them again in one tap

AI TEMPLATES
• Pick a look: 80s studio, old money villa, toy box, noir detective and more
• Add one photo of yourself and AI places you in that scene
• Type a short change if you like, such as "make the sweater navy"
• Save it, share it, or report anything that does not look right
• Results are labeled "AI generated" in the app

BUILT TO RESPECT YOU
• No account needed
• Photos from the camera stay on your phone
• For AI Templates, the photo you choose is sent to an AI service to make your image. We do not keep it
• You choose the photo with Android's photo picker, so Posely does not need access to your whole gallery
• AI Templates use automatic safety checks on photos and results, and every result has a Report button

FREE TO USE
Posely is free to use. It may contain ads, and may offer an optional Pro subscription as an in-app purchase.

Please use only photos of yourself or of people who agreed, and never photos of children. AI results are creative images and may not look like you or the original photo.

Questions or feedback: use the Contact option in the app's Settings.
```
(about 2,200 of 4,000 characters)

**Release notes (first release)**
```
Welcome to Posely: pose guides for your camera, plus AI templates that put you in a scene.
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
