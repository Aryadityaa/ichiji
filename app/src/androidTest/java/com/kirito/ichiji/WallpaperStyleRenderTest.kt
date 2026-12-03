package com.kirito.ichiji

import android.os.SystemClock
import android.util.Log
import androidx.core.graphics.ColorUtils
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kirito.ichiji.data.WallpaperStyle
import com.kirito.ichiji.data.wallpaper.WallpaperRenderer
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.Kanji
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WallpaperStyleRenderTest {
    @Test fun everyStyleKeepsTheClockBandReadableAndRendersDeterministically() {
        val renderer = WallpaperRenderer(InstrumentationRegistry.getInstrumentation().targetContext)
        // Bundled N5 catalog entry.
        val kanji = Kanji("一", JlptLevel.N5, 1, listOf("one"), listOf("イチ", "イツ"), listOf("ひと-", "ひと.つ"))
        WallpaperStyle.entries.forEach { style ->
            val width = 120
            val height = 267
            val bandHeight = height * 3 / 10
            val pixels = IntArray(width * bandHeight)
            val first = renderer.render(kanji, style, width, height)
            val second = renderer.render(kanji, style, width, height)
            try {
                first.getPixels(pixels, 0, width, 0, 0, width, bandHeight)
                val average = pixels.map(ColorUtils::calculateLuminance).average()
                assertTrue("$style top-band luminance was $average", average in .12.. .30)
                assertTrue("$style rendered differently with the same inputs", first.sameAs(second))
            } finally {
                first.recycle()
                second.recycle()
            }
            val timings = List(5) {
                val start = SystemClock.elapsedRealtimeNanos()
                renderer.render(kanji, style, 1080, 2400).recycle()
                (SystemClock.elapsedRealtimeNanos() - start) / 1_000_000.0
            }.sorted()
            Log.i("WallpaperPass3", "${style.name} 1080x2400 median=${timings[2]} ms, luminance=${pixels.map(ColorUtils::calculateLuminance).average()}")
        }
    }
}
