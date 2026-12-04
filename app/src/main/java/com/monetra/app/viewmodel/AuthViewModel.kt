package com.monetra.app.viewmodel

import androidx.lifecycle.viewModelScope
import com.monetra.app.data.remote.userMessage
import com.monetra.app.data.repository.AuthRepository
import com.monetra.app.domain.usecase.AuthValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

sealed interface AuthUi {
    object Idle : AuthUi
    object Loading : AuthUi
    object Success : AuthUi
    /** [fields] holds per-input errors (keys: name, email, password, confirm); [message] is a general error. */
    data class Error(val message: String = "", val fields: Map<String, String> = emptyMap()) : AuthUi
}

@HiltViewModel
class AuthViewModel @Inject constructor(private val auth: AuthRepository) : BaseViewModel() {
    private val _state = MutableStateFlow<AuthUi>(AuthUi.Idle)
    val state: StateFlow<AuthUi> = _state

    fun consume() { _state.value = AuthUi.Idle }

    fun login(email: String, password: String) {
        val v = AuthValidator.login(email, password)
        if (!v.ok) { _state.value = AuthUi.Error(fields = v.errors); return }
        run { auth.login(email, password) }
    }

    fun register(name: String, email: String, password: String, confirm: String) {
        val v = AuthValidator.register(name, email, password, confirm)
        if (!v.ok) { _state.value = AuthUi.Error(fields = v.errors); return }
        run { auth.register(name, email, password) }
    }

    fun resetPassword(email: String) {
        AuthValidator.email(email)?.let { say(it); return }
        launchSafe { auth.sendPasswordReset(email); say("Jika email terdaftar, tautan reset password telah dikirim. Periksa kotak masuk Anda.") }
    }

    private fun run(block: suspend () -> Unit) {
        if (_state.value is AuthUi.Loading) return   // ignore double taps
        _state.value = AuthUi.Loading
        viewModelScope.launch {
            _state.value = try { block(); AuthUi.Success }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { AuthUi.Error(message = e.userMessage()) }
        }
    }
}
