package com.monetra.app.components

import com.monetra.app.utils.CurrencyFormatter
import com.github.mikephil.charting.charts.BarLineChartBase
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter

/** Shared MPAndroidChart styling so every chart looks consistent in light and dark mode. */
object ChartStyle {
    fun lineSet(entries: List<Entry>, label: String, color: Int, filled: Boolean = true) =
        LineDataSet(entries, label).apply {
            this.color = color; lineWidth = 2.5f
            setDrawCircles(false); setDrawValues(false); mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(filled); fillColor = color; fillAlpha = 38; highLightColor = color
        }

    fun axes(chart: BarLineChartBase<*>, labels: List<String>, text: Int, grid: Int) {
        chart.description.isEnabled = false
        chart.axisRight.isEnabled = false
        chart.setNoDataText("Belum ada data"); chart.setNoDataTextColor(text)
        chart.legend.textColor = text
        chart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            setDrawGridLines(false); setDrawAxisLine(false)
            textColor = text; granularity = 1f
            valueFormatter = IndexAxisValueFormatter(labels)
            setLabelCount(minOf(labels.size, 7), false)
        }
        chart.axisLeft.apply {
            textColor = text; gridColor = grid; setDrawAxisLine(false); axisMinimum = 0f
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float) = CurrencyFormatter.compact(value.toDouble())
            }
        }
    }
}
