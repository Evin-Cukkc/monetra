package com.monetra.app.domain.usecase

import com.monetra.app.data.entity.BudgetEntity
import com.monetra.app.data.entity.CategoryEntity
import com.monetra.app.data.entity.TransactionView
import com.monetra.app.domain.model.BudgetUi
import com.monetra.app.domain.model.isOutgoing
import com.monetra.app.utils.DateUtils
import javax.inject.Inject

class BuildBudgetUseCase @Inject constructor() {
    /** Combines budgets with actual spending (computed from stored transactions of the budget's month). */
    operator fun invoke(
        budgets: List<BudgetEntity>, txs: List<TransactionView>, cats: List<CategoryEntity>,
        now: Long = System.currentTimeMillis()
    ): List<BudgetUi> {
        val byId = cats.associateBy { it.id }
        val cutoff = DateUtils.endOfDay(now)
        val outgoing = txs.filter { it.isOutgoing && it.dateMillis <= cutoff }
        return budgets.map { b ->
            val cat = b.categoryId?.let { byId[it] }
            val spent = outgoing.filter {
                DateUtils.monthKey(it.dateMillis) == b.month && (b.categoryId == null || it.categoryId == b.categoryId)
            }.sumOf { it.amount }
            BudgetUi(
                id = b.id, categoryId = b.categoryId, name = cat?.name ?: "Total Bulanan",
                icon = cat?.icon ?: "ic_wallet", color = cat?.color ?: "#6750F5",
                limit = b.limitAmount, spent = spent, month = b.month
            )
        }
    }

    /** The headline budget: the explicit overall budget, otherwise the sum of category budgets. */
    fun overall(current: List<BudgetUi>): BudgetUi? {
        if (current.isEmpty()) return null
        current.firstOrNull { it.categoryId == null }?.let { return it }
        return BudgetUi("overall", null, "Anggaran Bulanan", "ic_wallet", "#6750F5",
            current.sumOf { it.limit }, current.sumOf { it.spent }, current.first().month)
    }
}
