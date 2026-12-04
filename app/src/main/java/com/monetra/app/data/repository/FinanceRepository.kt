package com.monetra.app.data.repository

import com.monetra.app.data.entity.*
import com.monetra.app.data.remote.*
import com.monetra.app.domain.model.TransactionType
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for financial data, backed 100% by Cloud Firestore (users/{uid}/...).
 * Reads are live snapshot listeners; writes are atomic transactions executed through [RemoteExecutor].
 * Nothing is persisted on the device.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class FinanceRepository @Inject constructor(
    private val exec: RemoteExecutor,
    private val session: SessionManager
) {
    private fun col(uid: String, name: String): CollectionReference =
        exec.db.collection("users").document(uid).collection(name)

    private fun col(name: String): CollectionReference = col(session.requireUid(), name)

    /** Live list of documents of [name] mapped with [map]; emits an empty list while signed out. */
    private fun <T> listen(name: String, map: (DocumentSnapshot) -> T): Flow<List<T>> =
        session.uidFlow.flatMapLatest { uid ->
            if (uid == null) flowOf(emptyList<T>()) else callbackFlow<List<T>> {
                val reg = col(uid, name).addSnapshotListener { snap, err ->
                    if (err != null) { close(AppException(err.toUserMessage(), err)); return@addSnapshotListener }
                    if (snap != null) trySend(snap.documents.mapNotNull { runCatching { map(it) }.getOrNull() })
                }
                awaitClose { reg.remove() }
            }
        }

    // ------------------------------------------------------------------ categories
    fun observeCategories(): Flow<List<CategoryEntity>> = listen("categories") { it.toCategory() }
    suspend fun getCategories(): List<CategoryEntity> = exec.online { col("categories").get().await().documents.map { it.toCategory() } }

    // ------------------------------------------------------------------ transactions
    private fun join(txs: List<TransactionEntity>, cats: List<CategoryEntity>): List<TransactionView> {
        val byId = cats.associateBy { it.id }
        return txs.map { t ->
            val c = t.categoryId?.let { byId[it] }
            TransactionView(t.id, t.name, t.amount, t.type, t.dateMillis, t.note, t.paymentMethod, t.categoryId, c?.name, c?.icon, c?.color)
        }.sortedByDescending { it.dateMillis }
    }

    fun observeTransactions(): Flow<List<TransactionView>> =
        combine(listen("transactions") { it.toTransaction() }, observeCategories()) { t, c -> join(t, c) }

    fun observeTransaction(id: String): Flow<TransactionView?> = observeTransactions().map { list -> list.firstOrNull { it.id == id } }

    suspend fun getAllTransactions(): List<TransactionView> = exec.online {
        val txs = col("transactions").get().await().documents.map { it.toTransaction() }
        join(txs, col("categories").get().await().documents.map { it.toCategory() })
    }

    /** Transactions dated from [sinceMillis] on (single-field range query: no composite index needed). */
    suspend fun getTransactionsSince(sinceMillis: Long): List<TransactionView> = exec.online {
        val txs = col("transactions").whereGreaterThanOrEqualTo("dateMillis", sinceMillis).get().await().documents.map { it.toTransaction() }
        join(txs, col("categories").get().await().documents.map { it.toCategory() })
    }

    suspend fun getTransaction(id: String): TransactionEntity? = exec.online {
        col("transactions").document(id).get().await().takeIf { it.exists() }?.toTransaction()
    }

    /** Creates (id empty) or updates a transaction. Returns its document id. */
    suspend fun saveTransaction(e: TransactionEntity): String {
        val ref = if (e.id.isEmpty()) col("transactions").document() else col("transactions").document(e.id)
        exec.write { t -> if (e.id.isEmpty()) t.set(ref, e.toMap(create = true)) else t.set(ref, e.toMap(create = false), SetOptions.merge()) }
        return ref.id
    }

    /** Re-creates a deleted transaction under its old id ("Urungkan"). */
    suspend fun restoreTransaction(e: TransactionEntity) {
        val ref = col("transactions").document(e.id)
        exec.write { t -> t.set(ref, e.toMap(create = true)) }
    }

    suspend fun deleteTransaction(id: String) {
        val ref = col("transactions").document(id)
        exec.write { t -> t.delete(ref) }
    }

    // ------------------------------------------------------------------ budgets
    fun observeBudgets(): Flow<List<BudgetEntity>> = listen("budgets") { it.toBudget() }
    fun observeBudget(id: String): Flow<BudgetEntity?> = observeBudgets().map { l -> l.firstOrNull { it.id == id } }
    suspend fun getBudgets(): List<BudgetEntity> = exec.online { col("budgets").get().await().documents.map { it.toBudget() } }

    /** The id is derived from month+category, so saving twice updates the same document (never a duplicate). */
    suspend fun saveBudget(b: BudgetEntity) {
        val id = BudgetEntity.idFor(b.month, b.categoryId)
        val ref = col("budgets").document(id)
        exec.write { t ->
            val exists = t.get(ref).exists()
            t.set(ref, b.toMap(create = !exists), SetOptions.merge())
        }
    }

    suspend fun deleteBudget(id: String) {
        val ref = col("budgets").document(id)
        exec.write { t -> t.delete(ref) }
    }

    suspend fun markBudgetAlerted(id: String, key: String) {
        val ref = col("budgets").document(id)
        exec.write { t -> t.set(ref, mapOf("lastAlertKey" to key, "updatedAt" to serverStamp()), SetOptions.merge()) }
    }

    // ------------------------------------------------------------------ bills
    fun observeBills(): Flow<List<BillEntity>> = listen("bills") { it.toBill() }
    suspend fun getBills(): List<BillEntity> = exec.online { col("bills").get().await().documents.map { it.toBill() } }

    suspend fun saveBill(b: BillEntity) {
        val ref = if (b.id.isEmpty()) col("bills").document() else col("bills").document(b.id)
        exec.write { t -> if (b.id.isEmpty()) t.set(ref, b.toMap(create = true)) else t.set(ref, b.toMap(create = false), SetOptions.merge()) }
    }

    suspend fun deleteBill(id: String) {
        val ref = col("bills").document(id)
        exec.write { t -> t.delete(ref) }
    }

    suspend fun markBillReminded(id: String, key: String) {
        val ref = col("bills").document(id)
        exec.write { t -> t.set(ref, mapOf("lastReminderKey" to key, "updatedAt" to serverStamp()), SetOptions.merge()) }
    }

    /**
     * Pays a bill exactly once. The bill is re-read INSIDE the transaction; if it is already paid (or gone) nothing is
     * written. Marking it paid and creating the BILL transaction happen atomically, so a double tap can never
     * produce two transactions. Returns false when there was nothing to pay.
     */
    suspend fun payBill(billId: String): Boolean {
        val uid = session.requireUid()
        val billRef = col(uid, "bills").document(billId)
        val txRef = col(uid, "transactions").document()
        val now = System.currentTimeMillis()
        return exec.write { t ->
            val snap = t.get(billRef)
            if (!snap.exists() || snap.getBoolean("paid") == true) return@write false
            val bill = snap.toBill()
            t.set(billRef, mapOf("paid" to true, "paidMillis" to now, "updatedAt" to serverStamp()), SetOptions.merge())
            t.set(txRef, TransactionEntity(
                name = bill.name, amount = bill.amount, categoryId = DefaultCategories.idForName(bill.category),
                type = TransactionType.BILL.name, dateMillis = now, note = "Pembayaran tagihan", paymentMethod = "Transfer Bank"
            ).toMap(create = true))
            true
        }
    }

    // ------------------------------------------------------------------ notifications
    fun observeNotifications(): Flow<List<NotificationEntity>> =
        listen("notifications") { it.toNotification() }.map { l -> l.sortedByDescending { it.createdMillis } }
    fun observeUnreadCount(): Flow<Int> = observeNotifications().map { l -> l.count { !it.isRead } }

    suspend fun addNotification(title: String, message: String, kind: String) {
        val ref = col("notifications").document()
        exec.write { t -> t.set(ref, notificationMap(title, message, kind)) }
    }

    suspend fun markNotificationRead(id: String) {
        val ref = col("notifications").document(id)
        exec.write { t -> t.update(ref, "isRead", true) }
    }

    suspend fun markAllNotificationsRead() {
        val unread = exec.online { col("notifications").whereEqualTo("isRead", false).get().await().documents.map { it.reference } }
        unread.chunked(400).forEach { chunk -> exec.write { t -> chunk.forEach { t.update(it, "isRead", true) } } }
    }

    suspend fun clearNotifications() = deleteAll("notifications")

    // ------------------------------------------------------------------ demo / reset
    /** Writes sample data in one atomic transaction - refused (false) if the account already has financial data. */
    suspend fun loadDemo(): Boolean {
        val uid = session.requireUid()
        val hasData = exec.online {
            listOf("transactions", "budgets", "bills").any { !col(uid, it).limit(1).get(com.google.firebase.firestore.Source.SERVER).await().isEmpty }
        }
        if (hasData) return false
        val demo = DemoData.build(System.currentTimeMillis())
        exec.write { t ->
            demo.txs.forEach { t.set(col(uid, "transactions").document(), it.toMap(create = true)) }
            demo.budgets.forEach { t.set(col(uid, "budgets").document(it.id), it.toMap(create = true)) }
            demo.bills.forEach { t.set(col(uid, "bills").document(), it.toMap(create = true)) }
        }
        return true
    }

    /** Deletes all financial data of the signed-in user (profile and categories are kept). */
    suspend fun wipeData() {
        listOf("transactions", "budgets", "bills", "notifications").forEach { deleteAll(it) }
    }

    private suspend fun deleteAll(name: String) {
        val refs = exec.online { col(name).get(com.google.firebase.firestore.Source.SERVER).await().documents.map { it.reference } }
        refs.chunked(400).forEach { chunk -> exec.write { t -> chunk.forEach { t.delete(it) } } }
    }
}
