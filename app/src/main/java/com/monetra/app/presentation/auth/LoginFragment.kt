package com.monetra.app.presentation.auth

import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.monetra.app.R
import com.monetra.app.databinding.DialogResetBinding
import com.monetra.app.databinding.FragmentLoginBinding
import com.monetra.app.navigation.go
import com.monetra.app.utils.collect
import com.monetra.app.utils.onTap
import com.monetra.app.utils.showMessages
import com.monetra.app.viewmodel.AuthUi
import com.monetra.app.viewmodel.AuthViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LoginFragment : Fragment(R.layout.fragment_login) {
    private val vm: AuthViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentLoginBinding.bind(view)
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { requireActivity().finish() }
        })
        b.btnLogin.onTap { vm.login(b.etEmail.text.toString(), b.etPassword.text.toString()) }
        b.tvGoRegister.onTap { findNavController().go(R.id.registerFragment) }
        b.tvForgot.onTap {
            val d = DialogResetBinding.inflate(layoutInflater)
            d.etEmail.setText(b.etEmail.text)
            MaterialAlertDialogBuilder(requireContext()).setTitle("Reset password")
                .setMessage("Kami akan mengirim tautan reset password ke email akunmu.")
                .setView(d.root).setNegativeButton("Batal", null)
                .setPositiveButton("Kirim") { _, _ -> vm.resetPassword(d.etEmail.text.toString()) }.show()
        }
        showMessages(vm, b.root)
        collect(vm.state) { s ->
            b.progress.isVisible = s is AuthUi.Loading
            b.btnLogin.isEnabled = s !is AuthUi.Loading
            b.tilEmail.error = null; b.tilPassword.error = null; b.tvError.isVisible = false
            when (s) {
                is AuthUi.Error -> {
                    b.tilEmail.error = s.fields["email"]; b.tilPassword.error = s.fields["password"]
                    if (s.message.isNotEmpty()) { b.tvError.text = s.message; b.tvError.isVisible = true }
                }
                is AuthUi.Success -> {
                    vm.consume()
                    // The splash gate loads the profile and chooses onboarding or home.
                    findNavController().navigate(R.id.splashFragment, null, NavOptions.Builder().setPopUpTo(R.id.loginFragment, true).build())
                }
                else -> Unit
            }
        }
    }
}
