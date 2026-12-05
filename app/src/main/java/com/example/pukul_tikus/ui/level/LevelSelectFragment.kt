package com.example.pukul_tikus.ui.level

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.doOnLayout
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.pukul_tikus.R
import com.example.pukul_tikus.data.LevelRepository
import com.example.pukul_tikus.data.ProgressRepository
import com.example.pukul_tikus.databinding.FragmentLevelSelectBinding

class LevelSelectFragment : Fragment() {

    private var _binding: FragmentLevelSelectBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLevelSelectBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val progress = ProgressRepository(requireContext())

        binding.levelMap.setLevels(LevelRepository.levels, progress) { level ->
            findNavController().navigate(
                R.id.action_levelSelect_to_game,
                bundleOf("levelNumber" to level.number)
            )
        }

        // gulir peta supaya level yang sedang dikerjakan ada di tengah layar
        binding.levelMap.doOnLayout {
            binding.scrollMap.post {
                val target = binding.levelMap.currentCenterY() - binding.scrollMap.height / 2
                binding.scrollMap.scrollTo(0, target.coerceAtLeast(0))
            }
        }

        binding.tvLevelTitle.apply {
            alpha = 0f
            translationY = -24 * resources.displayMetrics.density
            animate().alpha(1f).translationY(0f).setDuration(350).start()
        }

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}