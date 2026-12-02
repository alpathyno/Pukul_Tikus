package com.example.pukul_tikus

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import com.example.pukul_tikus.game.SoundPlayer
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        SoundPlayer.init(this)
    }

    override fun onResume() {
        super.onResume()
        SoundPlayer.startMusic()
    }

    override fun onPause() {
        super.onPause()
        SoundPlayer.pauseMusic()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) SoundPlayer.release()
    }
}