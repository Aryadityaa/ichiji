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

## Planned boundaries

- `ui` uses Compose and MVVM. ViewModels call domain use cases and expose observable screen state with Kotlin Flow.
- `domain` owns learning models, repository contracts, daily selection and review scheduling. Keep Android and persistence types outside this layer.
- `data` implements repository contracts using Room for the seeded kanji catalog and learning progress, and Preferences DataStore for settings. Hilt wires implementations at the Android boundary.
- The wallpaper worker, widget and notification should consume the same daily selection as the app. Wallpaper updates use WorkManager and write to the lock screen using `WallpaperManager.FLAG_LOCK`. Widget placement depends on host support.
