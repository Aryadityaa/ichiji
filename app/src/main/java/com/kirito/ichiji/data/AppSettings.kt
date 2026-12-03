package com.kirito.ichiji.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.edit
import com.kirito.ichiji.domain.profileName
import com.kirito.ichiji.domain.JlptLevel
import java.time.Instant
import java.time.LocalDate
import androidx.datastore.preferences.core.longPreferencesKey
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
internal enum class WallpaperStyle { INDIGO, FOREST, INK, PAPER,
    SAKURA_NIGHT, AURORA, MOONRISE, TORII_DAWN, ZEN_GARDEN, SEIGAIHA_WAVES, BAMBOO_MIST
}

internal data class IchijiPreferences(
    val name: String = "",
    val onboardingSeen: Boolean = false,
    val changeTime: LocalTime = LocalTime.MIDNIGHT,
    val wallpaperStyle: WallpaperStyle = WallpaperStyle.INDIGO,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val limits: StudyLimits = StudyLimits(),
    val lastExport: Instant? = null
)

@Singleton
internal class AppSettings @Inject constructor(@ApplicationContext context: Context) {
    private val store = context.ichijiSettings
    val preferences = store.data.map { prefs ->
        IchijiPreferences(
            name = prefs[Name].orEmpty(),
            onboardingSeen = prefs[Seen] == true,
            changeTime = prefs[ChangeMinute]?.let { LocalTime.ofSecondOfDay(it * 60L) }
                ?: LocalTime.MIDNIGHT,
            wallpaperStyle = WallpaperStyle.entries.firstOrNull { it.name == prefs[Wallpaper] }
                ?: WallpaperStyle.INDIGO,
            theme = ThemeMode.entries.firstOrNull { it.name == prefs[Theme] } ?: ThemeMode.SYSTEM,
            limits = StudyLimits(
                prefs[NewCardLimit]?.coerceAtLeast(0) ?: StudyLimits().newCards,
                prefs[ReviewLimit]?.coerceAtLeast(0) ?: StudyLimits().reviews
            ),
            lastExport = prefs[LastExport]?.let(Instant::ofEpochMilli)
        )
    }.distinctUntilChanged()
    val limits = preferences.map { it.limits }.distinctUntilChanged()

    val writingDays = store.data.map { prefs -> prefs[WritingDays].orEmpty().mapNotNull(String::toLongOrNull) }

    suspend fun setName(value: String) { store.edit { it[Name] = profileName(value) } }

    suspend fun finishOnboarding(name: String? = null, levels: Set<JlptLevel> = emptySet()) {
        store.edit { prefs ->
            if (name != null) prefs[Name] = profileName(name)
            if (levels.isNotEmpty()) prefs[ActiveLevelsKey] = levels.map(JlptLevel::name).toSet()
            prefs[Seen] = true
        }
    }

    suspend fun recordWriting(today: LocalDate) {
        store.edit { it[WritingDays] = it[WritingDays].orEmpty() + today.toEpochDay().toString() }
    }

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

    suspend fun adjustLimit(newCards: Boolean, step: Int) {
        val key = if (newCards) NewCardLimit else ReviewLimit
        val defaults = StudyLimits()
        val default = if (newCards) defaults.newCards else defaults.reviews
        store.edit { prefs ->
            val previous = prefs[key]?.coerceAtLeast(0) ?: default
            prefs[key] = (previous.toLong() + step).coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
        }
    }

    suspend fun recordExport(at: Instant) { store.edit { it[LastExport] = at.toEpochMilli() } }

    private companion object {
        val LastExport = longPreferencesKey("last_progress_export")

        val Name = stringPreferencesKey("profile_name")
        val Seen = booleanPreferencesKey("onboarding_seen")
        val WritingDays = stringSetPreferencesKey("writing_days")
        val ChangeMinute = intPreferencesKey("daily_kanji_change_minute")
        val Wallpaper = stringPreferencesKey("wallpaper_style")
        val Theme = stringPreferencesKey("theme_mode")
        val NewCardLimit = intPreferencesKey("study_new_card_limit")
        val ReviewLimit = intPreferencesKey("study_review_limit")
    }
}
