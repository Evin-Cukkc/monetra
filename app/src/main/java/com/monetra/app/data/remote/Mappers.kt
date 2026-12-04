package com.monetra.app.data.remote

import com.monetra.app.data.entity.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import java.util.Date

// Manual mapping (instead of toObject) so field names are explicit and Kotlin's "isRead" is stored as "isRead".

private fun DocumentSnapshot.millis(field: String): Long =
    getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: 0L

fun DocumentSnapshot.toCategory() = CategoryEntity(
    id, getString("name") ?: "", getString("icon") ?: "ic_more", getString("color") ?: "#9297A5", getString("type") ?: "EXPENSE"
)

fun DocumentSnapshot.toTransaction() = TransactionEntity(
    id = id, name = getString("name") ?: "", amount = getDouble("amount") ?: 0.0, categoryId = getString("categoryId"),
    type = getString("type") ?: "EXPENSE", dateMillis = getLong("dateMillis") ?: 0L, note = getString("note") ?: "",
    paymentMethod = getString("paymentMethod") ?: "Tunai", createdMillis = millis("createdAt")
)

fun DocumentSnapshot.toBudget() = BudgetEntity(
    id = id, categoryId = getString("categoryId"), limitAmount = getDouble("limitAmount") ?: 0.0,
    month = (getLong("month") ?: 0L).toInt(), lastAlertKey = getString("lastAlertKey") ?: ""
)

fun DocumentSnapshot.toBill() = BillEntity(
    id = id, name = getString("name") ?: "", amount = getDouble("amount") ?: 0.0, dueMillis = getLong("dueMillis") ?: 0L,
    paid = getBoolean("paid") ?: false, paidMillis = getLong("paidMillis"), category = getString("category") ?: "Lainnya",
    reminderDays = (getLong("reminderDays") ?: 1L).toInt(), lastReminderKey = getString("lastReminderKey") ?: ""
)

fun DocumentSnapshot.toNotification() = NotificationEntity(
    id = id, title = getString("title") ?: "", message = getString("message") ?: "", createdMillis = millis("createdAt"),
    isRead = getBoolean("isRead") ?: false, kind = getString("kind") ?: "INFO"
)

fun DocumentSnapshot.toProfile() = UserProfile(
    uid = id, name = getString("name") ?: "", email = getString("email") ?: "", photoUrl = getString("photoUrl") ?: "",
    currency = getString("currency") ?: "IDR", theme = getString("theme") ?: "system",
    onboardingDone = getBoolean("onboardingDone") ?: false, remindersEnabled = getBoolean("remindersEnabled") ?: true,
    notifPermissionAsked = getBoolean("notifPermissionAsked") ?: false,
    pinHash = getString("pinHash")?.takeIf { it.isNotEmpty() }
)

private fun now() = FieldValue.serverTimestamp()
private fun createdAt(millis: Long): Any = if (millis > 0) Timestamp(Date(millis)) else now()

fun CategoryEntity.toMap(): Map<String, Any?> = mapOf("name" to name, "icon" to icon, "color" to color, "type" to type)

fun TransactionEntity.toMap(create: Boolean): Map<String, Any?> = buildMap {
    put("name", name); put("amount", amount); put("categoryId", categoryId); put("type", type)
    put("dateMillis", dateMillis); put("note", note); put("paymentMethod", paymentMethod)
    put("updatedAt", now())
    if (create) put("createdAt", createdAt(createdMillis))
}

fun BudgetEntity.toMap(create: Boolean): Map<String, Any?> = buildMap {
    put("categoryId", categoryId); put("limitAmount", limitAmount); put("month", month)
    put("updatedAt", now())
    if (create) put("createdAt", now())
}

fun BillEntity.toMap(create: Boolean): Map<String, Any?> = buildMap {
    put("name", name); put("amount", amount); put("dueMillis", dueMillis); put("paid", paid); put("paidMillis", paidMillis)
    put("category", category); put("reminderDays", reminderDays)
    put("updatedAt", now())
    if (create) put("createdAt", now())
}

fun notificationMap(title: String, message: String, kind: String): Map<String, Any?> =
    mapOf("title" to title, "message" to message, "createdAt" to now(), "isRead" to false, "kind" to kind)

/** Initial profile document. Note: no password and no PIN field. */
fun newProfileMap(name: String, email: String): Map<String, Any?> = mapOf(
    "name" to name, "email" to email, "photoUrl" to "", "currency" to "IDR", "theme" to "system",
    "onboardingDone" to false, "remindersEnabled" to true, "notifPermissionAsked" to false,
    "createdAt" to now(), "updatedAt" to now()
)

fun serverStamp(): Any = now()
