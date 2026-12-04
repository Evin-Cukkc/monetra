package com.monetra.app.adapter

import android.content.res.ColorStateList
import android.graphics.Color
import androidx.core.content.ContextCompat
import com.monetra.app.R
import com.monetra.app.data.entity.TransactionView
import com.monetra.app.databinding.ItemTransactionBinding
import com.monetra.app.domain.model.TransactionType
import com.monetra.app.utils.CurrencyFormatter
import com.monetra.app.utils.DateUtils
import com.monetra.app.utils.drawableByName
import com.monetra.app.utils.withAlpha

/** Shared binding logic for a single transaction row (used by TransactionAdapter and RecentTransactionAdapter). */
object TransactionBinder {
    fun bind(b: ItemTransactionBinding, t: TransactionView) {
        val ctx = b.root.context
        val color = Color.parseColor(t.categoryColor ?: "#9297A5")
        b.ivIcon.setImageResource(ctx.drawableByName(t.categoryIcon))
        b.ivIcon.imageTintList = ColorStateList.valueOf(color)
        b.ivIcon.backgroundTintList = ColorStateList.valueOf(color.withAlpha(40))
        b.tvTitle.text = t.name
        b.tvSub.text = "${TransactionType.from(t.type).label} • ${DateUtils.formatShort(t.dateMillis)}"
        val income = t.type == TransactionType.INCOME.name
        b.tvAmount.text = (if (income) "+" else "-") + CurrencyFormatter.format(t.amount)
        b.tvAmount.setTextColor(ContextCompat.getColor(ctx, if (income) R.color.income else R.color.expense))
    }
}
