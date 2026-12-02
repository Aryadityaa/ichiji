package com.kirito.ichiji.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.kirito.ichiji.domain.StudyLimits
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal enum class ThemeMode { SYSTEM, LIGHT, DARK }
internal enum class WallpaperStyle { INDIGO, FOREST, INK }

internal data class IchijiPreferences(
    val changeTime: LocalTime = LocalTime.MIDNIGHT,
    val wallpaperStyle: WallpaperStyle = WallpaperStyle.INDIGO,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val limits: StudyLimits = StudyLimits()
)

@Singleton
internal class AppSettings @Inject constructor(@ApplicationContext context: Context) {
    private val store = context.ichijiSettings
    val preferences = store.data.map { prefs ->
        IchijiPreferences(
            changeTime = prefs[ChangeMinute]?.let { LocalTime.ofSecondOfDay(it * 60L) }
                ?: LocalTime.MIDNIGHT,
            wallpaperStyle = WallpaperStyle.entries.firstOrNull { it.name == prefs[Wallpaper] }
                ?: WallpaperStyle.INDIGO,
            theme = ThemeMode.entries.firstOrNull { it.name == prefs[Theme] } ?: ThemeMode.SYSTEM,
            limits = StudyLimits(
                prefs[NewCardLimit]?.coerceAtLeast(0) ?: StudyLimits().newCards,
                prefs[ReviewLimit]?.coerceAtLeast(0) ?: StudyLimits().reviews
            )
        )
    }.distinctUntilChanged()
    val limits = preferences.map { it.limits }.distinctUntilChanged()

    suspend fun setChangeTime(value: LocalTime) {
        store.edit { it[ChangeMinute] = value.toSecondOfDay() / 60 }
    }

    suspend fun setWallpaperStyle(value: WallpaperStyle) {
        store.edit { it[Wallpaper] = value.name }
    }

    suspend fun setTheme(value: ThemeMode) {
        store.edit { it[Theme] = value.name }
    }

    suspend fun setLimit(newCards: Boolean, value: Int) {
        require(value >= 0)
        store.edit { it[if (newCards) NewCardLimit else ReviewLimit] = value }
    }

    private companion object {
        val ChangeMinute = intPreferencesKey("daily_kanji_change_minute")
        val Wallpaper = stringPreferencesKey("wallpaper_style")
        val Theme = stringPreferencesKey("theme_mode")
        val NewCardLimit = intPreferencesKey("study_new_card_limit")
        val ReviewLimit = intPreferencesKey("study_review_limit")
    }
}
