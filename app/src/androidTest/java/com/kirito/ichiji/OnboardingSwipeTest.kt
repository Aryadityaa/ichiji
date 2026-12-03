package com.kirito.ichiji

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.ui.motion.LocalPolishMotion
import com.kirito.ichiji.ui.redesign.OnboardingPages
import com.kirito.ichiji.ui.redesign.OnboardingTranslation
import com.kirito.ichiji.ui.theme.IchijiTheme
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class OnboardingSwipeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before fun showOnboarding() {
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                IchijiTheme {
                    CompositionLocalProvider(LocalPolishMotion provides true) {
                        OnboardingPages("", {}, setOf(JlptLevel.N5), {}, true, {}, 480, {}, "", {}, {})
                    }
                }
            }
        }
    }

    @Test fun allSettledContentFitsInsideTheScreen() {
        for (page in 0..3) {
            val pageTag = hasTestTag("onboarding_page_$page")
            compose.onNode(pageTag).assertIsDisplayed()
            val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
            val content = compose.onAllNodes(pageTag or hasAnyAncestor(pageTag), useUnmergedTree = true)
                .fetchSemanticsNodes()
            assertTrue(content.isNotEmpty())
            content.forEach { node ->
                val origin = node.positionInRoot
                assertTrue("$page node ${node.id} extends past $root at $origin (${node.size})",
                    origin.x >= root.left - 1 && origin.x + node.size.width <= root.right + 1 &&
                        origin.y >= root.top - 1 && origin.y + node.size.height <= root.bottom + 1)
            }
            if (page < 3) swipeNext()
        }
    }

    @Test fun translatedLayersResetAfterEachSwipe() {
        repeat(3) {
            swipeNext()
            val layers = compose.onAllNodes(SemanticsMatcher.keyIsDefined(OnboardingTranslation), useUnmergedTree = true)
                .fetchSemanticsNodes()
            assertTrue(layers.isNotEmpty())
            layers.forEach { node -> assertTrue(node.config[OnboardingTranslation] == 0f) }
        }
    }

    private fun swipeNext() {
        compose.onNodeWithTag("onboarding_pager").performTouchInput { swipeLeft() }
        compose.waitForIdle()
    }
}
