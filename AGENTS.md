# Project rules for AI agents

Project: Ichiji (一字), an Android kanji learning app (JLPT N5-N1) that shows one kanji a day with a matching lockscreen wallpaper and widget.
App name: Ichiji. applicationId: com.kirito.ichiji (do not change it).

## Always
- Read /docs/PROJECT_BRIEF.md, /docs/ARCHITECTURE.md and /docs/ITERATION_LOG.md before coding.
- Work in small, buildable iterations. The app must compile at the end of each one.
- Before finishing, update the docs listed in "Documentation rules" below.
- Never invent kanji data. Use only the bundled dataset described in /docs/DATA_SOURCES.md.
- Do not add a dependency without recording why in /docs/DECISIONS.md.
- Do not refactor or reformat code unrelated to the current iteration.

## Stack
Kotlin, Jetpack Compose, Material 3, Jetpack Glance (widgets), Room, WorkManager, Hilt, DataStore, Kotlin Coroutines/Flow. MVVM + clean layers (ui / domain / data). minSdk 26, targetSdk latest stable. Use a Gradle version catalog.

## Commands
- Build: ./gradlew assembleDebug
- Unit tests: ./gradlew test
- Lint: ./gradlew lintDebug

## Documentation rules (end of EVERY iteration)
- ITERATION_LOG.md: add an entry (date, goal, what was done, files touched, known issues, next steps).
- CHANGELOG.md: add user-visible changes.
- TASKS.md: tick finished items, add new ones.
- DECISIONS.md: add an entry for any architectural or library decision.
- Update ARCHITECTURE.md / TESTING.md / DATA_SOURCES.md only if they changed.

## Quality bar
- No hardcoded strings (use string resources). Dark and light theme. Accessibility labels and 48dp touch targets.
- Unit tests for domain logic (daily pick, SRS scheduling). Keep functions small and named clearly.
- Report honestly what you could not build or test.