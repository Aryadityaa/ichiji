# Testing

Install the Android SDK for API 37 and configure the SDK location through Android Studio or `ANDROID_HOME`. Use JDK 25, as pinned by the existing Gradle daemon configuration. Android Studio's bundled JBR can be used when it matches that version.

## Gradle checks

| Check | Unix shell | Windows PowerShell |
| --- | --- | --- |
| Debug build | `./gradlew assembleDebug` | `.\gradlew.bat assembleDebug` |
| JVM tests | `./gradlew test` | `.\gradlew.bat test` |
| Android lint | `./gradlew lintDebug` | `.\gradlew.bat lintDebug` |

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. To run the app, open the existing project in Android Studio, select the app run configuration and target a device or emulator running API 26 or newer.

## Device smoke test

- Launch Ichiji and check that the tagline and the card containing 一 are visible.
- Switch system light and dark mode and verify that the palette changes.
- Check that the card text stays sharp with Android 12+ blur and that the gradient renders on API 26–30.
- Check headings with TalkBack and verify that the Home screen can scroll with large text and in landscape.

Add data integrity and offline browsing tests in Iteration 1. Add domain coverage for deterministic daily selection in Iteration 2 and SRS scheduling in Iteration 5.
