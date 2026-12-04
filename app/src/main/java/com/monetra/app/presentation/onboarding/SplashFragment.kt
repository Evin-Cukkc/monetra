package com.monetra.app.presentation.onboarding

import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.monetra.app.R
import com.monetra.app.databinding.FragmentSplashBinding
import com.monetra.app.viewmodel.Gate
import com.monetra.app.viewmodel.SplashViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Splash + session gate: no session -> Login, first run of the account -> Onboarding, otherwise Home. */
@AndroidEntryPoint
class SplashFragment : Fragment(R.layout.fragment_splash) {
    private val vm: SplashViewModel by viewModels()
    private var _b: FragmentSplashBinding? = null
    private val b get() = _b!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _b = FragmentSplashBinding.bind(view)
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit   // ignored while the splash is showing
        })
        b.splashContent.scaleX = 0.92f; b.splashContent.scaleY = 0.92f
        b.splashContent.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(700).start()
        b.btnRetry.setOnClickListener { run() }
        b.btnFailLogout.setOnClickListener { vm.logout(); go(R.id.loginFragment) }
        run()
    }

    private fun run() {
        b.failBox.isVisible = false
        viewLifecycleOwner.lifecycleScope.launch {
            val started = System.currentTimeMillis()
            val gate = vm.resolve()
            delay((1300 - (System.currentTimeMillis() - started)).coerceAtLeast(0))
            if (_b == null) return@launch
            when (gate) {
                Gate.Login -> go(R.id.loginFragment)
                Gate.Onboarding -> go(R.id.onboardingFragment)
                Gate.Home -> go(R.id.homeFragment)
                is Gate.Failure -> { b.tvFail.text = gate.message; b.failBox.isVisible = true }
            }
        }
    }

    private fun go(dest: Int) {
        findNavController().navigate(dest, null, NavOptions.Builder().setPopUpTo(R.id.splashFragment, true).setLaunchSingleTop(true).build())
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
