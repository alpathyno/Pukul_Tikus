package com.example.pukul_tikus.ui

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.core.content.ContextCompat
import com.example.pukul_tikus.R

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