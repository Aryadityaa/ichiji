# Engineering decisions

## 2026-12-03 · App icon

- The Ichiji app icon is original artwork owned by the developer. The supplied PNG is archived as `docs/assets/app_icon_source.png`.
- Rebuild the transparent foreground as a VectorDrawable for sharp edges at launcher size. Trace the blossom, slate tile and accents from the supplied illustration, sample its colours, and use the 漢 outline from the bundled Noto Sans JP Regular font. Tighten the tile corners and bring the lower accents inward for the circle mask.
- Reuse the foreground in Android 12+ platform splash and About. Use a separate blossom with a transparent 漢 cutout for themed launchers and a solid blossom silhouette for the existing reminder. No runtime or build dependencies were added.

## 2026-12-03 · UI polish pass 3

- Use Navigation Compose 2.9.7 for one saveable route graph and seekable predictive back, including cancellation. Keep the activity-scoped ViewModels and existing widget and notification detail intents. [Android predictive back](https://developer.android.com/develop/ui/compose/system/predictive-back-setup)

- Keep the existing stored wallpaper enum IDs. Minimal and Sunset continue to use INDIGO and FOREST. Style selection and the last successful application are distinct, and the daily worker uses the successful style when available. Persist the application record and last export timestamp outside the JSON backup.
- Leave the daily change time editable in Study settings and display the configured time. Its default stays at midnight.
- Use Android instrumentation for the real Canvas/Bitmap checks and timings. The button state and reduced-motion transition decisions have JVM coverage.
- Use shared-axis for Learn and the Home hero. At 5× animator scale on the Motorola, the Learn shared-bounds prototype left a ghost of the source card over Writing and the Home morph displayed both glyphs over the detail card.
- Material 3 1.4.0 keeps its sheet motion scheme internal. The shared sheet wrapper uses its native drag handle and system animator scale. App theme and routes use the Ichiji durations.

## 2026-12-03 · UI polish pass 2

- Export only the used Rounded Material Symbols from Google's source SVGs to Android vector drawables. Ship the Apache 2.0 text and About attribution. No Gradle dependency was added. [Material Symbols source](https://github.com/google/material-design-icons/tree/master/symbols/web) · [Apache 2.0 license](https://github.com/google/material-design-icons/blob/master/LICENSE)
- Keep the existing route state and saveable tab state. Compose AnimatedContent owns route transitions and SharedTransitionLayout matches the Home and Detail bounds by literal. The existing Activity Compose dependency supplies predictive back.
- Read the seven streak dates from the existing combined graded-study and writing activity feed. The writing guide is opt-in within an exercise. The existing writing list can contain fewer than eight entries. Its selection and activity recording still belong to the existing flow.
- Use an eagerly laid out Home column, a cached radial brush and a glow that runs only while the hero is visible and the list rests. A lazy Home trial produced longer scroll frames on the Motorola. Observe Android motion scales outside the main dispatcher.

## 2026-12-03 · UI polish pass

- Register regular, medium, bold and extra-bold Nunito font instances with explicit variation settings. The bundled variable font declares 200 as its default weight. Include platform font padding and let the bottom bar grow with wrapped labels.
- Keep flow and route state in the existing Compose and ViewModel owners. Shared controls use Material ripple, Compose animation, and platform haptics. Motion follows the system animator and transition duration settings. Use a scale-and-fade arrival for detail because the two kanji surfaces use different layouts.
- Keep data, schema, application ID, wallpaper rendering and widget scheduling outside this pass. No new dependencies.

## 2026-12-03 · Iteration 9

- Add Nunito from [Google Fonts](https://github.com/google/fonts/tree/main/ofl/nunito) under the SIL Open Font License 1.1. Keep Noto Sans JP for study glyphs. Icons and onboarding illustrations use original Compose Canvas paths. No new Gradle dependencies. The debug APK changed from 21,133,775 to 20,794,174 bytes with the redesign.
- Keep opt-in setup preferences, profile name, and writing completion dates in Preferences DataStore. The avatar uses initials or an original silhouette. A completed writing session adds at most one activity day to the streak and leaves SRS and usage limits intact.
- Introduce Room schema 3. Migration 2→3 creates an empty chart_day table. Successful first grades and first manual mastery increment its daily count within the existing write transaction. The catalog tables and version 1 backup format stay intact. The chart shows activity recorded since this iteration.
- Keep the persisted Indigo and Forest identifiers and present them as Minimal and Sunset. Preserve Ink and add Paper. Preview and lock-screen application share the wallpaper renderer. Version the deduplication key so a previously applied design can refresh.

## 2026-12-03 · Iteration 8

- Enable R8 and resource shrinking for release. Preserve the three persisted WorkManager worker names and constructors explicitly. Use manifest roots and supplied AndroidX rules for the remaining entry points. Keep the signing key outside the checkout and read local signing settings from ignored properties.
- Disable Android automatic backup and explicitly exclude app data from device transfer. Keep Storage Access Framework import and export for user-selected copies. Remove inherited network-state and foreground-service permissions and the unused foreground worker service.
- Use device startup and frame timing and a separate Room DAO timing test. Defer a project-authored Baseline Profile until it can be generated and checked with a repeatable release benchmark. No new Gradle dependencies.
- Use the existing translucent gradient for moving catalog rows. Recreating a backdrop blur layer for each visible row was the main scroll cost addressed in this iteration.
- Limit failed widget and reminder work to two retries per run. Cancel Ichiji's scheduled refreshes in Glance's last-widget deletion callback. Work stays deferrable through JobScheduler.

## 2026-12-02 · Iteration 7

- Keep user preferences in the existing Preferences DataStore and reuse the study-limit keys. Use separate calendar and daily-kanji dates. All daily surfaces select by the latter, while graded study dates and the notification delivery limit use the local calendar date. A daylight-saving gap shifts the requested change forward by the gap and an overlap uses the first occurrence.
- Keep the independent notification time. A reminder shows the kanji active when it is delivered, including when the reminder is set before the daily change time. Reschedule wallpaper and widgets when the change time is saved. Include wallpaper style in automatic apply deduplication.
- Use Android’s Storage Access Framework and platform JSON reader and writer. Export a consistent Room snapshot. Validate version, fields, values, row uniqueness and catalog membership before replacing both learning tables in one Room transaction. Keep the existing Room v2 schema and dependencies.

## 2026-12-02 · Iteration 6

- Store bookmarked literals as a set in the existing Preferences DataStore. Read ordered stroke paths from the existing Room table and use Compose to reveal each path along its length in the KanjiVG coordinate space. Keep Room schema v2 and the existing dependencies.
- Build an in-memory search index from the bundled Room catalog across all five levels. Match whole or partial literals, case-insensitive English meanings, and Japanese readings with equivalent kana forms and optional dictionary punctuation. Keep results in JLPT, stroke-count and literal order.
- Calculate streaks from the existing local dates with positive graded-study counters. Count each date once. Allow the current streak to continue through the day after the last graded answer. Preserve the longest run across gaps and ignore dates later than the device’s current local day.

## 2026-12-02 · Iteration 5 quiz fix

- Let a quiz target any one JLPT level and share the existing study quotas across levels. Apply each quota to buildable questions so an unusable card does not take a slot.
- If no graded quiz can start and a shared quota is exhausted, offer practice on non-retired kanji from that level, including cards scheduled for a future day. Keep practice scoring in the session and leave both the schedule and quota counters untouched. Manually retired kanji can still supply same-level distractors.

## 2026-12-02 · Iteration 5

- Store per-kanji status, ease, interval, next review date and total review count in a separate Room table. Treat a missing row as new. Store local-date usage in a second table and update it atomically with the card so retries, concurrent submissions and app restarts respect both limits.
- Start with 10 new cards and 50 due reviews per local day across the active levels. Review and quiz answers draw from the same limits. The Home due count includes overdue cards in active levels before applying the review limit. Preferences DataStore holds the limit keys for the future Settings UI.
- Schedule Again for the next local day and reduce ease. Increase intervals for Hard, Good and Easy, with faster growth for Easy. A successful interval of 21 days or more qualifies as mastered and may still come due for maintenance. The manual mastery action clears the due date and uses no study quota.
- Offer up to 10 questions per quiz. A correct answer applies Good and an incorrect answer applies Again. Questions use distinct choices from the same level and avoid distractors with matching meanings or readings. Review and quiz sessions live in the activity ViewModel. Each answer is persisted separately so it survives process death.
- Source the daily pick from a mastery-filtered catalog query used by every daily surface. Queue a widget refresh when membership changes. An already-applied wallpaper updates at its next manual or scheduled application. Use the existing Room, Compose, DataStore and WorkManager dependencies. The migration test packages Room’s exported schema as instrumentation assets.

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
