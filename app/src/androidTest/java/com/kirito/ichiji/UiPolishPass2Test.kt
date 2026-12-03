package com.kirito.ichiji

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import com.kirito.ichiji.ui.motion.LocalPolishMotion
import com.kirito.ichiji.ui.redesign.BottomTabs
import com.kirito.ichiji.ui.redesign.MainTab
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UiPolishPass2Test {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun homePutsStreakBetweenSearchAndDailyHero() {
        compose.skipIntro()
        compose.waitUntil(15_000) {
            compose.onAllNodesWithText(label(R.string.today_title)).fetchSemanticsNodes().isNotEmpty()
        }
        val order = listOf("home_header", "home_search", "home_streak", "home_hero").map { tag ->
            compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().positionInRoot.y
        }
        assertTrue(order.toString(), order.zipWithNext().all { (above, below) -> above < below })
    }

    @Test fun eachProfileRowUsesItsOwnSymbol() {
        compose.skipIntro()
        compose.onNodeWithText(label(R.string.redesign_profile)).performClick()
        val symbols = listOf(
            R.string.pass2_reminders to R.drawable.symbol_notifications,
            R.string.pass2_language to R.drawable.symbol_language,
            R.string.pass2_theme to R.drawable.symbol_dark_mode,
            R.string.pass3_study_settings to R.drawable.symbol_tune,
            R.string.bookmarks_title to R.drawable.symbol_bookmark,
            R.string.redesign_widget_guide to R.drawable.symbol_widgets,
            R.string.pass3_backup_restore to R.drawable.symbol_cloud_upload,
            R.string.about_title to R.drawable.symbol_info
        )
        symbols.forEach { (name, icon) ->
            val row = hasClickAction() and hasAnyDescendant(hasText(label(name)))
            compose.onNode(hasTestTag("settings_icon_$icon") and hasAnyAncestor(row), useUnmergedTree = true)
                .performScrollTo().assertIsDisplayed()
        }
    }

    @Test fun reducedMotionMovesTheSingleIndicatorWithoutASlide() {
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                CompositionLocalProvider(LocalPolishMotion provides false) {
                    var selected by remember { mutableStateOf(MainTab.HOME) }
                    BottomTabs(selected) { selected = it }
                }
            }
        }
        val indicator = compose.onNodeWithTag("tab_indicator", useUnmergedTree = true)
        val before = indicator.fetchSemanticsNode().boundsInRoot.center.x
        compose.mainClock.autoAdvance = false
        try {
            val profile = compose.onNodeWithText(label(R.string.redesign_profile))
            profile.performClick()
            repeat(3) { compose.mainClock.advanceTimeByFrame() }
            profile.assertIsSelected()
            val destination = profile.fetchSemanticsNode().boundsInRoot.center.x
            val actual = indicator.fetchSemanticsNode().boundsInRoot.center.x
            assertTrue("Expected indicator at $destination after three frames, was $actual",
                actual > before && kotlin.math.abs(actual - destination) < 2f)
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    private fun label(id: Int) = compose.activity.getString(id)
}
