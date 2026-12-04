package com.monetra.app.utils

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

/** Formats money using the currency chosen in Settings. Default: Rupiah with Indonesian separators (Rp 12.750.000). */
object CurrencyFormatter {
    @Volatile var code: String = "IDR"
    private val idLocale: Locale = Locale.forLanguageTag("id-ID")

    fun format(value: Double): String {
        val (locale, symbol) = when (code) {
            "USD" -> Locale.US to "$"
            "EUR" -> Locale.GERMANY to "€"
            else -> idLocale to "Rp "
        }
        val nf = NumberFormat.getNumberInstance(locale).apply {
            val digits = if (code == "IDR") 0 else 2
            maximumFractionDigits = digits; minimumFractionDigits = digits
        }
        return (if (value < 0) "-" else "") + symbol + nf.format(abs(value))
    }

    /** Short form for chart axes: 1,5jt / 250rb. */
    fun compact(value: Double): String {
        val a = abs(value)
        val s = when {
            a >= 1_000_000_000 -> "%.1fM".format(idLocale, a / 1_000_000_000)
            a >= 1_000_000 -> "%.1fjt".format(idLocale, a / 1_000_000)
            a >= 1_000 -> "%.0frb".format(idLocale, a / 1_000)
            else -> "%.0f".format(idLocale, a)
        }
        return (if (value < 0) "-" else "") + s
    }
}
