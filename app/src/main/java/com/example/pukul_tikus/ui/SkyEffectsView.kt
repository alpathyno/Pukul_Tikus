package com.example.pukul_tikus.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Animasi latar Main Menu. Menggambar "pixel" dalam koordinat gambar latar (72 x 160)
 * dengan pemetaan yang sama seperti centerCrop, jadi ukuran pixelnya selalu pas dengan latar.
 */
class SkyEffectsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private companion object {
        const val BG_W = 72f
        const val BG_H = 160f
        const val METEOR_LIFE = 0.9f
        val CREAM = Color.rgb(255, 243, 214)
        val LAVENDER = Color.rgb(170, 160, 215)
        val YELLOW = Color.rgb(255, 210, 63)
        val ORANGE = Color.rgb(242, 140, 40)
        val RED = Color.rgb(214, 40, 40)
        val FIREFLY = Color.rgb(255, 236, 130)
        val FUR = Color.rgb(128, 76, 44)
        val OUTLINE = Color.rgb(43, 27, 14)
    }

    private class Twinkle(val x: Int, val y: Int, val phase: Float, val period: Float, val lavender: Boolean)
    private class Firefly(val bx: Float, val by: Float, val phase: Float)
    private class Cloud(val y: Int, val w: Int, val speed: Float, val offset: Float, val dark: Int, val light: Int)
    private class Meteor(val start: Float, val x0: Float, val y0: Float)

    private val twinkles = listOf(
        Twinkle(10, 6, 0.0f, 2.6f, false), Twinkle(26, 12, 0.3f, 3.1f, true),
        Twinkle(44, 5, 0.6f, 2.2f, false), Twinkle(64, 10, 0.1f, 3.4f, true),
        Twinkle(6, 24, 0.8f, 2.9f, true), Twinkle(36, 24, 0.45f, 2.4f, false),
        Twinkle(68, 44, 0.2f, 3.0f, false), Twinkle(4, 46, 0.7f, 2.7f, false),
        Twinkle(20, 33, 0.5f, 3.3f, true), Twinkle(52, 40, 0.9f, 2.5f, true)
    )
    private val fireflies = listOf(
        Firefly(10f, 128f, 0.0f), Firefly(60f, 126f, 1.2f), Firefly(30f, 152f, 2.1f),
        Firefly(50f, 156f, 3.0f), Firefly(8f, 148f, 4.0f), Firefly(66f, 146f, 5.1f),
        Firefly(6f, 110f, 2.6f), Firefly(66f, 104f, 0.7f)
    )
    private val clouds = listOf(
        Cloud(36, 11, 1.3f, 5f, Color.rgb(66, 44, 104), Color.rgb(104, 68, 128)),
        Cloud(12, 13, 0.8f, 40f, Color.rgb(60, 42, 98), Color.rgb(98, 66, 124)),
        Cloud(64, 12, 1.7f, 20f, Color.rgb(130, 58, 110), Color.rgb(176, 84, 118)),
        Cloud(52, 13, 1.0f, 60f, Color.rgb(130, 58, 110), Color.rgb(176, 84, 118))
    )
    private val meteors = mutableListOf<Meteor>()
    private var nextMeteor = 1.5f

    private val paint = Paint()
    private var scale = 1f
    private var offX = 0f
    private var offY = 0f

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        // sama dengan scaleType centerCrop pada gambar latar
        scale = max(w / BG_W, h / BG_H)
        offX = (w - BG_W * scale) / 2f
        offY = (h - BG_H * scale) / 2f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val t = SystemClock.uptimeMillis() / 1000f
        drawClouds(canvas, t)
        drawTwinkles(canvas, t)
        drawMeteors(canvas, t)
        drawFireflies(canvas, t)
        drawCharacters(canvas, t)
        postInvalidateOnAnimation()
    }

    private fun px(c: Canvas, x: Int, y: Int, color: Int, alpha: Int = 255) {
        if (alpha <= 0) return
        paint.color = color
        paint.alpha = alpha.coerceIn(0, 255)
        c.drawRect(
            floor(offX + x * scale), floor(offY + y * scale),
            ceil(offX + (x + 1) * scale), ceil(offY + (y + 1) * scale), paint
        )
    }

    private fun drawClouds(c: Canvas, t: Float) {
        for (cl in clouds) {
            val span = BG_W + 2 * cl.w
            val x = (((cl.offset + t * cl.speed) % span) - cl.w).roundToInt()
            for (i in 0 until cl.w) px(c, x + i, cl.y + 2, cl.dark)
            for (i in 2 until cl.w - 2) px(c, x + i, cl.y + 1, cl.dark)
            for (i in 4 until cl.w - 5) px(c, x + i, cl.y, cl.light)
        }
    }

    private fun drawTwinkles(c: Canvas, t: Float) {
        for (s in twinkles) {
            val v = sin(((t / s.period) + s.phase) * 2f * PI.toFloat())
            val tint = if (s.lavender) LAVENDER else CREAM
            if (v > 0.75f) {
                px(c, s.x, s.y, CREAM)
                px(c, s.x - 1, s.y, tint, 170)
                px(c, s.x + 1, s.y, tint, 170)
                px(c, s.x, s.y - 1, tint, 170)
                px(c, s.x, s.y + 1, tint, 170)
            } else if (v > 0f) {
                px(c, s.x, s.y, tint, (v / 0.75f * 255).toInt())
            }
        }
    }

    private fun drawMeteors(c: Canvas, t: Float) {
        if (t >= nextMeteor) {
            meteors += Meteor(t, 40f + Random.nextFloat() * 36f, 3f + Random.nextFloat() * 30f)
            nextMeteor = t + 3f + Random.nextFloat() * 4f
        }
        val iter = meteors.iterator()
        while (iter.hasNext()) {
            val m = iter.next()
            val age = t - m.start
            if (age > METEOR_LIFE) {
                iter.remove()
                continue
            }
            val hx = m.x0 - 40f * age
            val hy = m.y0 + 24f * age
            val fade = ((METEOR_LIFE - age) / 0.3f).coerceIn(0f, 1f)
            for (k in 0 until 12) {
                val x = (hx + k * 0.857f).roundToInt()
                val y = (hy - k * 0.514f).roundToInt()
                val a = ((1f - k / 12f) * fade * 255).toInt()
                val color = when {
                    k == 0 -> Color.WHITE
                    k < 4 -> CREAM
                    else -> LAVENDER
                }
                px(c, x, y, color, a)
                if (k == 0) px(c, x + 1, y, Color.WHITE, a)
            }
        }
    }

    private fun drawFireflies(c: Canvas, t: Float) {
        for (f in fireflies) {
            val x = (f.bx + 4f * sin(t * 0.5f + f.phase)).roundToInt()
            val y = (f.by + 3f * sin(t * 0.7f + f.phase * 1.7f)).roundToInt()
            val b = (sin(t * 1.8f + f.phase * 2.3f) + 1f) / 2f
            px(c, x, y, FIREFLY, (60 + 195 * b).toInt())
            val halo = (70 * b).toInt()
            px(c, x - 1, y, FIREFLY, halo)
            px(c, x + 1, y, FIREFLY, halo)
            px(c, x, y - 1, FIREFLY, halo)
            px(c, x, y + 1, FIREFLY, halo)
        }
    }

    // posisi di bawah mengikuti letak sprite di bg_menu.png (tikus di 24,125, bom di 0,135, tikus emas di 48,135)
    private fun drawCharacters(c: Canvas, t: Float) {
        // tikus berkedip
        if (t % 4.2f < 0.14f) {
            for (ex in intArrayOf(31, 39)) {
                px(c, ex, 132, FUR)
                px(c, ex + 1, 132, FUR)
                px(c, ex, 133, OUTLINE)
                px(c, ex + 1, 133, OUTLINE)
            }
        }

        // percikan sumbu bom
        val sparkColors = intArrayOf(YELLOW, ORANGE, RED, CREAM)
        val phase = (t * 8f).toInt()
        val spark = arrayOf(
            intArrayOf(19, 138), intArrayOf(18, 137), intArrayOf(20, 137), intArrayOf(19, 136),
            intArrayOf(19, 139), intArrayOf(18, 138), intArrayOf(20, 138)
        )
        spark.forEachIndexed { i, p -> px(c, p[0], p[1], sparkColors[(phase + i) % 4]) }
        for (j in 0 until 3) {                      // bara yang naik
            val ph = (t * 1.3f + j * 0.33f) % 1f
            val ex = (19 + sin(ph * 6f + j * 2f) * 2f).roundToInt()
            val ey = (135 - ph * 9f).roundToInt()
            px(c, ex, ey, ORANGE, ((1f - ph) * 255).toInt())
        }

        // kilau tikus emas
        px(c, 69, 139, CREAM)
        if ((sin(t * 3f) + 1f) / 2f > 0.5f) {
            px(c, 68, 139, YELLOW)
            px(c, 70, 139, YELLOW)
            px(c, 69, 138, YELLOW)
            px(c, 69, 140, YELLOW)
        }
        if (sin(t * 2.2f + 1f) > 0.3f) px(c, 50, 143, CREAM)
        if (sin(t * 2.6f + 2f) > 0.3f) px(c, 70, 146, CREAM)
    }
}