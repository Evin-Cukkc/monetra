package com.monetra.app.data.entity

/**
 * users/{uid}. Besides the profile this document holds the per-user settings that used to live in
 * SharedPreferences (theme, currency, reminders, onboarding flag, PIN hash) - nothing is stored on the device.
 * The password is never stored here: Firebase Authentication manages it.
 */
data class UserProfile(
    val uid: String,
    val name: String,
    val email: String,
    val photoUrl: String = "",
    val currency: String = "IDR",
    val theme: String = "system",          // system | light | dark
    val onboardingDone: Boolean = false,
    val remindersEnabled: Boolean = true,
    val notifPermissionAsked: Boolean = false,
    val pinHash: String? = null            // PBKDF2 hash ("iter:salt:hash"), never the PIN itself
)
