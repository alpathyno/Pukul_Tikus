package com.example.pukul_tikus.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.pukul_tikus.R
import com.example.pukul_tikus.data.AccountRepository
import com.example.pukul_tikus.data.SessionManager
import com.example.pukul_tikus.databinding.FragmentRegisterBinding
import com.example.pukul_tikus.ui.AvatarSpinnerAdapter
import com.example.pukul_tikus.ui.applyImePadding
import com.example.pukul_tikus.ui.hideKeyboard
import com.example.pukul_tikus.ui.shake

class RegisterFragment : Fragment() {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!

    private val usernameRule = Regex("^[A-Za-z0-9_]{3,16}$")

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.root.applyImePadding()
        binding.spinnerAvatar.adapter = AvatarSpinnerAdapter(requireContext())

        binding.btnCreate.setOnClickListener { attemptRegister() }
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }

        val d = resources.displayMetrics.density
        binding.cardRegister.apply {
            alpha = 0f
            translationY = 40 * d
            animate().alpha(1f).translationY(0f).setDuration(350).start()
        }
    }

    private fun attemptRegister() {
        val username = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString()
        val confirm = binding.etConfirm.text.toString()
        val avatar = binding.spinnerAvatar.selectedItemPosition

        when {
            !usernameRule.matches(username) -> showError(getString(R.string.auth_error_username))
            password.length < 4 -> showError(getString(R.string.auth_error_password))
            password != confirm -> showError(getString(R.string.auth_error_mismatch))
            !binding.cbAgree.isChecked -> showError(getString(R.string.auth_error_agree))
            else -> {
                val account = AccountRepository(requireContext()).register(username, password, avatar)
                if (account == null) {
                    showError(getString(R.string.auth_error_taken))
                } else {
                    SessionManager(requireContext()).loginAs(account)
                    binding.root.hideKeyboard()
                    findNavController().navigate(R.id.action_register_to_mainMenu)
                }
            }
        }
    }

    private fun showError(message: String) {
        binding.tvError.text = message
        binding.tvError.visibility = View.VISIBLE
        binding.cardRegister.shake()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}