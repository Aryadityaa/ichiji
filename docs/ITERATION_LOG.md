# Iteration log

## 2026-12-03 · App icon

**Goal** — Use the developer's original blossom artwork across the Android launcher, splash, reminder, About and Play listing.

**Completed** — Traced a vector foreground, sampled a cream background, and used the bundled Noto Sans JP 漢 outline. Added the themed blossom with a glyph cutout, ten legacy PNGs, a white notification silhouette and a 72 dp About tile with ownership credit. Exported the 512 px Play icon.

**Files touched** — Icon drawables and mipmaps, colour and string resources, platform splash theme, `IchijiScreen.kt`, `DailyNotificationWork.kt`, the supplied artwork, the Play listing PNG, icon captures and the icon documentation.

**Verification** — `assembleDebug`, `assembleRelease`, `test` and `lintDebug` passed with 46 JVM tests and no lint errors. Verified the signed release and its shrunk resources, then installed a locally re-signed copy whose non-signature APK entries matched the signed output byte for byte. Inspected the Motorola Edge 50 Pro (Android 16) [captures](screenshots/icon/README.md). The circle, squircle and rounded-square previews retain the colour artwork and themed cutout.

**Known gaps** — Physical-device checks used API 36. Legacy densities were verified as packaged PNGs. The Motorola dark shade retained low-contrast reminder text after the system theme switch, while the blossom remained visible.

**Next** — Upload the Play listing icon when preparing the store listing.

## 2026-12-03 · UI polish pass 3

**Goal** — Correct the Motorola wallpaper, onboarding and Learn issues and reorganise Profile without changing learning rules or backup contents.

**Completed** — Saved wallpaper application identity and time in preferences. Made the apply state selection-aware and moved all style selection to a phone pager and rendered thumbnail strip. Redrew Minimal and added seven original Canvas styles. Split Profile into dedicated preferences, study, data and app destinations. Constrained onboarding and kept the keyboard inset local to setup. Centralised the navigation and bottom-bar motion in a Navigation Compose host.

**Root causes** — The wallpaper button used the last success message as its state, independent of the selected style, current kanji and effective date. Onboarding showed footer actions for the pager's nearest page during an unfinished swipe, and translated illustration layers could spill across an unclipped page. The outer insets also consumed the setup keyboard inset. Learn changed the scaffold chrome during route changes while moving transparent destinations, with nested entrance effects on some pushed screens.

**Files touched** — `AppSettings.kt`, `DailyKanji.kt`, `WallpaperUpdate.kt`, `data/wallpaper/`, `DailyKanjiViewModel.kt`, `HomeScreen.kt`, `IchijiScreen.kt`, `CatalogScreen.kt`, `StudyScreens.kt`, `Motion.kt`, `DailyPages.kt`, `Dashboard.kt`, `WallpaperPage.kt`, `WritingPage.kt`, `ui/settings/`, `Theme.kt`, `strings.xml`, `pass3_strings.xml`, `app/build.gradle.kts` and `gradle/libs.versions.toml`. Added `NavigationMotionTest`, `WallpaperButtonStateTest`, `WallpaperSelectionTest`, `WallpaperStyleRenderTest` and `OnboardingSwipeTest`. Updated Profile, catalog, release-flow and application-ID tests, the seven pass 3 docs and the [Motorola captures](screenshots/pass3).

**Verification** — `assembleDebug`, `assembleRelease`, `test` and `lintDebug` passed. The signed R8 APK verified and both standard APKs retain `com.kirito.ichiji`. All 46 JVM tests and all 35 connected tests passed on the Motorola Edge 50 Pro (Android 16). The connected tests used an isolated installation. Lint reported zero errors and 46 warnings. Eleven styles passed the real Canvas luminance and determinism check. The signed phone build also rendered all eleven full-size previews and restored all four legacy style selections after process restarts. An edge swipe returned to Home from kanji details. The 5× route inspection finished with the animator scale restored to 1.0. The [testing guide](TESTING.md#ui-polish-pass-3) records their measured times.

**Known gaps** — Actual Motorola lock-screen crop, live rollover and TalkBack speech need a phone smoke test. The Canvas checks run as Android instrumentation. The interactive profile sheets use Material 3's built-in drag motion. The supplied screenshots show the layout faults. The captured carousel and rearranged Profile reflect the requested changes.

**Next** — Apply two real lock-screen designs, check the Motorola clock and crop, then repeat the live rollover and TalkBack checks in [TESTING.md](TESTING.md#ui-polish-pass-3).

## 2026-12-03 · UI polish pass 2

**Goal** — Bring the Home, Profile, Writing and Onboarding screens into the same pastel design, and apply the layout and motion conventions to the surrounding routes.

**Completed** — Replaced the shared three-line Settings icon with row-specific Material Symbols. Made the writing target an optional 12% guide, replaced solid crosshairs with dashes, smoothed user ink and added a session summary. Rebuilt the Home stack around a full-width kanji hero and seven recorded study days. Grouped Profile, moved Browse to Learn, improved onboarding space and added Compose navigation and press motion.

**Files touched** — Compose screen host, Dashboard, writing and onboarding, detail and study UI, shared controls, theme, motion and Settings, along with the manifest, strings, vector drawable resources, attribution, UI tests and design documents.

**Verification** — Debug and signed R8 release builds, 43 JVM tests, lint, and 29 isolated functional connected tests passed. The regular package ID test passed separately. Captured and compared light and dark screens on the Motorola. See the [device checks](TESTING.md#ui-polish-pass-2-checks) and [comparison captures](screenshots/pass2/README.md).

**Known gaps and next steps** — Complete the manual TalkBack, haptic and canceled back-edge walkthrough. The writing queue still uses the existing selection, so an eligible set smaller than eight retains its true denominator. The warmed signed release measured 6.98% Home-scroll jank and 1.57% tab-switch jank. Home still exceeds the target. See the captures for the differences from the mockup.

## 2026-12-03 · UI polish pass

**Goal** — Fix text clipping and match the structure and visual hierarchy of the reference while preserving the existing app flows.

**Completed** — Set explicit Nunito weights, provide room for descenders and let tab labels wrap in a content-height navigation bar. Rebuilt onboarding as a four-page pager with a pinned footer. Reworked Home’s hierarchy and real catalog progress, grouped Settings around existing preferences, and added layered dark surfaces. Shared controls provide semantic feedback, motion, and light haptics. Review now animates the reveal, advance, and session summary. Kept data, schema, backup, wallpaper and widget behavior within their existing implementations.

**Files touched** — Compose theme and type, shared cards and motion, route scaffold and tab bar, onboarding and dashboard, catalog and study views, Settings and notification controls, string resources, Android typography and navigation tests, the reduced-motion unit test, and the design and testing documents.

**Verification** — Debug and signed release builds, 42 JVM tests, and lint passed. Lint reported zero errors and 26 warnings. Gradle ran 26 functional tests on the Motorola Edge 50 Pro (Android 16) using an isolated application ID. APK manifest inspection checked the regular application ID. Signature verification passed, R8 produced a mapping, and an isolated signed and minified copy opened Home and a bundled kanji detail. Captured 28 [before and after PNGs](screenshots/ui-polish/README.md) and recorded the [scroll samples](TESTING.md#ui-polish-device-results).

**Known gaps** — Settings had higher p95 frame time after the polish in the initial sample and warmed repetitions. The detail transition uses a scale and fade on the arriving route. The sticky Settings header does not collapse on scroll. Manual TalkBack and landscape walkthroughs remain open. The app uses real catalog glyphs, local profile data and real study history, so those values and visuals differ from the reference.

**Next** — Repeat the phone checks at large font sizes with real study history, especially TalkBack navigation and landscape.

## 2026-12-03 · Iteration 9

**Goal** — Replace the in-app glass style with the attached pastel design and add the onboarding, writing and progress flows.

**Completed** — Built the shared Material 3 theme and five saveable tabs. Added setup and a local profile, a dashboard with real catalog and study data, redesigned details, a shared wallpaper preview and four code-generated scenes, Learn shortcuts and a mixed quiz, freehand writing with undo and stroke-order overlay, and period charts with a consistency ring. Kept the existing study, catalog, backup and widget routes reachable. Room v3 adds a history table with no backfill. Wallpaper, widget and reminder scheduling continue through the existing coordinators.

**Files touched** — Compose navigation and screens, theme and type, vector scenery, DataStore and Room history, quiz and writing domain code, widget and notification palette resources, string resources, the Nunito font and OFL notice, the exported Room 3 schema, JVM and Android tests, and iteration documentation.

**Verification** — `assembleDebug`, `test`, `lintDebug`, and `assembleDebugAndroidTest` passed. All 41 JVM tests passed. Lint reported zero errors and 19 warnings. Seed verification confirmed all 2,211 kanji. The debug APK was 20,794,174 bytes, down 339,601 bytes from the Iteration 8 debug build. Nunito accounts for 276,932 uncompressed font bytes. No Android device was connected for instrumentation.

**Device follow-up** — The first connected run on the Motorola Edge 50 Pro exposed a missing bottom navigation bar. The Compose host now attaches the bar on the five tab roots, and the catalog tests target the redesigned controls. All 25 functional instrumentation tests passed through both AndroidJUnitRunner and Gradle's `connectedDebugAndroidTest` on Android 16. The test copy used a temporary application ID to preserve the installed app and its data. The fixed-ID assertion was checked on the regular APK manifest.

**Known gaps** — TalkBack and actual lock-screen cropping still need hands-on verification. The bundled catalog supplies kana but no romaji, school grade or Jōyō classification fields. Detail shows bundled kana and omits the type tile. Yesterday’s pick uses the effective previous date and the current eligible pool. The existing progress JSON excludes profile preferences, writing dates and chart history.

**Next** — Run the [phone smoke test](TESTING.md#iteration-9-phone-smoke-test) and repeat the Iteration 8 release checks with the v2→v3 upgrade, new routes, off-main rendering, font and illustrations. Refresh signed-artifact sizes and profile measurements when building a new release.


## 2026-12-03 · Iteration 8

**Goal** — Verify Ichiji's main flows, improve measured performance, and make a signed offline release.

**Completed** — Audited daily selection, review, streak, backup, and scheduling coverage. Added an end-to-end study and Settings restore flow, a main-thread disk check, catalog timing, and viewport checks. Fixed overflowing review counts on extreme backup records. Removed per-row backdrop blur from scrolling catalog lists, bounded widget and reminder retries, and canceled pending widget refreshes when the last widget is deleted.

**Release and privacy** — Enabled R8 and resource shrinking, preserved the persisted worker names and constructors, and signed the APK and AAB with a local key outside the repository. Removed inherited network-state and foreground-service permissions, disabled Android automatic backup, and excluded app data from transfer. Added OEM battery guidance. Verified About's dictionary, JLPT mapping, KanjiVG, and font credits and licence notices. Application ID and Room schema v2 stay the same.

**Files touched** — Release Gradle configuration, keep rules, ignore rules, manifest and backup policy XML, review and progress backup logic, daily and Glance scheduling, Home and catalog UI, test sources, and the release, privacy, testing and iteration docs.

**Verification** — Debug and signed release builds, 38 JVM tests, lint with zero errors and 19 warnings, 24 connected tests on the Motorola Edge 50 Pro (Android 16), and four seed-converter tests. APK and AAB signatures verified, and bundletool validated the AAB. Packaged seed assets match the checked-in files. The signed APK is 7,228,905 bytes and the AAB is 9,938,945 bytes. The offline signed build opened Home and the N1 catalog, rendered a launcher widget and opened its details with stroke playback. JobScheduler ran the widget and reminder workers on demand. Removing the last widget canceled Ichiji's widget rollover. The wallpaper job registered while enabled. No Ichiji exact alarm was registered.

**Performance** — Initial cold launch reached first display in 1,057 ms and Home fully drawn in 1,898 ms. Median seeded process-cold time was 1,047 ms to first display and 1,115 ms fully drawn. N1 scroll p95 went from 42 ms to 14 ms and jank fell from 35.06% to 3.22%. The full catalog DAO query measured 43.3 ms median. See the [full measurements](TESTING.md#performance-on-motorola-edge-50-pro-android-16).

**Compatibility** — The signed APK loaded the seeded Home card and About credits on a compact API 26 emulator and an expanded API 37 emulator. Manual lock-screen wallpaper application and forced wallpaper and reminder worker execution succeeded on API 26. On the Android 16 phone, the signed Settings screen exposed its backup actions and native time-picker actions in landscape at 200% text size. Removed the two temporary AVDs at the user's request.

**Known gaps** — Live scheduled wallpaper and reminder delivery, lock-screen widget placement, reboot and idle delivery, and TalkBack speech still need hands-on checks. Android can defer WorkManager jobs.

**Next** — Run the remaining [phone smoke steps](TESTING.md#iteration-8-release-checks) before distribution. Play Store listing assets are tracked separately.

## 2026-12-02 · Iteration 7

**Goal** — Add persistent Settings and an offline progress backup while keeping the daily lock-screen wallpaper prominent on Home.

**Completed** — Moved active levels and notifications to Settings. Added the daily kanji change time, wallpaper style, app theme and graded-study limits. Home, widgets, wallpaper and notifications share the effective kanji date. Graded study follows the local calendar date. Progress export captures review state, mastery and study-day counters. Import validates the file and replaces progress in a single Room transaction after confirmation.

**Files touched** — Added `AppSettings.kt`, `ProgressBackup.kt` and the Settings screen, ViewModel and notification controls. Updated `MainActivity.kt`, `LearningStore.kt`, `LocalCalendar.kt`, daily surface scheduling, wallpaper work and rendering, Home navigation and controls, shared level chips, the Glance widget and string resources. Added `ProgressBackupTest.kt` and `SettingsScreenTest.kt` and extended the daily scheduling, widget, browsing and wallpaper tests. Updated the architecture, changelog, decisions, roadmap and testing guide.

**Verification** — `assembleDebug`, `test`, `lintDebug` and `connectedDebugAndroidTest` passed with JDK 25. All 37 JVM tests and 20 connected tests passed on the Motorola Edge 50 Pro running Android 16. The connected suite covered file round trips, invalid and unsupported backups, rollback, Settings semantics, 48 dp targets and 200% font scaling in both themes. Lint reported zero errors and 19 existing warnings. The seed check verified all 2,211 kanji. Room schema v2 and its existing migration test were preserved.

**Known gaps** — WorkManager may defer automatic updates. Actual TalkBack speech, native time-picker layout at maximum font scaling, lock-screen cropping and delivery across a live rollover still need hands-on checks.

**Next** — Run the [Iteration 7 phone smoke test](TESTING.md#iteration-7-checks).

## 2026-12-02 · Iteration 6 Home layout

**Goal** — Make daily lock-screen wallpaper the first feature after Today’s Kanji.

**Completed** — Moved the daily update switch and manual apply button above the study and catalog controls.

**Files touched** — `HomeScreen.kt`, the changelog, roadmap, testing guide and iteration log.

**Verification** — `assembleDebug`, `test`, `lintDebug` and `connectedDebugAndroidTest` passed. All 35 JVM tests and 15 connected tests passed. Lint reported zero errors and 19 existing warnings.

**Known gaps** — Manual display and lock-screen checks remain in the [phone smoke test](TESTING.md#iteration-3-checks).

**Next** — Open Home on a phone and verify the wallpaper card immediately follows Today’s Kanji.

## 2026-12-02 · Iteration 6

**Goal** — Add stroke-order playback, bookmarks, full-catalog search and local study streaks.

**Completed** — Kanji details now play and replay the bundled KanjiVG paths in order and save bookmarks in Preferences DataStore. Home links to Search and Bookmarks, both of which use the existing kanji details. Progress shows current and longest streaks from recorded graded-study dates. One local date contributes one day, while practice quizzes leave the history unchanged. Room remains at schema v2.

**Files touched** — Catalog and learning data queries, bookmark preferences, the search and streak domain code, Home and detail navigation, stroke playback, the Progress screen, string resources, JVM and connected tests, and the iteration docs.

**Verification** — `assembleDebug`, `test`, `lintDebug` and `connectedDebugAndroidTest` passed with JDK 25. All 35 JVM tests passed. All 15 connected tests passed on a Motorola Edge 50 Pro running Android 16, including the existing migration test. Lint reported zero errors and 19 existing warnings. The seed verification passed for all 2,211 kanji.

**Known gaps** — Full manual verification of stroke direction and rendering, TalkBack, larger text, both system themes and live local rollover remains pending.

**Next** — Run the [Iteration 6 phone smoke test](TESTING.md#iteration-6-checks).

## 2026-12-02 · Iteration 5 quiz fix

**Goal** — Make quizzes available across all levels and explain why a graded quiz cannot start.

**Completed** — Reproduced two quiz filtering failures in JVM tests. The quiz inherited Review’s active-level filter and applied the daily quota before filtering out cards without usable questions. The previous empty screen also covered exhausted quotas. All five levels are selectable now. When the quota is exhausted, the quiz explains the local midnight reset and offers practice that writes no ratings or daily usage. Empty levels and levels waiting for their next review have separate messages.

**Files touched** — Quiz preparation and shared card selection in the domain, study ViewModel and quiz screen, string resources, quiz regression tests, and iteration docs.

**Verification** — `assembleDebug`, `test` and `lintDebug` passed. All 29 JVM tests passed. Lint reported zero errors and 19 existing warnings.

**Known gaps** — The new quiz messages and practice flow still need the manual phone check.

**Next** — Run the [quiz availability smoke test](TESTING.md#quiz-availability).

## 2026-12-02 · Iteration 5

**Goal** — Let learners review kanji with spaced repetition, take quizzes and track mastery across all JLPT levels.

**Completed** — Added Room learning and daily usage tables, a v1 to v2 migration and the exported v2 schema. Review shows the glyph before revealing meanings and readings, then records one of four ratings. Three same-level multiple-choice quiz modes use the same scheduler. Home shows reviews due and Progress shows new, learning and mastered counts for N5 through N1. Manual mastery removes the kanji from the shared daily pool and schedules a widget refresh.

**Files touched** — Room database, schema and repository, the study store and domain scheduler, quiz generation, Home and detail routing, study screens and string resources, JVM and connected tests, and the iteration docs.

**Verification** — `assembleDebug`, `test`, `lintDebug` and `connectedDebugAndroidTest` passed. All 24 JVM tests and 12 connected tests passed on a Motorola Edge 50 Pro running Android 16, including an upgrade built from the exported v1 schema. The v2 schema preserves both original catalog table definitions. Lint reported zero errors and 19 existing warnings.

**Known gaps** — Review and quizzes share defaults of 10 new cards and 50 reviews per local day. Editing the limits in Settings is planned for Iteration 7. An in-progress session resets if Android kills the app process. Saved ratings persist. A lock-screen image already applied changes on the next scheduled or manual application. Live widget placement and refresh, manual wallpaper application, TalkBack and large-text checks remain part of the phone smoke test.

**Next** — Run the [phone smoke test](TESTING.md#iteration-5-checks), then implement stroke-order animation, bookmarks, search and streaks in Iteration 6.

## 2026-12-02 · Iteration 4

**Goal** — Show the shared daily kanji in three widget sizes and an opt-in notification.

**Completed** — Added resizable Glance widgets with translucent light and dark backgrounds, readable labels and a link to the displayed kanji’s details. Home guides users through placement and confirms a keyguard widget when Android reports one. WorkManager refreshes widgets at local rollover and after active-level, clock or app changes. A separate daily worker respects the chosen local reminder time and Android notification permissions. Notifications start off with an editable 8:00 AM default.

**Files touched** — `ui/widget/`, `data/reminders/`, `domain/DailySurfaceSchedule.kt`, the Home controls and ViewModel, the activity and screen host, manifest and widget resources, JVM and connected tests, and the iteration docs.

**Verification** — `assembleDebug`, `test`, `lintDebug` and `connectedDebugAndroidTest` passed with JDK 25. All 18 JVM tests and 10 connected tests passed on a Motorola Edge 50 Pro running Android 16. Lint reported zero errors and 19 existing warnings. Android registered all three widget providers on the phone.

**Known gaps** — Motorola lock-screen picker availability remains unverified. Real launcher placement, TalkBack, overnight refresh, reboot, upgrade and notification delivery still need the phone smoke tests. Android can defer WorkManager execution. The applied wallpaper follows its existing manual and daily update triggers.

**Next** — Run the [phone smoke tests](TESTING.md#iteration-4-checks), then implement spaced repetition, quizzes and progress in Iteration 5.

## 2026-12-02 · Iteration 3

**Goal** — Generate and apply an offline wallpaper from Home’s daily kanji and provide opt-in daily lock-screen refresh.

**Completed** — Added Home controls and shared meaning cleanup. The renderer draws the daily glyph and cleaned meanings with the bundled Noto Sans JP. The worker reads the live local date and active levels on every attempt, uses the lock-screen flag, skips a repeated automatic write for the same date and glyph, and realigns its unique request to local midnight. Transient failures get bounded retries and Home shows wallpaper and scheduling errors.

**Files touched** — `data/wallpaper/`, `domain/DisplayMeanings.kt`, `domain/WallpaperUpdate.kt`, `data/DailyKanjiModule.kt`, `ui/components/KanjiContent.kt`, `ui/home/HomeScreen.kt`, `ui/home/DailyKanjiViewModel.kt`, the manifest and string resources, `WallpaperUpdateTest.kt`, `WallpaperTest.kt`, and the iteration docs.

**Verification** — `assembleDebug`, `test`, `lintDebug` and `connectedDebugAndroidTest` passed with JDK 25. Twelve JVM tests and seven connected tests passed on a Motorola Edge 50 Pro running Android 16. Lint reported zero errors and 19 existing warnings.

**Known gaps** — The connected tests render the wallpaper and check scheduling while preserving the phone’s wallpaper. Manual lock-screen placement, launcher isolation, OEM cropping, restricted-device behavior and live overnight refresh remain to be checked. Android can defer the scheduled start.

**Next** — Run the phone smoke checks in [TESTING.md](TESTING.md) and continue with Iteration 4 widgets and notification fallback.

## 2026-12-02 · Iteration 2

**Goal** — Show a deterministic daily kanji, open kanji details from Home and Browse, and use the glass theme throughout the app.

**Completed** — Added the daily use case and local date observation, persisted active levels in Preferences DataStore and defaulted to N5. Home and Browse open the same detail view. Meanings omit numbered radical annotations at display time. Bundled licensed Noto Sans JP and added backdrop blur on Android 12+ with a translucent gradient on earlier versions.

**Files touched** — Daily selection and repository contracts under `domain/`, DataStore and Room queries under `data/`, the launcher and screens under `ui/home/`, shared cards and typography under `ui/components/` and `ui/theme/`, string resources, font and license, JVM and connected tests, and project documentation.

**Verification** — `assembleDebug`, `test`, `lintDebug` and `connectedDebugAndroidTest` passed with JDK 25. Seven JVM tests and five instrumentation tests passed, including level persistence and both detail routes on a Motorola Edge 50 Pro running Android 16. Lint reported zero errors and 19 existing warnings. The bundled catalog passed the seed verification, and Noto Sans JP covers all 2,211 catalog glyphs.

**Known gaps** — The catalog has no example vocabulary. Mastery filtering is tracked in Iteration 5. Full manual checks for TalkBack, large text, both system themes, the pre-Android 12 gradient and live midnight rollover remain open.

**Next** — Generate a daily lock-screen wallpaper from the shared daily selection and schedule updates with WorkManager in Iteration 3.

## 2026-12-02 · Iteration 1

**Goal** — Bundle licensed kanji data, seed Room and browse the five JLPT levels offline.

**Completed** — Pinned KANJIDIC2, the OpenJLPT archive of Jonathan Waller’s level lists, and KanjiVG. Added the deterministic converter and bundled the catalog and ordered stroke paths for 2,211 kanji. Room seeds both assets on first open. Hilt wires the repository into the launcher’s level browser. About credits cover the sources, licenses and approximate nature of the levels.

**Files touched** — `data/sources/`, `tools/`, `app/src/main/assets/kanji/`, the Room schema and app Gradle configuration, the launcher and catalog code under `app/src/main/`, instrumentation tests, and the project docs.

**Verification** — `assembleDebug`, `test` and `lintDebug` passed with JDK 25. Lint reported 19 warnings and zero errors. Four Python tests passed and both assets regenerated byte for byte. The archived dictionary projection matched the pinned EDRDG gzip. Three instrumentation tests passed on a Motorola Edge 50 Pro running Android 16, including fresh Room seeding, reopen, five-level filtering and About. The debug APK contains both seed assets and the bundled notices.

**Known gaps** — Manual testing with TalkBack, larger text and both system themes remains open.

**Next** — Iteration 2 covers deterministic daily selection, a detail screen, licensed example vocabulary and bundled typography.

## 2026-12-02 · Iteration 0

**Goal** — Establish a buildable Ichiji foundation in the existing Android Studio project.

**Completed** — Added catalog-managed dependencies, Hilt entry points and the application manifest wiring. Set up the three app packages, introduced the Ichiji Material 3 palettes and reusable glass card, and replaced the starter greeting with the sample Home screen. Created the project documentation and roadmap.

**Files touched** — Root and app Gradle build scripts, `gradle/libs.versions.toml`, the app manifest, shared strings, Kotlin sources under `com.kirito.ichiji`, package declarations and the eight files in `docs/`.

**Verification** — `assembleDebug`, `test` and `lintDebug` passed using the Windows Gradle wrapper and JDK 25. The existing JVM test passed. Lint reported 19 warnings about tool and dependency versions, a redundant label and unused resources.

**Known gaps** — Device smoke tests remain pending. The Home screen uses a single sample glyph and Android's Japanese font fallback. The kanji catalog, bundled font and feature-specific logic are scheduled in [TASKS.md](TASKS.md).

**Next** — Build the reproducible data pipeline, seed Room and implement offline browsing by JLPT level.
