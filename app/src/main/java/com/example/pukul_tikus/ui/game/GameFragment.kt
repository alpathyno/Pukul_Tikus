package com.example.pukul_tikus.ui.game

import android.os.Bundle
import android.view.Gravity
import android.animation.ObjectAnimator
import android.graphics.Color
import com.example.pukul_tikus.databinding.ItemIntroRowBinding
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import android.animation.ValueAnimator
import android.view.animation.AccelerateInterpolator
import android.view.animation.LinearInterpolator
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import androidx.core.view.doOnLayout
import androidx.core.view.WindowInsetsControllerCompat
import android.os.Handler
import android.os.Looper
import android.view.animation.DecelerateInterpolator
import kotlin.random.Random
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
import com.example.pukul_tikus.ui.ConfirmDialog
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
    private val hammerViews = mutableListOf<ImageView>()

    // geometri palu, mengikuti gambar hammer.png (jangan diubah kalau sprite-nya tidak diganti)
    private val HAMMER_SIZE = 1.1f          // ukuran palu dibanding lebar lubang
    private val HAMMER_GRIP_X = 0.86f      // titik pegangan (poros ayunan) pada gambar
    private val HAMMER_GRIP_Y = 0.17f
    private val HAMMER_HEAD_X = 0.33f      // titik tengah kepala palu pada gambar
    private val HAMMER_HEAD_Y = 0.70f
    private val HAMMER_RAISED_DEG = 70f    // sudut awal saat palu terangkat
    private val rowScale = floatArrayOf(0.88f, 1.0f, 1.12f)      // baris belakang lebih kecil, depan lebih besar
    private val rowOffsetDp = floatArrayOf(-6f, 6f, -6f)          // geser selang-seling antar baris
    private val cellViews = mutableListOf<FrameLayout>()
    private val popupViews = mutableListOf<TextView>()
    private val debrisViews = mutableListOf<ImageView>()
    private val hitActive = BooleanArray(GameEngine.HOLE_COUNT)
    private val effectToken = IntArray(GameEngine.HOLE_COUNT)
    private val uiHandler = Handler(Looper.getMainLooper())
    private var resultDialog: AlertDialog? = null
    private var introShowing = false
    private var tutorialStep = -1      // -1 tidak aktif, 0 menunggu pukulan pertama, 1 petunjuk skor dan nyawa
    private var hintToken = 0
    private var hintBounce: ObjectAnimator? = null
    private var countingDown = false
    private var countdownIndex = 0
    private val countdownLabels = listOf("3", "2", "1", "GO!")

    private val countdownStep = object : Runnable {
        override fun run() {
            if (_binding == null || !countingDown) return
            if (countdownIndex < countdownLabels.size) {
                val isGo = countdownIndex == countdownLabels.lastIndex
                showCountdownLabel(countdownLabels[countdownIndex], isGo)
                SoundPlayer.play(if (isGo) SoundPlayer.Sfx.GO else SoundPlayer.Sfx.TICK)
                countdownIndex++
                uiHandler.postDelayed(this, if (isGo) 500L else 800L)
            } else {
                finishCountdown()
            }
        }
    }
    private var userPaused = false

    private val listener = object : GameEngine.Listener {
        override fun onMoleShown(hole: Int, type: MoleType) {
            clearEffect(hole)
            val sprite = when (type) {
                MoleType.NORMAL -> R.drawable.hole_mole
                MoleType.GOLDEN -> R.drawable.hole_golden
                MoleType.HELMET -> R.drawable.hole_helmet
                MoleType.BOMB -> R.drawable.hole_bomb
            }
            setSprite(hole, sprite)
            if (tutorialStep == 0) showHoleHint(hole)
        }

        override fun onMoleHidden(hole: Int) {
            if (tutorialStep == 0) hideHint()
            // kalau efek pukulan sedang jalan, biarkan efeknya selesai dulu
            if (!hitActive[hole]) resetHole(hole)
        }

        override fun onMoleHit(hole: Int, type: MoleType) {
            if (tutorialStep == 0) onFirstHit()
            val sfx = when (type) {
                MoleType.NORMAL, MoleType.HELMET -> SoundPlayer.Sfx.HIT
                MoleType.GOLDEN -> SoundPlayer.Sfx.GOLDEN
                MoleType.BOMB -> SoundPlayer.Sfx.BOMB
            }
            SoundPlayer.play(sfx)
            playHitEffect(hole, type)
        }

        // pukulan pertama pada tikus berhelm: helm retak, tikus tetap muncul
        override fun onHelmetHit(hole: Int) {
            SoundPlayer.play(SoundPlayer.Sfx.CLANG)
            setSprite(hole, R.drawable.hole_helmet_cracked)
            helmetBump(hole)
        }

        override fun onScoreChanged(score: Int) {
            binding.tvScore.text = getString(R.string.game_score, score)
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
            binding.tvLevel.text = getString(R.string.game_endless_title)
        } else {
            val levelNumber = requireArguments().getInt("levelNumber")
            level = LevelRepository.levels.first { it.number == levelNumber }
            binding.tvLevel.text = levelHeader()
        }

        buildHoles()
        newGame()

        binding.btnStart.setOnClickListener { startFromIntro() }
        binding.btnIntroBack.setOnClickListener { findNavController().navigateUp() }
        showIntro()

        binding.btnPause.setOnClickListener { showPause() }
        binding.btnResume.setOnClickListener { hidePause() }
        binding.btnRestart.setOnClickListener {
            userPaused = false
            binding.pauseOverlay.visibility = View.GONE
            newGame()
            startCountdown()
        }
        binding.btnQuit.setOnClickListener { confirmQuit() }

        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner) {
            when {
                introShowing -> findNavController().navigateUp()
                countingDown -> {
                    cancelCountdown()
                    showPause()
                }
                userPaused -> hidePause()
                else -> showPause()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!userPaused && !introShowing && !countingDown) engine.start()
    }

    override fun onPause() {
        if (countingDown) {
            cancelCountdown()
            showPause()
        }
        engine.pause()
        super.onPause()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        uiHandler.removeCallbacksAndMessages(null)
        countingDown = false
        resultDialog?.dismiss()
        resultDialog = null
        holeViews.clear()
        hammerViews.clear()
        debrisViews.clear()
        cellViews.clear()
        hintBounce?.cancel()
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
        tutorialStep = if (!isEndless && level.number == 1 && !progress.isTutorialSeen()) 0 else -1
        engine.holdFirstMole = tutorialStep == 0
        hideHint()
        binding.gridHoles.translationX = 0f
        holeViews.indices.forEach {
            clearEffect(it)
            resetHole(it)
        }
        binding.tvScore.text = getString(R.string.game_score, 0)
        PixelUi.setHearts(
            requireContext(),
            listOf(binding.ivHeart1, binding.ivHeart2, binding.ivHeart3),
            GameEngine.START_LIVES
        )
        binding.tvTime.text = if (isEndless) {
            "🏆 ${progress.getEndlessBest()}"
        } else {
            "⏱ ${level.durationSec}"
        }
    }

    private fun startLevel(next: Level) {
        level = next
        requireArguments().putInt("levelNumber", next.number)
        binding.tvLevel.text = levelHeader()
        newGame()
        showIntro()
    }

    // "LEVEL 1" emas dan besar, "Target 100" krem dan lebih kecil
    private fun levelHeader(): CharSequence {
        val raw = getString(R.string.game_level_header, level.number, level.targetScore)
        val cut = raw.indexOf('\n')
        val text = SpannableString(raw)
        if (cut > 0) {
            val gold = ContextCompat.getColor(requireContext(), R.color.gold)
            val cream = ContextCompat.getColor(requireContext(), R.color.cream)
            text.setSpan(ForegroundColorSpan(gold), 0, cut, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            text.setSpan(ForegroundColorSpan(cream), cut + 1, raw.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            text.setSpan(RelativeSizeSpan(0.65f), cut + 1, raw.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return text
    }

    private fun buildHoles() {
        binding.gridHoles.clipChildren = false
        for (i in 0 until GameEngine.HOLE_COUNT) {
            val cell = FrameLayout(requireContext()).apply {
                clipChildren = false
                scaleX = rowScale[i / 3]
                scaleY = rowScale[i / 3]
                translationX = rowOffsetDp[i / 3] * resources.displayMetrics.density
                layoutParams = GridLayout.LayoutParams(
                    GridLayout.spec(i / 3, 1f),
                    GridLayout.spec(i % 3, 1f)
                ).apply {
                    width = 0
                    height = 0
                    setMargins(4, 4, 4, 4)
                }
                setOnClickListener { onHoleClicked(i) }
            }
            val image = ImageView(requireContext()).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            val debris = ImageView(requireContext()).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = FrameLayout.LayoutParams(1, 1, Gravity.CENTER)   // ukuran diatur setelah layout
                setImageDrawable(PixelUi.drawable(requireContext(), R.drawable.helmet_piece))
                visibility = View.INVISIBLE
            }
            val hammer = ImageView(requireContext()).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = FrameLayout.LayoutParams(1, 1)
                setImageDrawable(PixelUi.drawable(requireContext(), R.drawable.hammer))
                visibility = View.INVISIBLE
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
            cell.addView(debris)
            cell.addView(hammer)
            cell.addView(popup)
            binding.gridHoles.addView(cell)

            cell.doOnLayout {
                val hs = (it.width * HAMMER_SIZE).toInt()
                hammer.layoutParams = FrameLayout.LayoutParams(hs, hs)
                val ds = (it.width * 0.5f).toInt()
                debris.layoutParams = FrameLayout.LayoutParams(ds, ds, Gravity.CENTER)
            }

            holeViews.add(image)
            cellViews.add(cell)
            popupViews.add(popup)
            hammerViews.add(hammer)
            debrisViews.add(debris)
            resetHole(i)
        }
    }

    private fun onHoleClicked(i: Int) {
        if (!engine.isRunning()) return
        swingHammer(i)
        engine.onHoleTapped(i)
    }

    private fun swingHammer(i: Int) {
        val cell = cellViews[i]
        val hammer = hammerViews[i]
        val hs = hammer.width.toFloat()
        if (hs < 2f) return

        // posisi poros (pegangan) dihitung supaya kepala palu mendarat di kepala tikus
        val gripX = HAMMER_GRIP_X * hs
        val gripY = HAMMER_GRIP_Y * hs
        val headDx = (HAMMER_HEAD_X - HAMMER_GRIP_X) * hs
        val headDy = (HAMMER_HEAD_Y - HAMMER_GRIP_Y) * hs
        val targetX = cell.width / 2f
        val targetY = cell.height / 2f - 0.1f * cell.width

        hammer.animate().cancel()
        hammer.pivotX = gripX
        hammer.pivotY = gripY
        hammer.translationX = targetX - headDx - gripX
        hammer.translationY = targetY - headDy - gripY
        hammer.rotation = HAMMER_RAISED_DEG
        hammer.alpha = 1f
        hammer.visibility = View.VISIBLE
        cell.translationZ = 20f     // angkat di atas lubang tetangga selama mengayun

        hammer.animate()
            .setStartDelay(0)
            .rotation(0f)
            .setDuration(70)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                // hantaman: memantul sedikit, lalu memudar
                hammer.animate()
                    .rotation(-8f)
                    .setDuration(40)
                    .setInterpolator(LinearInterpolator())
                    .withEndAction {
                        hammer.animate()
                            .setStartDelay(50)
                            .alpha(0f)
                            .setDuration(120)
                            .withEndAction {
                                hammer.visibility = View.INVISIBLE
                                cell.translationZ = if (hitActive[i]) 10f else 0f
                            }
                            .start()
                    }
                    .start()
            }
            .start()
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
        debrisViews[hole].animate().cancel()
        debrisViews[hole].visibility = View.INVISIBLE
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

            MoleType.HELMET -> {
                setSprite(hole, R.drawable.hole_mole_hit)       // helm sudah lepas, tikus pusing
                image.pivotX = image.width / 2f
                image.pivotY = image.height.toFloat()
                image.animate().scaleX(1.12f).scaleY(0.8f).setDuration(70)
                    .withEndAction {
                        image.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
                    }.start()
                flyHelmet(hole)
                showPopup(popupViews[hole], "+${GameEngine.HELMET_POINTS}", R.color.accent_orange, 16f)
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

    // pukulan pertama: tikus membal sedikit dan muncul tulisan CLANG!
    private fun helmetBump(hole: Int) {
        val image = holeViews[hole]
        image.animate().cancel()
        image.scaleX = 1f
        image.scaleY = 1f
        image.pivotX = image.width / 2f
        image.pivotY = image.height.toFloat()
        image.animate().scaleX(1.1f).scaleY(0.88f).setDuration(60)
            .withEndAction {
                image.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
            }.start()
        showPopup(popupViews[hole], "CLANG!", R.color.cream, 11f)
    }

    // pukulan kedua: helm terlempar ke atas sambil berputar
    private fun flyHelmet(hole: Int) {
        val w = cellViews[hole].width.toFloat()
        val debris = debrisViews[hole]
        val side = if (Random.nextBoolean()) 1f else -1f

        debris.animate().cancel()
        debris.translationX = 0f
        debris.translationY = -0.25f * w
        debris.rotation = 0f
        debris.alpha = 1f
        debris.visibility = View.VISIBLE
        debris.animate()
            .setStartDelay(0)
            .translationX(side * 0.45f * w)
            .translationY(-1.05f * w)
            .rotation(side * 540f)
            .alpha(0f)
            .setDuration(650)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction { debris.visibility = View.INVISIBLE }
            .start()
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
        val ctx = requireContext()
        val nextLevel = LevelRepository.levels.firstOrNull { it.number == level.number + 1 }
        val title = when {
            !win -> ctx.getString(R.string.result_lose)
            nextLevel == null -> ctx.getString(R.string.result_finished)
            else -> ctx.getString(R.string.result_win)
        }
        showResultDialog(
            title = title,
            score = score,
            scoreText = { n -> ctx.getString(R.string.result_score_target, n, level.targetScore) },
            stars = stars,
            nextLevel = if (win) nextLevel else null
        )
    }

    private fun showEndlessResult(score: Int, newRecord: Boolean) {
        val ctx = requireContext()
        val best = if (newRecord) {
            ctx.getString(R.string.result_new_record)
        } else {
            ctx.getString(R.string.result_best, progress.getEndlessBest())
        }
        showResultDialog(
            ctx.getString(R.string.result_gameover),
            score,
            { n -> ctx.getString(R.string.game_score, n) + "\n" + best },
            null
        )
    }

    private fun showResultDialog(
        title: String,
        score: Int,
        scoreText: (Int) -> String,
        stars: Int?,
        nextLevel: Level? = null
    ) {
        val dialogBinding = DialogResultBinding.inflate(layoutInflater)
        dialogBinding.tvResultTitle.text = title
        dialogBinding.tvResultScore.text = scoreText(0)

        val starViews = listOf(dialogBinding.ivStar1, dialogBinding.ivStar2, dialogBinding.ivStar3)
        if (stars == null) {
            dialogBinding.starsRow.visibility = View.GONE
        } else {
            starViews.forEach { it.visibility = View.INVISIBLE }   // muncul satu per satu nanti
        }
        dialogBinding.btnExit.text =
            getString(if (isEndless) R.string.common_exit else R.string.result_select_level)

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
            startCountdown()
        }
        dialogBinding.btnExit.setOnClickListener {
            dialog.dismiss()
            findNavController().navigateUp()
        }

        resultDialog = dialog
        dialog.show()
        dialog.window?.let { w ->
            WindowInsetsControllerCompat(w, w.decorView).hide(WindowInsetsCompat.Type.systemBars())
        }

        playResultAnimation(dialog, dialogBinding, score, scoreText, stars, starViews)
    }

    private fun playResultAnimation(
        dialog: AlertDialog,
        b: DialogResultBinding,
        score: Int,
        scoreText: (Int) -> String,
        stars: Int?,
        starViews: List<ImageView>
    ) {
        val handler = Handler(Looper.getMainLooper())

        // skor berhitung naik, makin besar skornya makin lama (500 - 1200 ms)
        val counter = ValueAnimator.ofInt(0, score).apply {
            duration = if (score == 0) 0L else (score * 4L).coerceIn(500L, 1200L)
            addUpdateListener { b.tvResultScore.text = scoreText(it.animatedValue as Int) }
        }

        // kalau dialog ditutup di tengah animasi, hentikan semuanya
        dialog.setOnDismissListener {
            counter.cancel()
            handler.removeCallbacksAndMessages(null)
        }
        counter.start()

        if (stars == null) return

        val pitches = floatArrayOf(1.0f, 1.26f, 1.5f)    // C - E - G, nada naik tiap bintang
        val startDelay = counter.duration + 250L
        starViews.forEachIndexed { i, view ->
            handler.postDelayed({
                val earned = i < stars
                val res = if (earned) R.drawable.star_full else R.drawable.star_empty
                view.setImageDrawable(PixelUi.drawable(requireContext(), res))
                view.scaleX = 0f
                view.scaleY = 0f
                view.visibility = View.VISIBLE
                view.animate().scaleX(1f).scaleY(1f)
                    .setDuration(260)
                    .setInterpolator(OvershootInterpolator(3f))
                    .start()
                if (earned) SoundPlayer.play(SoundPlayer.Sfx.STAR, pitches[i])
            }, startDelay + i * 380L)
        }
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

    // ---------------- petunjuk bermain pertama kali ----------------

    private fun showHoleHint(hole: Int) {
        val cell = cellViews[hole]
        val d = resources.displayMetrics.density
        val cellLoc = IntArray(2)
        val layerLoc = IntArray(2)
        cell.getLocationInWindow(cellLoc)
        binding.hintLayer.getLocationInWindow(layerLoc)

        val w = cell.width * cell.scaleX
        val h = cell.height * cell.scaleY
        val cx = cellLoc[0] - layerLoc[0] + w / 2f
        val cy = cellLoc[1] - layerLoc[1] + h / 2f
        val headTop = cy - 0.45f * w
        val headBottom = cy + 0.35f * w

        // kalau lubang dekat bagian atas layar, panah dan teks pindah ke bawah lubang
        val above = headTop > 150 * d
        placeHint(getString(R.string.tutorial_tap), cx, if (above) headTop else headBottom, pointDown = above)
    }

    private fun showHudHint(target: View, textRes: Int) {
        val layerLoc = IntArray(2)
        val targetLoc = IntArray(2)
        binding.hintLayer.getLocationInWindow(layerLoc)
        target.getLocationInWindow(targetLoc)
        val cx = targetLoc[0] - layerLoc[0] + target.width / 2f
        val bottom = targetLoc[1] - layerLoc[1] + target.height.toFloat()
        placeHint(getString(textRes), cx, bottom, pointDown = false)
    }

    // anchorY = titik yang ditunjuk panah (ujung panah menyentuh titik ini)
    private fun placeHint(text: String, cx: Float, anchorY: Float, pointDown: Boolean) {
        val d = resources.displayMetrics.density
        val layer = binding.hintLayer
        val arrow = binding.hintArrow
        val bubble = binding.hintBubble
        val token = ++hintToken

        bubble.text = text
        arrow.setImageDrawable(PixelUi.drawable(requireContext(), R.drawable.hint_arrow))
        arrow.rotation = if (pointDown) 0f else 180f
        layer.animate().cancel()
        layer.alpha = 0f
        layer.visibility = View.VISIBLE

        // tunggu sampai ukuran panah dan papan teks diketahui
        layer.post {
            if (_binding == null || token != hintToken) return@post
            val ah = arrow.height.toFloat()
            val aw = arrow.width.toFloat()
            val bw = bubble.width.toFloat()
            val bh = bubble.height.toFloat()

            val arrowTop = if (pointDown) anchorY - ah - 2 * d else anchorY + 2 * d
            val bubbleTop = if (pointDown) arrowTop - bh - 6 * d else arrowTop + ah + 6 * d
            val margin = 12 * d
            val maxX = (layer.width - bw - margin).coerceAtLeast(margin)

            arrow.translationX = cx - aw / 2f
            arrow.translationY = arrowTop
            bubble.translationX = (cx - bw / 2f).coerceIn(margin, maxX)
            bubble.translationY = bubbleTop

            layer.animate().setStartDelay(0).alpha(1f).setDuration(250).start()
            startHintBounce(arrow, pointDown)
        }
    }

    private fun startHintBounce(arrow: View, pointDown: Boolean) {
        hintBounce?.cancel()
        val d = resources.displayMetrics.density
        val base = arrow.translationY
        hintBounce = ObjectAnimator.ofFloat(
            arrow, View.TRANSLATION_Y, base, base + (if (pointDown) 8 else -8) * d
        ).apply {
            duration = 450
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            start()
        }
    }

    private fun hideHint() {
        hintToken++
        hintBounce?.cancel()
        hintBounce = null
        val b = _binding ?: return
        b.hintLayer.animate().cancel()
        b.hintLayer.visibility = View.GONE
    }

    // pukulan pertama kena: tandai sudah lihat, lalu tampilkan petunjuk skor dan nyawa
    private fun onFirstHit() {
        progress.markTutorialSeen()
        tutorialStep = 1
        hideHint()
        uiHandler.postDelayed({
            if (_binding != null && tutorialStep == 1) showHudHint(binding.tvScore, R.string.tutorial_score)
        }, 800L)
        uiHandler.postDelayed({
            if (_binding != null && tutorialStep == 1) showHudHint(binding.ivHeart2, R.string.tutorial_lives)
        }, 4200L)
        uiHandler.postDelayed({
            if (_binding != null && tutorialStep == 1) {
                hideHint()
                tutorialStep = -1
            }
        }, 7600L)
    }

    private fun confirmQuit() {
        ConfirmDialog.show(
            context = requireContext(),
            inflater = layoutInflater,
            title = getString(R.string.exit_title),
            message = getString(
                if (isEndless) R.string.confirm_quit_endless else R.string.confirm_quit_level
            ),
            yesText = getString(R.string.exit_yes),
            noText = getString(R.string.exit_no)
        ) {
            findNavController().navigateUp()
        }
    }

    private fun showIntro() {
        introShowing = true
        binding.introItems.removeAllViews()

        if (isEndless) {
            binding.tvIntroTitle.text = getString(R.string.game_endless_title)
            binding.tvIntroGoal.text = getString(R.string.intro_endless_goal, progress.getEndlessBest())
            addIntroRow(R.drawable.hole_mole, getString(R.string.intro_normal, GameEngine.NORMAL_POINTS))
            addIntroRow(R.drawable.hole_golden, getString(R.string.intro_golden, GameEngine.GOLDEN_POINTS))
            addIntroRow(R.drawable.hole_helmet, getString(R.string.intro_helmet, GameEngine.HELMET_POINTS))
            addIntroRow(R.drawable.hole_bomb, getString(R.string.intro_bomb))
            binding.tvIntroNote.text = getString(R.string.intro_endless_note)
        } else {
            binding.tvIntroTitle.text = getString(R.string.intro_level_title, level.number)
            binding.tvIntroGoal.text = getString(R.string.intro_goal, level.targetScore, level.durationSec)
            addIntroRow(R.drawable.hole_mole, getString(R.string.intro_normal, GameEngine.NORMAL_POINTS))
            if (level.goldenChance > 0f) {
                addIntroRow(R.drawable.hole_golden, getString(R.string.intro_golden, GameEngine.GOLDEN_POINTS))
            }
            if (level.helmetChance > 0f) {
                addIntroRow(R.drawable.hole_helmet, getString(R.string.intro_helmet, GameEngine.HELMET_POINTS))
            }
            if (level.bombChance > 0f) {
                addIntroRow(R.drawable.hole_bomb, getString(R.string.intro_bomb))
            }
            binding.tvIntroNote.text = levelNote()
        }
        binding.introOverlay.visibility = View.VISIBLE
    }

    private fun addIntroRow(iconRes: Int, text: String) {
        val row = ItemIntroRowBinding.inflate(layoutInflater, binding.introItems, false)
        row.ivIntroIcon.setImageDrawable(PixelUi.drawable(requireContext(), iconRes))
        row.tvIntroText.text = text
        binding.introItems.addView(row.root)
    }

    // catatan khusus level, dibuat otomatis dengan membandingkan level sebelumnya
    private fun levelNote(): String {
        val prev = LevelRepository.levels.firstOrNull { it.number == level.number - 1 }
        val notes = mutableListOf<String>()
        if (prev == null) {
            notes += getString(R.string.note_intro_level)
        } else {
            if (prev.bombChance == 0f && level.bombChance > 0f) notes += getString(R.string.note_new_bomb)
            if (prev.goldenChance == 0f && level.goldenChance > 0f) notes += getString(R.string.note_new_golden)
            if (prev.helmetChance == 0f && level.helmetChance > 0f) notes += getString(R.string.note_new_helmet)
            if (level.maxMoles > prev.maxMoles) notes += getString(R.string.note_multi_moles)
            if (level.moleUpTimeMs < prev.moleUpTimeMs) notes += getString(R.string.note_faster)
        }
        notes += getString(R.string.note_lives, GameEngine.START_LIVES)
        return notes.joinToString("\n")
    }

    private fun startFromIntro() {
        introShowing = false
        binding.introOverlay.visibility = View.GONE
        startCountdown()
    }

    private fun startCountdown() {
        countingDown = true
        countdownIndex = 0
        binding.countdownOverlay.visibility = View.VISIBLE
        uiHandler.removeCallbacks(countdownStep)
        uiHandler.post(countdownStep)
    }

    private fun showCountdownLabel(text: String, isGo: Boolean) {
        val tv = binding.tvCountdown
        tv.text = text
        tv.setTextColor(
            ContextCompat.getColor(requireContext(), if (isGo) R.color.accent_orange else R.color.gold)
        )
        tv.animate().cancel()
        tv.scaleX = 1.8f
        tv.scaleY = 1.8f
        tv.alpha = 0f
        tv.animate().scaleX(1f).scaleY(1f).alpha(1f)
            .setDuration(250)
            .setInterpolator(OvershootInterpolator())
            .start()
    }

    private fun finishCountdown() {
        countingDown = false
        binding.countdownOverlay.visibility = View.GONE
        engine.start()
    }

    private fun cancelCountdown() {
        countingDown = false
        uiHandler.removeCallbacks(countdownStep)
        binding.countdownOverlay.visibility = View.GONE
    }
}