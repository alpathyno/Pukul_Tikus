package com.example.pukul_tikus.data

import android.content.Context

/** Mengingat siapa yang sedang masuk (akun atau tamu). */
class SessionManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("session", Context.MODE_PRIVATE)

    fun accountId(): Long = prefs.getLong("account_id", NONE)

    fun hasSession(): Boolean = accountId() != NONE || prefs.getBoolean("guest", false)

    fun loginAs(account: Account) {
        prefs.edit().putLong("account_id", account.id).putBoolean("guest", false).apply()
    }

    fun startGuest() {
        prefs.edit().putLong("account_id", NONE).putBoolean("guest", true).apply()
    }

    fun logout() {
        prefs.edit().clear().apply()
    }

    fun currentAccount(): Account? {
        val id = accountId()
        return if (id == NONE) null else AccountRepository(appContext).findById(id)
    }

    // tamu memakai berkas progres lama, tiap akun punya berkas sendiri
    fun progressPrefsName(): String =
        if (accountId() == NONE) "progress" else "progress_acc_${accountId()}"

    companion object {
        const val NONE = -1L
    }
}