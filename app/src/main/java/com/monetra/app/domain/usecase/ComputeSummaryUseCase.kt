package com.monetra.app.domain.usecase

import com.monetra.app.data.entity.TransactionView
import com.monetra.app.domain.model.Summary
import com.monetra.app.domain.model.TransactionType
import com.monetra.app.domain.model.isOutgoing
import com.monetra.app.utils.DateUtils
import javax.inject.Inject

class ComputeSummaryUseCase @Inject constructor() {
    operator fun invoke(all: List<TransactionView>, now: Long): Summary {
        val key = DateUtils.monthKey(now)
        val prevKey = DateUtils.monthKey(DateUtils.addMonths(now, -1))
        var balance = 0.0; var inc = 0.0; var exp = 0.0; var pInc = 0.0; var pExp = 0.0
        val cutoff = DateUtils.endOfDay(now)   // entries dated after today are scheduled, not yet real
        for (t in all) {
            if (t.dateMillis > cutoff) continue
            val income = t.type == TransactionType.INCOME.name
            balance += if (income) t.amount else -t.amount
            when (DateUtils.monthKey(t.dateMillis)) {
                key -> if (income) inc += t.amount else exp += t.amount
                prevKey -> if (income) pInc += t.amount else pExp += t.amount
            }
        }
        return Summary(balance, inc, exp, pInc, pExp)
    }
}

internal fun pct(current: Double, previous: Double): Double? =
    if (previous <= 0) null else (current - previous) / previous * 100
