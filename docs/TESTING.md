# Testing

Install the Android SDK for API 37 and configure the SDK location through Android Studio or `ANDROID_HOME`. Use JDK 25, as pinned by the existing Gradle daemon configuration. Android Studio's bundled JBR can be used when it matches that version.

## Gradle checks

| Check | Unix shell | Windows PowerShell |
| --- | --- | --- |
| Debug build | `./gradlew assembleDebug` | `.\gradlew.bat assembleDebug` |
| JVM tests | `./gradlew test` | `.\gradlew.bat test` |
| Android lint | `./gradlew lintDebug` | `.\gradlew.bat lintDebug` |
| Connected instrumentation | `./gradlew connectedDebugAndroidTest` | `.\gradlew.bat connectedDebugAndroidTest` |

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. To run the app, open the existing project in Android Studio, select the app run configuration and target a device or emulator running API 26 or newer.

## UI polish phone checks

1. Open a fresh test install. Swipe both ways through the four onboarding pages, check the moving illustration and dots, then verify Skip and complete setup in separate runs. The buttons should stay accessible in landscape and at the largest font size.
2. On Home, check descenders in the search row, card and tab labels. Scroll to Review and Browse. Open Today’s Kanji, check the stroke animation, then go back. Use See all to open Progress and compare the count and percentage with Home.
3. Open Learn. Enter a review with cards due, reveal the answer, rate it and finish the session. Verify the reveal, next card and completion feedback. Open Writing and Quiz from Learn.
4. On Progress, switch Week, Month and Year. With study history present, watch the bars and consistency ring. Check Profile links to the existing app options.
5. In Settings, switch System, Light and Dark, swipe the wallpaper style previews, and open each time picker and the study limits sheet. Check the system wallpaper through the unchanged Wallpaper flow and use a test backup file when exercising restore.
6. Repeat key routes at 100%, 150% and 200% font scale, in light and dark and in landscape. Turn on TalkBack and check tab names, selection, row labels and reading order. Enable Android’s Remove animations, revisit Home, and switch tabs. With system haptics off, verify tab changes, ratings and toggles are quiet.

## UI polish device results

- Ran 26 functional instrumentation tests through Gradle on a Motorola Edge 50 Pro, Android 16, with a temporary debug application ID. Verified the regular ID in the APK manifest. The fixed package ID assertion was excluded from the isolated run. The layout test exercised a 320 × 480 dp container in both themes at 100%, 150% and 200%, checking the visible text widths, line bottoms and node height for the card and all five tab labels.
- The normal signed APK verified with APK Signature Scheme v2 and R8 emitted a mapping. A separate signed and shrunk build with a temporary ID launched on that phone and opened Home and a bundled kanji detail. The regular installed app and its data were left in place. Release Home also exposed all five tabs in landscape at 200% system font scale.
- The [28 ADB captures](screenshots/ui-polish/README.md) cover light and dark before and after and list each image’s dimensions and size.

The light-theme debug scroll samples use Android `dumpsys gfxinfo` after three vertical swipe pairs per sample on the same phone. Jank is Android’s reported classification. Home and Progress fit the baseline viewport and rendered zero scroll frames, so only the after values are meaningful for those two screens.

| Screen | Before p50 / p95 | After p50 / p95 | Before / after janky frames |
| --- | --- | --- | --- |
| Home | — | 12 / 23 ms | — / 18 of 284 (6.34%) |
| Progress | — | 11 / 18 ms | — / 13 of 327 (3.98%) |
| Settings | 11 / 24 ms | 14 / 57 ms | 27 of 250 (10.80%) / 51 of 207 (24.64%) |

Across three additional Settings trials after one warm-up swipe pair, the median of the sampled p95 values was 17 ms before and 29 ms after. The median jank rate shifted from 14.29% to 13.36%, with wide variation between runs. These are debug captures of layouts with different scroll lengths. Settings tail frame time remains a regression on this device.

## Device smoke test

- Launch Ichiji offline. On a fresh install, verify Home selects N5 and shows a kanji with meanings, on’yomi, kun’yomi, level and strokes. Close and reopen it on the same date with the same levels and compare the card.
- Open Settings, add N4, then turn off N5. Check that the card shows JLPT N4 and that reopening the app keeps N4 selected. Verify the last selected level stays selected.
- Tap the daily card, compare the detail fields with Home and go back. Open Browse all kanji, switch levels, open 一 in N5 and verify that the meaning is `one` with the numbered radical note omitted. Check that Back returns to Browse.
- Open About and check the JLPT explanation, data credits and font credit.
- Switch system light and dark mode. Verify text readability and scrolling at the largest font size and use TalkBack to check headings, level selection and card actions. Compare the glass treatment on an Android 12+ device and an API 26–30 emulator.
- On an emulator, set the local clock just before midnight and keep Home open. Verify that the next day's pick appears after midnight with the same active levels.

## Iteration 1 data checks

| Check | Command |
| --- | --- |
| Converter reproducibility and validation tests | `python -B -m unittest -v tools.test_build_kanji_seed` |
| Checked-in asset verification | `python tools/build_kanji_seed.py --check` |
| Room seeding, reopening, five-level filtering and launcher UI | `./gradlew connectedDebugAndroidTest` or `.\gradlew.bat connectedDebugAndroidTest` with a connected device or emulator |

## Iteration 2 checks

- JVM tests cover same-date stability, consecutive days, level pools, pool exhaustion, empty pools and the local date of an injected clock.
- Connected tests cover both detail entry points, display-time radical filtering, retaining active levels across Activity recreation, and the Iteration 1 Room and browse behavior.

## Iteration 3 checks

- JVM tests cover 23- and 25-hour calendar days, delayed execution, execution dates across a retry spanning midnight, bounded transient retries, permanent failures and duplicate results.
- Connected tests check that Home opt-in schedules one job for local rollover, repeated enabling preserves that job, the switch persists across Activity recreation and opt-out cancels the job. They also compare rendered bitmaps to check glyph changes and verify that radical notes are omitted.

### Phone smoke test

1. Start Ichiji in airplane mode. Note Home’s kanji and meanings. Verify **Lock screen wallpaper** is the first section below Today’s Kanji and **Update wallpaper daily** starts off on a fresh install.
2. Tap **Apply today’s wallpaper**, lock the phone and wake it. Compare the glyph and meanings with Home, check readability around the clock and notifications, and check that the launcher background stayed the same.
3. Choose different active JLPT levels in Settings, wait for Home to update and apply again. Verify the updated wallpaper matches. On a device that restricts wallpaper changes, verify Home shows the device or policy message.
4. Turn on **Update wallpaper daily** and reopen Ichiji to verify the switch stays on. Leave the app in the background across the configured daily change time and compare the lock screen with the new Home pick after WorkManager runs. Repeat with the phone idle to check that a delayed run uses the current day. On an emulator, change time zones while the feature is enabled and check the wallpaper against Home after the catch-up run.
5. Turn the switch off, verify it stays off after reopening, and leave the phone across another rollover. The wallpaper should stay as it was and the manual button should still work.

## Iteration 4 checks

- JVM tests cover local widget rollovers, time-zone changes, notification slot selection, daylight-saving gaps and overlaps, delayed execution and same-day deduplication.
- Connected tests render Glance RemoteViews at all three sizes and compare the glyph, meaning and JLPT level with the shared daily selection. They also check literal-based detail launching and recreation, and verify that notification opt-in creates one persisted request, editing the time updates that request and opting out cancels it.

### Phone smoke test

1. Touch and hold a blank area on the home screen and choose **Widgets → Ichiji**. Drag **Small**, **Medium** and **Wide** onto the launcher, one at a time. Their default grid targets are 2×2, 3×2 and 4×2. The launcher may adjust the sizes.
2. Compare each widget’s glyph, meaning and JLPT level with Home. Tap each and check the detail screen. Change the active levels in Ichiji, then confirm the widgets catch up. Use **Apply today’s wallpaper** to compare the current wallpaper with the refreshed pick. Repeat in light and dark mode and with TalkBack.
3. On the Motorola Edge 50 Pro, look under **Settings → Home & lock screen → Lock screen → Customize lock screen** for a widget picker. If it offers Ichiji, add one and test tapping it after locking the phone. Availability depends on the installed Motorola build. Use the home screen or notification if the picker is absent.
4. On a fresh install, open **Daily kanji notification** in Settings and check that the toggle starts off. Set the reminder a few minutes ahead, then opt in. On Android 13+, first deny permission and check that Settings reports the block and the app and widgets still work. Use **Open notification settings** to grant access, set another future time if needed, then background the app. Check that one notification shows the current kanji and meaning and opens that kanji when tapped. Turn the toggle off and verify there is no next reminder.
5. Leave the widgets installed across the configured daily change time. Reopen after the background refresh and compare the glyphs. Repeat across a reboot and an APK update with notifications enabled. WorkManager can defer updates while Android restricts background work, so allow time for execution.

## Iteration 5 checks

- JVM tests cover all four ratings, interval growth, mastery, lapses, local date rollover, queue limits, per-level counts and same-level quiz distractors.
- Connected tests create a database from the checked-in v1 Room schema, open it with the production v2 database builder and check the catalog, stroke path and learning state. They also cover repeated or concurrent grading, the new-card cap, the next day’s review usage, persisted progress, mastery filtering and navigation to the study screens.

### Phone smoke test

1. Install the update over Iteration 4 if available and open Ichiji in airplane mode. Verify Browse and the daily card still load. Open **Progress** and check the counts and completion for N5 through N1.
2. Open **Review → Start review**. Check that the kanji appears first. Reveal the answer, check meanings and both reading labels, rate a card, then tap **Finish session** and check the rating counts.
3. Open **Quizzes** and try one answer in each mode, using **Finish session** to save room for the other modes within the shared daily cap. Check the feedback and result summary. After 10 new cards have been graded across review and quizzes, no more new cards should enter a session that day.
4. Note Home’s daily kanji, open its details and choose **I already know this**. Check that Home picks another kanji if one is available, and the original is still visible in Browse. Confirm that the widget catches up and that **Apply today’s wallpaper** uses the replacement. Reopen Ichiji and check that Progress still includes the mastery.
5. On an emulator, rate a new card **Again**, advance to the following local day, and verify that the Home due count increases and the card appears ahead of new material. Try the study screens in system light and dark modes with TalkBack and a larger font size.

### Quiz availability

- The JVM regression tests cover all five levels and three quiz types with no history, a valid question skipped by the old pre-filter cap, separate review and new-card limits, next-day usage, practice ratings, and a fully retired level.
- With only N5 active in Settings, open Quizzes and select N4 through N1. Start each quiz type and check that it shows a question. Force-stop and reopen the app between starts if you want to check all combinations without grading any cards.
- On a fresh profile, complete 10 new cards across Review and Quizzes on the same local day. Start another quiz in a level with new cards and no reviews due. Verify that the screen shows the local midnight reset and **Practice anyway**. Answer in practice, then check that the due count and Progress totals stay the same. Use an emulator to cross midnight and check that a graded quiz can start again.
- On a test profile with a level fully marked as known, select it in Quizzes. Verify the no-eligible-kanji message appears, including when the daily quota is also exhausted.

## Iteration 6 checks

- JVM tests cover literal, meaning and kana matching, distinct study dates, consecutive days, gaps and local midnight.
- Connected tests cover search and detail navigation, play and replay controls, bookmark persistence and removal, and the contribution of graded and practice answers to streaks. The existing v1-to-v2 migration test still covers the current Room schema.

### Phone smoke test

1. Install over Iteration 5 and open Ichiji in airplane mode. Use **Search kanji** to find 丁 by glyph, by `4th calendar sign`, and by `ひのと`. Open the N1 result and go Back to confirm the query is still there. With only N5 active in Settings, confirm you can still find N1 entries.
2. In 丁’s details, tap **Play stroke order** and watch both strokes draw in order. Tap **Replay stroke order** to repeat. Try a more complex kanji and verify playback in both themes, with larger text and with TalkBack.
3. Tap **Add bookmark**, force-stop and reopen Ichiji, then open **Bookmarks** from Home. Open the saved entry, tap **Remove bookmark**, and check that it disappears when you go Back.
4. Open **Progress** and note both streaks. On a fresh test profile, grade two answers on the same local day and confirm the current and longest counts are both one. After reaching the daily quota, answer a **Practice anyway** quiz and confirm the streak values stay the same.
5. On an emulator, advance the device clock to the next local day. Confirm the current streak stays active before grading, and grows by one after a graded answer. Skip the next day, then confirm the current streak is zero and the longest streak is still two. Keep Progress open across rollover to check that it updates in place.

## Iteration 7 checks

### Backup behavior

Settings exports UTF-8 JSON with `version: 1`, a `learning` array and a `studyDays` array. A learning row contains the bundled kanji literal, status, ease, interval, nullable next review day and review count. A study-day row contains its date and the new-card and review counts. Dates use local epoch day numbers. Export captures both tables together. Bookmarks, preferences and bundled data are outside the progress backup.

Import asks for confirmation before opening the file picker, then fully replaces review progress, mastery, daily usage and streak history. A valid empty backup clears those tables. Malformed JSON, duplicate or unknown entries, invalid field values, unsupported versions and files over 8 Mi characters are rejected. On failure, current progress remains intact. The Android document picker can use local storage with the device offline.

### Phone smoke test

1. On Home, verify the daily lock-screen toggle and **Apply today’s wallpaper** follow Today’s Kanji. Open Settings and verify active levels and notification controls are there. Change the active levels and confirm Home updates when you return.
2. With a launcher widget installed, choose an upcoming daily kanji change time and a reminder just after it. Enable daily lock-screen wallpaper. Compare Home and the widget before and after the change. Confirm the applied image and delivered notification show the kanji for their execution time. Tap the notification and widget to verify the detail links. Repeat with a reminder before the change time. Android can defer background work, so allow time for the workers to run.
3. Choose Forest or Ink, manually apply from Home, then lock the device. Check the palette, glyph, meaning, cropping and lock-screen placement. Verify the launcher wallpaper stays as it was.
4. Set one graded-study limit to 0 and verify Review and graded quizzes honor it, then raise the limit and verify it persists after relaunch. On a test device, cross local midnight with a later kanji change time. Verify study quotas reset at midnight and the kanji switches at the configured time.
5. With sample progress and the device offline, export to Downloads, record the level totals and streaks, then grade a card and mark another kanji known. Import the original file, confirm replacement and compare the earlier totals and streaks. Verify cancelling the file picker preserves progress.
6. Try System, Light and Dark. Increase system font size to 200% and scroll to the last Settings action. With TalkBack, check section headings, JLPT chip selection, the notification and wallpaper switches, radio choices, time and limit dialogs, file actions and status announcements. Check that Home’s wallpaper controls remain reachable.

Connected tests cover a file round trip, malformed and unsupported backups, transaction rollback, Settings navigation and persistence, semantics, 48 dp targets, Settings scrolling at 200% font scale, and text contrast against the estimated glass backdrop in each theme. The existing Room v1-to-v2 migration test still runs with the exported schema.

## Iteration 8 release checks

### Automated coverage

| Area | Coverage |
| --- | --- |
| Daily kanji | JVM tests cover stable order, cycle and wraparound, active levels, empty pools, and an injected local clock. Connected tests cover the bundled catalog and daily surface selection. |
| Review and quiz | JVM tests cover all ratings, interval and ease bounds, count saturation, due dates, quotas, and quiz choices. The connected flow grades one review and one quiz through Home and verifies the summaries. |
| Streaks | JVM tests cover distinct dates, gaps, rollover, and future-date exclusion. Connected tests cover graded versus practice answers and UI streak changes across restore. |
| Backup | Android tests cover the platform JSON codec, validation, unknown and duplicate rows, transaction rollback, and maximum review counts. The main flow uses the Settings confirmation, document contract with a supplied local URI, and visible restore result. |
| Scheduling | JVM tests cover time-zone changes, local changes, daylight saving, late reminders, and wallpaper retry and deduplication. Android tests cover opt-in, scheduling, adjustment, cancellation, and the three Glance sizes. |
| Layout and I/O | Settings tests exercise compact portrait, short landscape-shaped, and expanded viewports with 200% font scaling in both themes. The signed phone build also showed the Settings backup actions and native time picker in landscape at 200%. Home's StrictMode test checks for app data and SQLite disk operations on the main thread from API 28. |

Room uses suspend and Flow queries. Catalog seed file reads run in the database creation callback on Room's query executor. Backup file access and wallpaper binding run on the I/O dispatcher. DataStore uses its background scope. Review the StrictMode result alongside those call sites because the Home test does not exercise every screen or platform startup path.

The signed APK loaded Home and About on API 26 at 360 dp wide and API 37 at roughly 1,067 dp wide. Manual lock-screen wallpaper application succeeded on API 26. The complete connected suite ran on the Android 16 phone.

### Performance on Motorola Edge 50 Pro, Android 16

| Check | Result |
| --- | --- |
| Signed release, first install and seed | 1,057 ms first display, 1,898 ms fully drawn |
| Signed release, process-cold with the database seeded | 1,047 ms median first display (682–1,778 ms), 1,115 ms median fully drawn (774–1,951 ms), five launches |
| N1 Browse, 1,232 entries, per-row blur | 35.06% janky frames (216 of 616), 31 ms p50, 42 ms p95 |
| N1 Browse, translucent gradient | 3.22% janky frames (28 of 869), 9 ms p50, 14 ms p95 |
| Room, new database and first full query | 727.5 ms, including both seed assets |
| Room, all 2,211 catalog rows | 43.3 ms median, 125.0 ms p95 |
| Room, all-level daily pool | 61.6 ms median, 157.8 ms p95 |
| Room, N1 Browse | 31.7 ms median, 75.4 ms p95 |
| Room, literal plus stroke lookup | 12.4 ms median, 18.6 ms p95 |

Startup uses `adb shell am start -S -W -n com.kirito.ichiji/.MainActivity` and the corresponding `ActivityTaskManager` fully drawn record. The first run seeds both tables. Later samples force-stop the process and retain the seeded database. Android's installation and compilation state can affect individual runs.

For scroll sampling, open N1, warm the list with a swipe, reset `adb shell dumpsys gfxinfo com.kirito.ichiji reset`, and take ten 350 ms upward swipes with 350 ms between gestures. Read the main `Janky frames` field and frame percentiles from `adb shell dumpsys gfxinfo com.kirito.ichiji`. These are single device runs with the same gesture sequence.

Room numbers come from `CatalogTimingTest` on the debug APK. Each warm query reports 30 samples after three warm-ups. Timing includes coroutine and Room cursor mapping overhead. Read the `IchijiCatalogTiming` entries in the connected test logcat output. Home's StrictMode run found zero app-data or SQLite disk accesses on the main thread.

### Background work

On the signed phone build, the Motorola launcher listed all three Glance receivers. A Small widget rendered the seeded kanji, meaning, and level, opened the corresponding detail, and scheduled widget rollover. Removing the last widget canceled Ichiji's rollover job. A forced JobScheduler run demonstrated worker creation, execution, and rescheduling for widgets and reminders. Wallpaper opt-in registered one deferred job. No Ichiji exact alarm appeared in the alarm service, and widget metadata sets the host update period to zero. The forced reminder ran before eligibility, leaving the visible notification check to the smoke test.

### Phone smoke test

1. Use the APK in [Local release signing](RELEASE.md). If your current Ichiji uses a different signing key, export progress to Downloads before uninstalling it. Install the release with `adb install -r app/build/outputs/apk/release/app-release.apk` or open the APK on your phone and follow Android's installer prompts.
2. Enable airplane mode with Wi-Fi off. Open Home, browse N1, search a kanji, play its strokes, and open About. Confirm that the daily glyph, catalog, and credits appear. Grade one review and one quiz, export to Downloads, make another change, then import the earlier file and confirm Progress returns to the saved values.
3. Add an Ichiji widget to the launcher and tap the card to open the displayed kanji. From Home, apply the daily wallpaper if you want to replace your current lock-screen wallpaper. Enable daily wallpaper and notifications and allow Android to deliver a scheduled update. Compare Home, the wallpaper, widget, and reminder after the scheduled time. Test in idle and after reboot. The phone may defer work. [Android Doze and App Standby](https://developer.android.com/training/monitoring-device-state/doze-standby)
4. Check the layout in portrait and landscape, at 200% text size, and in light and dark mode. Scroll Settings to the backup actions, open the native time picker, and use TalkBack on the daily card and study controls. Test the lock-screen widget picker if your phone offers it.

## Iteration 9 phone smoke test

1. On a fresh install, step through all four onboarding pages. Configure a name, active levels and a reminder. Relaunch and check that onboarding stays dismissed. On another fresh test install, use Skip and verify defaults.
2. On Home, check the greeting, daily glyph, streak, actual catalog total and due count. Tap the daily play action, use Search and Bookmarks, and open Review yesterday.
3. In detail, check meanings, kana, stroke count and level. Toggle the bookmark heart, find mastery in the overflow, and verify stroke playback. Apply the displayed kanji to the lock screen if you want to replace your current wallpaper.
4. Open Wallpaper. Try both arrows and the four style chips, rotate the phone, then apply the selected design and compare it with the lock screen. Check the existing daily toggle and widget guide.
5. Open Learn and try SRS Review, Recall Meaning, Recall Reading and the mixed quiz. Check that a reached quota still offers Practice anyway. Write on the canvas, erase a stroke, undo and clear, and show the animated stroke overlay. Complete the writing session and check the streak without changing review counts.
6. On Progress, switch Week, Month and Year, open the five-level breakdown, and check the seven-day consistency ring. Upgrade a profile with study history and verify the new chart starts empty.
7. On Profile, edit the name, verify initials, change the theme, open the reminder and backup settings, and read the About licenses. Check the five tabs in both themes, at 200% text size, and in landscape with TalkBack.

The JVM tests cover chart boundaries, consistency, profile handling, onboarding visibility and drawing commands. All 25 functional instrumentation tests passed on the Motorola Edge 50 Pro running Android 16, including navigation and recreation, wallpaper preview and selection, Settings at 200%, and the Room 2→3 migration. The connected run used an isolated debug application ID, and the regular APK's application ID was verified from its manifest.

## UI polish pass 2 checks

1. **Onboarding.** On a fresh test install, swipe through all four pages. Check the parallax, moving dots, centred copy, Skip and Finish setup. Rotate the phone and check that input and the bottom actions remain reachable.
2. **Home and Detail.** Check greeting, date, search, seven streak dots and the hero in order. Compare the streak with Progress. Tap the bookmark and find the kanji in Bookmarks. Tap the hero or Details, swipe inward from the system back edge, cancel one swipe and finish the next. Tap play and confirm the bundled order plays. Scroll to Progress, Review yesterday and Review.
3. **Learn and Writing.** Find the Browse card on Learn. Open Writing, draw a curved stroke, erase it, undo and clear. Turn Show guide on and off and play the stroke overlay. Advance to the end of the selected set and check the confirmation and count. In a review, reveal, rate and advance to check the flip, slide and success mark.
4. **Profile and Settings.** Edit the name, compare the three tiles, and scroll through all three groups. Check the distinct icons and trailing values. Check the reminder switch, time picker, theme selection and wallpaper preview chips in Settings. Read the Material Symbols credit in About. On Wallpaper, move between styles and compare the preview with the existing wallpaper controls.
5. **Progress and accessibility.** Switch Week, Month and Year and watch the chart and ring. Repeat the main screens in light and dark at 100%, 150% and 200%, including landscape. With TalkBack on, read the seven streak days and use the nav, bookmark and writing controls. Enable Remove animations and repeat a tab switch and reveal. Turn system vibration for touch off and check tab, rating and eraser actions.

The layout tests check the Home order, distinct symbols under their Profile rows and the tab pill's immediate position when motion is off. The typography test checks representative text layouts at 100%, 150% and 200% in a 320 × 480 dp container in both themes. The JVM test covers animation eligibility when either Android duration scale is zero.

### Build and connected results

- `assembleDebug`, `assembleRelease`, `test` and `lintDebug` passed. The JVM suite has 43 passing tests. Lint reported zero errors and 28 warnings.
- `connectedDebugAndroidTest` passed all 29 functional tests on the Motorola Edge 50 Pro running Android 16. An isolated verification package kept the installed app's study state out of the tests. Both final production APK manifests declare `com.kirito.ichiji`, and the separate application-ID instrumentation test passed on the regular debug package.
- The production release signature verified with APK Signature Scheme v2 and R8 produced its mapping. The isolated signed, shrunk release opened the live kanji detail, rendered the Profile symbols and completed an eight-card writing exercise. An Android back-edge swipe returned Detail to Home on the regular debug build. With Android's animator duration scale at zero and font scale at 200%, all five tabs remained visible in portrait and landscape. Some narrow labels wrap. [200% portrait](screenshots/pass2/light-profile-font-200.png) · [200% landscape](screenshots/pass2/light-profile-landscape-font-200.png)

See the [light and dark comparisons](screenshots/pass2/README.md), the [before frames](screenshots/pass2/before-frames.txt) and [after frames](screenshots/pass2/after-frames.txt).

### Frame samples

`adb shell dumpsys gfxinfo` on the Motorola Edge 50 Pro, Android 16, with the debug app in dark mode at the phone's original 85% font scale. Home uses three swipe pairs, and switching tabs uses three passes through Learn, Progress, Profile and Home. The warmed sample added a warm-up swipe pair and a 250 ms pause between measured swipes.

| Interaction | Installed build | Pass 2 | Pass 2 warmed |
| --- | ---: | ---: | ---: |
| Home scroll | 34 / 305 (11.15%) | 23 / 101 (22.77%) | 37 / 247 (14.98%) |
| Tab switching | 58 / 692 (8.38%) | 27 / 336 (8.04%) | 21 / 337 (6.23%) |

The pass 2 warmed run recorded a 14 ms Home p95 and 24 ms tab p95. The installed build recorded 28 ms and 31 ms respectively. The janky-frame percentage varies with launch state and swipe pacing. The final debug samples exceed the under-5% target. [Warmed sample](screenshots/pass2/after-warm-frames.txt)

The signed, R8-shrunk verification build on an isolated package rendered Home, Profile icons and a kanji detail on the Motorola. Its warmed sample recorded **6.98%** jank scrolling Home (33/473, p95 23 ms) and **1.57%** switching tabs (11/702, p95 18 ms). The release tab sample meets the target. Home still misses it. [Release frame sample](screenshots/pass2/release-frames.txt)

## UI polish pass 3

1. **Wallpaper state.** Select Ink and apply it. Confirm Applied ✓ is disabled and the card names Ink and the application time. Select Paper. Confirm Apply wallpaper is enabled and the card still names Ink. Switch back and relaunch. Check that a new daily kanji or date enables Apply again. With an active daily wallpaper job, leave a different style selected and check the applied style after the next update.
2. **Wallpaper rendering and carousel.** Use arrows, swipe the phones and tap a thumbnail. Check that the selected card centres and the main preview agrees with it. Inspect the eleven styles and check the clock, glyph and meanings on an actual lock screen after applying. Compare the OEM crop with the preview and check that the launcher wallpaper stays as it was.
3. **Onboarding.** Swipe forward and back through a fresh installation. Settle on each page, then check Name, all five JLPT chips and the reminder switch. Repeat in landscape and at 200% font scale with the keyboard visible.
4. **Profile.** Open each row. Check the reminder switch, native time picker and permission status. Change theme and confirm it persists after relaunch. In Study settings, try both steppers, direct numeric entry, level selection and the existing daily change time. Export and restore a test backup, then confirm the export timestamp. Open Bookmarks, the widget guide and About.
5. **Navigation.** From Learn, open Browse, Review, Write and each quiz. Push and pop from Home and Learn, try both completed and cancelled predictive back gestures, and check that only immersive flows hide the tab bar. Repeat with Android’s Remove animations setting enabled.

The Motorola Edge 50 Pro captures are saved under [screenshots/pass3](screenshots/pass3). Portrait captures are 1220 × 2712 px. Landscape setup captures at 200% are 2712 × 1220 px. The on-device render test uses a 120 × 267 bitmap for the clock-band and determinism assertions, then times five 1080 × 2400 renders per style. Timings include bitmap allocation and drawing. Android graphics run in instrumentation.

| Style | Median ms | Clock-band luminance |
| --- | ---: | ---: |
| Minimal | 90.3 | 0.240 |
| Sunset | 50.4 | 0.184 |
| Ink | 45.1 | 0.138 |
| Paper | 47.7 | 0.220 |
| Sakura Night | 65.0 | 0.153 |
| Aurora | 93.6 | 0.165 |
| Moonrise | 70.6 | 0.170 |
| Torii Dawn | 28.1 | 0.207 |
| Zen Garden | 39.4 | 0.223 |
| Seigaiha Waves | 109.4 | 0.191 |
| Bamboo Mist | 56.4 | 0.203 |

The signed release smoke run on the Motorola rendered full-size 1152 × 2560 previews for all eleven styles. Minimal, Sunset, Ink and Paper each returned to the centre after restarting the release app. The standard debug and signed release APKs both identify as `com.kirito.ichiji`. Separately installed QA packages let the device tests use fresh app data.

The applied-state captures use an isolated DataStore record. The matching Ink selection shows Applied ✓. Selecting Paper enables Apply wallpaper and the daily card still names Ink. These captures preserve the phone's actual lock-screen wallpaper. The Motorola captures also cover an edge-back gesture, and the animator scale was restored to 1.0 after the slowed route captures.
