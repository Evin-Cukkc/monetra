package com.monetra.app.presentation.analytics

import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.monetra.app.R
import com.monetra.app.adapter.AnalyticsAdapter
import com.monetra.app.adapter.CategoryAdapter
import com.monetra.app.components.ChartStyle
import com.monetra.app.databinding.FragmentAnalyticsBinding
import com.monetra.app.domain.model.AnalyticsResult
import com.monetra.app.domain.model.StatItem
import com.monetra.app.utils.CurrencyFormatter
import com.monetra.app.utils.collect
import com.monetra.app.viewmodel.AnalyticsViewModel
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.data.*
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import kotlin.math.abs

@AndroidEntryPoint
class AnalyticsFragment : Fragment(R.layout.fragment_analytics) {
    private val vm: AnalyticsViewModel by viewModels()
    private var _b: FragmentAnalyticsBinding? = null
    private val b get() = _b!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _b = FragmentAnalyticsBinding.bind(view)
        val stats = AnalyticsAdapter(); val cats = CategoryAdapter()
        b.rvStats.layoutManager = GridLayoutManager(requireContext(), 2); b.rvStats.adapter = stats
        b.rvCategories.layoutManager = LinearLayoutManager(requireContext()); b.rvCategories.adapter = cats

        b.chipGroupRange.setOnCheckedStateChangeListener { _, ids ->
            vm.setDays(when (ids.firstOrNull()) {
                R.id.chip7 -> 7; R.id.chip90 -> 90; R.id.chip180 -> 180; R.id.chip365 -> 365; else -> 30
            })
        }
        collect(vm.result) { r -> if (r != null) render(r, stats, cats) }
    }

    private fun pctText(p: Double?): String =
        if (p == null) "Belum ada pembanding" else (if (p >= 0) "▲ " else "▼ ") + String.format(Locale.US, "%.1f%%", abs(p)) + " vs periode lalu"

    private fun hex(res: Int) = String.format("#%06X", 0xFFFFFF and ContextCompat.getColor(requireContext(), res))

    private fun render(r: AnalyticsResult, stats: AnalyticsAdapter, cats: CategoryAdapter) {
        val ctx = requireContext()
        val text = ContextCompat.getColor(ctx, R.color.text_secondary)
        val grid = ContextCompat.getColor(ctx, R.color.divider)
        val incC = ContextCompat.getColor(ctx, R.color.income); val expC = ContextCompat.getColor(ctx, R.color.expense)
        val primary = ContextCompat.getColor(ctx, R.color.primary)

        val ratio = if (r.income > 0) r.expense / r.income * 100 else 0.0
        stats.submitList(listOf(
            StatItem("income", "Total Pemasukan", CurrencyFormatter.format(r.income), pctText(r.incomeChangePct), hex(R.color.income)),
            StatItem("expense", "Total Pengeluaran", CurrencyFormatter.format(r.expense), pctText(r.expenseChangePct), hex(R.color.expense)),
            StatItem("savings", "Total Tabungan", CurrencyFormatter.format(r.savings), "Pemasukan - pengeluaran",
                hex(if (r.savings >= 0) R.color.income else R.color.expense)),
            StatItem("avg", "Rata-rata Pengeluaran", CurrencyFormatter.format(r.avgDailyExpense), "per hari", hex(R.color.text_primary)),
            StatItem("top", "Kategori Terbesar", r.topCategory?.name ?: "-",
                r.topCategory?.let { "${CurrencyFormatter.format(it.amount)} (${"%.0f".format(it.percent)}%)" } ?: "Belum ada data", hex(R.color.primary)),
            StatItem("ratio", "Persentase Pengeluaran", String.format(Locale.US, "%.0f%%", ratio), "dari total pemasukan", hex(R.color.warning))
        ))

        // Income vs expense line chart
        val labels = r.flow.map { it.label }
        b.chartFlow.apply {
            ChartStyle.axes(this, labels, text, grid)
            data = LineData(
                ChartStyle.lineSet(r.flow.mapIndexed { i, x -> Entry(i.toFloat(), x.income.toFloat()) }, "Pemasukan", incC),
                ChartStyle.lineSet(r.flow.mapIndexed { i, x -> Entry(i.toFloat(), x.expense.toFloat()) }, "Pengeluaran", expC)
            )
            animateX(400); invalidate()
        }

        // Pie chart of spending by category
        b.chartPie.apply {
            if (r.slices.isEmpty()) { clear(); setNoDataText("Belum ada pengeluaran"); setNoDataTextColor(text) }
            else {
                val ds = PieDataSet(r.slices.map { PieEntry(it.amount.toFloat(), it.name) }, "").apply {
                    colors = r.slices.map { Color.parseColor(it.color) }; sliceSpace = 3f; setDrawValues(false)
                }
                data = PieData(ds)
                description.isEnabled = false; legend.isEnabled = false; setDrawEntryLabels(false)
                holeRadius = 62f; setHoleColor(Color.TRANSPARENT)
                centerText = "Total\n" + CurrencyFormatter.compact(r.expense); setCenterTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                animateY(500)
            }
            invalidate()
        }
        cats.submitList(r.slices)

        // Monthly grouped bar chart
        val months = r.monthly.map { it.label }
        b.chartBar.apply {
            ChartStyle.axes(this, months, text, grid)
            val inc = BarDataSet(r.monthly.mapIndexed { i, m -> BarEntry(i.toFloat(), m.income.toFloat()) }, "Pemasukan").apply { color = incC; setDrawValues(false) }
            val exp = BarDataSet(r.monthly.mapIndexed { i, m -> BarEntry(i.toFloat(), m.expense.toFloat()) }, "Pengeluaran").apply { color = expC; setDrawValues(false) }
            val bd = BarData(inc, exp).apply { barWidth = 0.35f }
            data = bd
            xAxis.axisMinimum = 0f; xAxis.axisMaximum = months.size.toFloat(); xAxis.setCenterAxisLabels(true)
            groupBars(0f, 0.2f, 0.05f)   // 0.2 + 2*(0.35+0.05) = 1.0 per group
            legend.verticalAlignment = Legend.LegendVerticalAlignment.TOP
            animateY(400); invalidate()
        }

        // Balance trend
        b.chartBalance.apply {
            ChartStyle.axes(this, labels, text, grid)
            axisLeft.resetAxisMinimum()
            data = LineData(ChartStyle.lineSet(r.flow.mapIndexed { i, x -> Entry(i.toFloat(), x.balance.toFloat()) }, "Saldo", primary))
            animateX(400); invalidate()
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
