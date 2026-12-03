# UI polish pass 2 captures

ADB captures from a Motorola Edge 50 Pro on Android 16. The baseline is the installed debug build before pass 2. The incoming reference provides example values and a set of layouts. The comparisons below use the supplied ten-screen mockup and the available Motorola before captures.

| Screen | Light | Dark | Comparison |
| --- | --- | --- | --- |
| Home | [Light](light-home.png) | [Dark](dark-home.png) | The old half-width cards became a date and search, a separate streak bar, and a full-width ink hero. The pass 2 brief places streak before the hero instead of using the reference's two-column arrangement. Progress and review sit farther down. |
| Profile | [Light](light-profile.png) · [lower](light-profile-lower.png) | [Dark](dark-profile.png) · [lower](dark-profile-lower.png) | The header and three equal tiles are centred. The app uses an initials or silhouette avatar. Study, backup and app links extend below the reference's four visible rows. |
| Writing | [Light](light-writing.png) · [guide](light-writing-guide.png) | [Dark](dark-writing.png) · [guide](dark-writing-guide.png) | The two headings and the always-visible grey target became one title and an optional guide. A blank canvas and prompt come first. The reference shows a prefilled stroke and uses a fixed eight-card example. |
| Onboarding | [Start](light-onboarding.png) · [Learn](light-onboarding-2.png) · [Wallpaper](light-onboarding-3.png) · [Setup](light-onboarding-4.png) | [Start](dark-onboarding.png) · [Learn](dark-onboarding-2.png) · [Wallpaper](dark-onboarding-3.png) · [Setup](dark-onboarding-4.png) | The bottom whitespace is used for the pinned page controls, with the illustration filling the space above the centred copy. The reference places its copy above the art and uses custom line art. |
| Learn | [Light](light-learn.png) | [Dark](dark-learn.png) | The practice cards have pastel surfaces, icons and chevrons. Existing review and full quiz entry points remain, and Browse has moved here. |
| Progress | [Light](light-progress.png) | [Dark](dark-progress.png) | The app plots recorded history and exposes the existing JLPT detail route. The reference shows sample bars with weekday/date labels and places the last two cards side by side. |
| Wallpaper | [Light](light-wallpaper.png) | [Dark](dark-wallpaper.png) | The frame, arrows, style choices and apply pill use the shared UI. The preview is the actual Ichiji renderer for the current style and includes access to the daily wallpaper toggle below it. |
| Detail | [Light](light-detail.png) | [Dark](dark-detail.png) | The centred glyph and pastel chips follow the reference. The page also includes the app's bookmark, mastery menu and stroke playback. |
| Settings | [Light](light-settings.png) | [Dark](dark-settings.png) | Groups use the same icon set as Profile, with the existing theme selector, style samples and reminder switch. The ten-screen mockup does not include a Settings page. |

[Installed Home](before-dark-home.png), [installed Profile](before-dark-profile.png) and [installed Writing](before-dark-writing.png) show the pre-pass layout on this device. The [Home checkpoint](stage-dark-home.png) and [Profile checkpoint](stage-dark-profile.png) capture the first installed layout revision. Earlier pass [light and dark screenshots](../ui-polish/README.md) cover additional pre-pass routes.

The mockup uses the illustrative character 空, a named profile, and sample totals. The live captures use the device's settings, bundled daily data, and recorded activity.

The R8 smoke test also captured the [shrunk Profile](release-profile.png) and [shrunk Detail](release-detail.png) on the device.

The isolated shrunk build reached the [eight-card writing summary](release-writing-complete.png). The regular profile can produce a shorter set from its existing study queue.
