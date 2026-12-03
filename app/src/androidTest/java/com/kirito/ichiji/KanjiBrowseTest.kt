package com.kirito.ichiji

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KanjiBrowseTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before fun openHome() = compose.skipIntro()

    @Test
    fun launcherBrowsesAllLevelsAndShowsCredits() {
        compose.onNodeWithText(label(R.string.redesign_learn)).performClick()
        compose.onNodeWithText(label(R.string.browse_all)).performScrollTo().performClick()
        for ((level, count) in listOf(5 to 79, 4 to 166, 3 to 367, 2 to 367, 1 to 1232)) {
            val label = compose.activity.getString(R.string.catalog_level, level)
            compose.onNodeWithText(label).performClick()
            val total = compose.activity.resources.getQuantityString(R.plurals.catalog_count, count, count)
            compose.waitUntil(15_000) {
                compose.onAllNodesWithText(total).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNode(hasText(label)).assertIsSelected()
        }
        compose.onNodeWithContentDescription(compose.activity.getString(R.string.about_title)).performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.about_community_levels)).assertExists()
        compose.onNodeWithContentDescription(label(R.string.back)).performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.catalog_level, 1)).assertIsSelected()
    }

    @Test
    fun homeAndBrowseOpenDetailsAndHideRadicalNotes() {
        val dailyCard = hasClickAction() and hasText(label(R.string.today_title))
        compose.waitUntil(15_000) { compose.onAllNodes(dailyCard).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(dailyCard).performClick()
        compose.onNodeWithText(label(R.string.kanji_detail_title)).assertExists()
        compose.onNodeWithContentDescription(label(R.string.back)).performClick()
        compose.waitUntil(15_000) { compose.onAllNodes(dailyCard).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(label(R.string.redesign_learn)).performClick()
        compose.onNodeWithText(label(R.string.browse_all)).performScrollTo().performClick()
        compose.onNodeWithText(label(R.string.catalog_title)).assertExists()

        val oneCard = hasClickAction() and hasText("一")
        compose.waitUntil(15_000) { compose.onAllNodes(oneCard).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(oneCard).performScrollTo().performClick()
        compose.onNodeWithText(label(R.string.kanji_detail_title)).assertExists()
        compose.waitUntil(15_000) {
            compose.onAllNodesWithText("JLPT N5").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("one").assertExists()
        compose.onNodeWithText("one radical", substring = true).assertDoesNotExist()
        compose.onNodeWithContentDescription(label(R.string.back)).performClick()
        compose.onNodeWithText(label(R.string.catalog_title)).assertExists()
    }

    @Test
    fun activeLevelSelectionSurvivesActivityRecreation() {
        compose.onNodeWithText(label(R.string.redesign_profile)).performClick()
        compose.onNodeWithText(label(R.string.pass3_study_settings)).performScrollTo().performClick()
        val options = hasContentDescription("JLPT N", substring = true)
        compose.waitUntil(15_000) { compose.onAllNodes(options and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        val available = compose.onAllNodes(options and isEnabled()).fetchSemanticsNodes()
        val option = available.first()
        val name = option.config[SemanticsProperties.ContentDescription].single()
        val target = hasContentDescription(name)
        val wasSelected = option.config[SemanticsProperties.Selected]
        val chip = compose.onNode(target)

        chip.performScrollTo().performClick()
        try {
            waitForSelection(target, !wasSelected)
            compose.activityRule.scenario.recreate()
            waitForSelection(target, !wasSelected)
        } finally {
            chip.performScrollTo().performClick()
            waitForSelection(target, wasSelected)
        }
    }

    private fun waitForSelection(target: SemanticsMatcher, selected: Boolean) {
        compose.waitUntil(15_000) {
            compose.onAllNodes(target).fetchSemanticsNodes().singleOrNull()
                ?.config?.getOrNull(SemanticsProperties.Selected) == selected
        }
    }

    private fun label(id: Int) = compose.activity.getString(id)
}
