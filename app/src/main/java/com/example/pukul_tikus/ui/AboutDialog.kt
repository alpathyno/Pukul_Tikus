package com.example.pukul_tikus.ui

import android.content.Context
import android.graphics.Color
import com.example.pukul_tikus.R
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.pukul_tikus.databinding.DialogAboutBinding

object AboutDialog {

    @Suppress("DEPRECATION")
    fun show(context: Context, inflater: LayoutInflater) {
        val b = DialogAboutBinding.inflate(inflater)

        val version = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        } catch (e: Exception) {
            null
        }
        b.tvAboutVersion.text = context.getString(R.string.about_version, version ?: "1.0")

        val dialog = AlertDialog.Builder(context).setView(b.root).create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        b.btnClose.setOnClickListener { dialog.dismiss() }

        dialog.show()
        dialog.window?.let { w ->
            WindowInsetsControllerCompat(w, w.decorView).hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}