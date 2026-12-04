package com.monetra.app.data.entity

/** users/{uid}/transactions/{id}. [type] is INCOME / EXPENSE / BILL; [dateMillis] holds date and time. */
data class TransactionEntity(
    val id: String = "",
    val name: String,
    val amount: Double,
    val categoryId: String?,
    val type: String,
    val dateMillis: Long,
    val note: String = "",
    val paymentMethod: String = "Tunai",
    val createdMillis: Long = 0
)
