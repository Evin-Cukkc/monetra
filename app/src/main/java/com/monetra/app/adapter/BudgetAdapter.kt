package com.monetra.app.adapter

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.monetra.app.R
import com.monetra.app.databinding.ItemBudgetBinding
import com.monetra.app.domain.model.BudgetState
import com.monetra.app.domain.model.BudgetUi
import com.monetra.app.utils.CurrencyFormatter
import com.monetra.app.utils.DateUtils
import com.monetra.app.utils.drawableByName
import com.monetra.app.utils.onTap
import com.monetra.app.utils.withAlpha

class BudgetAdapter(private val showMonth: Boolean, private val onClick: (BudgetUi) -> Unit) :
    ListAdapter<BudgetUi, BudgetAdapter.VH>(Diff) {

    init { setHasStableIds(true) }
    override fun getItemId(position: Int) = getItem(position).id.hashCode().toLong()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemBudgetBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position), showMonth, onClick)

    class VH(private val b: ItemBudgetBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: BudgetUi, showMonth: Boolean, onClick: (BudgetUi) -> Unit) {
            val ctx = b.root.context
            val color = Color.parseColor(item.color)
            b.ivIcon.setImageResource(ctx.drawableByName(item.icon))
            b.ivIcon.imageTintList = ColorStateList.valueOf(color)
            b.ivIcon.backgroundTintList = ColorStateList.valueOf(color.withAlpha(40))
            b.tvName.text = item.name
            b.tvAmounts.text = "${CurrencyFormatter.format(item.spent)} / ${CurrencyFormatter.format(item.limit)}" +
                if (showMonth) " • ${DateUtils.monthLabel(item.month)}" else ""
            b.tvPercent.text = "${item.percent}%"
            val barColor = ContextCompat.getColor(ctx, when (item.state) {
                BudgetState.NORMAL -> R.color.primary; BudgetState.WARNING -> R.color.warning; BudgetState.EXCEEDED -> R.color.expense
            })
            b.tvPercent.setTextColor(barColor)
            b.progress.setIndicatorColor(barColor)
            b.progress.setProgressCompat(item.percent.coerceIn(0, 100), false)
            b.root.onTap { onClick(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<BudgetUi>() {
        override fun areItemsTheSame(a: BudgetUi, b: BudgetUi) = a.id == b.id
        override fun areContentsTheSame(a: BudgetUi, b: BudgetUi) = a == b
    }
}
