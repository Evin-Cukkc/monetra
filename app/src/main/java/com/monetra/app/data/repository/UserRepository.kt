package com.monetra.app.data.repository

import android.util.Base64
import com.monetra.app.data.entity.UserProfile
import com.monetra.app.data.remote.*
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/** users/{uid}: profile, per-user settings and the profile photo (a small JPEG stored as a Base64 data URI in the `photoUrl` field). */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class UserRepository @Inject constructor(
    private val exec: RemoteExecutor,
    private val session: SessionManager
) {
    private fun userDoc(uid: String): DocumentReference = exec.db.collection("users").document(uid)

    /** Live profile. Emits null while signed out or before the profile document exists. */
    fun observeProfile(): Flow<UserProfile?> = session.uidFlow.flatMapLatest { uid ->
        if (uid == null) flowOf<UserProfile?>(null) else callbackFlow<UserProfile?> {
            val reg = userDoc(uid).addSnapshotListener { snap, err ->
                if (err != null) { close(AppException(err.toUserMessage(), err)); return@addSnapshotListener }
                trySend(if (snap != null && snap.exists()) snap.toProfile() else null)
            }
            awaitClose { reg.remove() }
        }
    }

    /** One-shot read of the profile (null if it does not exist). Fails fast with a readable error when offline. */
    suspend fun getProfileOnce(): UserProfile? {
        val uid = session.currentUid ?: return null
        val snap = exec.online { userDoc(uid).get().await() }
        return if (snap.exists()) snap.toProfile() else null
    }

    /** Reads the profile, creating it (with default categories + welcome notification) if the account has none yet. */
    suspend fun getOrCreateProfile(): UserProfile {
        val user = session.currentUser ?: throw AppException("Sesi berakhir. Silakan login kembali.")
        val uid = user.uid
        val snap = exec.online { userDoc(uid).get().await() }
        if (snap.exists()) return snap.toProfile()
        val email = user.email ?: ""
        createProfile(uid, user.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore('@').ifBlank { "Pengguna" }, email)
        return exec.online { userDoc(uid).get().await() }.toProfile()
    }

    /** Atomically creates users/{uid}, the default categories and a welcome notification (no-op if the profile exists). */
    suspend fun createProfile(uid: String, name: String, email: String) {
        exec.write { t ->
            val ref = userDoc(uid)
            if (t.get(ref).exists()) return@write
            t.set(ref, newProfileMap(name, email))
            DefaultCategories.all.forEach { c -> t.set(ref.collection("categories").document(c.id), c.toMap()) }
            t.set(
                ref.collection("notifications").document(),
                notificationMap("Selamat datang di Monetra", "Mulai catat pemasukan dan pengeluaranmu. Data tersimpan aman di akunmu.", "INFO")
            )
            Unit
        }
    }

    /** Merge-updates settings/profile fields (updatedAt is always refreshed). */
    suspend fun update(vararg fields: Pair<String, Any?>) {
        val uid = session.requireUid()
        exec.write { t -> t.set(userDoc(uid), mapOf(*fields) + ("updatedAt" to serverStamp()), SetOptions.merge()) }
    }

    suspend fun updateName(name: String) = update("name" to name.trim())
    suspend fun setPinHash(hash: String?) = update("pinHash" to (hash ?: FieldValue.delete()))

    /**
     * Saves [jpegBytes] (already shrunk by ImageProcessor) in the profile document as a Base64 data URI, so no
     * Firebase Storage / paid plan is needed. Returns the stored value.
     */
    suspend fun uploadPhoto(jpegBytes: ByteArray): String {
        if (jpegBytes.size > MAX_PHOTO_BYTES) throw AppException("Foto terlalu besar. Coba pilih foto lain.")
        val dataUri = PHOTO_PREFIX + Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        update("photoUrl" to dataUri)
        return dataUri
    }

    suspend fun deletePhoto() = update("photoUrl" to "")

    companion object {
        const val PHOTO_PREFIX = "data:image/jpeg;base64,"
        /** Keeps the profile document far below Firestore's 1 MiB limit (Base64 adds ~33%). */
        const val MAX_PHOTO_BYTES = 90_000
    }
}
