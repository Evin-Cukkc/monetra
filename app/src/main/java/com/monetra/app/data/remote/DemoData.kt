package com.monetra.app.data.remote

import com.monetra.app.data.entity.BillEntity
import com.monetra.app.data.entity.BudgetEntity
import com.monetra.app.data.entity.TransactionEntity
import com.monetra.app.utils.DateUtils
import java.util.Calendar
import java.util.Random

/** Optional sample data (Settings -> Muat Data Demo). Only written when the account has no financial data. */
object DemoData {
    class DemoSet(val txs: List<TransactionEntity>, val budgets: List<BudgetEntity>, val bills: List<BillEntity>)

    private data class Tpl(val name: String, val cat: String, val min: Int, val max: Int)

    fun build(now: Long): DemoSet {
        val rnd = Random(42)
        val methods = listOf("Tunai", "Kartu Debit", "E-Wallet", "QRIS", "Transfer Bank")
        val tpl = listOf(
            Tpl("Makan Siang", "makan", 25_000, 60_000), Tpl("Kopi & Snack", "makan", 20_000, 55_000),
            Tpl("Belanja Groceries", "belanja", 150_000, 420_000), Tpl("Belanja Online", "belanja", 80_000, 350_000),
            Tpl("Ojek Online", "transportasi", 15_000, 45_000), Tpl("Bensin", "transportasi", 50_000, 150_000),
            Tpl("Nonton Bioskop", "hiburan", 50_000, 120_000), Tpl("Langganan Streaming", "hiburan", 54_000, 186_000),
            Tpl("Top Up E-Wallet", "ewallet", 50_000, 200_000), Tpl("Obat & Vitamin", "kesehatan", 30_000, 140_000),
            Tpl("Kursus Online", "pendidikan", 100_000, 300_000)
        )
        val note = "Data demo"
        val txs = mutableListOf<TransactionEntity>()
        for (back in 0..5) {
            val monthStart = DateUtils.addMonths(DateUtils.startOfMonth(now), -back)
            val maxDay = if (back == 0) Calendar.getInstance().get(Calendar.DAY_OF_MONTH) else 28
            fun at(day: Int, hour: Int) = DateUtils.addDays(monthStart, day - 1) + hour * 3_600_000L + rnd.nextInt(60) * 60_000L
            txs += TransactionEntity(name = "Gaji Bulanan", amount = 8_500_000.0 + back * 50_000, categoryId = "gaji", type = "INCOME",
                dateMillis = at(1, 9), note = note, paymentMethod = "Transfer Bank")
            if (back % 2 == 0) txs += TransactionEntity(name = "Dividen Saham", amount = 250_000.0 + rnd.nextInt(200_000), categoryId = "investasi",
                type = "INCOME", dateMillis = at(minOf(5, maxDay), 11), note = note, paymentMethod = "Transfer Bank")
            if (back == 1) txs += TransactionEntity(name = "Bonus Proyek", amount = 1_500_000.0, categoryId = "bonus", type = "INCOME",
                dateMillis = at(15, 14), note = note, paymentMethod = "Transfer Bank")
            txs += TransactionEntity(name = "Bayar Listrik", amount = 220_000.0 + rnd.nextInt(60_000), categoryId = "utilitas", type = "BILL",
                dateMillis = at(minOf(10, maxDay), 20), note = note, paymentMethod = "Transfer Bank")
            txs += TransactionEntity(name = "Internet Wifi", amount = 350_000.0, categoryId = "internet", type = "BILL",
                dateMillis = at(minOf(12, maxDay), 19), note = note, paymentMethod = "Transfer Bank")
            repeat(if (back == 0) 12 else 20) {
                val t = tpl[rnd.nextInt(tpl.size)]
                txs += TransactionEntity(name = t.name, amount = (t.min + rnd.nextInt(t.max - t.min + 1)) / 1000 * 1000.0,
                    categoryId = t.cat, type = "EXPENSE", dateMillis = at(1 + rnd.nextInt(maxDay), 7 + rnd.nextInt(15)),
                    note = note, paymentMethod = methods[rnd.nextInt(methods.size)])
            }
        }
        val key = DateUtils.monthKey(now); val prev = DateUtils.monthKey(DateUtils.addMonths(now, -1))
        val budgets = listOf(
            BudgetEntity(categoryId = null, limitAmount = 6_500_000.0, month = key),
            BudgetEntity(categoryId = "makan", limitAmount = 2_000_000.0, month = key),
            BudgetEntity(categoryId = "transportasi", limitAmount = 1_000_000.0, month = key),
            BudgetEntity(categoryId = "hiburan", limitAmount = 800_000.0, month = key),
            BudgetEntity(categoryId = "belanja", limitAmount = 1_500_000.0, month = key),
            BudgetEntity(categoryId = null, limitAmount = 6_000_000.0, month = prev),
            BudgetEntity(categoryId = "makan", limitAmount = 1_800_000.0, month = prev)
        ).map { it.copy(id = BudgetEntity.idFor(it.month, it.categoryId)) }
        val today = DateUtils.startOfDay(now)
        val bills = listOf(
            BillEntity(name = "Listrik PLN", amount = 250_000.0, dueMillis = DateUtils.addDays(today, 3), category = "Utilitas", reminderDays = 3),
            BillEntity(name = "Internet Wifi", amount = 350_000.0, dueMillis = DateUtils.addDays(today, 8), category = "Internet", reminderDays = 3),
            BillEntity(name = "BPJS Kesehatan", amount = 150_000.0, dueMillis = DateUtils.addDays(today, -4), category = "Kesehatan", reminderDays = 1),
            BillEntity(name = "Air PDAM", amount = 95_000.0, dueMillis = DateUtils.addDays(today, -12), paid = true,
                paidMillis = DateUtils.addDays(today, -13), category = "Utilitas")
        )
        return DemoSet(txs.filter { it.dateMillis <= now }, budgets, bills)
    }
}
