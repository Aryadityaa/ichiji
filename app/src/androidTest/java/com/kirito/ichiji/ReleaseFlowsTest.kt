package com.kirito.ichiji

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kirito.ichiji.data.AppSettings
import com.kirito.ichiji.ui.settings.SettingsViewModel
import com.kirito.ichiji.ui.learning.QuizSession
import com.kirito.ichiji.ui.learning.StudyViewModel
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReleaseFlowsTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before fun openHome() = compose.skipIntro()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun gradeReviewAndQuizThenRestoreEarlierProgressFromSettings() {
        val activity = compose.activity
        val context = activity.applicationContext
        val settings = AppSettings(context)
        val initialLimits = runBlocking { settings.preferences.first().limits }
        val original = File.createTempFile("original-progress", ".json", context.cacheDir)
        val empty = File.createTempFile("empty-progress", ".json", context.cacheDir)
        val restored = File.createTempFile("restored-progress", ".json", context.cacheDir)
        val verification = File.createTempFile("verified-progress", ".json", context.cacheDir)
        empty.writeText("""{"version":1,"learning":[],"studyDays":[]}""")
        try {
            waitFor(label(R.string.today_title))
            compose.onNodeWithText(label(R.string.redesign_profile)).performClick()
            click(R.string.pass3_backup_restore)
            export(original)
            import(empty)
            runBlocking {
                settings.setLimit(newCards = true, value = 10)
                settings.setLimit(newCards = false, value = 50)
            }
            back()

            compose.onNodeWithText(label(R.string.redesign_home)).performClick()
            click(R.string.review_title)
            click(R.string.review_start)
            click(R.string.review_reveal)
            click(R.string.review_good)
            click(R.string.study_finish)
            waitFor(context.resources.getQuantityString(R.plurals.review_summary, 1, 1))
            back()

            compose.onNodeWithText(label(R.string.redesign_learn)).performClick()
            click(R.string.quiz_title)
            click(R.string.quiz_kanji_meaning)
            val model = compose.runOnIdle { ViewModelProvider(activity)[StudyViewModel::class.java] }
            compose.waitUntil(15_000) { model.quiz.value is QuizSession }
            val answer = compose.runOnIdle {
                requireNotNull((model.quiz.value as QuizSession).question).correct
            }
            compose.onNodeWithText(answer).performScrollTo().performClick()
            waitFor(label(R.string.quiz_next))
            click(R.string.study_finish)
            waitFor(context.getString(R.string.quiz_summary, 1, 1))
            back()

            compose.onNodeWithText(label(R.string.redesign_profile)).performClick()
            click(R.string.pass3_backup_restore)
            export(restored)
            import(empty)
            back()
            compose.onNodeWithText(label(R.string.progress_title)).performClick()
            click(R.string.redesign_jlpt_progress)
            waitFor(context.resources.getQuantityString(R.plurals.streak_current, 0, 0))
            back()
            compose.onNodeWithText(label(R.string.redesign_profile)).performClick()
            click(R.string.pass3_backup_restore)
            import(restored)
            export(verification)
            assertEquals(restored.readText(), verification.readText())
            back()
            compose.onNodeWithText(label(R.string.progress_title)).performClick()
            click(R.string.redesign_jlpt_progress)
            waitFor(context.resources.getQuantityString(R.plurals.streak_current, 1, 1))
        } finally {
            runBlocking {
                settings.setLimit(newCards = true, value = initialLimits.newCards)
                settings.setLimit(newCards = false, value = initialLimits.reviews)
            }
            try {
                if (original.length() > 0) {
                    val model = compose.runOnIdle { ViewModelProvider(activity)[SettingsViewModel::class.java] }
                    runBlocking { model.backupBusy.first { !it } }
                    compose.runOnIdle { model.importProgress(Uri.fromFile(original)) }
                    runBlocking { model.backupBusy.first { !it } }
                    assertEquals(R.string.backup_imported, model.backupMessage.value)
                }
            } finally {
                listOf(original, empty, restored, verification).forEach { it.delete() }
            }
        }
    }

    private fun export(file: File) {
        pick(Intent.ACTION_CREATE_DOCUMENT, file) { click(R.string.backup_export) }
        waitFor(label(R.string.backup_exported))
    }

    private fun import(file: File) {
        click(R.string.backup_import)
        waitFor(label(R.string.backup_replace_title))
        pick(Intent.ACTION_OPEN_DOCUMENT, file) {
            compose.onNodeWithText(label(R.string.backup_choose_file)).assertIsDisplayed().performClick()
        }
        waitFor(label(R.string.backup_imported))
    }

    private fun pick(action: String, file: File, launch: () -> Unit) {
        val result = Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(Uri.fromFile(file)))
        val filter = IntentFilter(action).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            addDataType("*/*")
        }
        val monitor = instrumentation.addMonitor(filter, result, true)
        try {
            launch()
            compose.waitUntil(10_000) { monitor.hits == 1 }
        } finally {
            instrumentation.removeMonitor(monitor)
        }
    }

    private fun waitFor(text: String) {
        compose.waitUntil(15_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().size == 1 }
    }

    private fun click(id: Int) {
        waitFor(label(id))
        compose.onNodeWithText(label(id)).performScrollTo().assertIsDisplayed().performClick()
    }

    private fun back() = compose.onNodeWithContentDescription(label(R.string.back)).performClick()

    private fun label(id: Int) = compose.activity.getString(id)
}
