# Architecture

Ichiji uses a single Android app module with Kotlin, Compose and Material 3. The minimum SDK is 26. The project compiles and targets API 37. Dependency versions live in the Gradle catalog.

## Iteration 0

- `MainActivity` is the launcher and the Hilt activity entry point. The manifest registers `IchijiApplication` as the root of the Hilt graph.
- `ui/home` renders the static sample. `ui/theme` owns the light and dark Material 3 schemes. `ui/components` contains the reusable `GlassCard`.
- `domain` and `data` declare the package boundaries for the next iteration.
- Room, WorkManager, Glance, DataStore and Compose lifecycle APIs are available through Gradle. The launcher reads its sample directly from string resources.

## Iteration 1

- `tools/build_kanji_seed.py` verifies pinned inputs and produces the two JSON Lines assets under `assets/kanji`. Android builds package the generated files and require no Python or network access for data conversion.
- `data.KanjiDatabase` imports both assets in Room’s first-create SQLite transaction. The level index supports browsing in stroke-count and literal order. The catalog and KanjiVG paths occupy separate tables joined by literal. Room schema version 1 is checked in under `app/schemas`.
- Hilt provides the singleton Room database and Kanji repository. The repository maps DAO flows into domain models, and the catalog ViewModel keeps the selected level in `SavedStateHandle` and exposes loading, error and content state.
- The launcher opens the level browser. About credits explain the community assignments and link to source documentation and licenses.

## Iteration 2

- The launcher opens today's kanji. Home, Browse, About and kanji details share a Compose screen host. The detail route saves the literal and loads the entry from Room, so both entry points show the same fields.
- Preferences DataStore keeps the active JLPT levels, defaulting to N5 and requiring at least one level. The browse filter is independent and remains in `SavedStateHandle`.
- The `DailyKanji` domain use case combines active levels, the matching Room entries and a calendar date. It also accepts a `Clock` for one-shot consumers. A platform adapter emits the local date when observation starts and in response to Android time, date and time-zone broadcasts.
- `IchijiTheme` draws the light or dark backdrop. On Android 12+, `GlassCard` redraws the region of that backdrop behind the card into a Compose blur layer. Older Android renders the translucent card gradient over the same backdrop. Text is drawn separately in both cases. The shared kanji display uses bundled Noto Sans JP and filters radical annotations from meanings at render time.

## Iteration 3

- Home exposes a daily wallpaper switch and a manual apply button. WorkManager’s unique periodic request is the persisted opt-in. Preferences DataStore records the last successful local date and kanji literal and the latest background result for Home.
- The manual action and worker share a serialized wallpaper service. Each attempt reads the current local date and resolves it through `DailyKanji`, which reads the current active levels. The bitmap renderer shares Home’s display meaning filter, reads the bundled Noto Sans JP font and applies the bitmap through `WallpaperManager.FLAG_LOCK`.
- The first update targets the next local start of day. After each completed attempt sequence, the worker updates its existing WorkManager request to the next calendar rollover. Android clock and time-zone changes make the existing request eligible for a catch-up check. WorkManager handles backoff and may defer all runs.

## Iteration 4

- Three Glance providers expose small, medium and wide launcher entries. The shared layout adapts to the host’s dimensions and resolves its kanji via `DailyKanji` and `LocalCalendar`. Drawable resources provide light and dark translucent gradients. The guide verifies lock-screen placement when Android reports the keyguard host category on a bound Ichiji widget.
- A unique periodic WorkManager request targets local midnight for widgets. Saving active levels, clock changes and app updates queue a one-time Glance refresh. Both paths recalculate the next rollover. The rollover worker removes its periodic request when it finds no installed Ichiji widget.
- Preferences DataStore stores the notification opt-in, local time, earliest eligible delivery and last delivered local date. A separate unique periodic worker resolves the current kanji when it runs and checks runtime, app and channel notification permissions. It realigns to the next local reminder slot after each run. Clock or time-zone changes reset the schedule to the next available local slot.
- Widget and notification intents carry the displayed kanji literal to the existing detail screen. The activity handles initial delivery and new intents in an existing task.

## Iteration 5

- Room schema v2 adds `kanji_learning`, keyed by catalog literal, and `study_day`, keyed by local epoch day. A missing learning row represents a new kanji. The v1 to v2 migration adds both tables and preserves the seeded catalog and stroke paths. Grading writes the card state and the associated daily limit counter in a single transaction.
- The domain scheduler derives the next review date from an injected clock. The study queue prioritizes existing reviews that are due, then introduces new cards. Review and quiz answers share daily limits stored in Preferences DataStore and counters stored in Room. Progress combines learning and review states in one count and calculates completion from the mastered share of each level.
- The study ViewModel holds the current review and quiz sessions. Quiz options come from the target kanji’s level in the bundled catalog. The daily selection shared by Home, widget, wallpaper and notification reads the mastery-filtered Room query. A mastery change queues a widget refresh. Wallpaper resolves the updated pick when its manual or daily update runs.
- Quiz preparation uses the selected JLPT level independently of the active levels for Home and Review. The domain checks whether a card can form a question before applying the shared daily review and new-card limits. Practice sessions score answers in memory and skip the rating and usage transaction.

## Iteration 6

- Detail reads ordered SVG paths by literal from the seeded `kanji_strokes` table. Compose parses them and draws each stroke from start to end in sequence. Playback only runs on request.
- Preferences DataStore saves bookmarked literals. The catalog ViewModel joins them with the bundled catalog for the Bookmarks screen. Search indexes the same catalog in memory across every level, independent of the daily level selection. Both routes open the existing detail screen.
- Progress observes positive usage dates from `study_day` alongside `LocalCalendar`. The domain calculates distinct consecutive-day runs. This reuses past graded activity and the existing rating transaction, while practice stays in memory. Room remains at schema v2.

## Iteration 7

- `ui/settings` owns the Settings route and exposes preferences, notification controls and document-picker actions through a Hilt ViewModel. Preferences DataStore stores the daily change minute, wallpaper palette, app theme and graded-study limits. The Compose root applies the chosen appearance to the existing glass theme. The launcher widget follows the host appearance.
- `LocalCalendar` observes the device clock and derives an effective daily-kanji date using the chosen local change time. Home, the three widgets, wallpaper and notifications use that date. Widget and wallpaper workers target the next change. Study counters, due dates and streak computation continue to use local calendar dates.
- The backup data layer reads and writes UTF-8 JSON. Room snapshots and replaces both progress tables transactionally. Catalog validation runs inside the restore transaction before deletion. The database remains at schema v2.

## Iteration 8

- Release uses R8 and resource shrinking with explicit compatibility rules for the persisted WorkManager workers. WorkManager continues to use deferrable JobScheduler jobs for daily surfaces. Widget and reminder failures get at most two retries per run. Glance deletion cancels pending Ichiji widget work when the last widget is removed.
- Android automatic backup and app-data transfer are disabled. The local progress JSON workflow remains available through Settings. The merged release manifest omits network-state and foreground-service capabilities.
- Home signals fully drawn when daily selection reaches a loaded, empty, or error state. The 2,211-kanji seed and Room schema v2 are unchanged.
- Browse, search and bookmark rows use the shared translucent gradient without per-row backdrop blur. Stationary cards can still blur the backdrop on Android 12 and later.

## Iteration 9

- The Compose root has five saveable tabs with scoped scroll state and shared detail and Settings routes. Deep links still open the shared detail. A single pastel Material 3 theme replaces backdrop blur in the app.
- The wallpaper renderer generates four vector-based scenes. The preview calls that renderer on the I/O dispatcher and places current clock information over the output. WorkManager and Glance retain their scheduling and daily selection.
- Room schema v3 adds a daily chart count with no historical backfill. Writing completion days are local preferences and join graded study days for streaks and consistency. Progress backup remains version 1.

## UI polish pass

- The shared component layer owns text-safe rows, tonal cards, progress and choices. The screen host owns inset-aware chrome, tab selection and incoming route motion. Onboarding uses Foundation's horizontal pager.
- The theme observes Android motion settings while composition is active. UI state continues to come from the existing ViewModels, with no schema, data or scheduling changes.

## UI polish pass 2

- The Compose screen host uses a saveable tab and route state with AnimatedContent, predictive back feedback and shared bounds for the Home hero and kanji detail. Insets belong to the scaffold and navigation bar. Home uses the existing study activity feed for streak dots and a stable scroll state for the tab.
- Writing keeps its existing selection and completion path. Guide visibility and drawing feedback live in the composable. Shared UI motion tokens and system scale observation live under `ui/motion`.

## Planned boundaries

- `ui` uses Compose and MVVM. ViewModels call domain use cases and expose observable screen state with Kotlin Flow.
- `domain` owns learning models, repository contracts, daily selection and review scheduling. Keep Android and persistence types outside this layer.
- `data` implements repository contracts using Room for the seeded kanji catalog and learning progress, and Preferences DataStore for settings. Hilt wires implementations at the Android boundary.

## UI polish pass 3

- The wallpaper coordinator serialises manual and automatic applications. Preferences DataStore records the style ID, kanji literal, effective daily date and application time atomically after WallpaperManager succeeds. The previous deduplication record supplies an upgrade fallback for older installs. Scheduled application resolves the same daily kanji and takes its style from the last successful application, with the saved selection as the first-run fallback.
- The Wallpaper tab uses its pager selection to derive the apply state against the persisted application metadata and the displayed kanji’s date. A single deterministic renderer draws the lock-screen image, selected phone preview and thumbnail sizes.
- Navigation Compose owns saved destinations, tab state, push, pop and predictive back. A route surface owns its background and top bar, while the bottom bar stays outside transitions and leaves only for immersive flows. The activity continues to deliver existing detail intents.
- Profile preference sheets read the existing ViewModel flows. Study settings keeps the JLPT levels, daily change time and limits in their existing stores. Backup and restore stores the last-export timestamp in preferences after a successful write. The progress JSON payload and Room schema are unchanged.
