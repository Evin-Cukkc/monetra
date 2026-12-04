package com.monetra.app.domain.usecase

import com.monetra.app.data.repository.FinanceRepository
import com.monetra.app.data.repository.UserRepository
import com.monetra.app.utils.CurrencyFormatter
import com.monetra.app.utils.DateUtils
import com.monetra.app.utils.NotificationHelper
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Notifies about unpaid bills that are due within their reminder window or already overdue. The "already sent"
 * marker is stored in the bill document (lastReminderKey) and includes the due date, so changing the due date re-arms it.
 */
@Singleton
class ReminderChecker @Inject constructor(
    private val repo: FinanceRepository,
    private val users: UserRepository,
    private val notifier: NotificationHelper
) {
    private val mutex = Mutex()

    suspend fun run() = mutex.withLock {
        if (users.getProfileOnce()?.remindersEnabled == false) return@withLock
        val today = DateUtils.startOfDay(System.currentTimeMillis())
        for (bill in repo.getBills().filter { !it.paid }) {
            val left = DateUtils.daysBetween(today, DateUtils.startOfDay(bill.dueMillis))
            val (flag, title, msg) = when {
                left < 0 -> Triple("${bill.dueMillis}_overdue", "Tagihan terlambat",
                    "${bill.name} (${CurrencyFormatter.format(bill.amount)}) sudah lewat jatuh tempo.")
                left <= bill.reminderDays -> Triple("${bill.dueMillis}_${bill.reminderDays}_due", "Tagihan segera jatuh tempo",
                    "${bill.name} (${CurrencyFormatter.format(bill.amount)}) jatuh tempo " + (if (left == 0) "hari ini." else "$left hari lagi."))
                else -> continue
            }
            if (bill.lastReminderKey == flag) continue
            repo.markBillReminded(bill.id, flag)
            repo.addNotification(title, msg, "BILL")
            notifier.show(flag.hashCode() + bill.id.hashCode(), title, msg)
        }
    }
}
