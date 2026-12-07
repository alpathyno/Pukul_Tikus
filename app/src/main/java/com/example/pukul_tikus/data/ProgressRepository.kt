package com.example.pukul_tikus.data

import android.content.Context

class ProgressRepository(context: Context) {

    private val prefs = context.getSharedPreferences(
        SessionManager(context).progressPrefsName(), Context.MODE_PRIVATE
    )

    fun getStars(levelNumber: Int): Int = prefs.getInt("stars_$levelNumber", 0)

    fun saveStars(levelNumber: Int, stars: Int) {
        if (stars > getStars(levelNumber)) {
            prefs.edit().putInt("stars_$levelNumber", stars).apply()
        }
    }

    // Level 1 selalu terbuka, level berikutnya terbuka jika level sebelumnya dapat minimal 1 bintang
    fun isUnlocked(levelNumber: Int): Boolean =
        levelNumber == 1 || getStars(levelNumber - 1) >= 1

    fun getEndlessBest(): Int = prefs.getInt("endless_best", 0)

    // mengembalikan true kalau skor ini rekor baru
    fun saveEndlessBest(score: Int): Boolean {
        if (score > getEndlessBest()) {
            prefs.edit().putInt("endless_best", score).apply()
            return true
        }
        return false
    }

    fun isTutorialSeen(): Boolean = prefs.getBoolean("tutorial_seen", false)

    fun markTutorialSeen() {
        prefs.edit().putBoolean("tutorial_seen", true).apply()
    }

    fun resetTutorial() {
        prefs.edit().putBoolean("tutorial_seen", false).apply()
    }
}