package com.kirito.ichiji.data.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker.Result
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.await
import com.kirito.ichiji.data.LocalCalendar
import com.kirito.ichiji.domain.DailyKanji
import com.kirito.ichiji.domain.nextWidgetRefresh
import com.kirito.ichiji.ui.widget.ichijiWidgetIds
import com.kirito.ichiji.ui.widget.refreshKanjiWidgets
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Instant
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface DailySurfacesEntryPoint {
    fun dailyKanji(): DailyKanji
    fun calendar(): LocalCalendar
    fun widgetWork(): DailyWidgetWork
    fun notificationWork(): DailyNotificationWork
}

internal fun Context.dailySurfaces() =
    EntryPointAccessors.fromApplication<DailySurfacesEntryPoint>(this)

@Singleton
internal class DailyWidgetWork @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val calendar: LocalCalendar = LocalCalendar(context)
) {
    private val manager = WorkManager.getInstance(context)
    private val lock = Mutex()

    suspend fun ensureScheduled() = lock.withLock {
        if (context.ichijiWidgetIds().isNotEmpty()) schedule(ExistingPeriodicWorkPolicy.KEEP)
    }

    suspend fun enqueueRefresh() = lock.withLock {
        if (context.ichijiWidgetIds().isNotEmpty()) {
            manager.enqueueUniqueWork(
                RefreshWorkName,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                OneTimeWorkRequestBuilder<WidgetRefreshWorker>().build()
            ).await()
        }
    }

    suspend fun cancelIfNoWidgets() = lock.withLock {
        if (context.ichijiWidgetIds().isEmpty()) {
            manager.cancelUniqueWork(WorkName).await()
            manager.cancelUniqueWork(RefreshWorkName).await()
        }
    }

    suspend fun refreshAndSchedule() = lock.withLock {
        if (context.ichijiWidgetIds().isEmpty()) {
            manager.cancelUniqueWork(WorkName).await()
        } else {
            refreshKanjiWidgets(context)
            schedule(ExistingPeriodicWorkPolicy.UPDATE)
        }
    }

    private suspend fun schedule(policy: ExistingPeriodicWorkPolicy) {
        val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(1, TimeUnit.DAYS)
            .setNextScheduleTimeOverride(nextWidgetRefresh(ZonedDateTime.now(), calendar.changeTime()).toEpochMilli())
            .build()
        manager.enqueueUniquePeriodicWork(WorkName, policy, request).await()
    }

    private companion object {
        const val WorkName = "daily-kanji-widget-rollover"
        const val RefreshWorkName = "daily-kanji-widget-refresh"
    }
}

internal class WidgetRefreshWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {
    override suspend fun doWork() = runDailySurfaceWork(runAttemptCount) {
        applicationContext.dailySurfaces().widgetWork().refreshAndSchedule()
    }
}

internal class DailyNotificationWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {
    override suspend fun doWork() = runDailySurfaceWork(runAttemptCount) {
        applicationContext.dailySurfaces().notificationWork().deliverAndSchedule()
    }
}

internal class DailySurfaceClockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val clockChanged = intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED
        if (!clockChanged && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Independent WorkManager requests keep widget and notification updates isolated.
                app.dailySurfaces().widgetWork().enqueueRefresh()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.w("DailySurfaceWork", "Could not queue widget refresh", failure)
            } finally {
                try {
                    app.dailySurfaces().notificationWork().restoreSchedule(clockChanged)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    Log.w("DailySurfaceWork", "Could not restore notification schedule", failure)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}

private suspend fun runDailySurfaceWork(attempt: Int, action: suspend () -> Unit): Result = try {
    action()
    Result.success()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failure: Exception) {
    Log.w("DailySurfaceWork", "Could not update the daily kanji surface", failure)
    if (attempt < 2) Result.retry() else Result.failure()
}
