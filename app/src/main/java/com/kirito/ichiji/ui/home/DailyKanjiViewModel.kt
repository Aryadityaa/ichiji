package com.kirito.ichiji.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kirito.ichiji.R
import com.kirito.ichiji.data.LocalCalendar
import com.kirito.ichiji.data.WallpaperStyle
import com.kirito.ichiji.data.wallpaper.WallpaperRenderer
import com.kirito.ichiji.domain.Kanji
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.kirito.ichiji.data.wallpaper.DailyWallpaperWork
import com.kirito.ichiji.domain.DailyKanji
import com.kirito.ichiji.domain.DailyKanjiSelection
import com.kirito.ichiji.domain.WallpaperResult
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal data class DailyState(
    val selection: DailyKanjiSelection? = null,
    val failed: Boolean = false
)

@HiltViewModel
internal class DailyKanjiViewModel @Inject constructor(
    dailyKanji: DailyKanji,
    calendar: LocalCalendar,
    private val wallpaper: DailyWallpaperWork,
    private val renderer: WallpaperRenderer
) : ViewModel() {
    private val mutableWallpaperBusy = MutableStateFlow(false)
    val appliedWallpaper = wallpaper.applied.catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val mutableWallpaperApplying = MutableStateFlow(false)
    val wallpaperApplying = mutableWallpaperApplying.asStateFlow()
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

    val state = dailyKanji.observe(calendar.dailyKanjiDates)
        .map { DailyState(selection = it) }
        .catch { emit(DailyState(failed = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, 0), DailyState())

    val yesterday = dailyKanji.observe(calendar.dailyKanjiDates.map { it.minusDays(1) })
        .map { it.kanji }.catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun wallpaperDimensions() = renderer.dimensions()

    suspend fun preview(kanji: Kanji, style: WallpaperStyle, width: Int, aspectRatio: Float) =
        withContext(Dispatchers.Default) { renderer.render(kanji, style, width, (width / aspectRatio).roundToInt()) }

    fun setWallpaperEnabled(enabled: Boolean) = updateWallpaper(R.string.wallpaper_schedule_error) {
        wallpaper.setEnabled(enabled)?.message()
    }

    fun applyWallpaper(kanji: Kanji? = null, style: WallpaperStyle? = null, date: LocalDate? = null) = updateWallpaper(R.string.wallpaper_apply_error) {
        mutableWallpaperApplying.value = true
        try {
            wallpaper.applyToday(kanji, style, date).message()
        } finally {
            mutableWallpaperApplying.value = false
        }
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
