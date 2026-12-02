package com.example.pukul_tikus.ui.game

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.graphics.drawable.BitmapDrawable
import android.widget.ImageView
import androidx.core.content.ContextCompat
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
    private var resultDialog: AlertDialog? = null
    private var userPaused = false

    private val listener = object : GameEngine.Listener {
        override fun onMoleShown(hole: Int, type: MoleType) {
            val sprite = when (type) {
                MoleType.NORMAL -> R.drawable.hole_mole
                MoleType.GOLDEN -> R.drawable.hole_golden
                MoleType.BOMB -> R.drawable.hole_bomb
            }
            setSprite(hole, sprite)
        }

        override fun onMoleHidden(hole: Int) = resetHole(hole)

        override fun onScoreChanged(score: Int) {
            binding.tvScore.text = "Skor: $score"
        }

        override fun onLivesChanged(lives: Int) {
            binding.tvLives.text = if (lives > 0) "❤️".repeat(lives) else "💔"
        }

        override fun onTimeChanged(secondsLeft: Int) {
            binding.tvTime.text = "⏱ $secondsLeft"
        }

        override fun onGameOver(score: Int, lives: Int, win: Boolean) {
            if (isEndless) {
                val newRecord = progress.saveEndlessBest(score)
                showEndlessResult(score, newRecord)
            } else {
                val stars = if (win) lives else 0
                if (win) progress.saveStars(level.number, stars)
                showResult(win, score, stars)
            }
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
        resultDialog?.dismiss()
        resultDialog = null
        holeViews.clear()
        _binding = null
    }

    private fun newGame() {
        if (::engine.isInitialized) engine.pause()
        engine = if (isEndless) {
            GameEngine.endless(listener)
        } else {
            GameEngine.forLevel(level, listener)
        }
        holeViews.indices.forEach { resetHole(it) }
        if (isEndless) {
            binding.tvTime.text = "🏆 ${progress.getEndlessBest()}"
        }
    }

    private fun buildHoles() {
        for (i in 0 until GameEngine.HOLE_COUNT) {
            val hole = ImageView(requireContext()).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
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
            binding.gridHoles.addView(hole)
            holeViews.add(hole)
            resetHole(i)
        }
    }

    private fun resetHole(index: Int) = setSprite(index, R.drawable.hole_empty)

    private fun setSprite(index: Int, resId: Int) {
        val drawable = ContextCompat.getDrawable(requireContext(), resId)
        // matikan penghalusan supaya pixel art tetap tajam saat diperbesar
        (drawable as? BitmapDrawable)?.paint?.isFilterBitmap = false
        holeViews[index].setImageDrawable(drawable)
    }

    private fun showResult(win: Boolean, score: Int, stars: Int) {
        val title = if (win) "Level Selesai!" else "Gagal"
        val message = "Skor: $score / ${level.targetScore}\n" +
                "★".repeat(stars) + "☆".repeat(3 - stars)
        showDialog(title, message)
    }

    private fun showEndlessResult(score: Int, newRecord: Boolean) {
        val message = "Skor: $score\n" +
                if (newRecord) "🏆 Rekor baru!" else "🏆 Terbaik: ${progress.getEndlessBest()}"
        showDialog("Game Over", message)
    }

    private fun showDialog(title: String, message: String) {
        resultDialog = AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton("Ulangi") { _, _ ->
                newGame()
                engine.start()
            }
            .setNegativeButton(if (isEndless) "Keluar" else "Pilih Level") { _, _ ->
                findNavController().navigateUp()
            }
            .show()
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