package com.monetra.app.domain.usecase

import com.monetra.app.domain.model.TransactionInput
import com.monetra.app.domain.model.ValidationResult
import com.monetra.app.utils.parseAmount
import javax.inject.Inject

class ValidateTransactionUseCase @Inject constructor() {
    operator fun invoke(input: TransactionInput): ValidationResult {
        val errors = mutableMapOf<String, String>()
        if (input.name.isBlank()) errors["name"] = "Nama transaksi wajib diisi"
        else if (input.name.length > 60) errors["name"] = "Maksimal 60 karakter"
        if (parseAmount(input.amountText) <= 0) errors["amount"] = "Nominal harus lebih dari 0"
        if (input.category == null) errors["category"] = "Pilih kategori"
        return ValidationResult(errors)
    }
}
