package com.example.pukul_tikus.ui

import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.ImageView

object HammerAnim {

    // titik-titik penting pada gambar hammer.png (pecahan dari ukuran gambar)
    private const val GRIP_X = 0.86f
    private const val GRIP_Y = 0.17f
    private const val HEAD_X = 0.33f
    private const val HEAD_Y = 0.70f

    /**
     * Mengayunkan palu ke tengah area (areaW x areaH, dalam pixel).
     * Ukuran palu diambil dari layoutParams.width, jadi harus sudah diatur sebelumnya.
     */
    fun swing(
        hammer: ImageView,
        areaW: Float,
        areaH: Float,
        raisedDeg: Float,
        onImpact: (() -> Unit)? = null
    ) {
        val hs = hammer.layoutParams.width.toFloat()
        val gripX = GRIP_X * hs
        val gripY = GRIP_Y * hs
        val headDx = (HEAD_X - GRIP_X) * hs
        val headDy = (HEAD_Y - GRIP_Y) * hs
        val targetX = areaW / 2f
        val targetY = areaH / 2f - 0.1f * areaW

        hammer.animate().cancel()
        hammer.pivotX = gripX
        hammer.pivotY = gripY
        hammer.translationX = targetX - headDx - gripX
        hammer.translationY = targetY - headDy - gripY
        hammer.rotation = raisedDeg
        hammer.alpha = 1f
        hammer.visibility = View.VISIBLE

        hammer.animate()
            .setStartDelay(0)
            .rotation(0f)
            .setDuration(70)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                onImpact?.invoke()
                hammer.animate()
                    .rotation(-8f)
                    .setDuration(40)
                    .setInterpolator(LinearInterpolator())
                    .withEndAction {
                        hammer.animate()
                            .setStartDelay(50)
                            .alpha(0f)
                            .setDuration(120)
                            .withEndAction { hammer.visibility = View.INVISIBLE }
                            .start()
                    }
                    .start()
            }
            .start()
    }
}