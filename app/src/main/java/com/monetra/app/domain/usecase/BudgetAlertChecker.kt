package com.monetra.app.domain.usecase

import com.monetra.app.data.repository.FinanceRepository
import com.monetra.app.domain.model.BudgetState
import com.monetra.app.utils.CurrencyFormatter
import com.monetra.app.utils.DateUtils
import com.monetra.app.utils.NotificationHelper
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Notifies at 80% usage and when a budget is exceeded. "Already notified" is remembered in the budget document
 * itself (lastAlertKey) - not on the device - so it works across devices and worker runs.
 */
@Singleton
class BudgetAlertChecker @Inject constructor(
    private val repo: FinanceRepository,
    private val notifier: NotificationHelper,
    private val buildBudget: BuildBudgetUseCase
) {
    private val mutex = Mutex()   // two triggers at once (save + worker) must not double-notify

    suspend fun check() = mutex.withLock {
        val now = System.currentTimeMillis()
        val key = DateUtils.monthKey(now)
        val budgets = repo.getBudgets().filter { it.month == key }
        if (budgets.isEmpty()) return@withLock
        val txs = repo.getTransactionsSince(DateUtils.startOfMonth(now))
        val ui = buildBudget(budgets, txs, repo.getCategories(), now)
        val byId = budgets.associateBy { it.id }
        for (b in ui) {
            val level = when (b.state) { BudgetState.EXCEEDED -> "100"; BudgetState.WARNING -> "80"; else -> continue }
            val flag = "${key}_${level}_${b.limit.toLong()}"   // raising the limit re-arms the alert
            if (byId[b.id]?.lastAlertKey == flag) continue
            val (title, msg) = if (level == "100")
                "Anggaran terlampaui" to "${b.name} melewati batas ${CurrencyFormatter.format(b.limit)} (terpakai ${b.percent}%)."
            else
                "Anggaran hampir habis" to "${b.name} sudah terpakai ${b.percent}% dari ${CurrencyFormatter.format(b.limit)}."
            repo.markBudgetAlerted(b.id, flag)
            repo.addNotification(title, msg, "BUDGET")
            notifier.show(flag.hashCode() + b.id.hashCode(), title, msg)
        }
    }
}
