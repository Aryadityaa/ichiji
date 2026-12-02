# Engineering decisions

## 2026-12-02 · Iteration 0

- Keep the existing single-module Android project, application ID and SDK configuration. Use the `ui`, `domain` and `data` packages for separation within the module.
- Use the Hilt Android runtime and Gradle plugin to establish the application graph and activity entry point. Use KSP for the Hilt and Room compilers with AGP's built-in Kotlin support. [Hilt Gradle setup](https://dagger.dev/hilt/gradle-setup) · [KSP releases](https://github.com/google/ksp/releases)
- Add Room runtime and compiler for the next iteration's offline catalog and later learning progress. [Room releases](https://developer.android.com/jetpack/androidx/releases/room)
- Add WorkManager runtime for deferrable wallpaper updates and Glance AppWidget for launcher and supported lock-screen hosts. [WorkManager releases](https://developer.android.com/jetpack/androidx/releases/work) · [Glance releases](https://developer.android.com/jetpack/androidx/releases/glance)
- Add Preferences DataStore for local settings. [DataStore releases](https://developer.android.com/jetpack/androidx/releases/datastore)
- Declare Compose Foundation directly for layout, scrolling, background drawing and shapes. Add Lifecycle Runtime Compose and ViewModel Compose for lifecycle-aware Flow collection and screen state in subsequent iterations.
- Use fixed Ichiji light and dark palettes selected by the system theme. `GlassCard` applies Compose blur to its decorative gradient on Android 12+ and uses the gradient fallback on older Android. Text stays on a separate layer.
- Use the device's Japanese font fallback for the sample and plan bundled Noto typography with the daily kanji UI.
