package com.monetra.app.data.entity

/**
 * users/{uid}/budgets/{id}. The document id is deterministic ("yyyyMM_<categoryId|all>"), so there can never be two
 * budgets for the same category and month. [categoryId] == null means the overall monthly budget.
 */
data class BudgetEntity(
    val id: String = "",
    val categoryId: String?,
    val limitAmount: Double,
    val month: Int,
    val lastAlertKey: String = ""
) {
    companion object {
        fun idFor(month: Int, categoryId: String?) = "${month}_${categoryId ?: "all"}"
    }
}
