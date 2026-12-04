package com.monetra.app.data.entity

/** users/{uid}/bills/{id}. Pending vs overdue is derived from [dueMillis]; only [paid] is stored. */
data class BillEntity(
    val id: String = "",
    val name: String,
    val amount: Double,
    val dueMillis: Long,
    val paid: Boolean = false,
    val paidMillis: Long? = null,
    val category: String,
    val reminderDays: Int = 1,
    val lastReminderKey: String = ""
)
