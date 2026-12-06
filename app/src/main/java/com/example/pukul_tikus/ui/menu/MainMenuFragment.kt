package com.example.pukul_tikus.ui.menu

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.addCallback
import android.animation.ValueAnimator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import kotlin.math.PI
import kotlin.math.sin
import com.example.pukul_tikus.ui.ConfirmDialog
import com.example.pukul_tikus.data.SessionManager
import com.example.pukul_tikus.ui.Avatars
import com.example.pukul_tikus.ui.PixelUi
import android.widget.Toast
import androidx.navigation.fragment.findNavController
import androidx.fragment.app.Fragment
import com.example.pukul_tikus.R
import com.example.pukul_tikus.databinding.FragmentMainMenuBinding

class MainMenuFragment : Fragment() {

    private var _binding: FragmentMainMenuBinding? = null
    private var logoAnimator: ValueAnimator? = null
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

        val account = SessionManager(requireContext()).currentAccount()
        binding.ivProfileAvatar.setImageDrawable(
            PixelUi.drawable(requireContext(), Avatars.drawableFor(account?.avatar))
        )
        binding.tvProfileName.text = getString(
            R.string.menu_greeting,
            account?.username ?: getString(R.string.menu_guest_name)
        )

        playEntrance()
        startLogoFloat()
    }

    private fun playEntrance() {
        val d = resources.displayMetrics.density

        binding.ivLogo.apply {
            alpha = 0f
            scaleX = 0.6f
            scaleY = 0.6f
            animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(550)
                .setInterpolator(OvershootInterpolator(1.6f))
                .start()
        }

        listOf(binding.btnPlay, binding.btnHowToPlay, binding.btnSettings, binding.btnExit)
            .forEachIndexed { i, button ->
                button.alpha = 0f
                button.translationY = 36 * d
                button.animate().alpha(1f).translationY(0f)
                    .setStartDelay(250L + i * 90L)
                    .setDuration(350)
                    .start()
            }
    }

    private fun startLogoFloat() {
        val d = resources.displayMetrics.density
        logoAnimator = ValueAnimator.ofFloat(0f, (2 * PI).toFloat()).apply {
            duration = 3600
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                val a = it.animatedValue as Float
                binding.ivLogo.translationY = sin(a) * 4f * d
                binding.ivLogo.rotation = sin(a + 1f) * 1.2f
            }
            start()
        }
    }
    private fun confirmExit() {
        ConfirmDialog.show(
            context = requireContext(),
            inflater = layoutInflater,
            title = getString(R.string.exit_title),
            message = getString(R.string.exit_message),
            yesText = getString(R.string.exit_yes),
            noText = getString(R.string.exit_no)
        ) {
            requireActivity().finish()
        }
    }


    override fun onDestroyView() {
        super.onDestroyView()
        logoAnimator?.cancel()
        logoAnimator = null
        _binding = null
    }
}