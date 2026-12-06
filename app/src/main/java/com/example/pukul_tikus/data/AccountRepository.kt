package com.example.pukul_tikus.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class Account(val id: Long, val username: String, val avatar: Int)

class AccountRepository(context: Context) {

    private val helper = AccountDbHelper(context.applicationContext)

    // null = nama pemain sudah dipakai
    fun register(username: String, password: String, avatar: Int): Account? {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val values = ContentValues().apply {
            put("username", username)
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("password_hash", hash(password, salt))
            put("avatar", avatar)
            put("created_at", System.currentTimeMillis())
        }
        return try {
            val id = helper.writableDatabase.insertOrThrow("accounts", null, values)
            Account(id, username, avatar)
        } catch (e: SQLiteConstraintException) {
            null
        }
    }

    // null = nama pemain tidak ada atau kata sandi salah
    fun login(username: String, password: String): Account? {
        helper.readableDatabase.query(
            "accounts",
            arrayOf("id", "username", "salt", "password_hash", "avatar"),
            "username = ?", arrayOf(username), null, null, null
        ).use { c ->
            if (!c.moveToFirst()) return null
            val salt = Base64.decode(c.getString(2), Base64.NO_WRAP)
            val expected = c.getString(3)
            val actual = hash(password, salt)
            val ok = MessageDigest.isEqual(actual.toByteArray(), expected.toByteArray())
            return if (ok) Account(c.getLong(0), c.getString(1), c.getInt(4)) else null
        }
    }

    fun findById(id: Long): Account? {
        helper.readableDatabase.query(
            "accounts", arrayOf("id", "username", "avatar"),
            "id = ?", arrayOf(id.toString()), null, null, null
        ).use { c ->
            return if (c.moveToFirst()) Account(c.getLong(0), c.getString(1), c.getInt(2)) else null
        }
    }

    // kata sandi tidak pernah disimpan asli: hanya hash PBKDF2 dengan salt acak
    private fun hash(password: String, salt: ByteArray): String {
        val spec = PBEKeySpec(password.toCharArray(), salt, 10000, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}