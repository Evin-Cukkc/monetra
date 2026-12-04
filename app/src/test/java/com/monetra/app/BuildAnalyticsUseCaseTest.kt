package com.monetra.app

import com.monetra.app.TestData.daysAgo
import com.monetra.app.TestData.tx
import com.monetra.app.domain.usecase.BuildAnalyticsUseCase
import org.junit.Assert.*
import org.junit.Test

class BuildAnalyticsUseCaseTest {
    private val now = System.currentTimeMillis()
    private val sut = BuildAnalyticsUseCase()

    private val data = listOf(
        tx(1000.0, "INCOME", daysAgo(now, 0), 1, categoryId = "gaji", category = "Gaji", color = "#22C58B"),
        tx(300.0, "BILL", daysAgo(now, 5), 2),
        tx(150.0, "EXPENSE", daysAgo(now, 40), 3),                                             // previous 30-day window
        tx(200.0, "INCOME", daysAgo(now, 100), 4, categoryId = "gaji", category = "Gaji"),           // before both windows
        tx(50.0, "EXPENSE", now + 3 * 86_400_000L, 5)                                           // future: ignored
    )

    @Test fun totalsAndDerivedValues() {
        val r = sut(data, 30, now)
        assertEquals(1000.0, r.income, 0.0)
        assertEquals(300.0, r.expense, 0.0)
        assertEquals(700.0, r.savings, 0.0)
        assertEquals(10.0, r.avgDailyExpense, 0.0001)
        assertEquals("Makan & Minum", r.topCategory?.name)
        assertEquals(100.0f, r.slices.first().percent, 0.01f)
    }

    @Test fun comparesWithPreviousPeriod() {
        val r = sut(data, 30, now)
        assertEquals(100.0, r.expenseChangePct!!, 0.0001)   // 300 vs 150
        assertNull(r.incomeChangePct)                        // previous window had no income
    }

    @Test fun balanceSeriesStartsFromOpeningBalance() {
        val r = sut(data, 30, now)
        assertEquals(30, r.flow.size)
        // opening = 200 (income) - 150 (expense) = 50; then +1000 -300
        assertEquals(750.0, r.flow.last().balance, 0.0)
    }

    @Test fun monthlyBucketsCoverSixMonths() {
        assertEquals(6, sut(data, 30, now).monthly.size)
    }

    @Test fun longRangesUseMonthlyBuckets() {
        val r = sut(data, 365, now)
        assertTrue(r.flow.size in 12..13)
    }
}
