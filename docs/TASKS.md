# Ichiji roadmap

## Iteration 0 · App foundation

- [x] Declare Hilt, Room, WorkManager, Glance, DataStore and Compose extras in the version catalog.
- [x] Establish `ui`, `domain` and `data` packages and wire the Hilt application.
- [x] Add `IchijiTheme` with light and dark palettes, reusable `GlassCard` and the static sample Home screen.
- [x] Create the project documentation.
- [x] Verify the debug build, JVM tests and lint.

## Iteration 1 · Data pipeline, Room database and level browsing

- [x] Pin KANJIDIC2, a redistributable community JLPT mapping and KanjiVG inputs. Verify sources and document attribution.
- [x] Implement a reproducible Python conversion script and bundle validated assets to seed Room.
- [x] Add repository contracts and local implementations. Browse the offline catalog by JLPT N5, N4, N3, N2 and N1.
- [x] Add About credits and explain that levels are community approximations.
- [x] Add tests for conversion, Room seeding and level filtering.

## Iteration 2 · Daily kanji, detail screen and glass UI

- [ ] Implement and test deterministic daily selection that uses active levels and skips mastered kanji.
- [ ] Add the daily screen and detail view with meanings, on’yomi, kun’yomi, JLPT level, stroke count and one or two sourced example words with readings and meanings.
- [ ] Bundle a licensed Noto JP font and apply the glass theme to the daily and detail experiences.

## Iteration 3 · Wallpaper and daily work

- [ ] Generate a kanji-and-meaning wallpaper and apply it with `WallpaperManager.FLAG_LOCK`.
- [ ] Schedule daily refresh through WorkManager and handle failures safely.

## Iteration 4 · Widgets and notification fallback

- [ ] Add small, medium and wide Glance widgets with translucent gradient styling. Support home-screen placement and detect compatible lock-screen hosts.
- [ ] Add an optional daily notification fallback.

## Iteration 5 · Review, quizzes and progress

- [ ] Implement and test SM-2-style review scheduling.
- [ ] Add meaning, reading and recognition quizzes and track mastery and per-level progress.

## Iteration 6 · Stroke order and study tools

- [ ] Animate licensed KanjiVG stroke data.
- [ ] Add bookmarks, search and streak counting.

## Iteration 7 · Settings, backup and polish

- [ ] Expose active levels, daily change time, wallpaper style and toggle, notification toggle and light/dark/system theme.
- [ ] Add JSON progress export and import.
- [ ] Review accessibility, including TalkBack, contrast, font scaling and 48 dp targets.

## Iteration 8 · Release preparation

- [ ] Extend automated and device testing and measure startup and rendering performance.
- [ ] Produce the release build and Play Store assets.

## Later extras

- [ ] Radical and mnemonic breakdown, streak widget and review reminders.
- [ ] Share as image, additional wallpaper templates and vocabulary per kanji.
- [ ] Achievements and optional cloud sync.
