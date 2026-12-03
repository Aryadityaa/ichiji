
package com.kirito.ichiji.ui.settings

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kirito.ichiji.R
import com.kirito.ichiji.data.AppSettings
import com.kirito.ichiji.data.IchijiPreferences
import com.kirito.ichiji.data.InvalidProgressBackup
import com.kirito.ichiji.data.ProgressBackup
import com.kirito.ichiji.data.ThemeMode
import com.kirito.ichiji.data.UnsupportedProgressBackup
import com.kirito.ichiji.data.WallpaperStyle
import com.kirito.ichiji.data.reminders.DailyNotificationSettings
import com.kirito.ichiji.data.reminders.DailyNotificationWork
import com.kirito.ichiji.data.reminders.DailyWidgetWork
import com.kirito.ichiji.data.wallpaper.DailyWallpaperWork
import com.kirito.ichiji.domain.ActiveLevelSettings
import com.kirito.ichiji.domain.JlptLevel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalTime
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
internal class SettingsViewModel @Inject constructor(
    private val settings: AppSettings,
    private val levels: ActiveLevelSettings,
    private val wallpaper: DailyWallpaperWork,
    private val widgets: DailyWidgetWork,
    private val notificationWork: DailyNotificationWork,
    private val backup: ProgressBackup
) : ViewModel() {
    private val mutableSettingsMessage = MutableStateFlow<Int?>(null)
    val settingsMessage = mutableSettingsMessage.asStateFlow()
    private val mutableBackupMessage = MutableStateFlow<Int?>(null)
    val backupMessage = mutableBackupMessage.asStateFlow()
    private val mutableBackupBusy = MutableStateFlow(false)
    val backupBusy = mutableBackupBusy.asStateFlow()

    val preferences = settings.preferences
        .map<IchijiPreferences, IchijiPreferences?> { it }
        .catch { mutableSettingsMessage.value = R.string.settings_load_error }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val activeLevels = levels.activeLevels
        .catch { mutableSettingsMessage.value = R.string.settings_load_error }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val mutableNotificationBusy = MutableStateFlow(false)
    val notificationBusy = mutableNotificationBusy.asStateFlow()
    private val mutableNotificationError = MutableStateFlow(false)
    val notificationError = mutableNotificationError.asStateFlow()
    val notificationSettings = notificationWork.settings
        .map<DailyNotificationSettings, DailyNotificationSettings?> { it }
        .catch { mutableNotificationError.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun saveName(value: String) = updateSettings { settings.setName(value) }
    fun completeOnboarding(name: String? = null, chosen: Set<JlptLevel> = emptySet(), reminder: LocalTime? = null) =
        updateSettings {
            if (reminder != null) {
                notificationWork.setTime(reminder)
                notificationWork.setEnabled(true)
            }
            settings.finishOnboarding(name, chosen)
            if (chosen.isNotEmpty()) widgets.enqueueRefresh()
        }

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

    fun toggleLevel(level: JlptLevel) = updateSettings {
        levels.toggle(level)
        widgets.enqueueRefresh()
    }

    fun setChangeTime(time: LocalTime) = updateSettings {
        settings.setChangeTime(time)
        try {
            wallpaper.onClockChanged()
        } finally {
            widgets.enqueueRefresh()
        }
    }

    fun setWallpaperStyle(style: WallpaperStyle) = updateSettings { settings.setWallpaperStyle(style) }

    fun setTheme(theme: ThemeMode) = updateSettings { settings.setTheme(theme) }

    fun setLimit(newCards: Boolean, value: Int) = updateSettings { settings.setLimit(newCards, value) }

    fun adjustLimit(newCards: Boolean, step: Int) = updateSettings { settings.adjustLimit(newCards, step) }

    fun exportProgress(uri: Uri) = transfer(R.string.backup_exported) {
        backup.exportTo(uri)
        try {
            settings.recordExport(Instant.now())
        } catch (failure: IOException) {
            Log.w("SettingsViewModel", "Could not save the export time", failure)
        }
        null
    }

    fun importProgress(uri: Uri) = transfer(R.string.backup_imported) {
        backup.importFrom(uri)
        try {
            widgets.enqueueRefresh()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Log.w("SettingsViewModel", "Could not queue widget refresh after import", failure)
            return@transfer R.string.backup_imported_widget_error
        }
        null
    }

    private fun transfer(success: Int, action: suspend () -> Int?) {
        if (!mutableBackupBusy.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            mutableBackupMessage.value = R.string.backup_working
            try {
                mutableBackupMessage.value = action() ?: success
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: InvalidProgressBackup) {
                mutableBackupMessage.value = R.string.backup_invalid
            } catch (_: UnsupportedProgressBackup) {
                mutableBackupMessage.value = R.string.backup_unsupported
            } catch (failure: Exception) {
                Log.w("SettingsViewModel", "Progress transfer failed", failure)
                mutableBackupMessage.value = R.string.backup_io_error
            } finally {
                mutableBackupBusy.value = false
            }
        }
    }

    private fun updateSettings(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
                mutableSettingsMessage.value = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.w("SettingsViewModel", "Settings update failed", failure)
                mutableSettingsMessage.value = R.string.settings_save_error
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

}
