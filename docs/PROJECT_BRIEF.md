# Ichiji project brief

Ichiji (一字, “one character”) is an offline-first Android app for learning one kanji a day. Its tagline is 一日一字, “One kanji a day.” The application ID is `com.kirito.ichiji`.

## Product requirements

- Show one deterministic daily kanji with English meanings, on’yomi, kun’yomi, JLPT level, stroke count and one or two example words with readings and meanings. Reopening the app must preserve the day's selection.
- Let learners browse JLPT N5 through N1, select one or more active levels and track progress by level. Draw daily picks from active levels and skip mastered kanji.
- Render kanji and meaning onto a daily wallpaper and apply it to the lock screen with `WallpaperManager.FLAG_LOCK`. Offer small, medium and wide Glance widgets for the home screen and for compatible lock-screen hosts. Detect host capability where possible and degrade gracefully. Offer an optional notification fallback.
- Use frosted translucent cards, soft gradients, subtle borders and shadows, and large kanji set in a bundled Noto Serif JP or Noto Sans JP font. Use real blur in the app on Android 12+ and translucent gradients on older devices and in widgets.
- Provide SM-2-style spaced repetition, meaning/reading/recognition quizzes, stroke-order animation, bookmarks, search and streaks.
- Provide settings for active levels, daily change time, wallpaper style and enablement, notifications, light/dark/system theme and JSON progress import/export.
- Bundle learning data for offline use, seed Room from assets and keep progress local. The app requires no account and collects no analytics.
- Explain on the About screen that the five JLPT levels are community approximations. Include attribution and license information for distributed data.

Iteration 0 ships the sample Home screen and project foundation. [TASKS.md](TASKS.md) lists the implementation sequence and later extras.
