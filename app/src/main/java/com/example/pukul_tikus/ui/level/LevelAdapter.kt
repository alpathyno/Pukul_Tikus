package com.example.pukul_tikus.ui.level

import android.view.LayoutInflater
import android.view.ViewGroup
import com.example.pukul_tikus.game.SoundPlayer
import androidx.recyclerview.widget.RecyclerView
import com.example.pukul_tikus.data.Level
import com.example.pukul_tikus.data.ProgressRepository
import android.view.View
import com.example.pukul_tikus.ui.PixelUi
import com.example.pukul_tikus.databinding.ItemLevelBinding

class LevelAdapter(
    private val levels: List<Level>,
    private val progress: ProgressRepository,
    private val onLevelClick: (Level) -> Unit
) : RecyclerView.Adapter<LevelAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemLevelBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemLevelBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun getItemCount() = levels.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val level = levels[position]
        val unlocked = progress.isUnlocked(level.number)
        val stars = progress.getStars(level.number)

        with(holder.binding) {
            if (unlocked) {
                tvLevelNumber.text = level.number.toString()
                starsRow.visibility = View.VISIBLE
                PixelUi.setStars(root.context, listOf(ivStar1, ivStar2, ivStar3), stars)
                root.alpha = 1f
            } else {
                tvLevelNumber.text = "🔒"
                starsRow.visibility = View.INVISIBLE
                root.alpha = 0.5f
            }
            root.setOnClickListener {
                if (unlocked) {
                    SoundPlayer.play(SoundPlayer.Sfx.CLICK)
                    onLevelClick(level)
                }
            }
        }
    }
}