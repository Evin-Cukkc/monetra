package com.monetra.app.presentation.onboarding

import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import androidx.viewpager2.widget.ViewPager2
import com.monetra.app.R
import com.monetra.app.adapter.OnboardingAdapter
import com.monetra.app.adapter.OnboardingPage
import com.monetra.app.databinding.FragmentOnboardingBinding
import com.monetra.app.utils.onTap
import com.monetra.app.utils.showMessages
import com.monetra.app.viewmodel.ProfileViewModel
import com.google.android.material.tabs.TabLayoutMediator
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class OnboardingFragment : Fragment(R.layout.fragment_onboarding) {
    private val vm: ProfileViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentOnboardingBinding.bind(view)
        // Back on the first-run screen leaves the app instead of exposing Home underneath.
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { requireActivity().finish() }
        })
        val pages = listOf(
            OnboardingPage(R.drawable.ic_logo_badge, "Selamat datang di Monetra", "Pencatat keuangan pribadi yang rapi, aman, dan menyenangkan dipakai.", isLogo = true),
            OnboardingPage(R.drawable.ic_chart, "Pantau dengan Analitik", "Grafik interaktif membantumu memahami ke mana uangmu mengalir."),
            OnboardingPage(R.drawable.ic_bolt, "Tagihan Tak Terlewat", "Dapatkan pengingat sebelum jatuh tempo dan peringatan saat anggaran hampir habis.")
        )
        b.pager.adapter = OnboardingAdapter(pages)
        TabLayoutMediator(b.tabDots, b.pager) { _, _ -> }.attach()
        b.pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                b.btnNext.text = if (position == pages.lastIndex) "Mulai Sekarang" else "Selanjutnya"
                b.btnSkip.visibility = if (position == pages.lastIndex) View.INVISIBLE else View.VISIBLE
            }
        })
        showMessages(vm, b.root)
        b.btnNext.onTap { if (b.pager.currentItem < pages.lastIndex) b.pager.currentItem += 1 else finish() }
        b.btnSkip.onTap { finish() }
    }

    /** The "onboarding done" flag is saved in Firestore; if that fails (e.g. offline) the user stays here and sees why. */
    private fun finish() {
        vm.completeOnboarding {
            if (isAdded) findNavController().navigate(R.id.homeFragment, null,
                NavOptions.Builder().setPopUpTo(R.id.onboardingFragment, true).setLaunchSingleTop(true).build())
        }
    }
}
