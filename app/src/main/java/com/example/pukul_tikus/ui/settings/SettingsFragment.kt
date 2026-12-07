package com.example.pukul_tikus.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.appcompat.widget.SwitchCompat
import android.widget.Toast
import com.example.pukul_tikus.data.ProgressRepository
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.pukul_tikus.R
import com.example.pukul_tikus.data.SettingsRepository
import com.example.pukul_tikus.databinding.FragmentSettingsBinding
import com.example.pukul_tikus.game.Haptics
import com.example.pukul_tikus.game.SoundPlayer
import com.example.pukul_tikus.ui.AboutDialog
import com.example.pukul_tikus.data.SessionManager
import com.example.pukul_tikus.ui.Avatars
import com.example.pukul_tikus.ui.LanguageManager
import com.example.pukul_tikus.ui.PixelUi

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

        bindRow(binding.switchMusic, binding.ivMusicIcon, R.drawable.ic_music, settings.musicOn) { on ->
            settings.musicOn = on
            SoundPlayer.setMusicEnabled(on)
        }
        bindRow(binding.switchSfx, binding.ivSfxIcon, R.drawable.ic_sound, settings.sfxOn) { on ->
            settings.sfxOn = on
        }
        bindRow(binding.switchVibration, binding.ivVibrationIcon, R.drawable.ic_vibrate, settings.vibrationOn) { on ->
            settings.vibrationOn = on
            if (on) Haptics.vibrate(requireContext(), 40L)
        }

        binding.rowMusic.setOnClickListener { binding.switchMusic.toggle() }
        binding.rowSfx.setOnClickListener { binding.switchSfx.toggle() }
        binding.rowVibration.setOnClickListener { binding.switchVibration.toggle() }

        setupLanguage()

        binding.btnAbout.setOnClickListener {
            AboutDialog.show(requireContext(), layoutInflater)
        }
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }

        binding.btnReplayTutorial.setOnClickListener {
            ProgressRepository(requireContext()).resetTutorial()
            Toast.makeText(requireContext(), R.string.settings_tutorial_reset, Toast.LENGTH_SHORT).show()
        }

        val session = SessionManager(requireContext())
        val account = session.currentAccount()
        binding.ivAccountAvatar.setImageDrawable(
            PixelUi.drawable(requireContext(), Avatars.drawableFor(account?.avatar))
        )
        binding.tvAccountName.text = account?.username ?: getString(R.string.menu_guest_name)
        binding.tvAccountDesc.text = getString(
            if (account != null) R.string.settings_account_desc else R.string.settings_account_guest_desc
        )
        binding.btnSwitchAccount.text = getString(
            if (account != null) R.string.settings_switch_account else R.string.settings_login_register
        )
        binding.btnSwitchAccount.setOnClickListener {
            session.logout()
            findNavController().navigate(R.id.action_global_login)
        }

        playEntrance()
    }

    private fun setupLanguage() {
        val current = LanguageManager.current(requireContext())
        // atur pilihan awal dulu, baru pasang pendengar, supaya tidak memicu ganti bahasa
        binding.radioIndonesian.isChecked = current == LanguageManager.ID
        binding.radioEnglish.isChecked = current == LanguageManager.EN

        binding.radioGroupLanguage.setOnCheckedChangeListener { _, checkedId ->
            val code = if (checkedId == R.id.radioEnglish) LanguageManager.EN else LanguageManager.ID
            if (code != LanguageManager.current(requireContext())) {
                SoundPlayer.play(SoundPlayer.Sfx.CLICK)
                LanguageManager.set(code)      // Activity dibuat ulang, semua teks berganti
            }
        }
    }

    private fun bindRow(
        sw: SwitchCompat,
        icon: ImageView,
        iconRes: Int,
        initial: Boolean,
        onChange: (Boolean) -> Unit
    ) {
        icon.setImageDrawable(PixelUi.drawable(requireContext(), iconRes))
        icon.alpha = if (initial) 1f else 0.4f
        sw.isChecked = initial
        sw.setOnCheckedChangeListener { _, checked ->
            icon.animate().alpha(if (checked) 1f else 0.4f).setDuration(150).start()
            onChange(checked)
            SoundPlayer.play(SoundPlayer.Sfx.CLICK)
        }
    }

    private fun playEntrance() {
        val d = resources.displayMetrics.density
        binding.tvSettingsTitle.apply {
            alpha = 0f
            translationY = -24 * d
            animate().alpha(1f).translationY(0f).setDuration(350).start()
        }
        listOf(binding.cardAccount, binding.cardSettings, binding.cardLanguage, binding.btnAbout, binding.btnBack)
            .forEachIndexed { i, v ->
                v.alpha = 0f
                v.translationY = 40 * d
                v.animate().alpha(1f).translationY(0f)
                    .setStartDelay(150L + i * 90L)
                    .setDuration(350)
                    .start()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}