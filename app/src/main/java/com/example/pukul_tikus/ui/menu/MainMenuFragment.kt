package com.example.pukul_tikus.ui.menu

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.navigation.fragment.findNavController
import androidx.fragment.app.Fragment
import com.example.pukul_tikus.R
import com.example.pukul_tikus.databinding.FragmentMainMenuBinding

class MainMenuFragment : Fragment() {

    private var _binding: FragmentMainMenuBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMainMenuBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnPlay.setOnClickListener {
            findNavController().navigate(R.id.action_mainMenu_to_modeSelect)
        }
        binding.btnSettings.setOnClickListener {
            findNavController().navigate(R.id.action_mainMenu_to_settings)
        }
        binding.btnExit.setOnClickListener {
            requireActivity().finish()
        }
        binding.btnHowToPlay.setOnClickListener {
            findNavController().navigate(R.id.action_mainMenu_to_howToPlay)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}