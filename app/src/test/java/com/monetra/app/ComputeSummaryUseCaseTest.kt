package com.monetra.app

import com.monetra.app.TestData.daysAgo
import com.monetra.app.TestData.tx
import com.monetra.app.domain.usecase.ComputeSummaryUseCase
import com.monetra.app.utils.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class ComputeSummaryUseCaseTest {
    private val now = System.currentTimeMillis()
    private val sut = ComputeSummaryUseCase()

    @Test fun balanceIsIncomeMinusExpensesAndBills() {
        val list = listOf(
            tx(1000.0, "INCOME", now, 1), tx(400.0, "EXPENSE", now, 2), tx(100.0, "BILL", now, 3),
            tx(500.0, "INCOME", DateUtils.addMonths(now, -2), 4)
        )
        val s = sut(list, now)
        assertEquals(1000.0, s.balance, 0.0)          // 1000 - 400 - 100 + 500
        assertEquals(1000.0, s.monthIncome, 0.0)
        assertEquals(500.0, s.monthExpense, 0.0)      // expense + bill
    }

    @Test fun futureDatedEntriesDoNotCountYet() {
        val list = listOf(tx(1000.0, "INCOME", now, 1), tx(999.0, "EXPENSE", now + 3 * DateUtils.DAY, 2))
        val s = sut(list, now)
        assertEquals(1000.0, s.balance, 0.0)
        assertEquals(0.0, s.monthExpense, 0.0)
    }

    @Test fun previousMonthTotalsAreSeparated() {
        val lastMonth = DateUtils.addMonths(now, -1)
        val s = sut(listOf(tx(300.0, "EXPENSE", lastMonth, 1), tx(700.0, "INCOME", lastMonth, 2)), now)
        assertEquals(300.0, s.prevMonthExpense, 0.0)
        assertEquals(700.0, s.prevMonthIncome, 0.0)
        assertEquals(0.0, s.monthExpense, 0.0)
    }
}
