package com.kirito.ichiji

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
class StudyNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before fun openHome() = compose.skipIntro()

    @Test
    fun homeOpensReviewQuizModesAndProgress() {
        click(R.string.review_title)
        waitFor(label(R.string.review_start))
        back()

        compose.onNodeWithText(label(R.string.redesign_learn)).performClick()
        click(R.string.quiz_title)
        waitFor(label(R.string.quiz_kanji_meaning))
        compose.onNodeWithText(label(R.string.quiz_kanji_reading)).assertExists()
        compose.onNodeWithText(label(R.string.quiz_meaning_kanji)).assertExists()
        back()

        compose.onNodeWithText(label(R.string.progress_title)).performClick()
        click(R.string.redesign_jlpt_progress)
        waitFor(compose.activity.getString(R.string.jlpt_level, 1))
        compose.onNodeWithText(label(R.string.streak_title)).assertExists()
        waitForStreaks()
        for (level in 5 downTo 1) {
            compose.onNodeWithText(compose.activity.getString(R.string.jlpt_level, level)).assertExists()
        }
    }

    private fun waitFor(text: String) {
        compose.waitUntil(15_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun waitForStreaks() {
        val resources = compose.activity.resources
        for (id in listOf(R.plurals.streak_current, R.plurals.streak_longest)) {
            val prefix = resources.getQuantityString(id, 0, 0).substringBefore("0").trimEnd()
            compose.waitUntil(15_000) {
                compose.onAllNodesWithText(prefix, substring = true).fetchSemanticsNodes().isNotEmpty()
            }
        }
    }

    private fun click(id: Int) {
        compose.onNodeWithText(label(id)).performScrollTo().performClick()
    }

    private fun back() {
        compose.onNodeWithContentDescription(label(R.string.back)).performClick()
    }

    private fun label(id: Int) = compose.activity.getString(id)
}
