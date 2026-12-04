package com.monetra.app.domain.usecase

import com.monetra.app.domain.model.ValidationResult

/** Pure input validation for the register / login forms (no Android or Firebase dependency). */
object AuthValidator {
    private val EMAIL = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")

    fun name(v: String): String? = when {
        v.isBlank() -> "Nama lengkap wajib diisi"
        v.trim().length < 2 -> "Nama minimal 2 karakter"
        v.trim().length > 80 -> "Nama maksimal 80 karakter"
        else -> null
    }

    fun email(v: String): String? = when {
        v.isBlank() -> "Email wajib diisi"
        v.trim().length > 254 || !EMAIL.matches(v.trim()) -> "Format email tidak valid"
        else -> null
    }

    fun newPassword(v: String): String? = when {
        v.isEmpty() -> "Password wajib diisi"
        v.length < 8 -> "Password minimal 8 karakter"
        v.length > 128 -> "Password maksimal 128 karakter"
        v.none { it.isLetter() } || v.none { it.isDigit() } -> "Password harus mengandung huruf dan angka"
        else -> null
    }

    fun login(email: String, password: String): ValidationResult = result(
        "email" to email(email), "password" to if (password.isEmpty()) "Password wajib diisi" else null
    )

    fun register(name: String, email: String, password: String, confirm: String): ValidationResult = result(
        "name" to name(name), "email" to email(email), "password" to newPassword(password),
        "confirm" to when { confirm.isEmpty() -> "Konfirmasi password wajib diisi"; confirm != password -> "Konfirmasi password tidak sama"; else -> null }
    )

    private fun result(vararg checks: Pair<String, String?>) =
        ValidationResult(checks.mapNotNull { (k, v) -> v?.let { k to it } }.toMap())
}
