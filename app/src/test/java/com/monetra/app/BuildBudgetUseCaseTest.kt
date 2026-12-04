package com.monetra.app

import com.monetra.app.TestData.tx
import com.monetra.app.data.entity.BudgetEntity
import com.monetra.app.data.entity.CategoryEntity
import com.monetra.app.domain.model.BudgetState
import com.monetra.app.domain.usecase.BuildBudgetUseCase
import com.monetra.app.utils.DateUtils
import org.junit.Assert.*
import org.junit.Test

class BuildBudgetUseCaseTest {
    private val now = System.currentTimeMillis()
    private val key = DateUtils.monthKey(now)
    private val sut = BuildBudgetUseCase()
    private val cats = listOf(CategoryEntity("makan", "Makan & Minum", "ic_food", "#FFB547", "EXPENSE"))

    @Test fun overallBudgetCountsAllOutgoingOfThatMonthOnly() {
        val budgets = listOf(BudgetEntity("1", null, 1000.0, key))
        val txs = listOf(
            tx(500.0, "EXPENSE", now, 1), tx(350.0, "BILL", now, 2, categoryId = "utilitas"),
            tx(999.0, "INCOME", now, 3),                                    // income never counts
            tx(400.0, "EXPENSE", DateUtils.addMonths(now, -1), 4)           // other month
        )
        val b = sut(budgets, txs, cats, now).single()
        assertEquals(850.0, b.spent, 0.0)
        assertEquals(85, b.percent)
        assertEquals(BudgetState.WARNING, b.state)
    }

    @Test fun categoryBudgetOnlyCountsItsCategory() {
        val b = sut(listOf(BudgetEntity("1", "makan", 1000.0, key)),
            listOf(tx(200.0, "EXPENSE", now, 1, categoryId = "makan"), tx(300.0, "EXPENSE", now, 2, categoryId = "belanja")), cats, now).single()
        assertEquals(200.0, b.spent, 0.0)
        assertEquals(BudgetState.NORMAL, b.state)
    }

    @Test fun exceededWhenSpentIsOverLimit() {
        val b = sut(listOf(BudgetEntity("1", "makan", 100.0, key)), listOf(tx(150.0, "EXPENSE", now, 1)), cats, now).single()
        assertEquals(BudgetState.EXCEEDED, b.state)
        assertEquals(-50.0, b.remaining, 0.0)
    }

    @Test fun futureDatedExpensesAreNotCountedYet() {
        val b = sut(listOf(BudgetEntity("1", "makan", 100.0, key)),
            listOf(tx(90.0, "EXPENSE", now + 3 * DateUtils.DAY, 1)), cats, now).single()
        assertEquals(0.0, b.spent, 0.0)
    }

    @Test fun overallFallsBackToSumOfCategoryBudgets() {
        val ui = sut(listOf(BudgetEntity("1", "makan", 100.0, key), BudgetEntity("2", "belanja", 200.0, key)),
            listOf(tx(50.0, "EXPENSE", now, 1, categoryId = "makan")), cats, now)
        val o = sut.overall(ui)!!
        assertEquals(300.0, o.limit, 0.0)
        assertEquals(50.0, o.spent, 0.0)
    }
}
