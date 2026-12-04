package com.monetra.app

import com.monetra.app.data.entity.TransactionView
import com.monetra.app.utils.DateUtils

/** Small builders so each test states only what it cares about. Ids are Firestore-style strings. */
object TestData {
    val DAY = DateUtils.DAY

    fun tx(
        amount: Double, type: String, at: Long, id: Any = 0, categoryId: Any? = "makan",
        category: String? = "Makan & Minum", color: String? = "#FFB547"
    ) = TransactionView(id.toString(), "tx$id", amount, type, at, "", "Tunai", categoryId?.toString(), category, "ic_food", color)

    /** Noon of the day [daysAgo] days before [now] (always inside that calendar day). */
    fun daysAgo(now: Long, daysAgo: Int): Long =
        DateUtils.startOfDay(DateUtils.addDays(now, -daysAgo)) + 12 * 3_600_000L
}
