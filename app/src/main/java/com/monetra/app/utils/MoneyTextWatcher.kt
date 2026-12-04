package com.monetra.app.utils

import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import java.text.NumberFormat
import java.util.Locale

/** Live thousands-separator formatting (12.750.000) for amount inputs. */
class MoneyTextWatcher(private val field: EditText) : TextWatcher {
    private var busy = false
    private val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))

    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
    override fun afterTextChanged(s: Editable?) {
        if (busy) return
        busy = true
        val digits = s.toString().filter(Char::isDigit).take(13)
        val text = if (digits.isEmpty()) "" else nf.format(digits.toLong())
        field.setText(text)
        field.setSelection(text.length)
        busy = false
    }
}

fun parseAmount(text: String): Double = text.filter(Char::isDigit).toDoubleOrNull() ?: 0.0
