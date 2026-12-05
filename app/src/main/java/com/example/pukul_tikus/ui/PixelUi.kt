package com.example.pukul_tikus.ui

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.core.content.ContextCompat
import com.example.pukul_tikus.R
import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.View
import com.example.pukul_tikus.game.SoundPlayer

object PixelUi {

    // ambil gambar dengan penghalusan dimatikan supaya pixel tetap tajam
    fun drawable(context: Context, resId: Int): Drawable? {
        val d = ContextCompat.getDrawable(context, resId)
        (d as? BitmapDrawable)?.paint?.isFilterBitmap = false
        return d
    }

    fun setStars(context: Context, views: List<ImageView>, stars: Int) {
        views.forEachIndexed { i, view ->
            val res = if (i < stars) R.drawable.star_full else R.drawable.star_empty
            view.setImageDrawable(drawable(context, res))
        }
    }

    fun setHearts(context: Context, views: List<ImageView>, lives: Int) {
        views.forEachIndexed { i, view ->
            val res = if (i < lives) R.drawable.heart_full else R.drawable.heart_empty
            view.setImageDrawable(drawable(context, res))
        }
    }
}

// klik bergaya game: menyusut sedikit saat ditekan + bunyi klik
@SuppressLint("ClickableViewAccessibility")
fun View.setPixelClickListener(onClick: () -> Unit) {
    setOnTouchListener { v, event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN ->
                v.animate().setStartDelay(0).scaleX(0.96f).scaleY(0.96f).setDuration(80).start()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                v.animate().setStartDelay(0).scaleX(1f).scaleY(1f).setDuration(120).start()
        }
        false
    }
    setOnClickListener {
        SoundPlayer.play(SoundPlayer.Sfx.CLICK)
        onClick()
    }
}