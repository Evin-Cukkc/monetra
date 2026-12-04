package com.monetra.app

import com.monetra.app.utils.PinGuard
import com.monetra.app.utils.PinHasher
import org.junit.Assert.*
import org.junit.Test

class PinGuardTest {
    private val hash = PinHasher.encode("2468")

    @Test fun correctPinUnlocks() {
        assertTrue(PinGuard().check("2468", hash).ok)
    }

    @Test fun wrongPinReportsRemainingAttempts() {
        val s = PinGuard().check("0000", hash)
        assertFalse(s.ok)
        assertEquals(4, s.attemptsLeft)
    }

    @Test fun fiveWrongAttemptsLockEvenTheCorrectPin() {
        val g = PinGuard()
        repeat(5) { g.check("0000", hash) }
        val s = g.check("2468", hash)
        assertFalse(s.ok)
        assertTrue(s.lockedSeconds > 0)
    }

    @Test fun missingHashNeverUnlocks() {
        assertFalse(PinGuard().check("2468", null).ok)
    }
}
