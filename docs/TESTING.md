# Testing

Install the Android SDK for API 37 and configure the SDK location through Android Studio or `ANDROID_HOME`. Use JDK 25, as pinned by the existing Gradle daemon configuration. Android Studio's bundled JBR can be used when it matches that version.

## Gradle checks

| Check | Unix shell | Windows PowerShell |
| --- | --- | --- |
| Debug build | `./gradlew assembleDebug` | `.\gradlew.bat assembleDebug` |
| JVM tests | `./gradlew test` | `.\gradlew.bat test` |
| Android lint | `./gradlew lintDebug` | `.\gradlew.bat lintDebug` |
| Connected instrumentation | `./gradlew connectedDebugAndroidTest` | `.\gradlew.bat connectedDebugAndroidTest` |

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. To run the app, open the existing project in Android Studio, select the app run configuration and target a device or emulator running API 26 or newer.

## Device smoke test

- Launch Ichiji offline. On a fresh install, verify Home selects N5 and shows a kanji with meanings, on’yomi, kun’yomi, level and strokes. Close and reopen it on the same date with the same levels and compare the card.
- Add N4, then turn off N5. Check that the card shows JLPT N4 and that reopening the app keeps N4 selected. Verify the last selected level stays selected.
- Tap the daily card, compare the detail fields with Home and go back. Open Browse all kanji, switch levels, open 一 in N5 and verify that the meaning is `one` with the numbered radical note omitted. Check that Back returns to Browse.
- Open About and check the JLPT explanation, data credits and font credit.
- Switch system light and dark mode. Verify text readability and scrolling at the largest font size and use TalkBack to check headings, level selection and card actions. Compare the glass treatment on an Android 12+ device and an API 26–30 emulator.
- On an emulator, set the local clock just before midnight and keep Home open. Verify that the next day's pick appears after midnight with the same active levels.

## Iteration 1 data checks

| Check | Command |
| --- | --- |
| Converter reproducibility and validation tests | `python -B -m unittest -v tools.test_build_kanji_seed` |
| Checked-in asset verification | `python tools/build_kanji_seed.py --check` |
| Room seeding, reopening, five-level filtering and launcher UI | `./gradlew connectedDebugAndroidTest` or `.\gradlew.bat connectedDebugAndroidTest` with a connected device or emulator |

## Iteration 2 checks

- JVM tests cover same-date stability, consecutive days, level pools, pool exhaustion, empty pools and the local date of an injected clock.
- Connected tests cover both detail entry points, display-time radical filtering, retaining active levels across Activity recreation, and the Iteration 1 Room and browse behavior.

## Iteration 3 checks

- JVM tests cover 23- and 25-hour calendar days, delayed execution, execution dates across a retry spanning midnight, bounded transient retries, permanent failures and duplicate results.
- Connected tests check that Home opt-in schedules one job for local rollover, repeated enabling preserves that job, the switch persists across Activity recreation and opt-out cancels the job. They also compare rendered bitmaps to check glyph changes and verify that radical notes are omitted.

### Phone smoke test

1. Start Ichiji in airplane mode. Note Home’s kanji and meanings, then scroll to **Lock screen wallpaper**. Verify **Update wallpaper daily** starts off on a fresh install.
2. Tap **Apply today’s wallpaper**, lock the phone and wake it. Compare the glyph and meanings with Home, check readability around the clock and notifications, and check that the launcher background stayed the same.
3. Choose different active JLPT levels, wait for Home to update and apply again. Verify the updated wallpaper matches. On a device that restricts wallpaper changes, verify Home shows the device or policy message.
4. Turn on **Update wallpaper daily** and reopen Ichiji to verify the switch stays on. Leave the app in the background across local midnight and compare the lock screen with the new Home pick after WorkManager runs. Repeat with the phone idle to check that a delayed run uses the current day. On an emulator, change time zones while the feature is enabled and check the wallpaper against Home after the catch-up run.
5. Turn the switch off, verify it stays off after reopening, and leave the phone across another rollover. The wallpaper should stay as it was and the manual button should still work.
