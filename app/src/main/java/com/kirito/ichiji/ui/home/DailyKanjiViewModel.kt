package com.kirito.ichiji.ui.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kirito.ichiji.R
import com.kirito.ichiji.data.LocalCalendar
import com.kirito.ichiji.data.reminders.DailyNotificationSettings
import com.kirito.ichiji.data.reminders.DailyNotificationWork
import com.kirito.ichiji.data.reminders.DailyWidgetWork
import com.kirito.ichiji.data.wallpaper.DailyWallpaperWork
import com.kirito.ichiji.domain.ActiveLevelSettings
import com.kirito.ichiji.domain.DailyKanji
import com.kirito.ichiji.domain.DailyKanjiSelection
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.WallpaperResult
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class DailyState(
    val selection: DailyKanjiSelection? = null,
    val failed: Boolean = false
)

@HiltViewModel
internal class DailyKanjiViewModel @Inject constructor(
    dailyKanji: DailyKanji,
    calendar: LocalCalendar,
    private val settings: ActiveLevelSettings,
    private val wallpaper: DailyWallpaperWork,
    private val widgetWork: DailyWidgetWork,
    private val notificationWork: DailyNotificationWork
) : ViewModel() {
    private val mutableSaveFailed = MutableStateFlow(false)
    val saveFailed = mutableSaveFailed.asStateFlow()
    private val mutableWidgetRefreshFailed = MutableStateFlow(false)
    val widgetRefreshFailed = mutableWidgetRefreshFailed.asStateFlow()
    private val mutableNotificationBusy = MutableStateFlow(false)
    val notificationBusy = mutableNotificationBusy.asStateFlow()
    private val mutableNotificationError = MutableStateFlow(false)
    val notificationError = mutableNotificationError.asStateFlow()
    val notificationSettings = notificationWork.settings
        .map<DailyNotificationSettings, DailyNotificationSettings?> { it }
        .catch { mutableNotificationError.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch {
            try {
                notificationWork.restoreSchedule()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableNotificationError.value = true
            }
        }
    }

    private val mutableWallpaperBusy = MutableStateFlow(false)
    val wallpaperBusy = mutableWallpaperBusy.asStateFlow()
    private val mutableWallpaperMessage = MutableStateFlow<Int?>(null)
    val wallpaperMessage = mutableWallpaperMessage.asStateFlow()
    val wallpaperEnabled = wallpaper.enabled
        .map<Boolean, Boolean?> { it }
        .catch { mutableWallpaperMessage.value = R.string.wallpaper_schedule_error }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val automaticWallpaperMessage = wallpaper.automaticResult
        .map { it?.message(automatic = true) }
        .catch { emit(R.string.wallpaper_status_error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val state = dailyKanji.observe(calendar.dates)
        .map { DailyState(selection = it) }
        .catch { emit(DailyState(failed = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, 0), DailyState())

    fun toggle(level: JlptLevel) {
        viewModelScope.launch {
            try {
                settings.toggle(level)
                mutableSaveFailed.value = false
            } catch (_: IOException) {
                mutableSaveFailed.value = true
                return@launch
            }
            try {
                widgetWork.enqueueRefresh()
                mutableWidgetRefreshFailed.value = false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.w("DailyKanji", "Could not queue widget refresh", failure)
                mutableWidgetRefreshFailed.value = true
            }
        }
    }

    fun notificationsAllowed() = notificationWork.notificationsAllowed()

    fun setNotificationEnabled(enabled: Boolean) = updateNotifications { notificationWork.setEnabled(enabled) }

    fun setNotificationTime(time: LocalTime) = updateNotifications { notificationWork.setTime(time) }

    private fun updateNotifications(action: suspend () -> Unit) {
        if (!mutableNotificationBusy.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                action()
                mutableNotificationError.value = false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableNotificationError.value = true
            } finally {
                mutableNotificationBusy.value = false
            }
        }
    }

    fun setWallpaperEnabled(enabled: Boolean) = updateWallpaper(R.string.wallpaper_schedule_error) {
        wallpaper.setEnabled(enabled)?.message()
    }

    fun applyWallpaper() = updateWallpaper(R.string.wallpaper_apply_error) {
        wallpaper.applyToday().message()
    }

    private fun updateWallpaper(error: Int, action: suspend () -> Int?) {
        if (!mutableWallpaperBusy.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                mutableWallpaperMessage.value = action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableWallpaperMessage.value = error
            } finally {
                mutableWallpaperBusy.value = false
            }
        }
    }
}

private fun WallpaperResult.message(automatic: Boolean = false): Int? = when (this) {
    WallpaperResult.APPLIED, WallpaperResult.ALREADY_APPLIED ->
        if (automatic) null else R.string.wallpaper_applied
    WallpaperResult.UNSUPPORTED -> R.string.wallpaper_unsupported
    WallpaperResult.BLOCKED -> R.string.wallpaper_blocked
    WallpaperResult.NO_KANJI -> R.string.wallpaper_no_kanji
    WallpaperResult.RETRYABLE_FAILURE, WallpaperResult.FAILED ->
        if (automatic) R.string.wallpaper_daily_error else R.string.wallpaper_apply_error
}
