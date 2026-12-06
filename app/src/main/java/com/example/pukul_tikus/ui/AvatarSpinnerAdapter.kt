package com.example.pukul_tikus.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.TextView
import com.example.pukul_tikus.R

class AvatarSpinnerAdapter(private val context: Context) : BaseAdapter() {

    override fun getCount(): Int = Avatars.drawables.size
    override fun getItem(position: Int): Any = position
    override fun getItemId(position: Int): Long = position.toLong()

    // tampilan item yang sedang dipilih (dengan panah)
    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
        bind(position, parent, showArrow = true)

    // tampilan item di daftar yang terbuka (tanpa panah)
    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View =
        bind(position, parent, showArrow = false)

    private fun bind(position: Int, parent: ViewGroup, showArrow: Boolean): View {
        val v = LayoutInflater.from(context).inflate(R.layout.item_avatar, parent, false)
        v.findViewById<ImageView>(R.id.ivAvatar)
            .setImageDrawable(PixelUi.drawable(context, Avatars.drawables[position]))
        v.findViewById<TextView>(R.id.tvAvatarName).setText(Avatars.names[position])
        v.findViewById<View>(R.id.ivArrow).visibility = if (showArrow) View.VISIBLE else View.GONE
        return v
    }
}