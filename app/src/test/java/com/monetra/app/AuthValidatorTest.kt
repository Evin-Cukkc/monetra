package com.monetra.app

import com.monetra.app.domain.usecase.AuthValidator
import org.junit.Assert.*
import org.junit.Test

class AuthValidatorTest {
    @Test fun validRegistrationPasses() {
        assertTrue(AuthValidator.register("Budi Santoso", "budi@example.com", "Rahasia123", "Rahasia123").ok)
    }

    @Test fun emailMustBeWellFormed() {
        assertNotNull(AuthValidator.email(""))
        assertNotNull(AuthValidator.email("budi"))
        assertNotNull(AuthValidator.email("budi@"))
        assertNotNull(AuthValidator.email("budi@example"))
        assertNull(AuthValidator.email("  budi.s+tag@mail.example.co.id "))
    }

    @Test fun passwordNeedsLengthLettersAndDigits() {
        assertNotNull(AuthValidator.newPassword("abc123"))          // too short
        assertNotNull(AuthValidator.newPassword("abcdefgh"))        // no digit
        assertNotNull(AuthValidator.newPassword("12345678"))        // no letter
        assertNull(AuthValidator.newPassword("abcd1234"))
    }

    @Test fun confirmationMustMatch() {
        val r = AuthValidator.register("Budi", "budi@example.com", "Rahasia123", "Rahasia124")
        assertFalse(r.ok)
        assertEquals(setOf("confirm"), r.errors.keys)
    }

    @Test fun nameIsRequiredAndBounded() {
        assertNotNull(AuthValidator.name(" "))
        assertNotNull(AuthValidator.name("A"))
        assertNull(AuthValidator.name("Budi"))
        assertNotNull(AuthValidator.name("x".repeat(81)))
    }

    @Test fun loginOnlyRequiresEmailFormatAndSomePassword() {
        assertTrue(AuthValidator.login("a@b.co", "x").ok)       // existing accounts may have shorter/older passwords
        assertEquals(setOf("email", "password"), AuthValidator.login("nope", "").errors.keys)
    }
}
