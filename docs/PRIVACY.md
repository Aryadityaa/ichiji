# Ichiji privacy

Ichiji works offline. The app has no account, ads, analytics, telemetry, network permission, or backend. Ichiji stores study history, review ratings, mastery, bookmarks, and preferences on the device. The offline dictionary, stroke paths, and font ship with the app.

Android automatic backup is disabled. Local app data is also excluded from Android's cloud backup and device-transfer rules. To keep a copy of your study progress, export it in Settings. The JSON file contains review, mastery, and study-day records. Android's document picker lets you choose its destination. If you select a cloud provider, that provider may sync the file under its own terms. For an offline backup, choose a local location such as Downloads. Deleting the app or clearing app storage erases its local records. Exported documents are managed separately.

The About screen can open source and licence links in your browser. Reading the on-screen credits and using the learning features works offline.

## Android permissions in the release APK

| Permission | Purpose |
| --- | --- |
| `SET_WALLPAPER` | Applies the requested lock-screen wallpaper. |
| `POST_NOTIFICATIONS` | Asks for permission on Android 13 and later when you turn on the reminder. |
| `WAKE_LOCK` and `RECEIVE_BOOT_COMPLETED` | WorkManager manages execution and restores scheduled work after reboot. |
| `com.kirito.ichiji.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | AndroidX signature permission for app-internal receiver compatibility. |

Wallpaper updates and notifications are opt-in. Widget rollover runs when an Ichiji widget is installed. WorkManager schedules deferrable jobs with Android JobScheduler. The app requests no exact-alarm or battery-optimisation exemption permission. [Android task scheduling](https://developer.android.com/develop/background-work/background-tasks/persistent)
