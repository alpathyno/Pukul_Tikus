package com.example.pukul_tikus

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import com.example.pukul_tikus.game.SoundPlayer
import androidx.appcompat.app.AppCompatActivity
import android.widget.ImageView
import androidx.navigation.fragment.NavHostFragment
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        SoundPlayer.init(this)
        val bg = findViewById<ImageView>(R.id.bgImage)
        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navHost.navController.addOnDestinationChangedListener { _, destination, _ ->
            bg.setImageResource(
                if (destination.id == R.id.mainMenuFragment) R.drawable.bg_menu else R.drawable.bg_field
            )
        }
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