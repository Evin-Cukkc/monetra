package com.monetra.app.data.entity

/** users/{uid}/notifications/{id}. [kind] is BUDGET, BILL or INFO. */
data class NotificationEntity(
    val id: String = "",
    val title: String,
    val message: String,
    val createdMillis: Long,
    val isRead: Boolean = false,
    val kind: String = "INFO"
)
