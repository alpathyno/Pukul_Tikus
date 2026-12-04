package com.example.pukul_tikus.game

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.example.pukul_tikus.R
import com.example.pukul_tikus.data.SettingsRepository

object SoundPlayer {

    enum class Sfx { HIT, GOLDEN, BOMB, WIN, LOSE, CLICK, TICK, GO, STAR }

    private var initialized = false
    private var soundPool: SoundPool? = null
    private val sounds = mutableMapOf<Sfx, Int>()
    private var music: MediaPlayer? = null
    private lateinit var settings: SettingsRepository

    fun init(context: Context) {
        if (initialized) return
        initialized = true

        val app = context.applicationContext
        settings = SettingsRepository(app)

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val pool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attrs)
            .build()
        sounds[Sfx.HIT] = pool.load(app, R.raw.sfx_hit, 1)
        sounds[Sfx.CLICK] = pool.load(app, R.raw.sfx_click, 1)
        sounds[Sfx.GOLDEN] = pool.load(app, R.raw.sfx_golden, 1)
        sounds[Sfx.BOMB] = pool.load(app, R.raw.sfx_bomb, 1)
        sounds[Sfx.WIN] = pool.load(app, R.raw.sfx_win, 1)
        sounds[Sfx.LOSE] = pool.load(app, R.raw.sfx_lose, 1)
        sounds[Sfx.TICK] = pool.load(app, R.raw.sfx_tick, 1)
        sounds[Sfx.GO] = pool.load(app, R.raw.sfx_go, 1)
        sounds[Sfx.STAR] = pool.load(app, R.raw.sfx_ting, 1)
        soundPool = pool

        music = MediaPlayer.create(app, R.raw.bgm)?.apply {
            isLooping = true
            setVolume(0.5f, 0.5f)
        }
    }

    fun play(sfx: Sfx, rate: Float = 1f) {
        if (!initialized || !settings.sfxOn) return
        val id = sounds[sfx] ?: return
        val volume = if (sfx == Sfx.CLICK) 0.6f else 1f
        soundPool?.play(id, volume, volume, 1, 0, rate)
    }

    fun startMusic() {
        if (!initialized || !settings.musicOn) return
        music?.let { if (!it.isPlaying) it.start() }
    }

    fun pauseMusic() {
        music?.let { if (it.isPlaying) it.pause() }
    }

    // dipanggil dari Settings saat saklar Musik diubah
    fun setMusicEnabled(enabled: Boolean) {
        if (enabled) startMusic() else pauseMusic()
    }

    fun release() {
        music?.release()
        music = null
        soundPool?.release()
        soundPool = null
        sounds.clear()
        initialized = false
    }
}