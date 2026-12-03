package com.kirito.ichiji.data.reminders

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.await
import com.kirito.ichiji.MainActivity
import com.kirito.ichiji.R
import com.kirito.ichiji.data.LocalCalendar
import com.kirito.ichiji.data.ichijiSettings
import com.kirito.ichiji.domain.DailyKanji
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.domain.dailyKanjiDate
import com.kirito.ichiji.domain.displayMeanings
import com.kirito.ichiji.domain.isDailyNotificationDue
import com.kirito.ichiji.domain.nextNotificationTime
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal data class DailyNotificationSettings(
    val enabled: Boolean = false,
    val time: LocalTime = LocalTime.of(8, 0)
)

@Singleton
internal class DailyNotificationWork @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dailyKanji: DailyKanji,
    private val calendar: LocalCalendar
) {
    private val store = context.ichijiSettings
    private val work = WorkManager.getInstance(context)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val lock = Mutex()

    val settings = store.data.map { it.notificationSettings() }

    suspend fun setEnabled(enabled: Boolean) = changeSettings { it.copy(enabled = enabled) }

    suspend fun setTime(time: LocalTime) = changeSettings { it.copy(time = time) }

    private suspend fun changeSettings(
        change: (DailyNotificationSettings) -> DailyNotificationSettings
    ) = lock.withLock {
        val updated = store.edit { prefs ->
            val settings = change(prefs.notificationSettings())
            prefs[Enabled] = settings.enabled
            prefs[Minute] = settings.time.toSecondOfDay() / 60
            prefs[FirstEligible] = nextNotificationTime(ZonedDateTime.now(), settings.time).toEpochMilli()
        }
        if (updated.notificationSettings().enabled) {
            schedule(Instant.ofEpochMilli(checkNotNull(updated[FirstEligible])), ExistingPeriodicWorkPolicy.UPDATE)
        } else {
            work.cancelUniqueWork(WorkName).await()
            notifications.cancel(NotificationId)
        }
    }

    suspend fun restoreSchedule(clockChanged: Boolean = false) = lock.withLock {
        val prefs = store.data.first()
        val settings = prefs.notificationSettings()
        if (!settings.enabled) return@withLock
        val next = nextNotificationTime(ZonedDateTime.now(), settings.time)
        if (clockChanged) {
            store.edit { it[FirstEligible] = next.toEpochMilli() }
            schedule(next, ExistingPeriodicWorkPolicy.UPDATE)
        } else {
            schedule(maxOf(next, prefs.firstEligible()), ExistingPeriodicWorkPolicy.KEEP)
        }
    }

    suspend fun deliverAndSchedule() = lock.withLock {
        val prefs = store.data.first()
        val settings = prefs.notificationSettings()
        if (!settings.enabled) return@withLock

        val now = ZonedDateTime.now()
        val date = now.toLocalDate()
        val lastDelivered = prefs[LastDelivered]?.let(LocalDate::ofEpochDay)
        if (isDailyNotificationDue(now, settings.time, prefs.firstEligible(), lastDelivered) &&
            notificationsAllowed()) {
            val changeTime = calendar.changeTime()
            val kanjiDate = dailyKanjiDate(now, changeTime)
            val kanji = dailyKanji.observe(flowOf(kanjiDate)).first().kanji
            val current = ZonedDateTime.now()
            if (kanji != null && current.toLocalDate() == date &&
                dailyKanjiDate(current, calendar.changeTime()) == kanjiDate && notify(kanji)) {
                store.edit { it[LastDelivered] = date.toEpochDay() }
            }
        }
        schedule(maxOf(nextNotificationTime(ZonedDateTime.now(), settings.time), prefs.firstEligible()),
            ExistingPeriodicWorkPolicy.UPDATE)
    }

    private suspend fun schedule(at: Instant, policy: ExistingPeriodicWorkPolicy) {
        val request = PeriodicWorkRequestBuilder<DailyNotificationWorker>(1, TimeUnit.DAYS)
            .setNextScheduleTimeOverride(at.toEpochMilli())
            .build()
        work.enqueueUniquePeriodicWork(WorkName, policy, request).await()
    }

    fun notificationsAllowed(): Boolean =
        hasNotificationPermission(context) && notifications.areNotificationsEnabled() &&
            notifications.getNotificationChannel(ChannelId)?.importance != NotificationManager.IMPORTANCE_NONE

    @SuppressLint("MissingPermission") // Checked before posting. Android can still revoke permission concurrently.
    private fun notify(kanji: Kanji): Boolean {
        if (!notificationsAllowed()) return false
        notifications.createNotificationChannel(NotificationChannel(
            ChannelId, context.getString(R.string.daily_notification_title), NotificationManager.IMPORTANCE_DEFAULT
        ))
        val intent = PendingIntent.getActivity(
            context, 0, MainActivity.kanjiDetailIntent(context, kanji.literal), PendingIntent.FLAG_IMMUTABLE
        )
        val meaning = kanji.displayMeanings().firstOrNull() ?: context.getString(R.string.meaning_unavailable)
        val notification = NotificationCompat.Builder(context, ChannelId)
            .setSmallIcon(R.drawable.ic_daily_kanji_notification)
            .setColor(0xff41796c.toInt())
            .setContentTitle(context.getString(R.string.daily_notification_kanji, kanji.literal))
            .setContentText(meaning)
            .setStyle(NotificationCompat.BigTextStyle().bigText(meaning))
            .setContentIntent(intent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        return try {
            notifications.notify(NotificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun Preferences.notificationSettings() = DailyNotificationSettings(
        enabled = this[Enabled] == true,
        time = this[Minute]?.let { LocalTime.ofSecondOfDay(it * 60L) } ?: DailyNotificationSettings().time
    )

    private fun Preferences.firstEligible() = this[FirstEligible]?.let(Instant::ofEpochMilli) ?: Instant.MIN

    companion object {
        const val WorkName = "daily-kanji-notification"
        private const val ChannelId = "daily_kanji"
        private const val NotificationId = 401
        private val Enabled = booleanPreferencesKey("daily_notification_enabled")
        private val Minute = intPreferencesKey("daily_notification_minute")
        private val FirstEligible = longPreferencesKey("daily_notification_first_eligible")
        private val LastDelivered = longPreferencesKey("daily_notification_last_delivered")
    }
}

internal fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
