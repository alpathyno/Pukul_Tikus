package com.example.pukul_tikus

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import android.view.View
import android.graphics.drawable.TransitionDrawable
import com.example.pukul_tikus.ui.PixelUi
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.fragment.NavHostFragment
import com.example.pukul_tikus.game.SoundPlayer

class MainActivity : AppCompatActivity() {

    private var currentBg = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupFullScreen()
        setContentView(R.layout.activity_main)
        SoundPlayer.init(this)

        val bg = findViewById<ImageView>(R.id.bgImage)
        val sky = findViewById<View>(R.id.skyEffects)
        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navHost.navController.addOnDestinationChangedListener { _, destination, _ ->
            val bgRes = when (destination.id) {
                R.id.splashFragment, R.id.loginFragment, R.id.registerFragment,
                R.id.mainMenuFragment, R.id.modeSelectFragment,
                R.id.settingsFragment, R.id.howToPlayFragment -> R.drawable.bg_menu
                R.id.levelSelectFragment -> R.drawable.bg_map
                R.id.gameFragment -> R.drawable.bg_game
                else -> R.drawable.bg_field
            }
            changeBackground(bg, bgRes)
            setSkyVisible(sky, bgRes == R.drawable.bg_menu)
            SoundPlayer.setTrack(
                if (destination.id == R.id.gameFragment) SoundPlayer.Track.GAME else SoundPlayer.Track.MENU
            )
        }
    }

    // bar bbisa muncul lagi setelah dialog, geseran, atau kembali dari aplikasi lain
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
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

    private fun setupFullScreen() {
        // isi layar sampai ke tepi, di bawah bar sistem
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // izinkan tampilan menutupi area lubang kamera (notch) di bagian atas
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val lp = window.attributes
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = lp
        }
    }

    private fun hideSystemBars() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    private fun changeBackground(bg: ImageView, resId: Int) {
        if (resId == currentBg) return
        if (currentBg == 0) {
            bg.setImageDrawable(PixelUi.drawable(this, resId))
        } else {
            val from = PixelUi.drawable(this, currentBg)
            val to = PixelUi.drawable(this, resId)
            if (from != null && to != null) {
                val transition = TransitionDrawable(arrayOf(from, to))
                bg.setImageDrawable(transition)
                transition.startTransition(300)
            }
        }
        currentBg = resId
    }

    private fun setSkyVisible(sky: View, visible: Boolean) {
        sky.animate().cancel()
        if (visible) {
            sky.visibility = View.VISIBLE
            sky.animate().alpha(1f).setDuration(300).start()
        } else if (sky.visibility == View.VISIBLE) {
            sky.animate().alpha(0f).setDuration(300)
                .withEndAction { sky.visibility = View.GONE }
                .start()
        }
    }
}