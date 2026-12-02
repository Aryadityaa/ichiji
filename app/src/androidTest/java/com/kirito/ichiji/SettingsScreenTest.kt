package com.kirito.ichiji

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.DpSize
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kirito.ichiji.data.AppSettings
import com.kirito.ichiji.data.ThemeMode
import com.kirito.ichiji.ui.settings.SettingsScreen
import com.kirito.ichiji.ui.settings.SettingsViewModel
import com.kirito.ichiji.ui.theme.IchijiTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeKeepsWallpaperAndOpensSettingsWithPersistentTheme() {
        val context = compose.activity.applicationContext
        val settings = AppSettings(context)
        val initial = runBlocking { settings.preferences.first() }
        val notification = hasText(label(R.string.daily_notification_toggle)) and isToggleable()
        compose.onNode(notification).assertDoesNotExist()
        compose.onNode(hasText(label(R.string.wallpaper_daily_toggle)) and isToggleable())
            .performScrollTo().assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        compose.onNodeWithText(label(R.string.wallpaper_apply_today))
            .performScrollTo().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText(label(R.string.settings_title)).performScrollTo().performClick()
        compose.onNode(notification).performScrollTo().assertHeightIsAtLeast(48.dp)
        try {
            compose.onNodeWithText(label(R.string.theme_dark)).performScrollTo().performClick()
            compose.waitUntil(10_000) { runBlocking { settings.preferences.first().theme == ThemeMode.DARK } }
            compose.activityRule.scenario.recreate()
            compose.onNodeWithText(label(R.string.settings_title)).assertIsDisplayed()
            assertEquals(ThemeMode.DARK, runBlocking { AppSettings(context).preferences.first().theme })
        } finally {
            runBlocking { settings.setTheme(initial.theme) }
        }
        compose.onNodeWithText(label(R.string.back)).performClick()
        compose.onNodeWithText(label(R.string.wallpaper_apply_today)).assertExists()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun settingsActionsFitAtDoubleFontScaleInBothThemes() {
        val viewports = listOf(DpSize(320.dp, 480.dp), DpSize(640.dp, 360.dp), DpSize(840.dp, 960.dp))
        for ((size, dark) in viewports.flatMap { size -> listOf(size to false, size to true) }) {
            compose.activityRule.scenario.onActivity { activity ->
                val viewModel = ViewModelProvider(activity)[SettingsViewModel::class.java]
                activity.setContent {
                    DeviceConfigurationOverride(
                        DeviceConfigurationOverride.ForcedSize(size) then DeviceConfigurationOverride.FontScale(2f)
                    ) {
                        IchijiTheme(darkTheme = dark) {
                            val colors = MaterialTheme.colorScheme
                            SideEffect {
                                val backdrop = colors.tertiary.copy(alpha = 0.24f).compositeOver(
                                    colors.primary.copy(alpha = 0.28f).compositeOver(colors.background)
                                )
                                val glass = colors.surface.copy(alpha = 0.54f).compositeOver(backdrop)
                                assertContrast(colors.onSurface, glass)
                                assertContrast(colors.primary, glass)
                                assertContrast(colors.onPrimary, colors.primary)
                                assertContrast(colors.onSecondaryContainer, colors.secondaryContainer)
                            }
                            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                                SettingsScreen(viewModel)
                            }
                        }
                    }
                }
            }
            for (action in listOf(R.string.theme_dark, R.string.backup_export, R.string.backup_import)) {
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
