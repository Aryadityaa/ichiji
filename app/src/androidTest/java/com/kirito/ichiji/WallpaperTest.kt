package com.kirito.ichiji

import android.app.WallpaperManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.state.ToggleableState
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkManager
import com.kirito.ichiji.data.WallpaperStyle
import com.kirito.ichiji.data.reminders.dailySurfaces
import com.kirito.ichiji.data.wallpaper.DailyWallpaperEntryPoint
import com.kirito.ichiji.data.wallpaper.DailyWallpaperWork
import com.kirito.ichiji.data.wallpaper.WallpaperRenderer
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.domain.nextWallpaperRollover
import dagger.hilt.android.EntryPointAccessors
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WallpaperTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before fun openHome() = compose.skipIntro()

    @Test
    fun homeOptInEnqueuesOneRolloverAndOptOutCancelsIt() {
        val context = compose.activity.applicationContext
        val platform = WallpaperManager.getInstance(context)
        assumeTrue(platform.isWallpaperSupported && platform.isSetWallpaperAllowed)
        val manager = WorkManager.getInstance(context)
        val coordinator = EntryPointAccessors.fromApplication<DailyWallpaperEntryPoint>(context).dailyWallpaperWork()
        fun activeWork() = manager.getWorkInfosForUniqueWork(DailyWallpaperWork.WorkName)
            .get(10, TimeUnit.SECONDS).filterNot { it.state.isFinished }
        // Preserve an existing opt-in if instrumentation is started on a device with user data.
        assumeTrue(activeWork().isEmpty())
        val toggle = hasText(context.getString(R.string.wallpaper_daily_toggle)) and isToggleable()
        val switch = compose.onNode(toggle)
        fun waitForSwitch(state: ToggleableState) = compose.waitUntil(10_000) {
            compose.onAllNodes(toggle and isEnabled()).fetchSemanticsNodes()
                .any { it.config[SemanticsProperties.ToggleableState] == state }
        }
        compose.onNodeWithText(context.getString(R.string.redesign_wallpaper)).performClick()
        compose.onNodeWithText(context.getString(R.string.redesign_apply)).assertExists()
        waitForSwitch(ToggleableState.Off)
        switch.performScrollTo().assertIsOff()
        try {
            switch.performClick()
            compose.waitUntil(10_000) { activeWork().isNotEmpty() }
            val scheduled = activeWork().single()
            val changeTime = runBlocking { context.dailySurfaces().calendar().changeTime() }
            assertEquals(nextWallpaperRollover(ZonedDateTime.now(), changeTime).toInstant().toEpochMilli(),
                scheduled.nextScheduleTimeMillis)
            runBlocking { assertNull(coordinator.setEnabled(true)) }
            assertEquals(scheduled.id, activeWork().single().id)
            compose.activityRule.scenario.recreate()
            waitForSwitch(ToggleableState.On)
            switch.performScrollTo().assertIsOn().performClick()
            compose.waitUntil(10_000) { activeWork().isEmpty() }
            waitForSwitch(ToggleableState.Off)
            switch.assertIsOff()
        } finally {
            if (activeWork().isNotEmpty()) runBlocking { coordinator.setEnabled(false) }
        }
    }

    @Test
    fun offlineRendererDrawsTheGlyphAndOmitsTheRadicalNote() {
        val context = compose.activity.applicationContext
        val renderer = WallpaperRenderer(context)
        // These are the first two entries in the bundled catalog.
        val one = Kanji("一", JlptLevel.N5, 1, listOf("one", "one radical (no.1)"),
            listOf("イチ", "イツ"), listOf("ひと-", "ひと.つ"))
        val seven = Kanji("七", JlptLevel.N5, 2, listOf("seven"), listOf("シチ"),
            listOf("なな", "なな.つ", "なの"))
        val original = renderer.render(one)
        val cleaned = renderer.render(one.copy(meanings = listOf("one")))
        val other = renderer.render(seven)
        val forest = renderer.render(one, WallpaperStyle.FOREST)
        val ink = renderer.render(one, WallpaperStyle.INK)
        try {
            assertFalse(original.sameAs(forest))
            assertFalse(forest.sameAs(ink))
            assertTrue(original.height >= original.width)
            assertTrue(original.height <= 2560)
            assertTrue(original.sameAs(cleaned))
            assertFalse(original.sameAs(other))
        } finally {
            original.recycle()
            cleaned.recycle()
            other.recycle()
            forest.recycle()
            ink.recycle()
        }
    }
}
