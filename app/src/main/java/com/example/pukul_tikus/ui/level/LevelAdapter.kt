package com.example.pukul_tikus.ui.level

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.pukul_tikus.data.Level
import com.example.pukul_tikus.data.ProgressRepository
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
                tvStars.text = "★".repeat(stars) + "☆".repeat(3 - stars)
                root.alpha = 1f
            } else {
                tvLevelNumber.text = "🔒"
                tvStars.text = ""
                root.alpha = 0.5f
            }
            root.setOnClickListener {
                if (unlocked) onLevelClick(level)
            }
        }
    }
}