package com.monetra.app.data.entity

/** Read model: a transaction joined (in the repository) with its category document. */
data class TransactionView(
    val id: String,
    val name: String,
    val amount: Double,
    val type: String,
    val dateMillis: Long,
    val note: String,
    val paymentMethod: String,
    val categoryId: String?,
    val categoryName: String?,
    val categoryIcon: String?,
    val categoryColor: String?
)
