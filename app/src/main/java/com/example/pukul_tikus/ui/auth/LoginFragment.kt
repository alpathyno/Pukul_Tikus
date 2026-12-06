package com.example.pukul_tikus.ui.auth

import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.pukul_tikus.R
import com.example.pukul_tikus.data.AccountRepository
import com.example.pukul_tikus.data.SessionManager
import com.example.pukul_tikus.databinding.FragmentLoginBinding
import com.example.pukul_tikus.ui.applyImePadding
import com.example.pukul_tikus.ui.hideKeyboard
import com.example.pukul_tikus.ui.shake

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private lateinit var accounts: AccountRepository
    private lateinit var session: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        accounts = AccountRepository(requireContext())
        session = SessionManager(requireContext())
        binding.root.applyImePadding()

        binding.cbShowPassword.setOnCheckedChangeListener { _, checked ->
            binding.etPassword.transformationMethod = if (checked) {
                HideReturnsTransformationMethod.getInstance()
            } else {
                PasswordTransformationMethod.getInstance()
            }
            binding.etPassword.setSelection(binding.etPassword.text.length)
        }

        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }

        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.btnRegister.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_register)
        }
        binding.btnGuest.setOnClickListener {
            session.startGuest()
            goToMenu()
        }

        val d = resources.displayMetrics.density
        binding.cardLogin.apply {
            alpha = 0f
            translationY = 40 * d
            animate().alpha(1f).translationY(0f).setDuration(350).start()
        }
    }

    private fun attemptLogin() {
        val username = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString()

        if (username.isEmpty() || password.isEmpty()) {
            showError(getString(R.string.auth_error_empty))
            return
        }
        val account = accounts.login(username, password)
        if (account == null) {
            showError(getString(R.string.auth_error_wrong))
            return
        }
        session.loginAs(account)
        binding.root.hideKeyboard()
        goToMenu()
    }

    private fun showError(message: String) {
        binding.tvError.text = message
        binding.tvError.visibility = View.VISIBLE
        binding.cardLogin.shake()
    }

    private fun goToMenu() {
        findNavController().navigate(R.id.action_login_to_mainMenu)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}