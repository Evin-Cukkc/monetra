package com.monetra.app.viewmodel

import androidx.lifecycle.viewModelScope
import com.monetra.app.data.entity.UserProfile
import com.monetra.app.data.remote.userMessage
import com.monetra.app.data.repository.FinanceRepository
import com.monetra.app.data.repository.UserRepository
import com.monetra.app.utils.PinHasher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Settings are per-account fields of users/{uid} in Firestore (no SharedPreferences). */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val users: UserRepository,
    private val repo: FinanceRepository
) : BaseViewModel() {
    val profile: StateFlow<UserProfile?> = users.observeProfile()
        .catch { say(it.userMessage()); emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** [onDone] runs only after Firestore confirmed the change; [onFail] runs when it could not be saved. */
    fun setTheme(theme: String, onDone: () -> Unit, onFail: () -> Unit) =
        launchSafe(onError = { onFail() }) { users.update("theme" to theme); onDone() }

    fun setCurrency(code: String, onDone: () -> Unit, onFail: () -> Unit) =
        launchSafe(onError = { onFail() }) { users.update("currency" to code); onDone() }

    fun setReminders(enabled: Boolean, onDone: () -> Unit, onFail: () -> Unit) =
        launchSafe(onError = { onFail() }) { users.update("remindersEnabled" to enabled); onDone() }

    fun markNotifPermissionAsked() = launchSafe { users.update("notifPermissionAsked" to true) }

    /** [pin] == null removes the PIN. Only a salted PBKDF2 hash is stored, never the PIN. */
    fun setPin(pin: String?, onDone: () -> Unit, onFail: () -> Unit) = launchSafe(onError = { onFail() }) {
        val hash = pin?.let { withContext(Dispatchers.Default) { PinHasher.encode(it) } }
        users.setPinHash(hash)
        onDone()
    }

    fun loadDemo(onResult: (Boolean) -> Unit) = launchSafe { onResult(repo.loadDemo()) }
    fun wipe(onDone: () -> Unit) = launchSafe { repo.wipeData(); onDone() }
}
