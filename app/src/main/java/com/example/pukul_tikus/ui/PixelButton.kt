package com.example.pukul_tikus.ui

import android.content.Context
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatButton
import com.example.pukul_tikus.game.SoundPlayer

class PixelButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.appcompat.R.attr.buttonStyle
) : AppCompatButton(context, attrs, defStyleAttr) {

    override fun performClick(): Boolean {
        SoundPlayer.play(SoundPlayer.Sfx.CLICK)
        return super.performClick()
    }
}