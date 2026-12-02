package com.example.pukul_tikus.ui.game

import android.os.Bundle
import android.view.Gravity
import android.animation.ObjectAnimator
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.example.pukul_tikus.game.SoundPlayer
import android.graphics.drawable.ColorDrawable
import com.example.pukul_tikus.databinding.DialogResultBinding
import com.example.pukul_tikus.ui.PixelUi
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.graphics.drawable.BitmapDrawable
import android.widget.ImageView
import androidx.activity.addCallback
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.pukul_tikus.R
import com.example.pukul_tikus.data.Level
import com.example.pukul_tikus.data.LevelRepository
import com.example.pukul_tikus.data.ProgressRepository
import com.example.pukul_tikus.databinding.FragmentGameBinding
import com.example.pukul_tikus.game.GameEngine
import com.example.pukul_tikus.game.MoleType
import com.example.pukul_tikus.data.SettingsRepository
import com.example.pukul_tikus.game.Haptics

class GameFragment : Fragment() {

    private var _binding: FragmentGameBinding? = null
    private val binding get() = _binding!!

    private var isEndless = false
    private lateinit var level: Level
    private lateinit var progress: ProgressRepository
    private lateinit var settings: SettingsRepository
    private lateinit var engine: GameEngine

    private val holeViews = mutableListOf<ImageView>()
    private val cellViews = mutableListOf<FrameLayout>()
    private val popupViews = mutableListOf<TextView>()
    private val hitActive = BooleanArray(GameEngine.HOLE_COUNT)
    private val effectToken = IntArray(GameEngine.HOLE_COUNT)
    private val uiHandler = Handler(Looper.getMainLooper())
    private var resultDialog: AlertDialog? = null
    private var userPaused = false

    private val listener = object : GameEngine.Listener {
        override fun onMoleShown(hole: Int, type: MoleType) {
            clearEffect(hole)
            val sprite = when (type) {
                MoleType.NORMAL -> R.drawable.hole_mole
                MoleType.GOLDEN -> R.drawable.hole_golden
                MoleType.BOMB -> R.drawable.hole_bomb
            }
            setSprite(hole, sprite)
        }

        override fun onMoleHidden(hole: Int) {
            // kalau efek pukulan sedang jalan, biarkan efeknya selesai dulu
            if (!hitActive[hole]) resetHole(hole)
        }

        override fun onMoleHit(hole: Int, type: MoleType) {
            val sfx = when (type) {
                MoleType.NORMAL -> SoundPlayer.Sfx.HIT
                MoleType.GOLDEN -> SoundPlayer.Sfx.GOLDEN
                MoleType.BOMB -> SoundPlayer.Sfx.BOMB
            }
            SoundPlayer.play(sfx)
            playHitEffect(hole, type)
        }

        override fun onScoreChanged(score: Int) {
            binding.tvScore.text = "Skor: $score"
        }

        override fun onLivesChanged(lives: Int) {
            val hearts = listOf(binding.ivHeart1, binding.ivHeart2, binding.ivHeart3)
            PixelUi.setHearts(requireContext(), hearts, lives)
        }

        override fun onTimeChanged(secondsLeft: Int) {
            binding.tvTime.text = "⏱ $secondsLeft"
        }

        override fun onGameOver(score: Int, lives: Int, win: Boolean) {
            var stars = 0
            var newRecord = false
            if (isEndless) {
                newRecord = progress.saveEndlessBest(score)
            } else {
                stars = if (win) lives else 0
                if (win) progress.saveStars(level.number, stars)
            }

            val delay = if (lives <= 0) 700L else 250L
            uiHandler.postDelayed({
                SoundPlayer.play(if (!isEndless && win) SoundPlayer.Sfx.WIN else SoundPlayer.Sfx.LOSE)
                if (isEndless) showEndlessResult(score, newRecord) else showResult(win, score, stars)
            }, delay)
        }

        override fun onBombHit() {
            if (settings.vibrationOn) Haptics.vibrate(requireContext())
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGameBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        progress = ProgressRepository(requireContext())
        settings = SettingsRepository(requireContext())
        isEndless = requireArguments().getBoolean("isEndless", false)
        userPaused = false

        if (isEndless) {
            binding.tvLevel.text = "ENDLESS MODE"
        } else {
            val levelNumber = requireArguments().getInt("levelNumber")
            level = LevelRepository.levels.first { it.number == levelNumber }
            binding.tvLevel.text = "LEVEL ${level.number}\nTarget ${level.targetScore}"
        }

        buildHoles()
        newGame()

        binding.btnPause.setOnClickListener { showPause() }
        binding.btnResume.setOnClickListener { hidePause() }
        binding.btnRestart.setOnClickListener {
            userPaused = false
            binding.pauseOverlay.visibility = View.GONE
            newGame()
            engine.start()
        }
        binding.btnQuit.setOnClickListener { findNavController().navigateUp() }

        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner) {
            if (userPaused) hidePause() else showPause()
        }
    }

    override fun onResume() {
        super.onResume()
        if (!userPaused) engine.start()
    }

    override fun onPause() {
        engine.pause()
        super.onPause()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        uiHandler.removeCallbacksAndMessages(null)
        resultDialog?.dismiss()
        resultDialog = null
        holeViews.clear()
        cellViews.clear()
        popupViews.clear()
        _binding = null
    }

    private fun newGame() {
        if (::engine.isInitialized) engine.pause()
        engine = if (isEndless) {
            GameEngine.endless(listener)
        } else {
            GameEngine.forLevel(level, listener)
        }
        binding.gridHoles.translationX = 0f
        holeViews.indices.forEach {
            clearEffect(it)
            resetHole(it)
        }
        if (isEndless) {
            binding.tvTime.text = "🏆 ${progress.getEndlessBest()}"
        }
    }

    private fun startLevel(next: Level) {
        level = next
        requireArguments().putInt("levelNumber", next.number)
        binding.tvLevel.text = "LEVEL ${level.number}\nTarget ${level.targetScore}"
        newGame()
        engine.start()
    }

    private fun buildHoles() {
        binding.gridHoles.clipChildren = false
        for (i in 0 until GameEngine.HOLE_COUNT) {
            val cell = FrameLayout(requireContext()).apply {
                clipChildren = false
                layoutParams = GridLayout.LayoutParams(
                    GridLayout.spec(i / 3, 1f),
                    GridLayout.spec(i % 3, 1f)
                ).apply {
                    width = 0
                    height = 0
                    setMargins(4, 4, 4, 4)
                }
                setOnClickListener { engine.onHoleTapped(i) }
            }
            val image = ImageView(requireContext()).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            val popup = TextView(requireContext()).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
                typeface = ResourcesCompat.getFont(requireContext(), R.font.press_start_2p)
                alpha = 0f
            }
            cell.addView(image)
            cell.addView(popup)
            binding.gridHoles.addView(cell)

            holeViews.add(image)
            cellViews.add(cell)
            popupViews.add(popup)
            resetHole(i)
        }
    }

    private fun resetHole(index: Int) = setSprite(index, R.drawable.hole_empty)

    private fun setSprite(index: Int, resId: Int) {
        holeViews[index].setImageDrawable(PixelUi.drawable(requireContext(), resId))
    }

    private fun clearEffect(hole: Int) {
        effectToken[hole]++
        hitActive[hole] = false
        val image = holeViews[hole]
        image.animate().cancel()
        image.scaleX = 1f
        image.scaleY = 1f
        cellViews[hole].translationZ = 0f
    }

    private fun endEffectLater(hole: Int, token: Int, delayMs: Long) {
        uiHandler.postDelayed({
            if (effectToken[hole] == token) {
                clearEffect(hole)
                resetHole(hole)
            }
        }, delayMs)
    }

    private fun playHitEffect(hole: Int, type: MoleType) {
        clearEffect(hole)
        hitActive[hole] = true
        val token = effectToken[hole]
        val image = holeViews[hole]
        cellViews[hole].translationZ = 10f   // angkat di atas lubang tetangga

        when (type) {
            MoleType.NORMAL -> {
                setSprite(hole, R.drawable.hole_mole_hit)
                image.pivotX = image.width / 2f
                image.pivotY = image.height.toFloat()
                image.animate().scaleX(1.12f).scaleY(0.8f).setDuration(70)
                    .withEndAction {
                        image.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
                    }.start()
                showPopup(popupViews[hole], "+${GameEngine.NORMAL_POINTS}", R.color.cream, 14f)
                endEffectLater(hole, token, 320L)
            }

            MoleType.GOLDEN -> {
                setSprite(hole, R.drawable.hole_golden_hit)
                image.pivotX = image.width / 2f
                image.pivotY = image.height.toFloat()
                image.animate().scaleX(1.3f).scaleY(1.3f).setDuration(130)
                    .setInterpolator(OvershootInterpolator())
                    .withEndAction {
                        image.animate().scaleX(1f).scaleY(1f).setDuration(160).start()
                    }.start()
                showPopup(popupViews[hole], "+${GameEngine.GOLDEN_POINTS}", R.color.gold, 18f)
                endEffectLater(hole, token, 450L)
            }

            MoleType.BOMB -> {
                val frames = listOf(
                    R.drawable.explosion_1, R.drawable.explosion_2,
                    R.drawable.explosion_3, R.drawable.explosion_4
                )
                frames.forEachIndexed { i, res ->
                    uiHandler.postDelayed({
                        if (effectToken[hole] == token) setSprite(hole, res)
                    }, i * 70L)
                }
                image.pivotX = image.width / 2f
                image.pivotY = image.height / 2f
                image.animate().scaleX(1.4f).scaleY(1.4f).setDuration(140)
                    .withEndAction {
                        image.animate().scaleX(1.2f).scaleY(1.2f).setDuration(200).start()
                    }.start()
                shakeBoard()
                flashScreen()
                showPopup(popupViews[hole], "BOOM!", R.color.accent_orange, 14f)
                endEffectLater(hole, token, frames.size * 70L + 120L)
            }
        }
    }

    private fun showPopup(popup: TextView, text: String, colorRes: Int, sizeSp: Float) {
        popup.animate().cancel()
        popup.text = text
        popup.textSize = sizeSp
        popup.setTextColor(ContextCompat.getColor(requireContext(), colorRes))
        popup.setShadowLayer(1f, 3f, 3f, ContextCompat.getColor(requireContext(), R.color.px_outline))
        popup.translationY = 0f
        popup.alpha = 1f
        popup.animate()
            .translationY(-48 * resources.displayMetrics.density)
            .alpha(0f)
            .setDuration(600)
            .start()
    }

    private fun shakeBoard() {
        val d = resources.displayMetrics.density
        ObjectAnimator.ofFloat(
            binding.gridHoles, View.TRANSLATION_X,
            0f, -8 * d, 8 * d, -6 * d, 6 * d, -3 * d, 3 * d, 0f
        ).setDuration(320).start()
    }

    private fun flashScreen() {
        binding.flashOverlay.animate().cancel()
        binding.flashOverlay.alpha = 0.45f
        binding.flashOverlay.animate().alpha(0f).setDuration(300).start()
    }

    private fun showResult(win: Boolean, score: Int, stars: Int) {
        val nextLevel = LevelRepository.levels.firstOrNull { it.number == level.number + 1 }
        val title = when {
            !win -> "GAGAL"
            nextLevel == null -> "GAME TAMAT!"
            else -> "LEVEL SELESAI!"
        }
        showResultDialog(
            title = title,
            scoreText = "Skor: $score / ${level.targetScore}",
            stars = stars,
            nextLevel = if (win) nextLevel else null
        )
    }

    private fun showEndlessResult(score: Int, newRecord: Boolean) {
        val best = if (newRecord) "REKOR BARU!" else "Terbaik: ${progress.getEndlessBest()}"
        showResultDialog("GAME OVER", "Skor: $score\n$best", null)
    }

    private fun showResultDialog(
        title: String,
        scoreText: String,
        stars: Int?,
        nextLevel: Level? = null
    ) {
        val dialogBinding = DialogResultBinding.inflate(layoutInflater)
        dialogBinding.tvResultTitle.text = title
        dialogBinding.tvResultScore.text = scoreText

        if (stars == null) {
            dialogBinding.starsRow.visibility = View.GONE
        } else {
            PixelUi.setStars(
                requireContext(),
                listOf(dialogBinding.ivStar1, dialogBinding.ivStar2, dialogBinding.ivStar3),
                stars
            )
        }
        dialogBinding.btnExit.text = if (isEndless) "Keluar" else "Pilih Level"

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogBinding.root)
            .setCancelable(false)
            .create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        if (nextLevel != null) {
            dialogBinding.btnNext.visibility = View.VISIBLE
            dialogBinding.btnNext.setOnClickListener {
                dialog.dismiss()
                startLevel(nextLevel)
            }
        }
        dialogBinding.btnRetry.setOnClickListener {
            dialog.dismiss()
            newGame()
            engine.start()
        }
        dialogBinding.btnExit.setOnClickListener {
            dialog.dismiss()
            findNavController().navigateUp()
        }

        resultDialog = dialog
        dialog.show()
    }

    private fun showPause() {
        if (userPaused) return
        userPaused = true
        engine.pause()
        binding.pauseOverlay.visibility = View.VISIBLE
    }

    private fun hidePause() {
        userPaused = false
        binding.pauseOverlay.visibility = View.GONE
        engine.start()
    }
}