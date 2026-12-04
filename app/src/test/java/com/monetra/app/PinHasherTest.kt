package com.monetra.app

import com.monetra.app.utils.PinHasher
import org.junit.Assert.*
import org.junit.Test

class PinHasherTest {
    @Test fun correctPinVerifies() {
        val stored = PinHasher.encode("1234")
        assertTrue(PinHasher.verify("1234", stored))
    }

    @Test fun wrongPinFails() {
        val stored = PinHasher.encode("1234")
        assertFalse(PinHasher.verify("1235", stored))
        assertFalse(PinHasher.verify("", stored))
    }

    @Test fun samePinGetsDifferentSaltAndHash() {
        assertNotEquals(PinHasher.encode("1234"), PinHasher.encode("1234"))
    }

    @Test fun storedValueDoesNotContainPin() {
        assertFalse(PinHasher.encode("987654").contains("987654"))
    }

    @Test fun malformedStoredValueIsRejectedNotCrashing() {
        assertFalse(PinHasher.verify("1234", "garbage"))
        assertFalse(PinHasher.verify("1234", "x:y:z"))
    }
}
