package com.example.pukul_tikus.data

import android.content.Context

class SettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var musicOn: Boolean
        get() = prefs.getBoolean("music_on", true)
        set(value) = prefs.edit().putBoolean("music_on", value).apply()

    var sfxOn: Boolean
        get() = prefs.getBoolean("sfx_on", true)
        set(value) = prefs.edit().putBoolean("sfx_on", value).apply()

    var vibrationOn: Boolean
        get() = prefs.getBoolean("vibration_on", true)
        set(value) = prefs.edit().putBoolean("vibration_on", value).apply()
}