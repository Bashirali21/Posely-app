# Publishing Posely on your Google Play account

You need three things: this folder, the code from git, and a Google Play developer account (verified).

## What is in this folder
| Folder | Contents |
|---|---|
| `1-listing-text/listing.txt` | App name, short and full description, release notes, store settings, privacy policy link. Copy and paste. |
| `1-listing-text/play-console-declarations.md` | Answers for the "App content" forms (ads, rating, AI, Data safety). |
| `2-graphics/` | App icon 512x512, feature graphic 1024x500, six phone screenshots 1080x1920 (upload in file-name order). |
| `3-build-file/google-services.json` | PRIVATE. Needed to build (see step 2). Do not post it anywhere or add it to git. |

Privacy policy link (already live): **https://posely-poses.pages.dev/privacy/**

## Step 1: Get the code
```
git clone https://github.com/Bashirali21/Posely-app.git
```
Open the folder in **Android Studio** (latest stable). It uses JDK 17, which Android Studio includes. Let Gradle sync finish.

## Step 2: Add the one missing file
Copy `3-build-file/google-services.json` into the project's **`app/`** folder (next to `app/build.gradle.kts`). It is not in git on purpose.
Without it the app still builds but shows no poses or templates, so do not skip it.

## Step 3: Build the signed app bundle (AAB)
1. In Android Studio: **Build > Generate Signed App Bundle / APK > Android App Bundle**.
2. Create a new keystore (**Create new...**), save it somewhere safe and **back it up** (keystore file, its password, key alias and key password). If it is lost you cannot update the app.
3. Choose build variant **release**, then Finish. The file is `app/release/app-release.aab`.
4. Do not change the package name `com.posely.app`, the version code (1) or the version name (1.0.0).

Use **Play App Signing** when Play Console asks (accept the default). Your keystore is then only the upload key.

## Step 4: Create the app in Play Console
1. **Create app**: name `Posely: Photo Poses & AI Looks`, language English (United States), type **App**, **Free**, accept the declarations.
2. **Dashboard > Set up your app**: fill every task.
   - Privacy policy, Ads, App access, Target audience, Content rating, Data safety, Generative AI, Category: use `1-listing-text/play-console-declarations.md` and `listing.txt`.
3. **Main store listing**: paste the texts from `listing.txt`; upload the icon, the feature graphic and the six screenshots from `2-graphics/`.

## Step 5: Release
- **If your developer account is a personal account created after November 2023**, Google requires a closed test first: at least 12 testers opted in for 14 days in a row, then you can apply for production access. Start with **Testing > Closed testing**, add testers by email or a Google Group, upload the AAB, and send them the opt-in link.
- **Other accounts:** you can go to **Production > Create new release**, upload `app-release.aab`, paste the release notes, and send for review.
- Review usually takes from a few hours to a few days.

## Step 6: Afterwards
- Tell the app's owner when it is live and send the Play Store link.
- Do not edit the listing text without telling the owner: the listing is reviewed and updated on a schedule.
- Never share the keystore password or google-services.json in public chats.

## If something goes wrong
| Problem | Fix |
|---|---|
| Gradle sync fails | Use Android Studio's built-in JDK 17 (Settings > Build Tools > Gradle > Gradle JDK). |
| App opens but is empty / no poses | `google-services.json` is missing or in the wrong folder (must be `app/google-services.json`). |
| Play rejects the upload | Make sure you uploaded the `.aab`, not an `.apk`. |
| "Package name already used" | The package `com.posely.app` must be used only by this account. Ask the owner. |
