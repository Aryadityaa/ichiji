package com.kirito.ichiji.data.wallpaper

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import com.kirito.ichiji.data.WallpaperStyle
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal fun WallpaperStyle.usesLightInk() = when (this) {
    WallpaperStyle.INK, WallpaperStyle.SAKURA_NIGHT, WallpaperStyle.AURORA, WallpaperStyle.MOONRISE -> true
    else -> false
}

internal fun Canvas.drawScenery(style: WallpaperStyle, width: Float, height: Float, seed: Int) {
    val sky = when (style) {
        WallpaperStyle.INDIGO -> intArrayOf(0xff717f8c.toInt(), 0xff84919c.toInt(), 0xfff8eee2.toInt())
        WallpaperStyle.FOREST -> intArrayOf(0xff876d7c.toInt(), 0xff986d85.toInt(), 0xfff8c5ab.toInt())
        WallpaperStyle.INK -> intArrayOf(0xff6b6871.toInt(), 0xff686571.toInt(), 0xff101016.toInt())
        WallpaperStyle.PAPER -> intArrayOf(0xff877969.toInt(), 0xff968471.toInt(), 0xfff6e9cc.toInt())
        WallpaperStyle.SAKURA_NIGHT -> intArrayOf(0xff646d95.toInt(), 0xff67688e.toInt(), 0xff161832.toInt())
        WallpaperStyle.AURORA -> intArrayOf(0xff547d80.toInt(), 0xff56707d.toInt(), 0xff302147.toInt())
        WallpaperStyle.MOONRISE -> intArrayOf(0xff627590.toInt(), 0xff657386.toInt(), 0xff182637.toInt())
        WallpaperStyle.TORII_DAWN -> intArrayOf(0xff88768a.toInt(), 0xff947887.toInt(), 0xffeebfa9.toInt())
        WallpaperStyle.ZEN_GARDEN -> intArrayOf(0xff887b68.toInt(), 0xff938571.toInt(), 0xffe9d6b6.toInt())
        WallpaperStyle.SEIGAIHA_WAVES -> intArrayOf(0xff5c7890.toInt(), 0xff648194.toInt(), 0xffbadddf.toInt())
        WallpaperStyle.BAMBOO_MIST -> intArrayOf(0xff607e6e.toInt(), 0xff708779.toInt(), 0xffccd8b5.toInt())
    }
    val checkpoint = save()
    scale(width, width)
    val scene = WallpaperScene(this, height / width, Random(seed))
    scene.draw(style, sky)
    restoreToCount(checkpoint)
}

private class WallpaperScene(private val canvas: Canvas, private val height: Float, private val random: Random) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val path = Path()

    private fun solid(argb: Long) {
        paint.shader = null
        paint.color = argb.toInt()
        paint.style = Paint.Style.FILL
    }

    private fun gradient(top: Long, bottom: Long, start: Float, end: Float) {
        paint.color = -1
        paint.shader = LinearGradient(0f, height * start, 0f, height * end,
            top.toInt(), bottom.toInt(), Shader.TileMode.CLAMP)
    }

    fun draw(style: WallpaperStyle, sky: IntArray) {
        paint.shader = LinearGradient(0f, 0f, 0f, height, sky,
            floatArrayOf(0f, .30f, .72f), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, 1f, height, paint)
        paint.shader = null
        val lower = canvas.save()
        canvas.clipRect(0f, height * .30f, 1f, height)
        when (style) {
            WallpaperStyle.INDIGO -> minimal()
            WallpaperStyle.FOREST -> {
                glow(.73f, .80f, .16f, 0xffffe1ab)
                hill(0xff88576e, .81f, .95f, .92f, .95f)
                hill(0xff603d56, .91f, .98f, .93f, .976f)
            }
            WallpaperStyle.INK -> {
                hill(0xff45444d, .80f, .99f, .85f, .93f)
                hill(0xff25252d, .89f, .98f, .94f, .98f)
            }
            WallpaperStyle.PAPER -> grain(2200, 0x22644e35, 0x28ffffff)
            WallpaperStyle.SAKURA_NIGHT -> sakura()
            WallpaperStyle.AURORA -> aurora()
            WallpaperStyle.MOONRISE -> moonrise()
            WallpaperStyle.TORII_DAWN -> torii()
            WallpaperStyle.ZEN_GARDEN -> garden()
            WallpaperStyle.SEIGAIHA_WAVES -> waves()
            WallpaperStyle.BAMBOO_MIST -> bamboo()
        }
        canvas.restoreToCount(lower)
    }

    private fun grain(count: Int, shade: Long, highlight: Long) {
        repeat(count) { index ->
            solid(if (index % 2 == 0) shade else highlight)
            canvas.drawCircle(random.nextFloat(), height * random.nextFloat(), .0005f + random.nextFloat() * .0008f, paint)
        }
    }

    private fun minimal() {
        grain(8000, 0x14566975, 0x22ffffff)
        solid(0x3884909b)
        paint.style = Paint.Style.STROKE
        val centerY = height * .49f
        repeat(52) { index ->
            val angle = index * 6f
            val radius = .333f + sin(index * .18f) * .006f
            paint.strokeWidth = .001f + .006f * sin(index * Math.PI / 52).toFloat()
            canvas.drawArc(.5f - radius, centerY - radius, .5f + radius, centerY + radius,
                angle + 25f, 6.15f, false, paint)
        }
        solid(0x55717d88)
        paint.strokeWidth = .001f
        canvas.drawLine(.40f, height * .625f, .60f, height * .625f, paint)
    }

    private fun glow(x: Float, y: Float, radius: Float, color: Long, core: Float = .35f) {
        solid(0xffffffff)
        paint.shader = RadialGradient(x, height * y, radius,
            intArrayOf(color.toInt(), color.toInt(), (color and 0xffffff).toInt()),
            floatArrayOf(0f, core, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(x, height * y, radius, paint)
        paint.shader = null
    }

    private fun hill(color: Long, peak: Float, left: Float, right: Float, base: Float) {
        solid(color)
        path.rewind()
        path.moveTo(0f, height * base)
        path.cubicTo(.24f, height * left, .42f, height * peak, .50f, height * peak)
        path.cubicTo(.61f, height * peak, .77f, height * right, 1f, height * base)
        path.lineTo(1f, height)
        path.lineTo(0f, height)
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun sakura() {
        glow(.80f, .43f, .115f, 0x80dce0ff)
        solid(0xffeee5fc)
        canvas.drawCircle(.80f, height * .43f, .052f, paint)
        solid(0xff101326)
        paint.style = Paint.Style.STROKE
        repeat(4) { index ->
            path.rewind()
            path.moveTo(1.03f, height * (.91f + .02f * index))
            path.quadTo(.84f, height * .88f, .69f - .045f * index, height * (.74f + .043f * index))
            paint.strokeWidth = .024f - .005f * index
            canvas.drawPath(path, paint)
        }
        repeat(44) {
            val x = random.nextFloat()
            val y = .36f + random.nextFloat() * .59f
            if (x in .18f.. .82f && y < .70f) return@repeat
            solid(if (it % 2 == 0) 0x99f6a9ce else 0x80c693c5)
            val radius = .003f + random.nextFloat() * .012f
            canvas.save()
            canvas.rotate(random.nextFloat() * 160, x, height * y)
            canvas.drawOval(x - radius, height * y - radius * .42f, x + radius, height * y + radius * .42f, paint)
            canvas.restore()
        }
    }

    private fun aurora() {
        repeat(3) { ribbon ->
            repeat(10) { index ->
                val x = index / 9f
                val y = .78f + ribbon * .041f + sin(x * 5f + ribbon * .6f) * .061f
                val color = when (ribbon) {
                    0 -> 0x3974f4daL
                    1 -> 0x405f98efL
                    else -> 0x528e65dfL
                }
                glow(x, y, .19f + .055f * ribbon, color, .05f)
            }
        }
    }

    private fun moonrise() {
        solid(0xaad6e6ff)
        repeat(66) {
            val x = random.nextFloat()
            val y = .31f + random.nextFloat() * .55f
            if (x < .21f || x > .79f || y > .70f)
                canvas.drawCircle(x, y * height, .001f + random.nextFloat() * .002f, paint)
        }
        glow(.51f, .80f, .23f, 0x68c8ddfd)
        solid(0xffdedff1)
        canvas.drawCircle(.51f, height * .80f, .107f, paint)
        hill(0xff526481, .83f, .89f, .82f, .91f)
        hill(0xff344761, .89f, .99f, .86f, .97f)
        glow(.28f, .93f, .39f, 0x44d4e2f5)
        hill(0xff242f48, .95f, 1f, .94f, .985f)
    }

    private fun torii() {
        val water = height * .89f
        gradient(0xffc69aa6, 0xff827b9b, .89f, 1f)
        canvas.drawRect(0f, water, 1f, height, paint)
        canvas.save()
        canvas.translate(0f, water)
        gate(0xff463246)
        canvas.scale(1f, -.54f)
        gate(0x65463246)
        canvas.restore()
        solid(0x76ffe0c5)
        paint.strokeWidth = .002f
        repeat(17) {
            val x = random.nextFloat()
            val y = height * (.90f + random.nextFloat() * .085f)
            canvas.drawLine(x, y, x + .07f, y, paint)
        }
    }

    private fun gate(color: Long) {
        solid(color)
        canvas.drawRect(.39f, -.22f, .415f, 0f, paint)
        canvas.drawRect(.585f, -.22f, .61f, 0f, paint)
        canvas.drawRect(.35f, -.145f, .65f, -.123f, paint)
        canvas.drawRect(.479f, -.22f, .521f, -.142f, paint)
        path.rewind()
        path.moveTo(.30f, -.242f)
        path.quadTo(.50f, -.216f, .70f, -.242f)
        path.lineTo(.68f, -.205f)
        path.quadTo(.50f, -.185f, .32f, -.205f)
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun garden() {
        val y = height * .90f
        repeat(13) { index ->
            val r = .09f + index * .033f
            solid(0x456b5742)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = .002f
            canvas.drawOval(.51f - r, y - r * .43f, .51f + r, y + r * .43f, paint)
        }
        solid(0xff7c7162)
        canvas.drawOval(.411f, y - .054f, .572f, y + .021f, paint)
        solid(0xffaba08e)
        canvas.drawOval(.422f, y - .053f, .553f, y + .001f, paint)
    }

    private fun waves() {
        repeat(7) { row ->
            val y = height * .76f + row * .089f
            for (column in -1..5) {
                val x = column * .24f + (row % 2) * .12f
                solid(0xff8dbacb)
                paint.alpha = 45 + row * 24
                canvas.drawArc(x - .128f, y - .128f, x + .128f, y + .128f, 180f, 180f, true, paint)
                solid(0xff245d83)
                paint.alpha = 26 + row * 27
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = .009f
                repeat(4) { band ->
                    val radius = .048f + band * .025f
                    canvas.drawArc(x - radius, y - radius, x + radius, y + radius, 180f, 180f, false, paint)
                }
            }
        }
    }

    private fun bamboo() {
        repeat(8) { index ->
            val x = if (index < 4) index * .050f else .83f + (index - 4) * .049f
            val start = height * (.32f + random.nextFloat() * .30f)
            val tilt = (random.nextFloat() - .5f) * .11f
            solid(if (index % 2 == 0) 0x99648165 else 0xbc355841)
            paint.strokeWidth = .015f + random.nextFloat() * .014f
            canvas.drawLine(x, start, x + tilt, height, paint)
            repeat(4) { node ->
                val progress = (node + 1) / 5f
                val at = x + tilt * progress
                val y = start + (height - start) * progress
                paint.strokeWidth = .007f
                canvas.drawLine(at - .021f, y, at + .021f, y, paint)
                val angle = node * 1.8f + index
                canvas.drawLine(at, y, at + cos(angle) * .055f, y - .033f, paint)
            }
        }
        glow(.10f, .77f, .50f, 0x80dce6cd)
        glow(.81f, .91f, .51f, 0x99e8ecd4)
    }
}
