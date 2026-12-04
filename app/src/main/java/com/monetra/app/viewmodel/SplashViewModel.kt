package com.monetra.app.viewmodel

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import com.monetra.app.data.remote.userMessage
import com.monetra.app.data.repository.SessionManager
import com.monetra.app.data.repository.UserRepository
import com.monetra.app.utils.CurrencyFormatter
import com.monetra.app.utils.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

sealed interface Gate {
    object Login : Gate
    object Onboarding : Gate
    object Home : Gate
    data class Failure(val message: String) : Gate
}

/** Decides where the app starts: login (no session), onboarding (first run of this account) or home. */
@HiltViewModel
class SplashViewModel @Inject constructor(
    private val session: SessionManager,
    private val users: UserRepository,
    private val auth: com.monetra.app.data.repository.AuthRepository,
    @ApplicationContext private val ctx: Context
) : BaseViewModel() {

    fun logout() = auth.logout()

    suspend fun resolve(): Gate {
        if (session.currentUid == null) return Gate.Login
        return try {
            val p = users.getOrCreateProfile()
            // per-account settings now live in Firestore; apply them before the first screen is drawn
            CurrencyFormatter.code = p.currency
            AppCompatDelegate.setDefaultNightMode(themeMode(p.theme))
            ReminderScheduler.update(ctx, p.remindersEnabled)
            if (p.onboardingDone) Gate.Home else Gate.Onboarding
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Gate.Failure(e.userMessage())
        }
    }

    companion object {
        fun themeMode(theme: String) = when (theme) {
            "light" -> AppCompatDelegate.MODE_NIGHT_NO
            "dark" -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
    }
}
