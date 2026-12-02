# Iteration log

## 2026-12-02 · Iteration 0

**Goal** — Establish a buildable Ichiji foundation in the existing Android Studio project.

**Completed** — Added catalog-managed dependencies, Hilt entry points and the application manifest wiring. Set up the three app packages, introduced the Ichiji Material 3 palettes and reusable glass card, and replaced the starter greeting with the sample Home screen. Created the project documentation and roadmap.

**Files touched** — Root and app Gradle build scripts, `gradle/libs.versions.toml`, the app manifest, shared strings, Kotlin sources under `com.kirito.ichiji`, package declarations and the eight files in `docs/`.

**Verification** — `assembleDebug`, `test` and `lintDebug` passed using the Windows Gradle wrapper and JDK 25. The existing JVM test passed. Lint reported 19 warnings about tool and dependency versions, a redundant label and unused resources.

**Known gaps** — Device smoke tests remain pending. The Home screen uses a single sample glyph and Android's Japanese font fallback. The kanji catalog, bundled font and feature-specific logic are scheduled in [TASKS.md](TASKS.md).

**Next** — Build the reproducible data pipeline, seed Room and implement offline browsing by JLPT level.
