package com.example.pukul_tikus.ui.splash

import android.animation.ValueAnimator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import com.example.pukul_tikus.data.SessionManager
import android.view.animation.OvershootInterpolator
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.pukul_tikus.R
import com.example.pukul_tikus.databinding.FragmentSplashBinding
import com.example.pukul_tikus.ui.PixelUi

class SplashFragment : Fragment() {

    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding!!

    private val uiHandler = Handler(Looper.getMainLooper())
    private var progressAnimator: ValueAnimator? = null

    private var animated = 0f      // kemajuan bar menurut waktu (supaya pengisiannya mulus)
    private var real = 0f          // kemajuan memuat gambar yang sebenarnya
    private var navigated = false

    private val minDurationMs = 3800L

    private val tips = listOf(
        R.string.tip_bomb, R.string.tip_golden, R.string.tip_stars,
        R.string.tip_endless, R.string.tip_miss, R.string.tip_helmet
    )

    // semua gambar yang dimuat lebih dulu supaya game terasa mulus
    private val preload = intArrayOf(
        R.drawable.logo_momole, R.drawable.bg_menu, R.drawable.bg_map, R.drawable.bg_game,
        R.drawable.bg_field, R.drawable.soil_tile, R.drawable.grass_tile,
        R.drawable.hole_empty, R.drawable.hole_mole, R.drawable.hole_golden, R.drawable.hole_bomb,
        R.drawable.hole_mole_hit, R.drawable.hole_golden_hit,
        R.drawable.explosion_1, R.drawable.explosion_2, R.drawable.explosion_3, R.drawable.explosion_4,
        R.drawable.hammer, R.drawable.heart_full, R.drawable.heart_empty,
        R.drawable.star_full, R.drawable.star_empty, R.drawable.lock,
        R.drawable.ic_music, R.drawable.ic_sound, R.drawable.ic_vibrate
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvTip.text = getString(R.string.splash_tips_header) + "\n" + getString(tips.random())
        binding.progressFill.pivotX = 0f
        binding.progressFill.scaleX = 0f

        binding.ivLogo.apply {
            alpha = 0f
            scaleX = 0.6f
            scaleY = 0.6f
            animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(550)
                .setInterpolator(OvershootInterpolator(1.6f))
                .start()
        }
        binding.creditBox.alpha = 0f
        binding.creditBox.animate().alpha(1f).setStartDelay(500).setDuration(500).start()

        startLoading()
    }

    private fun startLoading() {
        progressAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = minDurationMs
            interpolator = LinearInterpolator()
            addUpdateListener {
                animated = it.animatedValue as Float
                render()
            }
            start()
        }

        // memuat gambar di thread terpisah
        val appContext = requireContext().applicationContext
        val total = preload.size
        Thread {
            preload.forEachIndexed { i, res ->
                try {
                    PixelUi.drawable(appContext, res)
                } catch (e: Exception) {
                    // gambar gagal dimuat, lanjutkan saja
                }
                uiHandler.post {
                    real = (i + 1) / total.toFloat()
                    render()
                }
            }
        }.start()
    }

    // bar mengikuti yang lebih lambat antara waktu dan pemuatan sebenarnya
    private fun render() {
        val b = _binding ?: return
        val p = minOf(animated, real)
        b.progressFill.scaleX = p
        b.tvLoading.text = getString(R.string.splash_loading, (p * 100).toInt())
        if (p >= 1f && !navigated) {
            navigated = true
            uiHandler.postDelayed({ goNext() }, 250)
        }
    }

    private fun goNext() {
        if (_binding == null) return
        val loggedIn = SessionManager(requireContext()).hasSession()
        findNavController().navigate(
            if (loggedIn) R.id.action_splash_to_mainMenu else R.id.action_splash_to_login
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        progressAnimator?.cancel()
        progressAnimator = null
        uiHandler.removeCallbacksAndMessages(null)
        _binding = null
    }
}