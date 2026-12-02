package com.kirito.ichiji

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KanjiBrowseTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun launcherBrowsesAllLevelsAndShowsCredits() {
        for ((level, count) in listOf(5 to 79, 4 to 166, 3 to 367, 2 to 367, 1 to 1232)) {
            val label = compose.activity.getString(R.string.catalog_level, level)
            compose.onNodeWithText(label).performClick()
            val total = compose.activity.resources.getQuantityString(R.plurals.catalog_count, count, count)
            compose.waitUntil(15_000) {
                compose.onAllNodesWithText(total).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNode(hasText(label)).assertIsSelected()
        }
        compose.onNodeWithText(compose.activity.getString(R.string.about_title)).performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.about_community_levels)).assertExists()
        compose.onNodeWithText(compose.activity.getString(R.string.catalog_back)).performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.catalog_level, 1)).assertIsSelected()
    }
}
