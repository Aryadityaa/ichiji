# App icon verification

Captured on a Motorola Edge 50 Pro running Android 16 (API 36) with `adb exec-out screencap -p`. The app drawer capture uses Motorola's drawer search. The reminder crops isolate the Ichiji card and status-bar icon from unrelated notifications.

| Capture | Observation |
| --- | --- |
| [Home screen](launcher-home-r8.png) | The default rounded mask preserves the blossom, 漢 and accents. |
| [Circle](launcher-circle-r8.png) | The round launcher shape preserves the artwork. The active reminder badge sits over the upper-right edge. The mask preview shows the same artwork unobstructed. |
| [Themed icons](launcher-themed-r8.png) | The launcher recolours the blossom. The transparent 漢 stays readable. |
| [App drawer](drawer.png) | The colour icon appears in the Ichiji search result. |
| [Cold start](splash.png) | The cream window and centred vector appear with the side and lower accents visible. |
| [About](about.png) | The rounded 72 dp tile and original-artwork credit appear above the existing credits. |
| Light [shade](notification-light.png) and [status bar](status-light.png) | The real daily reminder shows a small blossom with the system tint. |
| Dark [shade](notification-dark.png) and [status bar](status-dark.png) | The blossom remains visible in both places. The shade text remained dim after switching the OS to dark with the reminder already posted. |

The on-device release checks used a copy of the R8 APK signed with the same local debug key as the installed app. The signed release APK verified separately. The test copy retained the signed release's package ID and byte-identical non-signature APK entries.

[Mask preview](mask-preview.png) shows the central 72 dp of the 108 dp adaptive layers rendered at 10 px/dp, then clipped to a circle, fourth-power squircle, and rounded square with a corner radius of one quarter of its width. Both the colour and themed layers fit all three shapes. A pixel check confirmed that every foreground pixel with at least 50% coverage was inside each mask.
