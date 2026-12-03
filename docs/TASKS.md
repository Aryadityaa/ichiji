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

- [x] Implement and test deterministic daily selection with active levels persisted in DataStore.
- [x] Add Home and detail screens with meanings, on’yomi, kun’yomi, JLPT level and stroke count. Route to detail from Home and Browse.
- [x] Filter radical annotations in the UI and apply the glass theme and bundled Noto Sans JP throughout the app.

## Iteration 3 · Wallpaper and daily work

- [x] Generate a kanji-and-meaning wallpaper offline and apply it manually with `WallpaperManager.FLAG_LOCK`.
- [x] Add an opt-in switch, daily WorkManager refresh and bounded retries with failure feedback.
- [x] Cover rollover and retry decisions, unique opt-in scheduling and offline bitmap rendering with tests.
- [ ] Manually verify lock-screen placement, overnight refresh and OEM cropping on representative devices.

## Iteration 4 · Widgets and notification fallback

- [x] Add small, medium and wide Glance widgets with translucent gradient styling, shared kanji selection and detail navigation.
- [x] Support eligible lock-screen hosts and guide users based on the device's reported host category and Android version.
- [x] Add an opt-in daily notification with a time picker, permission handling and shared detail navigation.
- [x] Cover rollover and reminder scheduling with JVM tests and verify the widget content with connected tests.
- [ ] Manually verify launcher and lock-screen placement, live refresh, and reminder delivery on representative devices.

## Iteration 5 · Review, quizzes and progress

- [x] Add and verify a Room migration for learning state and daily study limits.
- [x] Implement and test SM-2-style review scheduling, reveal and rating controls, and a session summary.
- [x] Add meaning, reading and recognition quizzes and track mastery and per-level progress.
- [x] Use recorded mastery to exclude mastered kanji from daily picks and new-card queues.
- [x] Let quizzes use every level and distinguish a reached quota from an empty pool. Offer practice without scheduling or quota writes.
- [ ] Run the Iteration 5 phone smoke test, including a live widget refresh and reapplying the wallpaper after mastery.

## Iteration 6 · Stroke order and study tools

- [x] Animate licensed KanjiVG stroke data with accessible play and replay controls.
- [x] Persist bookmarks and browse saved kanji.
- [x] Search the offline N5–N1 catalog by kanji, meaning or Japanese reading.
- [x] Show current and longest graded-study streaks and test gaps, rollover and practice behavior.
- [x] Place the daily lock-screen wallpaper controls directly below Today’s Kanji on Home.
- [ ] Run the full Iteration 6 phone smoke test, including TalkBack and visual playback checks.

## Iteration 7 · Settings, backup and polish

- [x] Consolidate active-level and notification controls into Settings. Add daily change time, wallpaper style, light/dark/system theme and daily study limit controls. Keep the daily wallpaper switch and manual apply button directly below Today’s Kanji on Home.
- [x] Add JSON progress export and import.
- [x] Review accessibility, including TalkBack, contrast, font scaling and 48 dp targets.

- [ ] Verify TalkBack speech, live scheduled updates and lock-screen rendering on the phone.

## Iteration 8 · Release preparation

- [x] Extend automated testing and measure startup, catalog queries, and list rendering on a physical device.
- [x] Build and verify the locally signed APK and AAB.
- [x] Audit offline operation, release permissions, daily jobs, and About credits.
- [x] Smoke-test the signed APK on API 26 and 37 and run the connected suite on API 36.
- [ ] Verify live idle, reboot, notification delivery, and lock-screen wallpaper updates on the phone.
- [ ] Prepare Play Store listing assets for publication.

## Iteration 9 · UI redesign

- [x] Add the pastel design system, five tabs, Profile and first-launch setup.
- [x] Redesign Home, kanji detail, Learn, Wallpaper and Progress and preserve access to existing tools.
- [x] Add writing practice, mixed quizzes and chart history with a Room migration and exported schema.
- [x] Add JVM and Android test coverage for the new routes, preview, settings and migration.
- [x] Run the Iteration 9 functional instrumentation suite on the Motorola Edge 50 Pro.
- [ ] Complete the remaining hands-on phone smoke checks.

## UI polish pass

- [x] Explicit variable-font weights, scalable text and flexible tab height.
- [x] Swipable onboarding, roomier Home and structured Settings.
- [x] Shared controls, reduced-motion handling and Android layout tests.
- [x] Capture the 28 device screenshots, measure scrolling, and smoke-test the signed and minified release.
- [ ] Follow up on Settings scroll tail frame time, full landscape and manual TalkBack checks.

## Later extras

- [ ] Select and attribute an example vocabulary source, then show up to two sourced examples on kanji details.
- [ ] Radical and mnemonic breakdown, streak widget and review reminders.
- [ ] Share as image, additional wallpaper templates and vocabulary per kanji.
- [ ] Achievements and optional cloud sync.

## UI polish pass 2

- [x] Implement the Home, Profile, Writing, Onboarding and shared UI polish.
- [x] Add UI regression coverage for layout order, icon assignment, text scaling and reduced motion.
- [x] Verify the back-edge gesture returns Detail to Home.
- [ ] Finish the manual TalkBack, haptics, and canceled predictive-back walkthrough.
- [x] Capture light and dark device comparisons and measure Home scroll and tab-switch jank.
- [x] Verify the signed release tab-switch sample is below 5% jank.
- [ ] Bring Home scroll below 5% janky frames in a repeatable phone run.

## UI polish pass 3

- [x] Derive wallpaper status from the applied selection and keep style selection in the Wallpaper tab.
- [x] Render and benchmark eleven deterministic wallpaper styles.
- [x] Synchronize wallpaper carousel and rendered thumbnails.
- [x] Fix onboarding page measurement and swipe motion.
- [x] Split Profile settings into dedicated sheets and screens.
- [x] Consolidate navigation motion and verify on the Motorola.
- [x] Run debug and signed release builds, JVM tests, lint and the connected suite.
- [ ] Check the actual lock-screen crop, live overnight updates and TalkBack speech on the phone.

## App icon

- [x] Add adaptive, themed and legacy launcher assets, splash artwork, notification silhouette and ownership credit.
- [x] Export the Play Store icon and check circle, squircle and rounded-square masks.
- [x] Capture and inspect the icon surfaces on the Motorola and confirm the signed R8 release resources.
