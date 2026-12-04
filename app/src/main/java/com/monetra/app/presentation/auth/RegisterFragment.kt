package com.monetra.app.presentation.auth

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.monetra.app.R
import com.monetra.app.databinding.FragmentRegisterBinding
import com.monetra.app.utils.collect
import com.monetra.app.utils.onTap
import com.monetra.app.utils.showMessages
import com.monetra.app.viewmodel.AuthUi
import com.monetra.app.viewmodel.AuthViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class RegisterFragment : Fragment(R.layout.fragment_register) {
    private val vm: AuthViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentRegisterBinding.bind(view)
        b.tvGoLogin.onTap { findNavController().popBackStack() }
        b.btnRegister.onTap {
            vm.register(b.etName.text.toString(), b.etEmail.text.toString(), b.etPassword.text.toString(), b.etConfirm.text.toString())
        }
        showMessages(vm, b.root)
        collect(vm.state) { s ->
            b.progress.isVisible = s is AuthUi.Loading
            b.btnRegister.isEnabled = s !is AuthUi.Loading
            b.tilName.error = null; b.tilEmail.error = null; b.tilPassword.error = null; b.tilConfirm.error = null
            b.tvError.isVisible = false
            when (s) {
                is AuthUi.Error -> {
                    b.tilName.error = s.fields["name"]; b.tilEmail.error = s.fields["email"]
                    b.tilPassword.error = s.fields["password"]; b.tilConfirm.error = s.fields["confirm"]
                    if (s.message.isNotEmpty()) { b.tvError.text = s.message; b.tvError.isVisible = true }
                }
                is AuthUi.Success -> {
                    vm.consume()
                    findNavController().navigate(R.id.splashFragment, null, NavOptions.Builder().setPopUpTo(R.id.loginFragment, true).build())
                }
                else -> Unit
            }
        }
    }
}
