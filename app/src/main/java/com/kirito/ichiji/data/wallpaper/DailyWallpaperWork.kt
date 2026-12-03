package com.kirito.ichiji.data.wallpaper

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.await
import com.kirito.ichiji.data.LocalCalendar
import com.kirito.ichiji.data.WallpaperStyle
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.domain.WallpaperResult
import com.kirito.ichiji.domain.dailyKanjiDate
import com.kirito.ichiji.domain.nextWallpaperRollover
import com.kirito.ichiji.domain.runWallpaperUpdate
import com.kirito.ichiji.domain.shouldRetryWallpaper
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.IOException
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
internal class DailyWallpaperWork @Inject constructor(
    @ApplicationContext context: Context,
    private val wallpaper: DailyWallpaper,
    private val calendar: LocalCalendar
) {
    private val manager = WorkManager.getInstance(context)
    private val lock = Mutex()
    private val work = manager.getWorkInfosForUniqueWorkFlow(WorkName)
    val enabled = work.map { entries -> entries.any { !it.state.isFinished } }
    val applied = wallpaper.applied
    val automaticResult = wallpaper.automaticResult

    suspend fun setEnabled(enabled: Boolean): WallpaperResult? = lock.withLock {
        if (enabled) {
            wallpaper.unavailable()?.let { return@withLock it }
            wallpaper.recordAutomaticResult(null)
            val firstRun = nextWallpaperRollover(ZonedDateTime.now(), calendar.changeTime()).toInstant().toEpochMilli()
            manager.enqueueUniquePeriodicWork(
                WorkName, ExistingPeriodicWorkPolicy.KEEP, request(firstRun).build()
            ).await()
        } else {
            manager.cancelUniqueWork(WorkName).await()
        }
        null
    }

    suspend fun applyToday(kanji: Kanji? = null, style: WallpaperStyle? = null, date: LocalDate? = null): WallpaperResult = lock.withLock {
        val appliedDate = date ?: dailyKanjiDate(ZonedDateTime.now(), calendar.changeTime())
        wallpaper.apply(appliedDate, automatic = false, selected = kanji, selectedStyle = style)
    }

    suspend fun run(id: UUID, attempt: Int): Boolean = lock.withLock {
        runWallpaperUpdate(
            now = ZonedDateTime.now(),
            runAttemptCount = attempt,
            changeTime = calendar.changeTime(),
            apply = { date ->
                val result = wallpaper.apply(date, automatic = true)
                try {
                    wallpaper.recordAutomaticResult(result)
                } catch (failure: IOException) {
                    Log.w("DailyWallpaper", "Wallpaper status could not be saved", failure)
                }
                result
            },
            schedule = { rollover -> reschedule(id, rollover.toInstant().toEpochMilli()) }
        )
    }

    suspend fun onClockChanged() = lock.withLock {
        val active = work.first().firstOrNull { !it.state.isFinished } ?: return@withLock
        // Check the new local day as soon as WorkManager can run, then align again at rollover.
        reschedule(active.id, System.currentTimeMillis())
    }

    private suspend fun reschedule(id: UUID, atMillis: Long) = withContext(Dispatchers.IO) {
        manager.updateWork(request(atMillis).setId(id).build()).get()
    }

    private fun request(atMillis: Long) =
        PeriodicWorkRequest.Builder(DailyWallpaperWorker::class.java, 1, TimeUnit.DAYS)
            .setBackoffCriteria(BackoffPolicy.LINEAR, 15, TimeUnit.MINUTES)
            .setNextScheduleTimeOverride(atMillis)

    companion object {
        const val WorkName = "daily-lock-screen-wallpaper"
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface DailyWallpaperEntryPoint {
    fun dailyWallpaperWork(): DailyWallpaperWork
}

private fun Context.dailyWallpaperWork() =
    EntryPointAccessors.fromApplication<DailyWallpaperEntryPoint>(this).dailyWallpaperWork()

internal class DailyWallpaperWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result = try {
        val retry = applicationContext.dailyWallpaperWork().run(id, runAttemptCount)
        if (retry) Result.retry() else Result.success()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        Log.w("DailyWallpaper", "Wallpaper scheduling failed", failure)
        if (shouldRetryWallpaper(WallpaperResult.RETRYABLE_FAILURE, runAttemptCount)) {
            Result.retry()
        } else {
            Result.failure()
        }
    }
}

internal class WallpaperClockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_TIME_CHANGED && intent.action != Intent.ACTION_TIMEZONE_CHANGED) return
        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                app.dailyWallpaperWork().onClockChanged()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.w("DailyWallpaper", "Clock change could not reschedule wallpaper work", failure)
            } finally {
                pending.finish()
            }
        }
    }
}
