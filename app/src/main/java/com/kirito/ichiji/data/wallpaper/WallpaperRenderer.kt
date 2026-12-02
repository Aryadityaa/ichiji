package com.kirito.ichiji.data.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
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
        val (start, end) = when (style) {
            WallpaperStyle.INDIGO -> 0xff253963.toInt() to 0xff121b32.toInt()
            WallpaperStyle.FOREST -> 0xff244b3c.toInt() to 0xff102a21.toInt()
            WallpaperStyle.INK -> 0xff3d3d45.toInt() to 0xff16161b.toInt()
        }
        val metrics = context.resources.displayMetrics
        val shortSide = minOf(metrics.widthPixels, metrics.heightPixels).coerceAtLeast(1)
        val longSide = maxOf(metrics.widthPixels, metrics.heightPixels).coerceAtLeast(1)
        val scale = minOf(1.0, 2560.0 / longSide)
        val width = (shortSide * scale).roundToInt().coerceAtLeast(1)
        val height = (longSide * scale).roundToInt().coerceAtLeast(1)
        val font = context.resources.getFont(R.font.noto_sans_jp_regular)
        val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = width * 0.42f
        }
        val meaning = kanji.displayMeanings()
            .joinToString(context.getString(R.string.catalog_list_separator))
            .ifEmpty { context.getString(R.string.meaning_unavailable) }
        val meaningPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font
            color = 0xffdce8ff.toInt()
            textSize = width * 0.047f
        }
        val meaningWidth = (width * 0.78f).roundToInt().coerceAtLeast(1)
        val layout = StaticLayout.Builder.obtain(meaning, 0, meaning.length, meaningPaint, meaningWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(4)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()

        return createBitmap(width, height).also { bitmap ->
            val canvas = Canvas(bitmap)
            val backdrop = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    start, end, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backdrop)
            val bounds = Rect()
            glyphPaint.getTextBounds(kanji.literal, 0, kanji.literal.length, bounds)
            canvas.drawText(kanji.literal, width / 2f, height * 0.49f - bounds.exactCenterY(), glyphPaint)
            canvas.translate((width - meaningWidth) / 2f, height * 0.64f)
            layout.draw(canvas)
        }
    }
}
