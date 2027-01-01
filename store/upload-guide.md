# Putting Cubbles on Google Play

## Keep safe first
`cubbles-upload.jks` and its password sign every update. Save both somewhere safe, such as a
password manager. Never put them in the code project. If lost, you must ask Google to reset the key.

## 1. Create the app
In [Play Console](https://play.google.com/console): **Create app** > name "Cubbles: 3D Word Cubes",
language English (United Kingdom), **Game**, **Paid**. Accept the declarations.
Leave **Play App Signing** on (the default).

**Pricing** (Monetise with Play > Products > App pricing): set your price; tax category "Digital app
sales"; free trial off. You need a payments profile. Once published as free, an app can't become paid.
Closed testers may have to buy a paid app; internal testers don't.

## 2. Store listing (Grow > Store presence > Main store listing)
Copy the text from `listing.md`, then upload:

| Box | File |
| --- | --- |
| App icon | `icon-512.png` |
| Feature graphic | `feature-1024x500.png` |
| Phone screenshots | `screenshots/phone-*.png` |
| 7-inch tablet | `screenshots/tablet7-*.png` |
| 10-inch tablet | `screenshots/tablet10-*.png` |
| Android TV screenshots and banner | `screenshots/tv-*.png`, `tv-banner-1280x720.png` |

The screenshots were drawn by the app's own automated tests, not captured on a device. Compare
them with your phone, and replace any that differ.

## 3. App content (Policy > App content)
Check each answer is still true before you submit.

| Question | Answer |
| --- | --- |
| Privacy policy | the link in `listing.md` |
| Ads | No |
| App access | All functionality is available without special access |
| Data safety | Does not collect or share any user data |
| Content rating | Category Game; "No" to violence, sex, drugs, gambling, user interaction and in-app purchases |
| Rude words | The dictionary filters slurs, but may contain mild or crude words. Answer the language questions with that in mind |
| Target age | 13 and over is simplest; including children brings the Families policy rules |
| Government, financial, health | No / none |

## 4. Upload and test
1. **Test and release > Testing > Internal testing**: create a release, upload `cubbles-1.0.0.aab`,
   add `mapping.txt` if asked for a deobfuscation file, and add yourself as a tester.
2. Install it from the test link and play it. This release build has not yet run on a real device.
3. **Personal developer accounts created after 13 November 2023** must run a **closed test** with at
   least 12 testers who stay opted in for 14 days in a row, then apply for production access.

## 5. TV and car
**Test and release > Advanced settings > Form factors**: add **Android TV** and **Android Auto**.
Each is reviewed separately. Games in the car only run while parked.
Do not add Android Automotive OS; this app has not been prepared for it.

## 6. Publish
**Production** > create release > choose countries > send for review.

## Updates
Raise `versionCode` (and `versionName`) in `app/build.gradle.kts` for every new upload.

## Before going public
Have the name "Cubbles" checked by a trademark professional.
