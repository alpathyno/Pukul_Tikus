package com.example.pukul_tikus.ui

import android.animation.ObjectAnimator
import android.content.Context
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

fun View.hideKeyboard() {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    imm.hideSoftInputFromWindow(windowToken, 0)
}

fun View.shake() {
    val d = resources.displayMetrics.density
    ObjectAnimator.ofFloat(this, View.TRANSLATION_X, 0f, -10 * d, 10 * d, -6 * d, 6 * d, 0f)
        .setDuration(300)
        .start()
}

// supaya isian tidak tertutup keyboard (layar kita memenuhi seluruh layar)
fun View.applyImePadding() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
        v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, ime.bottom)
        insets
    }
}