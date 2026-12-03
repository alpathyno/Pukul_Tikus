package com.example.pukul_tikus.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.pukul_tikus.databinding.DialogConfirmBinding

object ConfirmDialog {

    fun show(
        context: Context,
        inflater: LayoutInflater,
        title: String,
        message: String,
        yesText: String = "Ya",
        noText: String = "Tidak",
        onYes: () -> Unit
    ) {
        val b = DialogConfirmBinding.inflate(inflater)
        b.tvConfirmTitle.text = title
        b.tvConfirmMessage.text = message
        b.btnYes.text = yesText
        b.btnNo.text = noText

        // bisa ditutup dengan tombol Back HP, dihitung sebagai "Tidak"
        val dialog = AlertDialog.Builder(context)
            .setView(b.root)
            .create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        b.btnYes.setOnClickListener {
            dialog.dismiss()
            onYes()
        }
        b.btnNo.setOnClickListener { dialog.dismiss() }

        dialog.show()
        dialog.window?.let { w ->
            WindowInsetsControllerCompat(w, w.decorView).hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}