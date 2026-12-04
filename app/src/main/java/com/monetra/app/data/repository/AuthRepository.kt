package com.monetra.app.data.repository

import android.content.Context
import com.monetra.app.data.remote.*
import com.monetra.app.utils.AvatarLoader
import com.monetra.app.utils.ReminderScheduler
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/** Firebase Authentication (email + password). Passwords are handled by Firebase only - never stored by the app. */
@Singleton
class AuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val session: SessionManager,
    private val users: UserRepository,
    private val exec: RemoteExecutor,
    private val avatars: AvatarLoader,
    @ApplicationContext private val ctx: Context
) {
    /** Creates the Auth account and the Firestore profile. If the profile cannot be created the account is rolled back. */
    suspend fun register(name: String, email: String, password: String) {
        exec.online {
            val user = auth.createUserWithEmailAndPassword(email.trim(), password).await().user
                ?: throw AppException("Registrasi gagal. Silakan coba lagi.")
            try {
                runCatching { user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()).await() }
                users.createProfile(user.uid, name.trim(), user.email ?: email.trim().lowercase())
            } catch (e: Exception) {
                runCatching { user.delete().await() }   // no orphan account without a profile
                auth.signOut()
                throw e
            }
            session.lastInteractiveAuth = System.currentTimeMillis()
        }
    }

    suspend fun login(email: String, password: String) {
        exec.online {
            auth.signInWithEmailAndPassword(email.trim(), password).await()
            session.lastInteractiveAuth = System.currentTimeMillis()
        }
    }

    suspend fun sendPasswordReset(email: String) {
        exec.online { auth.sendPasswordResetEmail(email.trim()).await() }
    }

    /** Signs out, stops background work for this account and drops in-memory caches. */
    fun logout() {
        ReminderScheduler.update(ctx, false)
        avatars.clear()
        auth.signOut()
    }
}
