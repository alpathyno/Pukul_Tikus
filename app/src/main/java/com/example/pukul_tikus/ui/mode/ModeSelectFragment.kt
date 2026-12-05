package com.example.pukul_tikus.ui.mode

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.pukul_tikus.R
import com.example.pukul_tikus.data.LevelRepository
import com.example.pukul_tikus.data.ProgressRepository
import com.example.pukul_tikus.databinding.FragmentModeSelectBinding
import com.example.pukul_tikus.ui.PixelUi
import com.example.pukul_tikus.ui.setPixelClickListener

class ModeSelectFragment : Fragment() {

    private var _binding: FragmentModeSelectBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentModeSelectBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val progress = ProgressRepository(requireContext())
        val levels = LevelRepository.levels
        val totalStars = levels.sumOf { progress.getStars(it.number) }
        val maxStars = levels.size * 3
        val best = progress.getEndlessBest()

        binding.tvLevelInfo.text = getString(R.string.mode_stars_info, totalStars, maxStars)
        binding.tvEndlessInfo.text =
            if (best > 0) getString(R.string.mode_best_info, best) else getString(R.string.mode_no_record)
        binding.ivLevelIcon.setImageDrawable(PixelUi.drawable(requireContext(), R.drawable.hole_mole))
        binding.ivEndlessIcon.setImageDrawable(PixelUi.drawable(requireContext(), R.drawable.hole_golden))

        binding.cardLevel.setPixelClickListener {
            findNavController().navigate(R.id.action_modeSelect_to_levelSelect)
        }
        binding.cardEndless.setPixelClickListener {
            findNavController().navigate(
                R.id.action_modeSelect_to_game,
                bundleOf("isEndless" to true)
            )
        }
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }

        playEntrance()
    }

    private fun playEntrance() {
        val d = resources.displayMetrics.density
        binding.tvModeTitle.apply {
            alpha = 0f
            translationY = -24 * d
            animate().alpha(1f).translationY(0f).setDuration(350).start()
        }
        listOf(binding.cardLevel, binding.cardEndless, binding.btnBack)
            .forEachIndexed { i, v ->
                v.alpha = 0f
                v.translationY = 40 * d
                v.animate().alpha(1f).translationY(0f)
                    .setStartDelay(150L + i * 100L)
                    .setDuration(350)
                    .start()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}