package com.monetra.app

import com.monetra.app.utils.CurrencyFormatter
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyFormatterTest {
    @After fun reset() { CurrencyFormatter.code = "IDR" }

    @Test fun rupiahUsesIndonesianGroupingWithoutDecimals() {
        CurrencyFormatter.code = "IDR"
        assertEquals("Rp 12.750.000", CurrencyFormatter.format(12_750_000.0))
        assertEquals("Rp 0", CurrencyFormatter.format(0.0))
    }

    @Test fun negativeAmountsKeepSignInFront() {
        CurrencyFormatter.code = "IDR"
        assertEquals("-Rp 1.000", CurrencyFormatter.format(-1000.0))
    }

    @Test fun compactFormsForChartAxes() {
        assertEquals("250rb", CurrencyFormatter.compact(250_000.0))
        assertEquals("1,5jt", CurrencyFormatter.compact(1_500_000.0))
    }
}
