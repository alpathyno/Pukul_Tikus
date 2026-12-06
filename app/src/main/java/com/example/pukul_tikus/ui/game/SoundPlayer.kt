package com.example.pukul_tikus.game

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.example.pukul_tikus.R
import com.example.pukul_tikus.data.SettingsRepository

object SoundPlayer {

    enum class Sfx { HIT, GOLDEN, BOMB, WIN, LOSE, CLICK, TICK, GO, STAR, CLANG }
    enum class Track { MENU, GAME }

    private var initialized = false
    private var soundPool: SoundPool? = null
    private val sounds = mutableMapOf<Sfx, Int>()
    private val tracks = mutableMapOf<Track, MediaPlayer>()
    private val baseVolume = mapOf(Track.MENU to 0.45f, Track.GAME to 0.5f)
    private var currentTrack = Track.MENU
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
        sounds[Sfx.GOLDEN] = pool.load(app, R.raw.sfx_golden, 1)
        sounds[Sfx.BOMB] = pool.load(app, R.raw.sfx_bomb, 1)
        sounds[Sfx.WIN] = pool.load(app, R.raw.sfx_win, 1)
        sounds[Sfx.LOSE] = pool.load(app, R.raw.sfx_lose, 1)
        sounds[Sfx.CLICK] = pool.load(app, R.raw.sfx_click, 1)
        sounds[Sfx.TICK] = pool.load(app, R.raw.sfx_tick, 1)
        sounds[Sfx.GO] = pool.load(app, R.raw.sfx_go, 1)
        sounds[Sfx.STAR] = pool.load(app, R.raw.sfx_ting, 1)
        sounds[Sfx.CLANG] = pool.load(app, R.raw.sfx_clang, 1)
        soundPool = pool

        MediaPlayer.create(app, R.raw.bgm_menu)?.let {
            it.isLooping = true
            tracks[Track.MENU] = it
        }
        MediaPlayer.create(app, R.raw.bgm_game)?.let {
            it.isLooping = true
            tracks[Track.GAME] = it
        }
    }

    // ---------------- efek suara ----------------

    fun play(sfx: Sfx, rate: Float = 1f) {
        if (!initialized || !settings.sfxOn) return
        val id = sounds[sfx] ?: return
        val volume = if (sfx == Sfx.CLICK) 0.6f else 1f
        soundPool?.play(id, volume, volume, 1, 0, rate)
    }

    // ---------------- musik ----------------

    fun startMusic() {
        if (!initialized || !settings.musicOn) return
        val player = tracks[currentTrack] ?: return
        try {
            setVolume(player, volumeOf(currentTrack))
            if (!player.isPlaying) player.start()
        } catch (e: IllegalStateException) {
            // pemutar sudah dilepas, abaikan
        }
    }

    fun pauseMusic() {
        tracks.values.forEach {
            try {
                if (it.isPlaying) it.pause()
            } catch (e: IllegalStateException) {
                // abaikan
            }
        }
    }

    // dipanggil dari Settings saat saklar Musik diubah
    fun setMusicEnabled(enabled: Boolean) {
        if (enabled) startMusic() else pauseMusic()
    }

    // ganti lagu dengan pudar silang
    fun setTrack(track: Track) {
        if (!initialized || track == currentTrack) return

        val oldTrack = currentTrack
        val oldPlayer = tracks[oldTrack]
        val newPlayer = tracks[track]
        currentTrack = track

        if (oldPlayer != null) {
            try {
                if (oldPlayer.isPlaying) {
                    fade(oldPlayer, oldTrack, 1f, 0f, 300L) {
                        // jangan dijeda kalau lagu ini sudah dipilih lagi
                        if (currentTrack != oldTrack) {
                            try {
                                oldPlayer.pause()
                                oldPlayer.seekTo(0)
                            } catch (e: IllegalStateException) {
                                // abaikan
                            }
                        }
                    }
                } else {
                    oldPlayer.seekTo(0)
                }
            } catch (e: IllegalStateException) {
                // abaikan
            }
        }

        if (settings.musicOn && newPlayer != null) {
            try {
                newPlayer.seekTo(0)
                setVolume(newPlayer, 0f)
                newPlayer.start()
                fade(newPlayer, track, 0f, 1f, 500L)
            } catch (e: IllegalStateException) {
                // abaikan
            }
        }
    }

    fun release() {
        tracks.values.forEach { it.release() }
        tracks.clear()
        soundPool?.release()
        soundPool = null
        sounds.clear()
        currentTrack = Track.MENU
        initialized = false
    }

    // ---------------- pembantu ----------------

    private fun volumeOf(track: Track): Float = baseVolume[track] ?: 0.5f

    private fun setVolume(player: MediaPlayer, volume: Float) {
        try {
            player.setVolume(volume, volume)
        } catch (e: IllegalStateException) {
            // abaikan
        }
    }

    private fun fade(
        player: MediaPlayer,
        track: Track,
        from: Float,
        to: Float,
        durationMs: Long,
        onEnd: (() -> Unit)? = null
    ) {
        ValueAnimator.ofFloat(from, to).apply {
            duration = durationMs
            addUpdateListener {
                setVolume(player, (it.animatedValue as Float) * volumeOf(track))
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    onEnd?.invoke()
                }
            })
            start()
        }
    }
}