package com.monetra.app.utils

import javax.inject.Inject
import javax.inject.Singleton

/** Result of a PIN attempt. [lockedSeconds] > 0 means attempts are temporarily blocked. */
class PinStatus(val ok: Boolean, val lockedSeconds: Long = 0, val attemptsLeft: Int = 0)

/**
 * Checks a typed PIN against the PBKDF2 hash stored in the user's Firestore profile, with a lockout after 5 wrong
 * attempts. Counters live in memory only (nothing is written to the device).
 */
@Singleton
class PinGuard @Inject constructor() {
    private var fails = 0
    private var lockUntil = 0L

    @Synchronized
    fun check(pin: String, storedHash: String?): PinStatus {
        val now = System.currentTimeMillis()
        if (now < lockUntil) return PinStatus(false, (lockUntil - now + 999) / 1000)
        if (storedHash != null && PinHasher.verify(pin, storedHash)) { fails = 0; return PinStatus(true) }
        fails++
        return if (fails >= MAX_ATTEMPTS) {
            fails = 0; lockUntil = now + LOCK_MS
            PinStatus(false, LOCK_MS / 1000)
        } else PinStatus(false, 0, MAX_ATTEMPTS - fails)
    }

    private companion object { const val MAX_ATTEMPTS = 5; const val LOCK_MS = 30_000L }
}
