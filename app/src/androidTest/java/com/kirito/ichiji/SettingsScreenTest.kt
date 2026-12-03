package com.kirito.ichiji

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.DpSize
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kirito.ichiji.data.AppSettings
import com.kirito.ichiji.data.ThemeMode
import com.kirito.ichiji.ui.settings.BackupPage
import com.kirito.ichiji.ui.settings.SettingsViewModel
import com.kirito.ichiji.ui.theme.IchijiTheme
import com.kirito.ichiji.ui.theme.pastels
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before fun openHome() = compose.skipIntro()

    @Test
    fun wallpaperControlsAndThemeSheetKeepTheirSettings() {
        val context = compose.activity.applicationContext
        val settings = AppSettings(context)
        val initial = runBlocking { settings.preferences.first() }
        val notification = hasText(label(R.string.daily_notification_toggle)) and isToggleable()
        compose.onNode(notification).assertDoesNotExist()
        compose.onNodeWithText(label(R.string.redesign_wallpaper)).performClick()
        compose.onNode(hasText(label(R.string.wallpaper_daily_toggle)) and isToggleable())
            .performScrollTo().assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        compose.onNodeWithText(label(R.string.redesign_apply))
            .performScrollTo().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText(label(R.string.redesign_profile)).performClick()
        compose.onNodeWithText(label(R.string.pass2_reminders)).performScrollTo().performClick()
        compose.onNode(notification).performScrollTo().assertHeightIsAtLeast(48.dp)
        androidx.test.espresso.Espresso.pressBack()
        compose.onNodeWithText(label(R.string.pass2_theme)).performScrollTo().performClick()
        try {
            compose.onNodeWithText(label(R.string.theme_dark)).performScrollTo().performClick()
            compose.waitUntil(10_000) { runBlocking { settings.preferences.first().theme == ThemeMode.DARK } }
            compose.activityRule.scenario.recreate()
            compose.onNodeWithTag("theme_sheet").assertIsDisplayed()
            assertEquals(ThemeMode.DARK, runBlocking { AppSettings(context).preferences.first().theme })
        } finally {
            runBlocking { settings.setTheme(initial.theme) }
        }
        androidx.test.espresso.Espresso.pressBack()
        compose.onNodeWithText(label(R.string.redesign_wallpaper)).performClick()
        compose.onNodeWithText(label(R.string.redesign_apply)).assertExists()
    }

    @Test
    fun eachProfileRowOpensItsOwnDestination() {
        compose.onNodeWithText(label(R.string.redesign_profile)).performClick()
        compose.onNodeWithText(label(R.string.redesign_wallpaper_settings)).assertDoesNotExist()
        compose.onNodeWithText(label(R.string.settings_title)).assertDoesNotExist()
        fun openRow(id: Int) {
            compose.onNode(hasClickAction() and hasText(label(id))).performScrollTo().performClick()
            compose.onNodeWithText(label(R.string.redesign_lockscreen)).assertDoesNotExist()
        }
        listOf(
            R.string.pass2_reminders to "reminders_sheet",
            R.string.pass2_theme to "theme_sheet",
            R.string.pass2_language to "language_sheet"
        ).forEach { (row, tag) ->
            openRow(row)
            compose.onNodeWithTag(tag).assertIsDisplayed()
            androidx.test.espresso.Espresso.pressBack()
        }
        listOf(
            R.string.pass3_study_settings to R.string.pass3_daily_limits,
            R.string.bookmarks_title to R.string.bookmarks_title,
            R.string.redesign_widget_guide to R.string.widget_guide_title,
            R.string.pass3_backup_restore to R.string.backup_export,
            R.string.about_title to R.string.about_community_levels
        ).forEach { (row, destination) ->
            openRow(row)
            compose.onNodeWithText(label(destination)).assertIsDisplayed()
            compose.onNodeWithContentDescription(label(R.string.back)).performClick()
        }
        compose.onNode(hasText(label(R.string.redesign_profile)) and isSelected()).assertExists()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun settingsActionsFitAtDoubleFontScaleInBothThemes() {
        val viewports = listOf(DpSize(320.dp, 480.dp), DpSize(640.dp, 360.dp), DpSize(840.dp, 960.dp))
        for ((size, dark) in viewports.flatMap { size -> listOf(size to false, size to true) }) {
            var settledPairs = emptyList<Pair<Color, Color>>()
            compose.activityRule.scenario.onActivity { activity ->
                val viewModel = ViewModelProvider(activity)[SettingsViewModel::class.java]
                activity.setContent {
                    DeviceConfigurationOverride(
                        DeviceConfigurationOverride.ForcedSize(size) then DeviceConfigurationOverride.FontScale(2f)
                    ) {
                        IchijiTheme(darkTheme = dark) {
                            val colors = MaterialTheme.colorScheme
                            val accents = pastels
                            SideEffect {
                                settledPairs = listOf(colors.onBackground to colors.background,
                                    colors.onSurface to colors.surface, colors.onPrimary to colors.primary,
                                    colors.onSecondaryContainer to colors.secondaryContainer) +
                                    listOf(accents.mint, accents.sky, accents.pink, accents.lavender, accents.green)
                                        .map { colors.onSurface to it }
                            }
                            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                                BackupPage(viewModel)
                            }
                        }
                    }
                }
            }
            compose.runOnIdle {
                assertEquals(9, settledPairs.size)
                settledPairs.forEach { (foreground, background) -> assertContrast(foreground, background) }
            }
            for (action in listOf(R.string.backup_export, R.string.backup_import)) {
                compose.onNodeWithText(label(action)).performScrollTo().assertIsDisplayed()
                    .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
            }
        }
    }

    private fun label(id: Int) = compose.activity.getString(id)

    private fun assertContrast(foreground: Color, background: Color) {
        val first = foreground.luminance()
        val second = background.luminance()
        assertTrue((maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f) >= 4.5f)
    }
}
