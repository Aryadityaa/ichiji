package com.kirito.ichiji.data.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.os.SystemClock
import android.util.Log
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.graphics.createBitmap
import com.kirito.ichiji.R
import com.kirito.ichiji.data.WallpaperStyle
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.domain.displayMeanings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.math.roundToInt

internal class WallpaperRenderer @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    fun render(kanji: Kanji, style: WallpaperStyle = WallpaperStyle.INDIGO): Bitmap {
        val (width, height) = dimensions()
        return render(kanji, style, width, height)
    }

    fun dimensions(): Pair<Int, Int> {
        val metrics = context.resources.displayMetrics
        val shortSide = minOf(metrics.widthPixels, metrics.heightPixels).coerceAtLeast(1)
        val longSide = maxOf(metrics.widthPixels, metrics.heightPixels).coerceAtLeast(1)
        val scale = minOf(1.0, 2560.0 / longSide)
        val width = (shortSide * scale).roundToInt().coerceAtLeast(1)
        val height = (longSide * scale).roundToInt().coerceAtLeast(1)
        return width to height
    }

    private val font by lazy { context.resources.getFont(R.font.noto_sans_jp_regular) }

    fun render(kanji: Kanji, style: WallpaperStyle, width: Int, height: Int): Bitmap {
        val start = SystemClock.elapsedRealtimeNanos()
        val ink = if (style.usesLightInk()) Color.WHITE else 0xff181820.toInt()
        val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font
            color = ink
            textAlign = Paint.Align.CENTER
            textSize = width * 0.42f
        }
        val meaning = kanji.displayMeanings()
            .joinToString(context.getString(R.string.catalog_list_separator))
            .ifEmpty { context.getString(R.string.meaning_unavailable) }
        val meaningPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font
            color = ink
            textSize = width * if (style == WallpaperStyle.INDIGO) .041f else .047f
        }
        val meaningWidth = (width * 0.78f).roundToInt().coerceAtLeast(1)
        val layout = StaticLayout.Builder.obtain(meaning, 0, meaning.length, meaningPaint, meaningWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(4)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()

        return createBitmap(width, height).also { bitmap ->
            val canvas = Canvas(bitmap)
            canvas.drawScenery(style, width.toFloat(), height.toFloat(), 31 * kanji.literal.hashCode() + style.name.hashCode())
            val bounds = Rect()
            glyphPaint.getTextBounds(kanji.literal, 0, kanji.literal.length, bounds)
            canvas.drawText(kanji.literal, width / 2f, height * 0.49f - bounds.exactCenterY(), glyphPaint)
            canvas.translate((width - meaningWidth) / 2f, height * .65f)
            if (style == WallpaperStyle.INDIGO && layout.lineCount == 1 && meaning.all { it in ' '..'~' } &&
                meaningPaint.measureText(meaning) + meaning.length * width * .004f <= meaningWidth) {
                val tracking = width * .004f
                val textWidth = meaningPaint.measureText(meaning) + (meaning.length - 1) * tracking
                val positions = FloatArray(meaning.length * 2)
                val widths = FloatArray(meaning.length)
                meaningPaint.getTextWidths(meaning, widths)
                var x = (meaningWidth - textWidth) / 2f
                widths.forEachIndexed { index, advance ->
                    positions[index * 2] = x
                    positions[index * 2 + 1] = layout.getLineBaseline(0).toFloat()
                    x += advance + tracking
                }
                @Suppress("DEPRECATION")
                canvas.drawPosText(meaning, positions, meaningPaint)
            } else layout.draw(canvas)
            Log.d("WallpaperRenderer", "${style.name} ${width}x$height ${(SystemClock.elapsedRealtimeNanos() - start) / 1_000_000.0} ms")
        }
    }
}
