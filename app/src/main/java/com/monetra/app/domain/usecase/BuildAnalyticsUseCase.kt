package com.monetra.app.domain.usecase

import com.monetra.app.data.entity.TransactionView
import com.monetra.app.domain.model.*
import com.monetra.app.utils.DateUtils
import javax.inject.Inject

/** Pure computation of every analytics number/series from the transactions stored in Room. */
class BuildAnalyticsUseCase @Inject constructor() {

    operator fun invoke(allTx: List<TransactionView>, days: Int, now: Long): AnalyticsResult {
        val end = DateUtils.endOfDay(now)
        val all = allTx.filter { it.dateMillis <= end }   // future-dated entries don't count yet
        val start = DateUtils.addDays(DateUtils.startOfDay(now), -(days - 1))
        val current = all.filter { it.dateMillis in start..end }
        val prevStart = DateUtils.addDays(start, -days)
        val previous = all.filter { it.dateMillis in prevStart until start }

        fun income(l: List<TransactionView>) = l.filter { !it.isOutgoing }.sumOf { it.amount }
        fun expense(l: List<TransactionView>) = l.filter { it.isOutgoing }.sumOf { it.amount }
        val inc = income(current); val exp = expense(current)

        // Category breakdown of spending
        val grouped = current.filter { it.isOutgoing }
            .groupBy { it.categoryName ?: "Lainnya" }
            .map { (name, list) -> Triple(name, list.first().categoryColor ?: "#9297A5", list.sumOf { it.amount }) }
            .sortedByDescending { it.third }
        val slices = grouped.map { CategorySlice(it.first, it.second, it.third, if (exp > 0) (it.third / exp * 100).toFloat() else 0f) }

        // Cash-flow buckets: daily for <=31 days, otherwise monthly
        val daily = days <= 31
        val keys = mutableListOf<Long>()
        if (daily) for (i in 0 until days) keys += DateUtils.addDays(start, i)
        else {
            var m = DateUtils.startOfMonth(start)
            while (m <= end) { keys += m; m = DateUtils.addMonths(m, 1) }
        }
        val incArr = DoubleArray(keys.size); val expArr = DoubleArray(keys.size)
        for (t in current) {
            val idx = keys.indexOfLast { it <= t.dateMillis }.coerceAtLeast(0)
            if (t.isOutgoing) expArr[idx] += t.amount else incArr[idx] += t.amount
        }
        var running = all.filter { it.dateMillis < start }.sumOf { if (it.isOutgoing) -it.amount else it.amount }
        val flow = keys.mapIndexed { i, k ->
            running += incArr[i] - expArr[i]
            val label = when { !daily -> DateUtils.shortMonth(k); days <= 7 -> DateUtils.weekday(k); else -> DateUtils.shortDay(k) }
            Bucket(label, incArr[i], expArr[i], running)
        }

        return AnalyticsResult(
            income = inc, expense = exp, savings = inc - exp, avgDailyExpense = exp / days,
            topCategory = slices.firstOrNull(),
            expenseChangePct = pct(exp, expense(previous)), incomeChangePct = pct(inc, income(previous)),
            slices = slices, flow = flow, monthly = monthly(all, now, 6), days = days
        )
    }

    /** Income/expense totals for each of the last [count] calendar months (oldest first). */
    fun monthly(allTx: List<TransactionView>, now: Long, count: Int): List<Bucket> {
        val all = allTx.filter { it.dateMillis <= DateUtils.endOfDay(now) }
        val keys = (count - 1 downTo 0).map { DateUtils.addMonths(DateUtils.startOfMonth(now), -it) }
        val inc = DoubleArray(count); val exp = DoubleArray(count)
        val index = keys.map { DateUtils.monthKey(it) }
        for (t in all) {
            val i = index.indexOf(DateUtils.monthKey(t.dateMillis))
            if (i >= 0) { if (t.isOutgoing) exp[i] += t.amount else inc[i] += t.amount }
        }
        return keys.mapIndexed { i, k -> Bucket(DateUtils.shortMonth(k), inc[i], exp[i], inc[i] - exp[i]) }
    }
}
