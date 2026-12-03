package com.example.pukul_tikus.ui.menu

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.addCallback
import com.example.pukul_tikus.ui.ConfirmDialog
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
        binding.btnExit.setOnClickListener { confirmExit() }

        // tombol Back HP di Main Menu juga meminta konfirmasi
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner) {
            confirmExit()
        }
        binding.btnHowToPlay.setOnClickListener {
            findNavController().navigate(R.id.action_mainMenu_to_howToPlay)
        }
    }
    private fun confirmExit() {
        ConfirmDialog.show(
            context = requireContext(),
            inflater = layoutInflater,
            title = "KELUAR?",
            message = "Yakin mau keluar\ndari game?",
            yesText = "Ya, keluar",
            noText = "Tidak"
        ) {
            requireActivity().finish()
        }
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}