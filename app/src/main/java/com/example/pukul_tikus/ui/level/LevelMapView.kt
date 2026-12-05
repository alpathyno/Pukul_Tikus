package com.example.pukul_tikus.ui.level

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PointF
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import com.example.pukul_tikus.R
import com.example.pukul_tikus.data.Level
import com.example.pukul_tikus.data.ProgressRepository
import com.example.pukul_tikus.databinding.ItemLevelNodeBinding
import com.example.pukul_tikus.ui.PixelUi
import com.example.pukul_tikus.ui.setPixelClickListener

/**
 * Peta level: gundukan-gundukan di jalur berkelok. Level 1 di bawah, level terakhir di atas.
 */
class LevelMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private companion object {
        val OUTLINE = Color.rgb(43, 27, 14)
        val TAN = Color.rgb(214, 160, 96)
        val DARK = Color.rgb(94, 58, 28)
    }

    private val density = resources.displayMetrics.density
    private val nodeW = (84 * density).toInt()
    private val nodeH = (104 * density).toInt()
    private val spacing = (116 * density).toInt()      // jarak vertikal antar level
    private val padTop = (24 * density).toInt()
    private val padBottom = (24 * density).toInt()
    private val sideMargin = 8 * density

    // posisi horizontal tiap level (0 = kiri, 1 = kanan), berulang kalau levelnya lebih banyak
    private val xFractions = floatArrayOf(0.24f, 0.64f, 0.32f, 0.70f, 0.26f, 0.66f, 0.34f, 0.72f, 0.28f, 0.62f)

    private var levels: List<Level> = emptyList()
    private var progress: ProgressRepository? = null
    private val nodes = mutableListOf<View>()
    private val pulses = mutableListOf<ObjectAnimator>()
    private var currentIndex = 0
    private val paint = Paint()

    private val totalHeight: Int
        get() = if (levels.isEmpty()) 0 else padTop + (levels.size - 1) * spacing + nodeH + padBottom

    fun setLevels(levels: List<Level>, progress: ProgressRepository, onClick: (Level) -> Unit) {
        this.levels = levels
        this.progress = progress

        pulses.forEach { it.cancel() }
        pulses.clear()
        removeAllViews()
        nodes.clear()

        // level yang sedang dikerjakan = level terbuka pertama yang belum punya bintang
        val idx = levels.indexOfFirst { progress.isUnlocked(it.number) && progress.getStars(it.number) == 0 }
        currentIndex = if (idx >= 0) idx else levels.lastIndex

        levels.forEachIndexed { i, level ->
            val b = ItemLevelNodeBinding.inflate(LayoutInflater.from(context), this, false)
            bindNode(b, level, i, progress, onClick)
            addView(b.root)
            nodes += b.root
        }
        requestLayout()
        popIn()
    }

    fun currentCenterY(): Int = centerOf(currentIndex, width).y.toInt()

    private fun bindNode(
        b: ItemLevelNodeBinding,
        level: Level,
        index: Int,
        progress: ProgressRepository,
        onClick: (Level) -> Unit
    ) {
        val unlocked = progress.isUnlocked(level.number)
        val stars = progress.getStars(level.number)
        b.tvNumber.text = level.number.toString()

        if (!unlocked) {
            b.ivMound.setImageDrawable(PixelUi.drawable(context, R.drawable.hole_empty))
            b.ivMound.alpha = 0.5f
            b.ivLock.setImageDrawable(PixelUi.drawable(context, R.drawable.lock))
            b.ivLock.visibility = View.VISIBLE
            b.starsRow.visibility = View.INVISIBLE
            b.tvNumber.alpha = 0.6f
            b.root.setOnClickListener { shake(b.root) }
        } else {
            val sprite = when {
                stars >= 3 -> R.drawable.hole_golden     // 3 bintang: tikus emas
                stars > 0 -> R.drawable.hole_mole        // selesai: tikus biasa
                else -> R.drawable.hole_empty            // belum dimainkan
            }
            b.ivMound.setImageDrawable(PixelUi.drawable(context, sprite))
            PixelUi.setStars(context, listOf(b.ivStar1, b.ivStar2, b.ivStar3), stars)
            b.root.setPixelClickListener { onClick(level) }
            if (index == currentIndex && stars == 0) startPulse(b.ivMound)
        }
    }

    private fun startPulse(view: View) {
        val animator = ObjectAnimator.ofPropertyValuesHolder(
            view,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.1f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.1f)
        ).apply {
            duration = 650
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            start()
        }
        pulses += animator
    }

    private fun shake(view: View) {
        val d = density
        ObjectAnimator.ofFloat(view, View.TRANSLATION_X, 0f, -8 * d, 8 * d, -6 * d, 6 * d, 0f)
            .setDuration(260)
            .start()
    }

    private fun popIn() {
        nodes.forEachIndexed { i, v ->
            v.scaleX = 0f
            v.scaleY = 0f
            v.alpha = 0f
            v.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setStartDelay(i * 60L)
                .setDuration(300)
                .setInterpolator(OvershootInterpolator(2f))
                .start()
        }
    }

    // ---------------- tata letak ----------------

    private fun centerOf(i: Int, w: Int): PointF {
        val y = totalHeight - padBottom - nodeH / 2f - i * spacing
        if (w <= 0) return PointF(0f, y)
        val raw = w * xFractions[i % xFractions.size]
        val x = raw.coerceIn(nodeW / 2f + sideMargin, w - nodeW / 2f - sideMargin)
        return PointF(x, y)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val exactW = MeasureSpec.makeMeasureSpec(nodeW, MeasureSpec.EXACTLY)
        val exactH = MeasureSpec.makeMeasureSpec(nodeH, MeasureSpec.EXACTLY)
        nodes.forEach { it.measure(exactW, exactH) }
        setMeasuredDimension(w, totalHeight)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val w = r - l
        nodes.forEachIndexed { i, v ->
            val c = centerOf(i, w)
            v.layout(
                (c.x - nodeW / 2f).toInt(), (c.y - nodeH / 2f).toInt(),
                (c.x + nodeW / 2f).toInt(), (c.y + nodeH / 2f).toInt()
            )
        }
    }

    // ---------------- jalur tanah ----------------

    override fun dispatchDraw(canvas: Canvas) {
        drawTrail(canvas)
        super.dispatchDraw(canvas)
    }

    private fun drawTrail(canvas: Canvas) {
        val prog = progress ?: return
        if (levels.size < 2 || width == 0) return

        val grid = 3 * density
        val outer = 7 * density
        val inner = 4 * density

        for (i in 0 until levels.size - 1) {
            val a = centerOf(i, width)
            val b = centerOf(i + 1, width)
            a.y += 6 * density
            b.y += 6 * density
            val midY = (a.y + b.y) / 2f
            val open = prog.isUnlocked(levels[i + 1].number)

            var t = 0.18f
            while (t < 0.84f) {
                val u = 1f - t
                // kurva S: garis singgung vertikal di kedua ujung
                val x = u * u * u * a.x + 3 * u * u * t * a.x + 3 * u * t * t * b.x + t * t * t * b.x
                val y = u * u * u * a.y + 3 * u * u * t * midY + 3 * u * t * t * midY + t * t * t * b.y
                val sx = Math.round(x / grid) * grid
                val sy = Math.round(y / grid) * grid

                paint.color = OUTLINE
                canvas.drawRect(sx - outer / 2, sy - outer / 2, sx + outer / 2, sy + outer / 2, paint)
                paint.color = if (open) TAN else DARK
                canvas.drawRect(sx - inner / 2, sy - inner / 2, sx + inner / 2, sy + inner / 2, paint)
                t += 0.07f
            }
        }
    }

    override fun onDetachedFromWindow() {
        pulses.forEach { it.cancel() }
        pulses.clear()
        super.onDetachedFromWindow()
    }
}