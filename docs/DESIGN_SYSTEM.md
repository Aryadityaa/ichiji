# Ichiji design system

## App icon

- Cream `#F9F1E4`, slate `#768AA5`, pink `#FEC0D5`, and ink `#232124` come from the developer's source artwork.
- Place the tile, blossom, 漢, and accents on a transparent 108 dp adaptive foreground. The centred artwork is about 64 dp wide (59%) within the central 66 dp. The launcher supplies its own mask over the solid cream layer.
- On Android 13+ themed launchers, use the blossom silhouette and its transparent 漢 cutout. The daily reminder uses a white blossom on a transparent 24 dp canvas. System UI supplies the rendered tint.
- Android 12+ displays the vector on a cream splash. The same centred art fits within the inner two-thirds of the splash canvas. About uses a 72 dp cream tile with 16 dp corner radii.
- The [mask comparison](screenshots/icon/mask-preview.png) renders the central 72 dp of the adaptive layers through a circle, a fourth-power squircle, and a rounded square with a corner radius of one quarter of its width.

The Android redesign uses the supplied ten-screen reference. The light tokens were sampled from flat areas of that image. Dark surfaces use lower-saturation versions of the same hues.

| Token | Light | Dark |
| --- | --- | --- |
| Page | #FAF6F3 | #1B181A |
| Card | #FFFFFF | #30292D |
| Ink | #171717 | #F8EFF1 |
| Primary button | #151515 | #F3EAE5 |
| Primary button ink | #FFFFFF | #171717 |
| Mint | #C7F0E2 | #29423C |
| Sky | #D1ECF8 | #2C4050 |
| Pink | #FBDCE7 | #4A3441 |
| Lavender | #E9E1F6 | #403950 |
| Green | #D1F2D0 | #334432 |

Nunito supplies Latin text. Pass the variable font axis explicitly for each weight. Include platform font padding and let labels wrap. Use bundled Noto Sans JP for study glyphs.

| Role | Size / line height | Weight |
| --- | --- | --- |
| Display | 36/46, 40/50, 48/58 sp | Extra-bold 800 |
| Headline | 24/32, 28/36, 32/42 sp | Bold 700 or extra-bold 800 |
| Title | 16/24, 18/26, 22/30 sp | Bold 700 |
| Body | 16/24 sp | Regular 400 |
| Label | 12/17, 13/19, 14/20 sp | Medium 500 or bold 700 |
| Home hero kanji | 120/130 sp | Noto Sans JP regular |

Shared controls include PrimaryButton, SecondaryButton, SectionHeader, progress bars, SettingsRow, SettingsGroup, SegmentedControl, IconPill and EmptyState. Use 24 dp card corners, 16–20 dp inner padding, 1 dp elevation and a low-opacity outline. Match the background, card and ink colours to the active scheme.

Artwork for onboarding and the wallpaper renderer remains code drawn. Settings and Profile use the bundled rounded Material Symbols. Wallpaper preview still uses the same rendered scene as the applied wallpaper.

## UI polish pass 2

Use big, bold headlines, generous whitespace, pastel colour blocks, rounded cards, ink pill buttons and soft icons in tinted circles. Give each screen one clear focal point with calm motion.

- Use 20 dp gutters, an 8 dp grid, 24 dp between sections and 12 dp between cards. Centre content in a 600 dp column on wide displays. Keep tab titles left aligned and detail titles centred. Centre hero, stat, onboarding, empty-state and Profile content within their containers.
- Let the hero, canvas or illustration use flexible height and keep actions within system insets. Scroll when height is limited or text is enlarged. Give tab content clearance beneath the final item and use one moving selection pill.
- Home order is greeting and date, search, seven-day streak, dark kanji hero, progress and review. Browse lives on Learn. Profile groups Preferences, Study and data, and App with distinct tinted Material Symbols and trailing values.
- Writing uses a square dashed guide, a faint optional target glyph, smooth rounded ink, an animated stroke overlay and bottom actions. Onboarding gives the illustration the flexible space above centred copy and controls.
- Motion uses fast 150 ms, base 250 ms and slow 400 ms durations, emphasized easing, and press and settle springs (damping 0.6, stiffness 400 and damping 0.8, stiffness 200 respectively). Use fade-through tabs, shared-axis routes, 48 ms entrance stagger, a single sliding tab indicator and a ripple with 0.97 pressed scale. Remove decorative motion at the system zero duration scale and respect system haptics.
- Check light and dark, landscape, TalkBack, 48 dp targets and 100%, 150% and 200% font scales.

## UI polish pass 3

- Wallpaper uses a centred phone carousel with peeking neighbours and a scrollable strip of rendered thumbnail cards. The active thumbnail has a tonal outline. The selected phone uses the applied bitmap dimensions. Both the clock and date are preview overlays.
- The renderer reserves the top 30% as a clock band. At the device aspect ratio, its average relative luminance stays between 0.12 and 0.30. Keep glyphs centred, meanings below them and the scene detail away from text. Minimal uses an open ring, grain and a divider.
- The wallpaper action crossfades between Apply wallpaper, Applying… and a disabled tonal Applied ✓. The daily update card names the last applied style separately from the visible selection.
- Each onboarding page is clipped to its own viewport. Shift only the illustration and intro copy during the swipe. Settle all motion offsets at zero. Setup fields have 20 dp gutters and remain scrollable above the keyboard.
- Profile groups Preferences, Learning, Data and App. Reminder, Theme and Language sheets use Material drag handles. Study settings and Backup and restore have dedicated destinations.
- Tabs use fade-through with a 0.92 to 1 incoming scale. Push and pop use a 30 dp shared-axis slide over 300 ms. Fade out for the first 90 ms, then fade in for the remaining 210 ms. Review, Quiz and Writing slide the bottom bar out. Initial tab entrances wait for the route animation. Follow Android’s removed-animation setting.
