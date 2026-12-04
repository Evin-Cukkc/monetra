package com.monetra.app.viewmodel

import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.monetra.app.data.entity.NotificationEntity
import com.monetra.app.data.entity.UserProfile
import com.monetra.app.data.remote.userMessage
import com.monetra.app.data.repository.AuthRepository
import com.monetra.app.data.repository.FinanceRepository
import com.monetra.app.data.repository.UserRepository
import com.monetra.app.utils.ExportManager
import com.monetra.app.utils.ImageProcessor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val users: UserRepository,
    repo: FinanceRepository,
    private val images: ImageProcessor,
    private val auth: AuthRepository,
    private val exporter: ExportManager
) : BaseViewModel() {
    val profile: StateFlow<UserProfile?> = users.observeProfile()
        .catch { say(it.userMessage()); emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val unread: StateFlow<Int> = repo.observeUnreadCount().catch { emit(0) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** True while a photo is being uploaded/deleted (drives the loading indicator). */
    private val _photoBusy = MutableStateFlow(false)
    val photoBusy: StateFlow<Boolean> = _photoBusy

    fun saveName(name: String) = launchSafe { users.updateName(name) }

    fun uploadPhoto(uri: Uri) {
        if (_photoBusy.value) return
        _photoBusy.value = true
        launchSafe(onError = { _photoBusy.value = false }) {
            users.uploadPhoto(images.toJpeg(uri))
            _photoBusy.value = false
            say("Foto profil diperbarui")
        }
    }

    fun deletePhoto() {
        if (_photoBusy.value) return
        _photoBusy.value = true
        launchSafe(onError = { _photoBusy.value = false }) {
            users.deletePhoto()
            _photoBusy.value = false
            say("Foto profil dihapus")
        }
    }

    /** Marks onboarding as done for this account (stored in Firestore); [onDone] runs only if the write succeeded. */
    fun completeOnboarding(onDone: () -> Unit) = launchSafe {
        users.update("onboardingDone" to true)
        onDone()
    }

    fun logout() { exporter.purge(); auth.logout() }
}

@HiltViewModel
class NotificationsViewModel @Inject constructor(private val repo: FinanceRepository) : BaseViewModel() {
    val items: StateFlow<List<NotificationEntity>> =
        repo.observeNotifications().catch { say(it.userMessage()); emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun markRead(id: String) = launchSafe { repo.markNotificationRead(id) }
    fun markAllRead() = launchSafe { repo.markAllNotificationsRead() }
    fun clear() = launchSafe { repo.clearNotifications() }
}
