package com.kirito.ichiji

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kirito.ichiji.data.Bookmarks
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CatalogToolsTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before fun openHome() = compose.skipIntro()

    @Test
    fun searchOpensExistingDetailAndRemembersQueryOnBack() {
        click(R.string.redesign_search)
        val input = compose.onNode(hasSetTextAction())
        val result = resultFor("丁")

        for (query in listOf("丁", "4th calendar sign", "ひのと")) {
            input.performTextReplacement("ichiji-no-such-kanji")
            waitFor(hasText(label(R.string.search_empty)))
            input.performTextReplacement(query)
            waitFor(result)
        }
        compose.onNode(result).performClick()
        compose.onNodeWithText(label(R.string.kanji_detail_title)).assertExists()
        waitFor(hasText("JLPT N1"))
        click(R.string.stroke_play)
        waitFor(hasText(label(R.string.stroke_replay)))
        compose.onNodeWithContentDescription(compose.activity.getString(R.string.stroke_diagram, "丁")).assertExists()
        click(R.string.stroke_replay)
        waitFor(hasText(label(R.string.stroke_replay)))
        back()
        waitFor(hasSetTextAction() and hasText("ひのと"))
        waitFor(result)
    }

    @Test
    fun bookmarksPersistThroughRecreationAndCanBeRemovedFromSavedDetails() {
        val literal = "乙"
        val bookmarks = Bookmarks(compose.activity.applicationContext)
        val wasSaved = runBlocking { literal in bookmarks.literals.first() }
        try {
            runBlocking { bookmarks.setSaved(literal, false) }
            click(R.string.redesign_search)
            compose.onNode(hasSetTextAction()).performTextReplacement(literal)
            val card = resultFor(literal)
            waitFor(card)
            compose.onNode(card).performClick()
            waitFor(hasContentDescription(label(R.string.bookmark_add)) and isEnabled())
            compose.onNodeWithContentDescription(label(R.string.bookmark_add)).performScrollTo().performClick()
            waitFor(hasContentDescription(label(R.string.bookmark_remove)))

            compose.activityRule.scenario.recreate()
            waitFor(hasContentDescription(label(R.string.bookmark_remove)))
            back()
            back()
            compose.onNodeWithContentDescription(label(R.string.bookmarks_title)).performClick()
            waitFor(hasClickAction() and hasAnyAncestor(hasScrollToKeyAction()))
            compose.onNode(hasScrollToKeyAction()).performScrollToKey(literal)
            compose.onNode(card).performClick()
            compose.onNodeWithText(label(R.string.kanji_detail_title)).assertExists()
            waitFor(hasContentDescription(label(R.string.bookmark_remove)))
            compose.onNodeWithContentDescription(label(R.string.bookmark_remove)).performScrollTo().performClick()
            waitFor(hasContentDescription(label(R.string.bookmark_add)))
            assertFalse(runBlocking { literal in bookmarks.literals.first() })
            back()
            compose.waitUntil(15_000) { compose.onAllNodes(card).fetchSemanticsNodes().isEmpty() }
        } finally {
            runBlocking { bookmarks.setSaved(literal, wasSaved) }
        }
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        compose.waitUntil(15_000) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun click(id: Int) {
        compose.onNodeWithText(label(id)).performScrollTo().assertIsEnabled().performClick()
    }

    private fun back() {
        compose.onNodeWithContentDescription(label(R.string.back)).performClick()
    }

    private fun resultFor(literal: String) = hasClickAction() and !hasSetTextAction() and hasText(literal)

    private fun label(id: Int) = compose.activity.getString(id)
}
