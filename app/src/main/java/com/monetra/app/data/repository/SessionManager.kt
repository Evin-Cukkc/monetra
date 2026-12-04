package com.monetra.app.data.repository

import com.monetra.app.data.remote.AppException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject
import javax.inject.Singleton

/** Who is signed in. The session itself is kept by the Firebase Auth SDK - Monetra stores no token or credential. */
@Singleton
class SessionManager @Inject constructor(private val auth: FirebaseAuth) {
    /** Emits the current uid immediately, then on every sign-in / sign-out. null = signed out. */
    val uidFlow: Flow<String?> = callbackFlow {
        val l = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(l)
        awaitClose { auth.removeAuthStateListener(l) }
    }.distinctUntilChanged()

    val currentUser: FirebaseUser? get() = auth.currentUser
    val currentUid: String? get() = auth.currentUser?.uid

    /** Time of the last password login/registration in this process (used to skip the PIN prompt right after logging in). */
    @Volatile var lastInteractiveAuth: Long = 0L

    fun requireUid(): String = currentUid ?: throw AppException("Sesi berakhir. Silakan login kembali.")
}
