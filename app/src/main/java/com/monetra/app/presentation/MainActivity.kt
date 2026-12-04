package com.monetra.app.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.navOptions
import androidx.navigation.ui.setupWithNavController
import com.monetra.app.R
import com.monetra.app.data.entity.UserProfile
import com.monetra.app.data.remote.ConnectivityMonitor
import com.monetra.app.data.repository.SessionManager
import com.monetra.app.data.repository.UserRepository
import com.monetra.app.databinding.ActivityMainBinding
import com.monetra.app.utils.CurrencyFormatter
import com.monetra.app.utils.PinGuard
import com.monetra.app.utils.haptic
import com.google.firebase.FirebaseApp
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    // Firebase-dependent singletons are injected lazily so a build without google-services.json shows a setup screen instead of crashing.
    @Inject lateinit var sessionLazy: dagger.Lazy<SessionManager>
    @Inject lateinit var usersLazy: dagger.Lazy<UserRepository>
    @Inject lateinit var connectivity: ConnectivityMonitor
    @Inject lateinit var pinGuard: PinGuard

    private var configured = true
    private lateinit var binding: ActivityMainBinding
    private lateinit var nav: NavController
    private var lastStop = 0L
    private var pinHash: String? = null
    private var lockEvaluated = false
    private var profile: UserProfile? = null

    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val lockBack = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() { moveTaskToBack(true) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (FirebaseApp.getApps(this).isEmpty()) {
            configured = false
            setContentView(R.layout.activity_setup_required)
            return
        }
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        onBackPressedDispatcher.addCallback(this, lockBack)

        nav = (supportFragmentManager.findFragmentById(R.id.navHost) as NavHostFragment).navController
        binding.bottomNav.setupWithNavController(nav)
        nav.addOnDestinationChangedListener { _, dest, _ ->
            binding.navBarContainer.isVisible = dest.id in TOP_LEVEL
            if (dest.id == R.id.homeFragment) askNotificationPermissionOnce()
        }
        // Splash/gate sits on top of Home (the graph's start destination) so bottom-nav back-stack handling stays correct.
        if (savedInstanceState == null) nav.navigate(R.id.splashFragment)

        binding.pinLock.btnUnlock.setOnClickListener { tryUnlock() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { connectivity.isOnline.collect { binding.offlineBanner.isVisible = !it } }
                launch { sessionLazy.get().uidFlow.collect { onUid(it) } }
                launch { usersLazy.get().observeProfile().catch { }.collect { onProfile(it) } }
            }
        }
    }

    /** Signed out (logout, revoked or expired session): clear the back stack and show Login. */
    private fun onUid(uid: String?) {
        lockEvaluated = false
        if (uid != null) return
        pinHash = null; profile = null
        binding.pinLock.root.isVisible = false; lockBack.isEnabled = false
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val dest = nav.currentDestination?.id
        if (dest != R.id.splashFragment && dest != R.id.loginFragment && dest != R.id.registerFragment) {
            nav.navigate(R.id.loginFragment, null, navOptions { popUpTo(R.id.nav_graph) { inclusive = true } })
        }
    }

    private fun onProfile(p: UserProfile?) {
        profile = p
        pinHash = p?.pinHash
        p?.let { CurrencyFormatter.code = it.currency }
        // With a PIN set, hide screen content from screenshots and the recent-apps thumbnail.
        if (pinHash != null) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (p != null && !lockEvaluated) { lockEvaluated = true; maybeLock() }   // cold start: lock once the PIN hash is known
        askNotificationPermissionOnce()
    }

    /** Asked once per account, in context (after onboarding, on Home). Settings re-asks when reminders are switched on. */
    private fun askNotificationPermissionOnce() {
        val p = profile ?: return
        if (Build.VERSION.SDK_INT < 33 || !p.onboardingDone || p.notifPermissionAsked) return
        if (nav.currentDestination?.id != R.id.homeFragment) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        profile = p.copy(notifPermissionAsked = true)   // avoid asking twice before Firestore echoes the flag
        askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        lifecycleScope.launch { runCatching { usersLazy.get().update("notifPermissionAsked" to true) } }
    }

    override fun onStart() {
        super.onStart()
        if (configured && lockEvaluated) maybeLock()
    }

    override fun onStop() { super.onStop(); lastStop = System.currentTimeMillis() }

    /** Lock on cold start and after 30s in the background - but not right after the user typed their password. */
    private fun maybeLock() {
        if (pinHash == null) return
        val lastActive = maxOf(lastStop, sessionLazy.get().lastInteractiveAuth)
        if (System.currentTimeMillis() - lastActive > LOCK_DELAY_MS) {
            binding.pinLock.etPin.setText("")
            binding.pinLock.tvPinError.visibility = View.INVISIBLE
            binding.pinLock.root.isVisible = true
            lockBack.isEnabled = true
        }
    }

    private fun tryUnlock() {
        val status = pinGuard.check(binding.pinLock.etPin.text.toString(), pinHash)
        if (status.ok) {
            binding.pinLock.root.isVisible = false
            lockBack.isEnabled = false
            lastStop = System.currentTimeMillis()
            return
        }
        binding.pinLock.tvPinError.text = when {
            status.lockedSeconds > 0 -> "Terlalu banyak percobaan. Coba lagi dalam ${status.lockedSeconds} detik."
            else -> "PIN salah. Sisa percobaan: ${status.attemptsLeft}"
        }
        binding.pinLock.tvPinError.visibility = View.VISIBLE
        binding.pinLock.etPin.setText("")
        binding.pinLock.root.haptic()
    }

    private companion object {
        const val LOCK_DELAY_MS = 30_000L
        val TOP_LEVEL = setOf(R.id.homeFragment, R.id.transactionsFragment, R.id.analyticsFragment, R.id.budgetFragment, R.id.profileFragment)
    }
}
