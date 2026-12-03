package com.kirito.ichiji

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.compose
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkManager
import com.kirito.ichiji.data.AppSettings
import com.kirito.ichiji.data.reminders.DailyNotificationWork
import com.kirito.ichiji.data.reminders.dailySurfaces
import com.kirito.ichiji.domain.dailyKanjiDate
import com.kirito.ichiji.domain.displayMeanings
import com.kirito.ichiji.domain.nextNotificationTime
import com.kirito.ichiji.ui.widget.MediumKanjiWidget
import com.kirito.ichiji.ui.widget.SmallKanjiWidget
import com.kirito.ichiji.ui.widget.WideKanjiWidget
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DailySurfacesTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before fun openHome() = compose.skipIntro()

    @Test
    fun allWidgetSizesRenderTheSharedDailySelectionWithCustomRollover() {
        val context = compose.activity.applicationContext
        val settings = AppSettings(context)
        val previous = runBlocking { settings.preferences.first().changeTime }
        val changeTime = LocalTime.of(21, 37)
        try {
            runBlocking { settings.setChangeTime(changeTime) }
            checkWidgets(changeTime)
        } finally {
            runBlocking { settings.setChangeTime(previous) }
        }
    }

    private fun checkWidgets(changeTime: LocalTime) {
        val context = compose.activity.applicationContext
        val kanji = runBlocking {
            val date = dailyKanjiDate(ZonedDateTime.now(), changeTime)
            checkNotNull(context.dailySurfaces().dailyKanji().observe(flowOf(date)).first().kanji)
        }
        val widgets = listOf(
            SmallKanjiWidget() to DpSize(108.dp, 108.dp),
            MediumKanjiWidget() to DpSize(190.dp, 108.dp),
            WideKanjiWidget() to DpSize(260.dp, 108.dp)
        )
        for ((widget, size) in widgets) {
            val views = runBlocking { widget.compose(context, size = size) }
            compose.runOnIdle {
                val activity = compose.activity
                val rendered = views.apply(activity, FrameLayout(activity))
                val nodes = descendants(rendered).toList()
                val texts = nodes.filterIsInstance<TextView>().map { it.text.toString() }
                val level = context.getString(R.string.jlpt_level, kanji.level.number)
                assertTrue(texts.contains(kanji.literal))
                assertTrue(texts.contains(level))
                val meaning = kanji.displayMeanings().firstOrNull() ?: context.getString(R.string.meaning_unavailable)
                assertTrue(texts.any { it.startsWith(meaning) })
                assertTrue(nodes.any { node ->
                    val label = node.contentDescription ?: return@any false
                    label.contains(kanji.literal) && label.contains(meaning) && label.contains(level)
                })
            }
        }
    }

    @Test
    fun detailIntentOpensTheRequestedLiteralAndSurvivesRecreation() {
        val title = compose.activity.getString(R.string.kanji_detail_title)
        compose.activityRule.scenario.onActivity {
            it.startActivity(MainActivity.kanjiDetailIntent(it, "一"))
        }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("one").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(title).assertExists()
        compose.activityRule.scenario.recreate()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("one").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(title).assertExists()

        compose.activityRule.scenario.onActivity {
            it.startActivity(MainActivity.kanjiDetailIntent(it, "七"))
        }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("seven").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(title).assertExists()
    }

    @Test
    fun notificationOptInUpdatesOnePersistedScheduleAndOptOutCancelsIt() {
        val context = compose.activity.applicationContext
        val notification = context.dailySurfaces().notificationWork()
        val initial = runBlocking { notification.settings.first() }
        assumeFalse(initial.enabled)
        val manager = WorkManager.getInstance(context)
        fun activeWork() = manager.getWorkInfosForUniqueWork(DailyNotificationWork.WorkName)
            .get(10, TimeUnit.SECONDS).filterNot { it.state.isFinished }
        val now = ZonedDateTime.now()
        val time = now.plusHours(2).toLocalTime().withSecond(0).withNano(0)
        val updated = time.plusHours(1)
        try {
            runBlocking { notification.setTime(time) }
            assertTrue(activeWork().isEmpty())
            runBlocking { notification.setEnabled(true) }
            val first = activeWork().single()
            assertEquals(nextNotificationTime(now, time).toEpochMilli(), first.nextScheduleTimeMillis)
            runBlocking { notification.setTime(updated) }
            val rescheduled = activeWork().single()
            assertEquals(first.id, rescheduled.id)
            assertEquals(nextNotificationTime(now, updated).toEpochMilli(), rescheduled.nextScheduleTimeMillis)
            compose.activityRule.scenario.recreate()
            assertEquals(updated, runBlocking { notification.settings.first().time })
            runBlocking { notification.setEnabled(false) }
            assertTrue(activeWork().isEmpty())
        } finally {
            runBlocking {
                notification.setEnabled(false)
                notification.setTime(initial.time)
            }
        }
    }

    private fun descendants(view: View): Sequence<View> = sequence {
        yield(view)
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) yieldAll(descendants(view.getChildAt(index)))
        }
    }
}
