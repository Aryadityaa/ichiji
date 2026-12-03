package com.kirito.ichiji

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.kirito.ichiji.data.AppSettings
import com.kirito.ichiji.data.WallpaperStyle
import com.kirito.ichiji.data.ichijiSettings
import com.kirito.ichiji.data.reminders.dailySurfaces
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

class WallpaperSelectionTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun choosingAnotherStyleEnablesApplyWhileTheStatusStillNamesTheAppliedStyle() {
        compose.skipIntro()
        val context = compose.activity.applicationContext
        val settings = AppSettings(context)
        val surfaces = context.dailySurfaces()
        val previousStyle = runBlocking { settings.preferences.first().wallpaperStyle }
        val applied = runBlocking {
            surfaces.dailyKanji().observe(surfaces.calendar().dailyKanjiDates).filter { it.kanji != null }.first()
        }
        val keys = listOf("applied_wallpaper_style_id", "applied_wallpaper_kanji_id", "applied_wallpaper_date")
            .map(::stringPreferencesKey)
        val previousRecord = runBlocking {
            val values = context.ichijiSettings.data.first()
            keys.map { values[it] }
        }
        try {
            runBlocking {
                settings.setWallpaperStyle(WallpaperStyle.INDIGO)
                context.ichijiSettings.edit { values ->
                    val record = listOf(WallpaperStyle.INDIGO.name, checkNotNull(applied.kanji).literal, applied.date.toString())
                    keys.zip(record).forEach { (key, value) -> values[key] = value }
                }
            }
            compose.activityRule.scenario.recreate()
            compose.onNodeWithText(context.getString(R.string.redesign_wallpaper)).performClick()
            val appliedLabel = context.getString(R.string.pass3_applied)
            compose.waitUntil(10_000) { compose.onAllNodesWithText(appliedLabel).fetchSemanticsNodes().size == 1 }
            compose.onNodeWithText(appliedLabel).assertIsNotEnabled()
            compose.onNodeWithText(context.getString(R.string.wallpaper_style_forest)).performClick().assertIsSelected()
            compose.onNodeWithText(context.getString(R.string.redesign_apply)).assertIsEnabled()
            compose.onNodeWithText(context.getString(R.string.pass3_daily_style,
                context.getString(R.string.wallpaper_style_indigo))).performScrollTo().assertIsDisplayed()
        } finally {
            runBlocking {
                context.ichijiSettings.edit { values ->
                    keys.zip(previousRecord).forEach { (key, value) ->
                        if (value == null) values.remove(key) else values[key] = value
                    }
                }
                settings.setWallpaperStyle(previousStyle)
            }
        }
    }
}
