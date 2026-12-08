package com.example.pukul_tikus.game

import android.os.Handler
import android.os.Looper
import com.example.pukul_tikus.data.Level
import kotlin.random.Random

enum class MoleType { NORMAL, GOLDEN, HELMET, BOMB }

data class SpawnParams(
    val moleUpTimeMs: Long,
    val spawnIntervalMs: Long,
    val bombChance: Float,
    val goldenChance: Float,
    val helmetChance: Float,
    val maxMoles: Int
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
        fun onMoleHit(hole: Int, type: MoleType)
        fun onHelmetHit(hole: Int)                 // pukulan pertama pada tikus berhelm
        fun onScoreChanged(score: Int)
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
        const val HELMET_POINTS = 30
        const val HELMET_HITS = 2
        private const val MAX_SLOTS = 3
        private const val HELMET_TIME_FACTOR = 1.5f    // tikus berhelm tampil lebih lama

        fun forLevel(level: Level, listener: Listener) = GameEngine(
            durationSec = level.durationSec,
            targetScore = level.targetScore,
            paramsFor = {
                SpawnParams(
                    level.moleUpTimeMs,
                    level.spawnIntervalMs,
                    level.bombChance,
                    level.goldenChance,
                    level.helmetChance,
                    level.maxMoles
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
                    goldenChance = 0.08f,
                    helmetChance = if (step >= 1) minOf(0.18f, 0.04f + (step - 1) * 0.02f) else 0f,
                    maxMoles = when {
                        score >= 500 -> 3
                        score >= 200 -> 2
                        else -> 1
                    }
                )
            },
            listener = listener
        )
    }

    // satu tikus yang sedang muncul
    private class ActiveMole(val hole: Int, val type: MoleType, var hitsLeft: Int)

    // satu "slot" menjalankan siklusnya sendiri: muncul, menghilang, jeda, muncul lagi
    private inner class Slot(val index: Int) {
        var mole: ActiveMole? = null
        var lastHole = -1
        val spawnRunnable = Runnable { spawn(this) }
        val hideRunnable = Runnable { hide(this, scheduleNext = true) }
    }

    private val slots = List(MAX_SLOTS) { Slot(it) }
    private val handler = Handler(Looper.getMainLooper())

    private var score = 0
    private var lives = START_LIVES
    private var timeLeft = durationSec ?: 0
    private var running = false
    private var finished = false

    // mode petunjuk: tikus pertama bertahan sampai dipukul
    var holdFirstMole = false
    private var firstHitDone = false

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
        // tiap slot mulai dengan jeda berbeda supaya tidak serempak
        slots.forEachIndexed { i, slot ->
            handler.postDelayed(slot.spawnRunnable, 500L + i * 350L)
        }
    }

    fun pause() {
        if (!running) return
        running = false
        handler.removeCallbacksAndMessages(null)
        slots.forEach { hide(it, scheduleNext = false) }
    }

    fun onHoleTapped(hole: Int) {
        if (!running) return
        val slot = slots.firstOrNull { it.mole?.hole == hole } ?: return
        val mole = slot.mole ?: return

        // tikus berhelm: pukulan pertama hanya merusak helm, tikus tetap muncul
        if (mole.type == MoleType.HELMET && mole.hitsLeft > 1) {
            mole.hitsLeft--
            listener.onHelmetHit(hole)
            return
        }

        handler.removeCallbacks(slot.hideRunnable)
        listener.onMoleHit(hole, mole.type)
        firstHitDone = true

        when (mole.type) {
            MoleType.NORMAL -> {
                score += NORMAL_POINTS
                listener.onScoreChanged(score)
            }
            MoleType.GOLDEN -> {
                score += GOLDEN_POINTS
                listener.onScoreChanged(score)
            }
            MoleType.HELMET -> {
                score += HELMET_POINTS
                listener.onScoreChanged(score)
            }
            MoleType.BOMB -> {
                lives--
                listener.onLivesChanged(lives)
                listener.onBombHit()
            }
        }

        hide(slot, scheduleNext = true)
        if (lives <= 0) finish()
    }

    private fun spawn(slot: Slot) {
        if (!running) return
        val params = paramsFor(score)

        // slot di atas batas tikus saat ini menunggu dulu (misalnya di Endless sebelum skor 200)
        if (slot.index >= params.maxMoles) {
            handler.postDelayed(slot.spawnRunnable, 700L)
            return
        }

        // pilih lubang yang kosong dan bukan lubang terakhir slot ini
        val occupied = slots.mapNotNull { it.mole?.hole }.toSet()
        val candidates = (0 until HOLE_COUNT).filter { it !in occupied && it != slot.lastHole }
        val hole = candidates.random()
        slot.lastHole = hole

        val roll = Random.nextFloat()
        val bomb = params.bombChance
        val golden = bomb + params.goldenChance
        val helmet = golden + params.helmetChance
        val type = when {
            roll < bomb -> MoleType.BOMB
            roll < golden -> MoleType.GOLDEN
            roll < helmet -> MoleType.HELMET
            else -> MoleType.NORMAL
        }

        slot.mole = ActiveMole(hole, type, if (type == MoleType.HELMET) HELMET_HITS else 1)

        val upTime = if (type == MoleType.HELMET) {
            (params.moleUpTimeMs * HELMET_TIME_FACTOR).toLong()
        } else {
            params.moleUpTimeMs
        }
        listener.onMoleShown(hole, type)

        val hold = holdFirstMole && !firstHitDone && slot.index == 0
        if (!hold) handler.postDelayed(slot.hideRunnable, upTime)
    }

    private fun hide(slot: Slot, scheduleNext: Boolean) {
        val mole = slot.mole ?: return
        slot.mole = null
        listener.onMoleHidden(mole.hole)
        if (scheduleNext && running) {
            // jeda sedikit diacak (±30%) supaya para tikus tidak muncul serempak
            val base = paramsFor(score).spawnIntervalMs
            val gap = (base * (0.7f + Random.nextFloat() * 0.6f)).toLong()
            handler.postDelayed(slot.spawnRunnable, gap)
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