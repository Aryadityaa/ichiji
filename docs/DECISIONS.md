# Engineering decisions

## 2026-12-02 · Iteration 4

- Keep a shared daily selection across Home, wallpaper, widgets and notifications. Leave wallpaper application on its existing manual and scheduled triggers. Detail intents include the displayed literal so a tapped widget or notification opens the entry the learner saw.
- Register three resizable Glance providers for the launcher picker and opt into the home and keyguard categories. Confirm lock-screen placement with the bound widget host category. Before placement, show conditional guidance on Android 15 and later because OEM availability and entry points vary. [Android lock-screen widget FAQ](https://android-developers.googleblog.com/2025/03/widgets-on-lock-screen-faq.html) · [AppWidgetManager host category](https://developer.android.com/reference/android/appwidget/AppWidgetManager#OPTION_APPWIDGET_HOST_CATEGORY)
- Use separate persisted WorkManager requests for local widget rollover and opt-in reminders. Use local calendar boundaries to handle daylight-saving shifts. Queue targeted widget refreshes after level changes and clock or app updates. Notification delivery checks permission at execution and records the delivered local date to avoid repeat alerts. Android can defer both types of work. [WorkManager periodic scheduling](https://developer.android.com/reference/androidx/work/PeriodicWorkRequest.Builder)
- Keep notification opt-in off by default and initialize its editable local time to 8:00 AM. A denied permission leaves the preference editable and blocks delivery until permission is granted. Use the existing Glance, WorkManager, DataStore and AndroidX dependencies.

## 2026-12-02 · Iteration 3

- Store wallpaper opt-in as a unique periodic WorkManager request. Use a next-run override for each local rollover to avoid 24-hour drift through daylight-saving changes and delayed runs. Let WorkManager use 15-minute linear backoff for up to two retries after a transient failure. The worker then schedules the next rollover. [WorkManager periodic scheduling](https://developer.android.com/reference/androidx/work/PeriodicWorkRequest.Builder)
- Resolve the current date and active levels on each attempt. Serialize set, manual apply and background operations. Deduplicate automatic writes by the last successful local date and literal, and allow manual reapply on the same day.
- Render an in-memory portrait bitmap with the bundled font, a fixed dark gradient and up to four lines of meanings. Limit the bitmap’s long side to 2560 px and ask Android to apply it to the lock screen without backing up the generated image. Reuse the existing Hilt, DataStore and WorkManager dependencies. A Hilt application entry point gives WorkManager’s default worker factory access to the coordinator. [WallpaperManager API](https://developer.android.com/reference/android/app/WallpaperManager)

## 2026-12-02 · Iteration 2

- Select from the active-level pool in stable literal order. Index it by local epoch day modulo pool size. A fixed pool visits every entry before wrapping. A change to the active levels takes effect immediately and can produce a repeat across pools. Mastery filtering belongs with the introduction of mastery records in Iteration 5.
- Store level names in a Preferences DataStore string set and apply changes atomically. Decode an absent or empty selection as N5 and retain the last selected level when a toggle would empty the set.
- Use the existing Room schema for active-level and literal queries. Open details by literal and share the kanji display between Home, Browse and detail. Filter meanings containing a numbered radical annotation at the presentation boundary.
- Bundle the unmodified Japanese regional subset of Noto Sans JP Regular from Noto Sans CJK Sans2.004 with its SIL Open Font License 1.1. Iteration 0 used a system fallback. Use the existing Compose blur modifier for the shared backdrop on Android 12+ and a translucent gradient on earlier releases. This iteration required no new Gradle dependencies. [Noto Sans CJK release](https://github.com/notofonts/noto-cjk/releases/tag/Sans2.004) · [Compose blur](https://developer.android.com/develop/ui/compose/graphics/blur/overview)
- The bundled kanji data contains no example vocabulary, readings for example words or example-word definitions. Omit the examples section until a licensed vocabulary source is selected and bundled.

## 2026-12-02 · Iteration 1

- Preserve a pinned KANJIDIC2 field projection to keep regeneration possible after EDRDG rotates its download. Source the levels from a pinned OpenJLPT archive of Jonathan Waller’s lists. Keep the KanjiVG paths in a separate asset and table so each dataset carries its applicable terms. [Data sources](DATA_SOURCES.md)
- Generate auditable JSON Lines using the Python standard library. Seed both tables synchronously in Room’s first-create transaction, then serve Flow queries from SQLite. Export the Room schema for future migrations.
- Keep the existing Compose and Hilt entry points. Use a Hilt ViewModel for level state and the existing Compose test stack for launcher verification.

## 2026-12-02 · Iteration 0

- Keep the existing single-module Android project, application ID and SDK configuration. Use the `ui`, `domain` and `data` packages for separation within the module.
- Use the Hilt Android runtime and Gradle plugin to establish the application graph and activity entry point. Use KSP for the Hilt and Room compilers with AGP's built-in Kotlin support. [Hilt Gradle setup](https://dagger.dev/hilt/gradle-setup) · [KSP releases](https://github.com/google/ksp/releases)
- Add Room runtime and compiler for the next iteration's offline catalog and later learning progress. [Room releases](https://developer.android.com/jetpack/androidx/releases/room)
- Add WorkManager runtime for deferrable wallpaper updates and Glance AppWidget for launcher and supported lock-screen hosts. [WorkManager releases](https://developer.android.com/jetpack/androidx/releases/work) · [Glance releases](https://developer.android.com/jetpack/androidx/releases/glance)
- Add Preferences DataStore for local settings. [DataStore releases](https://developer.android.com/jetpack/androidx/releases/datastore)
- Declare Compose Foundation directly for layout, scrolling, background drawing and shapes. Add Lifecycle Runtime Compose and ViewModel Compose for lifecycle-aware Flow collection and screen state in subsequent iterations.
- Use fixed Ichiji light and dark palettes selected by the system theme. `GlassCard` applies Compose blur to its decorative gradient on Android 12+ and uses the gradient fallback on older Android. Text stays on a separate layer.
- Use the device's Japanese font fallback for the sample and plan bundled Noto typography with the daily kanji UI.
