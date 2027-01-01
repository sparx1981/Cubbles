# Cubbles

A word game for Android by Polymorphic Studio. Roll sixteen 3D letter cubes, link touching letters
and find as many words as you can before time runs out. It runs on phones, tablets, Android TV and
Android Auto, and works without an internet connection.

## Playing

- **Solo**: a timed round. Find words quickly to build a streak, use the glowing cube for double
  points, and re-roll one cube per round. Scores build up levels and a best-scores list.
- **Practice**: no clock, no scores, and hints.
- **Starting**: press Start, or turn on "Shake to start" in Settings and shake the device.

| Device | Controls |
| --- | --- |
| Touch | Swipe through letters, or tap them and tap the last one again |
| Remote / gamepad | Arrows to move, OK / A to pick, OK on the last letter or Play/Pause / X to enter, Y to turn the tray, Back to clear or pause |

## Building

Needs JDK 21 and the Android SDK (platform 37.2). Android Studio will offer to install what is missing.

```
./gradlew installDebug        # put it on a connected device
./gradlew testDebugUnitTest   # rules, cube physics and whole rounds on each kind of screen
./gradlew bundleRelease       # for Google Play; needs your own signing key
```

The tests save pictures of every screen in `app/build/screens`, and the launcher and store pictures
in `app/build/art`. Everything for the Play Store listing is in `store/`; start with `store/upload-guide.md`.
To sign a release, set `CUBBLES_KEYSTORE` to a properties file outside the repository with
`storeFile`, `storePassword`, `keyAlias` and `keyPassword`.

## Where things are

| Folder (under `app/src/main/java/com/polymorphicstudio/cubbles`) | What it does |
| --- | --- |
| `engine` | Board, dictionary, scoring and rounds. Plain Kotlin |
| `cube3d` | The rolling cubes: physics, camera and drawing |
| `ui` | Screens, and the five styles in `GameStyle.kt` |
| `audio`, `device` | Music, sound effects, vibration and the shake sensor |
| `data` | Settings, scores and the saved round, kept on the device |

`tools/build_wordlist.py` rebuilds the dictionary.

## Before publishing

- Test on real devices: vibration, shake sensitivity, sound and frame rate can't be checked by the tests.
- Try Android Auto with Google's Desktop Head Unit. Games there only run while the car is parked, and
  need a phone with Android 15 or later.
- In Play Console, turn on the Android TV and Android Auto form factors. Each has its own review.
- Have the name "Cubbles" checked by a trademark professional in the countries you will sell in.

## Credits

Music and sound effects were generated with ElevenLabs. The word list comes from SCOWL. Fonts are used
under the SIL Open Font License, and icons are from Google's Material set. Full licence texts are in
`licences/` and on the About screen.
