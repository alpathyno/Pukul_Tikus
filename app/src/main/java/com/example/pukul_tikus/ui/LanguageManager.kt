package com.example.pukul_tikus.ui

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object LanguageManager {

    const val ID = "id"
    const val EN = "en"

    // bahasa yang sedang dipakai: pilihan pemain, atau bahasa HP kalau belum memilih
    fun current(context: Context): String {
        val chosen = AppCompatDelegate.getApplicationLocales()
        val lang = if (!chosen.isEmpty) {
            chosen[0]?.language
        } else {
            context.resources.configuration.locales[0].language
        }
        return if (lang == EN) EN else ID
    }

    // Activity dibuat ulang otomatis, jadi semua teks langsung berganti
    fun set(code: String) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code))
    }
}