# WorkManager persists these class names and reflects their constructors.
# Keep the names stable across updates from older Ichiji builds.
-keep,allowoptimization class com.kirito.ichiji.data.wallpaper.DailyWallpaperWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep,allowoptimization class com.kirito.ichiji.data.reminders.WidgetRefreshWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep,allowoptimization class com.kirito.ichiji.data.reminders.DailyNotificationWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Room and Glance supply consumer rules. App components are kept by manifest entry points.
