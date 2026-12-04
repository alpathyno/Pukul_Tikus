package com.example.pukul_tikus.game

import android.os.Handler
import android.os.Looper
import com.example.pukul_tikus.data.Level
import kotlin.random.Random

enum class MoleType { NORMAL, GOLDEN, BOMB }

data class SpawnParams(
    val moleUpTimeMs: Long,
    val spawnIntervalMs: Long,
    val bombChance: Float,
    val goldenChance: Float
)

class GameEngine private constructor(
    private val durationSec: Int?,       // null = tanpa timer (endless)
    private val targetScore: Int?,       // null = tanpa target (endless)
    private val paramsFor: (Int) -> SpawnParams,
    private val listener: Listener
) {
    interface Listener {
        fun onMoleShown(hole: Int, type: MoleType)
        fun onMoleHidden(hole: Int)
        fun onScoreChanged(score: Int)
        fun onMoleHit(hole: Int, type: MoleType)
        fun onLivesChanged(lives: Int)
        fun onTimeChanged(secondsLeft: Int)
        fun onGameOver(score: Int, lives: Int, win: Boolean)
        fun onBombHit()
    }

    companion object {
        const val HOLE_COUNT = 9
        const val START_LIVES = 3
        const val NORMAL_POINTS = 10
        const val GOLDEN_POINTS = 50

        fun forLevel(level: Level, listener: Listener) = GameEngine(
            durationSec = level.durationSec,
            targetScore = level.targetScore,
            paramsFor = {
                SpawnParams(
                    level.moleUpTimeMs,
                    level.spawnIntervalMs,
                    level.bombChance,
                    level.goldenChance
                )
            },
            listener = listener
        )

        fun endless(listener: Listener) = GameEngine(
            durationSec = null,
            targetScore = null,
            paramsFor = { score ->
                val step = score / 100
                SpawnParams(
                    moleUpTimeMs = maxOf(500L, 1200L - step * 60L),
                    spawnIntervalMs = maxOf(150L, 400L - step * 20L),
                    bombChance = minOf(0.30f, 0.05f + step * 0.02f),
                    goldenChance = 0.08f
                )
            },
            listener = listener
        )
    }

    private val handler = Handler(Looper.getMainLooper())

    private var score = 0
    private var lives = START_LIVES
    private var timeLeft = durationSec ?: 0
    private var activeHole = -1
    private var activeType = MoleType.NORMAL
    private var lastHole = -1
    private var running = false
    private var finished = false

    private val spawnRunnable = Runnable { spawnMole() }

    private val hideRunnable = Runnable { hideMole(scheduleNext = true) }

    private val tickRunnable = object : Runnable {
        override fun run() {
            timeLeft--
            listener.onTimeChanged(timeLeft)
            if (timeLeft <= 0) finish() else handler.postDelayed(this, 1000)
        }
    }

    fun isRunning(): Boolean = running

    fun start() {
        if (running || finished) return
        running = true
        listener.onScoreChanged(score)
        listener.onLivesChanged(lives)
        if (durationSec != null) {
            listener.onTimeChanged(timeLeft)
            handler.postDelayed(tickRunnable, 1000)
        }
        handler.postDelayed(spawnRunnable, 500)
    }

    fun pause() {
        if (!running) return
        running = false
        handler.removeCallbacksAndMessages(null)
        hideMole(scheduleNext = false)
    }

    fun onHoleTapped(hole: Int) {
        if (!running || hole != activeHole) return
        handler.removeCallbacks(hideRunnable)
        listener.onMoleHit(activeHole, activeType)
        when (activeType) {
            MoleType.NORMAL -> {
                score += NORMAL_POINTS
                listener.onScoreChanged(score)
            }
            MoleType.GOLDEN -> {
                score += GOLDEN_POINTS
                listener.onScoreChanged(score)
            }
            MoleType.BOMB -> {
                lives--
                listener.onLivesChanged(lives)
                listener.onBombHit()
            }
        }

        hideMole(scheduleNext = true)
        if (lives <= 0) finish()
    }

    private fun spawnMole() {
        if (!running) return
        val params = paramsFor(score)

        var hole: Int
        do {
            hole = Random.nextInt(HOLE_COUNT)
        } while (hole == lastHole)
        lastHole = hole

        val roll = Random.nextFloat()
        val type = when {
            roll < params.bombChance -> MoleType.BOMB
            roll < params.bombChance + params.goldenChance -> MoleType.GOLDEN
            else -> MoleType.NORMAL
        }

        activeHole = hole
        activeType = type
        listener.onMoleShown(hole, type)
        handler.postDelayed(hideRunnable, params.moleUpTimeMs)
    }

    private fun hideMole(scheduleNext: Boolean) {
        if (activeHole == -1) return
        listener.onMoleHidden(activeHole)
        activeHole = -1
        if (scheduleNext && running) {
            handler.postDelayed(spawnRunnable, paramsFor(score).spawnIntervalMs)
        }
    }

    private fun finish() {
        if (finished) return
        finished = true
        pause()
        val win = lives > 0 && (targetScore == null || score >= targetScore)
        listener.onGameOver(score, lives, win)
    }
}