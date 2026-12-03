package com.kirito.ichiji

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kirito.ichiji.ui.components.PastelCard
import com.kirito.ichiji.ui.components.ScreenScaffold
import com.kirito.ichiji.ui.components.SettingsRow
import com.kirito.ichiji.ui.home.RouteTopBar
import com.kirito.ichiji.ui.redesign.BottomTabs
import com.kirito.ichiji.ui.redesign.MainTab
import com.kirito.ichiji.ui.theme.IchijiTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PolishTypographyTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @OptIn(ExperimentalTestApi::class)
    @Test fun cardAndTabLabelsFitAtEveryRequestedFontScale() {
        for (scale in listOf(1f, 1.5f, 2f)) {
            for (dark in listOf(false, true)) {
                compose.activityRule.scenario.onActivity { activity ->
                    activity.setContent {
                        DeviceConfigurationOverride(
                            DeviceConfigurationOverride.ForcedSize(DpSize(320.dp, 480.dp)) then
                                DeviceConfigurationOverride.FontScale(scale)
                        ) {
                            IchijiTheme(darkTheme = dark) {
                                ScreenScaffold(
                                    topBar = { RouteTopBar(R.string.redesign_write, goBack = {}) },
                                    bottomBar = { BottomTabs(MainTab.HOME) {} }
                                ) { padding ->
                                    Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(20.dp)) {
                                        PastelCard(Modifier.fillMaxWidth()) {
                                            Text(stringResource(R.string.redesign_search), style = MaterialTheme.typography.bodyLarge)
                                        }
                                        SettingsRow(stringResource(R.string.redesign_study_backup), icon = R.drawable.symbol_tune)
                                    }
                                }
                            }
                        }
                    }
                }
                for (id in listOf(R.string.redesign_search, R.string.redesign_write, R.string.redesign_study_backup) + MainTab.entries.map(MainTab::label)) {
                    val node = compose.onNodeWithText(compose.activity.getString(id), useUnmergedTree = true)
                    if (id == R.string.redesign_search || id == R.string.redesign_study_backup) node.performScrollTo()
                    node.assertIsDisplayed()
                    val results = mutableListOf<TextLayoutResult>()
                    node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
                    val layout = results.single()
                    val message = "${compose.activity.getString(id)} at ${scale}x, dark=$dark: " +
                        "${layout.size}, paragraph ${layout.multiParagraph.width}×${layout.multiParagraph.height}, " +
                        "${layout.layoutInput.constraints}, ${layout.lineCount} lines"
                    assertEquals(message, scale, layout.layoutInput.density.fontScale, 0.01f)
                    assertFalse(message, layout.multiParagraph.didExceedMaxLines)
                    // Compose's semantics rebuilds the paragraph at the maximum cell width.
                    // Compare the visible lines rather than treating its full canvas as text.
                    for (line in 0 until layout.lineCount) {
                        val lineWidth = layout.getLineRight(line) - layout.getLineLeft(line)
                        assertTrue(message, lineWidth <= layout.size.width + 1f)
                    }
                    assertTrue(message, layout.getLineBottom(layout.lineCount - 1) <= layout.size.height + 1f)
                    assertTrue(message, node.fetchSemanticsNode().boundsInRoot.height + 1f >= layout.size.height)
                }
            }
        }
    }
}
