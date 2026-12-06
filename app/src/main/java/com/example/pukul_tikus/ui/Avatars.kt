package com.example.pukul_tikus.ui

import com.example.pukul_tikus.R

object Avatars {

    val drawables = intArrayOf(
        R.drawable.avatar_1, R.drawable.avatar_2, R.drawable.avatar_3,
        R.drawable.avatar_4, R.drawable.avatar_5, R.drawable.avatar_6
    )

    val names = intArrayOf(
        R.string.avatar_name_1, R.string.avatar_name_2, R.string.avatar_name_3,
        R.string.avatar_name_4, R.string.avatar_name_5, R.string.avatar_name_6
    )

    // null = tamu
    fun drawableFor(index: Int?): Int =
        if (index == null) R.drawable.avatar_guest else drawables[index.coerceIn(0, drawables.size - 1)]
}