package com.example.pukul_tikus.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.example.pukul_tikus.game.SoundPlayer
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.pukul_tikus.data.SettingsRepository
import com.example.pukul_tikus.databinding.FragmentSettingsBinding

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val settings = SettingsRepository(requireContext())

        binding.switchMusic.isChecked = settings.musicOn
        binding.switchSfx.isChecked = settings.sfxOn
        binding.switchVibration.isChecked = settings.vibrationOn

        binding.switchMusic.setOnCheckedChangeListener { _, checked ->
            settings.musicOn = checked
            SoundPlayer.setMusicEnabled(checked)
        }
        binding.switchSfx.setOnCheckedChangeListener { _, checked -> settings.sfxOn = checked }
        binding.switchVibration.setOnCheckedChangeListener { _, checked -> settings.vibrationOn = checked }

        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}