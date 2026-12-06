package com.example.pukul_tikus.ui.howto

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.pukul_tikus.R
import com.example.pukul_tikus.databinding.FragmentHowToPlayBinding
import com.example.pukul_tikus.databinding.ItemHowtoBinding
import com.example.pukul_tikus.game.GameEngine
import com.example.pukul_tikus.ui.HammerAnim
import com.example.pukul_tikus.ui.PixelUi
import kotlin.random.Random

class HowToPlayFragment : Fragment() {

    private var _binding: FragmentHowToPlayBinding? = null
    private val binding get() = _binding!!
    private val uiHandler = Handler(Looper.getMainLooper())

    private enum class Demo { GOAL, NORMAL, GOLDEN, HELMET, BOMB, LIVES, ENDLESS }
    private data class HowToItem(val demo: Demo, val titleRes: Int, val bodyRes: Int, val arg: Int? = null)

    private val items = listOf(
        HowToItem(Demo.GOAL, R.string.howto_goal_title, R.string.howto_goal_body),
        HowToItem(Demo.NORMAL, R.string.howto_normal_title, R.string.howto_normal_body, GameEngine.NORMAL_POINTS),
        HowToItem(Demo.GOLDEN, R.string.howto_golden_title, R.string.howto_golden_body, GameEngine.GOLDEN_POINTS),
        HowToItem(Demo.HELMET, R.string.howto_helmet_title, R.string.howto_helmet_body, GameEngine.HELMET_POINTS),
        HowToItem(Demo.BOMB, R.string.howto_bomb_title, R.string.howto_bomb_body),
        HowToItem(Demo.LIVES, R.string.howto_lives_title, R.string.howto_lives_body, GameEngine.START_LIVES),
        HowToItem(Demo.ENDLESS, R.string.howto_endless_title, R.string.howto_endless_body)
    )

    private val hammerSize = 0.8f      // ukuran palu dibanding jendela demo
    private val hammerRaisedDeg = 45f  // sudut awal palu saat terangkat

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHowToPlayBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val d = resources.displayMetrics.density

        binding.tvHowTitle.apply {
            alpha = 0f
            translationY = -24 * d
            animate().alpha(1f).translationY(0f).setDuration(350).start()
        }

        items.forEachIndexed { i, item ->
            val row = ItemHowtoBinding.inflate(layoutInflater, binding.llItems, false)
            row.tvTitle.text = getString(item.titleRes)
            row.tvBody.text = if (item.arg != null) getString(item.bodyRes, item.arg) else getString(item.bodyRes)
            setupDemo(row, item.demo, i)
            binding.llItems.addView(row.root)

            row.root.alpha = 0f
            row.root.translationY = 40 * d
            row.root.animate().alpha(1f).translationY(0f)
                .setStartDelay(100L + i * 80L)
                .setDuration(350)
                .start()
        }

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        uiHandler.removeCallbacksAndMessages(null)
        _binding = null
    }

    // ---------------- demo di tiap kartu ----------------

    private fun setupDemo(r: ItemHowtoBinding, demo: Demo, index: Int) {
        val ctx = requireContext()
        val area = 96 * resources.displayMetrics.density

        // palu hanya dipakai demo yang memukul
        val hs = (area * hammerSize).toInt()
        r.ivHammer.layoutParams = FrameLayout.LayoutParams(hs, hs)
        r.ivHammer.setImageDrawable(PixelUi.drawable(ctx, R.drawable.hammer))

        r.ivIcon.visibility = if (demo == Demo.LIVES || demo == Demo.ENDLESS) View.GONE else View.VISIBLE
        r.livesBox.visibility = if (demo == Demo.LIVES) View.VISIBLE else View.GONE
        r.rowMounds.visibility = if (demo == Demo.ENDLESS) View.VISIBLE else View.GONE

        // tiap kartu mulai dengan jeda berbeda supaya gerakannya tidak serempak
        val start = 450L + index * 260L

        when (demo) {
            Demo.GOAL -> {
                setIcon(r, R.drawable.hole_empty)
                loop(
                    start, 2400L,
                    0L to { setIcon(r, R.drawable.hole_empty) },
                    800L to { setIcon(r, R.drawable.hole_mole); pop(r.ivIcon) }
                )
            }

            Demo.NORMAL -> {
                setIcon(r, R.drawable.hole_empty)
                loop(
                    start, 2800L,
                    0L to { setIcon(r, R.drawable.hole_mole); pop(r.ivIcon) },
                    800L to {
                        swing(r) {
                            setIcon(r, R.drawable.hole_mole_hit)
                            squash(r.ivIcon)
                            showPopup(r.tvPopup, "+${GameEngine.NORMAL_POINTS}", R.color.cream, 14f)
                        }
                    },
                    1500L to { setIcon(r, R.drawable.hole_empty) }
                )
            }

            Demo.GOLDEN -> {
                setIcon(r, R.drawable.hole_empty)
                loop(
                    start, 2800L,
                    0L to { setIcon(r, R.drawable.hole_golden); pop(r.ivIcon) },
                    800L to {
                        swing(r) {
                            setIcon(r, R.drawable.hole_golden_hit)
                            bounce(r.ivIcon)
                            showPopup(r.tvPopup, "+${GameEngine.GOLDEN_POINTS}", R.color.gold, 16f)
                        }
                    },
                    1700L to { setIcon(r, R.drawable.hole_empty) }
                )
            }

            Demo.HELMET -> {
                setIcon(r, R.drawable.hole_empty)
                loop(
                    start, 3800L,
                    0L to { setIcon(r, R.drawable.hole_helmet); pop(r.ivIcon) },
                    800L to {
                        swing(r) {
                            setIcon(r, R.drawable.hole_helmet_cracked)
                            squash(r.ivIcon)
                            showPopup(r.tvPopup, "CLANG!", R.color.cream, 11f)
                        }
                    },
                    1800L to {
                        swing(r) {
                            setIcon(r, R.drawable.hole_mole_hit)
                            squash(r.ivIcon)
                            showPopup(r.tvPopup, "+${GameEngine.HELMET_POINTS}", R.color.accent_orange, 14f)
                        }
                    },
                    2700L to { setIcon(r, R.drawable.hole_empty) }
                )
            }

            Demo.BOMB -> {
                setIcon(r, R.drawable.hole_empty)
                loop(
                    start, 3200L,
                    0L to { setIcon(r, R.drawable.hole_bomb); pop(r.ivIcon) },
                    1000L to {
                        swing(r) {
                            explode(r)
                            showPopup(r.tvPopup, "BOOM!", R.color.accent_orange, 14f)
                        }
                    },
                    1800L to {
                        setIcon(r, R.drawable.hole_empty)
                        r.ivIcon.scaleX = 1f
                        r.ivIcon.scaleY = 1f
                    }
                )
            }

            Demo.LIVES -> {
                val hearts = listOf(r.ivHeart1, r.ivHeart2, r.ivHeart3)
                val stars = listOf(r.ivStar1, r.ivStar2, r.ivStar3)
                val setLives = { n: Int ->
                    PixelUi.setHearts(ctx, hearts, n)
                    PixelUi.setStars(ctx, stars, n)
                    if (n < hearts.size) {                 // hati dan bintang yang baru hilang membal
                        pop(hearts[n])
                        pop(stars[n])
                    }
                }
                setLives(GameEngine.START_LIVES)
                loop(
                    start, 4000L,
                    0L to { setLives(3) },
                    1000L to { setLives(2) },
                    2000L to { setLives(1) },
                    3000L to { setLives(3) }
                )
            }

            Demo.ENDLESS -> {
                val mounds = listOf(r.ivMound1, r.ivMound2, r.ivMound3)
                mounds.forEach { it.setImageDrawable(PixelUi.drawable(ctx, R.drawable.hole_empty)) }
                var last = -1
                loop(
                    start, 420L,
                    0L to {
                        var idx = Random.nextInt(mounds.size)
                        while (idx == last) idx = Random.nextInt(mounds.size)
                        last = idx
                        mounds.forEachIndexed { i, v ->
                            val res = if (i == idx) R.drawable.hole_mole else R.drawable.hole_empty
                            v.setImageDrawable(PixelUi.drawable(ctx, res))
                        }
                        pop(mounds[idx])
                    }
                )
            }
        }
    }

    // menjalankan rangkaian langkah (waktu, aksi), lalu mengulang tiap `period` ms
    private fun loop(startDelay: Long, period: Long, vararg steps: Pair<Long, () -> Unit>) {
        val runner = object : Runnable {
            override fun run() {
                if (_binding == null) return
                for ((at, action) in steps) {
                    uiHandler.postDelayed({ if (_binding != null) action() }, at)
                }
                uiHandler.postDelayed(this, period)
            }
        }
        uiHandler.postDelayed(runner, startDelay)
    }

    private fun setIcon(r: ItemHowtoBinding, res: Int) {
        r.ivIcon.setImageDrawable(PixelUi.drawable(requireContext(), res))
    }

    private fun swing(r: ItemHowtoBinding, onImpact: () -> Unit) {
        val area = 96 * resources.displayMetrics.density
        HammerAnim.swing(r.ivHammer, area, area, hammerRaisedDeg, onImpact)
    }

    private fun pop(v: View) {
        v.pivotX = v.width / 2f
        v.pivotY = v.height.toFloat()
        v.scaleX = 0.7f
        v.scaleY = 0.7f
        v.animate().scaleX(1f).scaleY(1f)
            .setDuration(220)
            .setInterpolator(OvershootInterpolator(2.5f))
            .start()
    }

    private fun squash(v: View) {
        v.pivotX = v.width / 2f
        v.pivotY = v.height.toFloat()
        v.animate().scaleX(1.12f).scaleY(0.8f).setDuration(70)
            .withEndAction { v.animate().scaleX(1f).scaleY(1f).setDuration(120).start() }
            .start()
    }

    private fun bounce(v: View) {
        v.pivotX = v.width / 2f
        v.pivotY = v.height.toFloat()
        v.animate().scaleX(1.25f).scaleY(1.25f).setDuration(130)
            .setInterpolator(OvershootInterpolator())
            .withEndAction { v.animate().scaleX(1f).scaleY(1f).setDuration(160).start() }
            .start()
    }

    private fun explode(r: ItemHowtoBinding) {
        val frames = intArrayOf(
            R.drawable.explosion_1, R.drawable.explosion_2,
            R.drawable.explosion_3, R.drawable.explosion_4
        )
        frames.forEachIndexed { i, res ->
            uiHandler.postDelayed({ if (_binding != null) setIcon(r, res) }, i * 70L)
        }
        r.ivIcon.pivotX = r.ivIcon.width / 2f
        r.ivIcon.pivotY = r.ivIcon.height / 2f
        r.ivIcon.animate().scaleX(1.3f).scaleY(1.3f).setDuration(140)
            .withEndAction { r.ivIcon.animate().scaleX(1.1f).scaleY(1.1f).setDuration(200).start() }
            .start()
    }

    private fun showPopup(tv: TextView, text: String, colorRes: Int, sizeSp: Float) {
        val ctx = requireContext()
        tv.animate().cancel()
        tv.text = text
        tv.textSize = sizeSp
        tv.setTextColor(ContextCompat.getColor(ctx, colorRes))
        tv.setShadowLayer(1f, 3f, 3f, ContextCompat.getColor(ctx, R.color.px_outline))
        tv.translationY = 0f
        tv.alpha = 1f
        tv.animate()
            .translationY(-36 * resources.displayMetrics.density)
            .alpha(0f)
            .setDuration(700)
            .start()
    }
}