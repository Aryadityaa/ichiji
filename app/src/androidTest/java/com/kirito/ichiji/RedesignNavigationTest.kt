package com.kirito.ichiji

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kirito.ichiji.data.AppSettings
import com.kirito.ichiji.data.WallpaperStyle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

internal fun AndroidComposeTestRule<*, MainActivity>.skipIntro() {
    val skip = activity.getString(R.string.redesign_skip)
    val home = activity.getString(R.string.redesign_home)
    waitUntil(15_000) {
        onAllNodesWithText(skip).fetchSemanticsNodes().isNotEmpty() ||
            onAllNodesWithText(home).fetchSemanticsNodes().isNotEmpty()
    }
    if (onAllNodesWithText(skip).fetchSemanticsNodes().isNotEmpty()) onNodeWithText(skip).performClick()
    waitUntil(15_000) { onAllNodesWithText(home).fetchSemanticsNodes().isNotEmpty() }
}

@RunWith(AndroidJUnit4::class)
class RedesignNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun tabAndWallpaperSelectionSurviveRecreation() {
        compose.skipIntro()
        val settings = AppSettings(compose.activity.applicationContext)
        val original = runBlocking { settings.preferences.first().wallpaperStyle }
        runBlocking { settings.setWallpaperStyle(WallpaperStyle.INDIGO) }
        val wallpaper = label(R.string.redesign_wallpaper)
        compose.onNodeWithText(wallpaper).performClick()
        val preview = label(R.string.redesign_preview)
        compose.waitUntil(15_000) { compose.onAllNodesWithContentDescription(preview).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription(preview).assertExists()
        compose.onNodeWithContentDescription(label(R.string.redesign_next_style)).performClick()
        val sunset = label(R.string.wallpaper_style_forest)
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText(sunset) and isSelected()).fetchSemanticsNodes().isNotEmpty()
        }
        try {
            compose.onNodeWithText(label(R.string.redesign_learn)).performClick()
            compose.onNodeWithText(label(R.string.redesign_practice)).assertExists()
            compose.onNodeWithText(wallpaper).performClick()
            compose.activityRule.scenario.recreate()
            compose.onNode(hasText(wallpaper) and isSelected()).assertExists()
            compose.onNodeWithText(sunset).assertIsSelected()
            compose.waitUntil(15_000) { compose.onAllNodesWithContentDescription(preview).fetchSemanticsNodes().isNotEmpty() }
        } finally {
            runBlocking { settings.setWallpaperStyle(original) }
        }
    }

    private fun label(id: Int) = compose.activity.getString(id)
}
