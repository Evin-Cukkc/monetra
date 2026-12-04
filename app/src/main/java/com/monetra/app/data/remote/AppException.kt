package com.monetra.app.data.remote

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.storage.StorageException

const val NO_CONNECTION_MESSAGE = "Koneksi internet diperlukan. Periksa koneksi Anda lalu coba lagi."

/** An error whose [message] is already safe and readable for the user (Indonesian). */
class AppException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Message to show the user for any throwable coming from Firebase or the app. */
fun Throwable.userMessage(): String = if (this is AppException) message ?: GENERIC else toUserMessage()

private const val GENERIC = "Terjadi kesalahan. Silakan coba lagi."

/** Maps Firebase SDK exceptions to readable messages. Raw SDK text is never shown. */
fun Throwable.toUserMessage(): String = when (this) {
    is AppException -> message ?: GENERIC
    is FirebaseNetworkException -> NO_CONNECTION_MESSAGE
    is FirebaseTooManyRequestsException -> "Terlalu banyak percobaan. Coba lagi beberapa saat lagi."
    is FirebaseAuthWeakPasswordException -> "Password terlalu lemah. Gunakan minimal 8 karakter dengan huruf dan angka."
    is FirebaseAuthUserCollisionException -> "Email ini sudah terdaftar. Silakan login."
    is FirebaseAuthInvalidUserException, is FirebaseAuthInvalidCredentialsException -> when ((this as FirebaseAuthException).errorCode) {
        "ERROR_INVALID_EMAIL" -> "Format email tidak valid."
        "ERROR_USER_DISABLED" -> "Akun ini dinonaktifkan."
        else -> "Email atau password salah."
    }
    is FirebaseAuthException -> when (errorCode) {
        "ERROR_NETWORK_REQUEST_FAILED" -> NO_CONNECTION_MESSAGE
        "ERROR_OPERATION_NOT_ALLOWED" -> "Login email/password belum diaktifkan di Firebase Console."
        "ERROR_USER_TOKEN_EXPIRED", "ERROR_REQUIRES_RECENT_LOGIN" -> "Sesi berakhir. Silakan login kembali."
        else -> "Autentikasi gagal ($errorCode)."
    }
    is FirebaseFirestoreException -> when (code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Akses ditolak oleh Firebase. Pastikan Security Rules sudah di-deploy dan Anda sudah login."
        FirebaseFirestoreException.Code.UNAUTHENTICATED -> "Sesi berakhir. Silakan login kembali."
        FirebaseFirestoreException.Code.UNAVAILABLE, FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> NO_CONNECTION_MESSAGE
        FirebaseFirestoreException.Code.NOT_FOUND -> "Data tidak ditemukan."
        FirebaseFirestoreException.Code.ABORTED -> "Terjadi konflik data. Silakan coba lagi."
        FirebaseFirestoreException.Code.INVALID_ARGUMENT -> "Data tidak valid."
        else -> "Gagal mengakses database (${code.name})."
    }
    is StorageException -> when (errorCode) {
        StorageException.ERROR_NOT_AUTHORIZED, StorageException.ERROR_NOT_AUTHENTICATED ->
            "Akses ke penyimpanan foto ditolak. Pastikan Storage Rules sudah di-deploy."
        StorageException.ERROR_RETRY_LIMIT_EXCEEDED -> NO_CONNECTION_MESSAGE
        StorageException.ERROR_QUOTA_EXCEEDED -> "Kuota penyimpanan Firebase habis."
        StorageException.ERROR_OBJECT_NOT_FOUND -> "Foto tidak ditemukan."
        else -> "Gagal memproses foto. Silakan coba lagi."
    }
    else -> GENERIC
}
