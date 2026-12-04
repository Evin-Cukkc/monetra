package com.monetra.app.domain.model

import com.monetra.app.data.entity.BillEntity
import com.monetra.app.data.entity.TransactionView
import kotlin.math.roundToInt

enum class TransactionType(val label: String) {
    INCOME("Pemasukan"), EXPENSE("Pengeluaran"), BILL("Tagihan");

    companion object {
        fun from(value: String) = values().firstOrNull { it.name == value } ?: EXPENSE
    }
}

enum class BillStatus(val label: String) { PAID("Lunas"), PENDING("Menunggu"), OVERDUE("Terlambat") }
enum class BudgetState { NORMAL, WARNING, EXCEEDED }
enum class SortMode(val label: String) {
    NEWEST("Terbaru"), OLDEST("Terlama"), AMOUNT_DESC("Nominal tertinggi"), AMOUNT_ASC("Nominal terendah")
}

/** Money leaving the account (expenses and paid bills). */
val TransactionView.isOutgoing: Boolean get() = type != TransactionType.INCOME.name

data class BillUi(val bill: BillEntity, val status: BillStatus, val daysLeft: Int)

data class BudgetUi(
    val id: String, val categoryId: String?, val name: String, val icon: String, val color: String,
    val limit: Double, val spent: Double, val month: Int
) {
    val percent: Int get() = if (limit <= 0) 0 else (spent / limit * 100).roundToInt()
    val remaining: Double get() = limit - spent
    val state: BudgetState
        get() = when {
            spent > limit -> BudgetState.EXCEEDED
            percent >= 80 -> BudgetState.WARNING
            else -> BudgetState.NORMAL
        }
}

data class CategorySlice(val name: String, val color: String, val amount: Double, val percent: Float)
data class Bucket(val label: String, val income: Double, val expense: Double, val balance: Double)
data class StatItem(val id: String, val label: String, val value: String, val caption: String, val color: String)

data class Summary(
    val balance: Double, val monthIncome: Double, val monthExpense: Double,
    val prevMonthIncome: Double, val prevMonthExpense: Double
)

data class AnalyticsResult(
    val income: Double, val expense: Double, val savings: Double, val avgDailyExpense: Double,
    val topCategory: CategorySlice?, val expenseChangePct: Double?, val incomeChangePct: Double?,
    val slices: List<CategorySlice>, val flow: List<Bucket>, val monthly: List<Bucket>, val days: Int
)

data class ValidationResult(val errors: Map<String, String> = emptyMap()) {
    val ok: Boolean get() = errors.isEmpty()
}

data class TransactionInput(
    val name: String, val amountText: String, val type: TransactionType,
    val category: com.monetra.app.data.entity.CategoryEntity?, val dateMillis: Long,
    val note: String, val payment: String
)
