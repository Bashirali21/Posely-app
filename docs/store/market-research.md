# Posely Google Play market and keyword research

December 15, 2026 · English (US) · Photography · Android

## Launch decision

Lead with the camera guide. A person who has already found a pose still needs to recreate it. Show the reference, the live outline and the finished shot in that order. Give AI portraits a separate screenshot so people understand which results come from the camera and which are generated.

**Review the name before buying ads or finalizing artwork.** [HK Craft Labs](https://play.google.com/store/apps/details?id=com.hkcraftlabs.posely) already lists Posely: Pose Guide Camera App with 1K+ downloads. Check whether that listing belongs to your team. If unrelated, consider a distinct brand and check availability before publishing. The proposed title is conditional on retaining Posely. A different subtitle alone may leave users confused.

Keep **com.posely.app** for this project. It matches the application ID, Firebase client and existing handoff. Play Console availability and ownership are unverified. If this is an update, confirm the package on the existing listing. Google treats [package names as permanent](https://support.google.com/googleplay/android-developer/answer/9859152). No identifier was changed.

## Competitor snapshot

Public Google Play pages reviewed on the date above. Download badges show cumulative thresholds across markets. They cannot establish monthly demand or search volume.

| Listing | Market signal | Implication for Posely |
|---|---|---|
| [Posely by HK Craft Labs](https://play.google.com/store/apps/details?id=com.hkcraftlabs.posely) | Similar name and live outline, plus automatic capture | Avoid a near-identical title and show the separate AI scene feature. |
| [PoseBuddy](https://play.google.com/store/apps/details?id=com.ashbuild.posebuddy) | Promotes a large reference library and adjustable photo overlays | Show how the outline and hand placement tips help someone recreate a pose. Avoid competing on library size. |
| [Pose Camera: Photo Ideas Guide](https://play.google.com/store/apps/details?id=com.camera.filter.pose.guide.ideas) | Combines photo ideas and overlays. Several visible reviews complain about early ads. | Test time to first camera view. Review comments are anecdotal. |
| [AI Posing](https://play.google.com/store/apps/details?id=com.aiposing.pose) | 100K+ downloads. Advertises skeleton tracking. | Explain manual alignment. Keep AI claims specific to generated photos. |

The checked-in catalogs contain 288 pose entries across 33 categories and 209 template entries across 14 categories. Remote configuration and unlocks can change availability. Avoid promising those totals in store copy.

## Keyword priorities

These are editorial priorities based on product fit, wording in the listings above and how closely the query matches a task. No paid keyword tool or private Play Console data was available. Search volume, ranking difficulty and conversion rates remain unknown.

| Priority | Search phrases to evaluate | Intent and placement |
|---|---|---|
| Primary | photo poses, pose ideas, how to pose | People looking for inspiration. Use photo poses in the title and answer a concrete posing question in the opening. |
| Primary | pose guide, pose camera, camera pose guide, pose overlay | People ready to take a picture. Show the live guide in screenshot one and the short description. |
| Secondary | mirror selfie poses, selfie ideas, poses for women, poses for men | People choosing a style. Show filters and mirror examples. |
| Secondary | no face poses, faceless photo ideas, couple poses, poses with friends | People solving a specific problem. Use real examples from the catalog in screenshots and copy. |
| Secondary | AI photo templates, AI portraits, AI looks | People starting with an existing photo. Use a separate before and after comparison labeled AI generated. |
| Seasonal | graduation poses, birthday photo ideas, beach poses, winter photos, New Year's Eve poses | Test seasonal creative in matching markets when those categories are live. |
| Exclude | automatic pose detection, body scoring, auto shutter, AI pose correction, offline AI | Unsupported promises. Avoid competitor names and repetitive keyword lists in public copy. |

## Listing and experiments

Use [the copy-ready handoff](handoff/listing.txt). The existing title already expresses both features within 30 characters. Keep it as the baseline pending the name check. Suggested category is Photography. Choose Photography and Camera if offered as tags. Use the current [Play field limits](https://support.google.com/googleplay/android-developer/answer/9859152) and [metadata guidance](https://support.google.com/googleplay/android-developer/answer/9898842).

1. First screenshot caption **See where your hands go**. Show the live outline and a real positioning hint.
2. **Find a pose for the moment**. Show the photo grid with mirror, café and street categories.
3. **Make the guide fit your shot**. Show mirror and size controls.
4. **Save poses for later**. Show the heart and saved list.
5. **Try a new scene with AI**. Use a consented sample, label the generated result and show the input beside it.

Test screenshot one against a finished portrait paired with its guide. Keep all copy fixed. Next, test the current short description against “Find selfie and portrait ideas, then match the pose on your camera.” Keep the winning screenshot fixed. Compare first-time installer conversion by locale, check retention where available and allow an inconclusive result if traffic is low.

After launch, review Play search terms where available. Separate branded queries from discovery terms. Compare store visitors, acquisitions and conversion by country. Prioritize terms bringing relevant visitors who install. If AI searches convert poorly, check whether screenshots clearly distinguish templates from the camera before expanding those keywords.
