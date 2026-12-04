package com.monetra.app.data.repository

import android.util.Log
import com.monetra.app.data.entity.UserProfile
import com.monetra.app.data.remote.*
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/** users/{uid}: profile, per-user settings, profile photo (Firebase Storage users/{uid}/profile.jpg). */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class UserRepository @Inject constructor(
    private val exec: RemoteExecutor,
    private val session: SessionManager,
    private val storage: FirebaseStorage
) {
    private fun userDoc(uid: String): DocumentReference = exec.db.collection("users").document(uid)
    private fun photoRef(uid: String) = storage.reference.child("users/$uid/profile.jpg")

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

    /** Uploads [jpegBytes] to users/{uid}/profile.jpg and stores its download URL in Firestore. Returns the URL. */
    suspend fun uploadPhoto(jpegBytes: ByteArray): String {
        val uid = session.requireUid()
        val url = exec.online(timeoutMs = 60_000) {
            val ref = photoRef(uid)
            try {
                ref.putBytes(jpegBytes, StorageMetadata.Builder().setContentType("image/jpeg").build()).await()
                ref.downloadUrl.await().toString()
            } catch (e: StorageException) {
                // Raw details for Logcat (filter: MonetraStorage); the user only sees the readable message.
                Log.e("MonetraStorage", "Upload gagal code=${e.errorCode} http=${e.httpResultCode} " +
                    "bucket=${storage.reference.bucket} path=${ref.path}", e)
                when (e.errorCode) {
                    StorageException.ERROR_OBJECT_NOT_FOUND, StorageException.ERROR_BUCKET_NOT_FOUND, StorageException.ERROR_PROJECT_NOT_FOUND ->
                        throw AppException("Firebase Storage belum siap: bucket tidak ditemukan. Aktifkan Storage di Firebase Console " +
                            "dan pastikan google-services.json berasal dari proyek yang sama.", e)
                    else -> throw e
                }
            }
        }
        update("photoUrl" to url)
        return url
    }

    suspend fun deletePhoto() {
        val uid = session.requireUid()
        exec.online {
            try { photoRef(uid).delete().await() }
            catch (e: StorageException) { if (e.errorCode != StorageException.ERROR_OBJECT_NOT_FOUND) throw e }
        }
        update("photoUrl" to "")
    }
}
