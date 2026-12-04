package com.monetra.app.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.monetra.app.R
import com.monetra.app.data.entity.BillEntity
import com.monetra.app.databinding.ItemBillBinding
import com.monetra.app.domain.model.BillStatus
import com.monetra.app.domain.model.BillUi
import com.monetra.app.utils.CurrencyFormatter
import com.monetra.app.utils.DateUtils
import com.monetra.app.utils.drawableByName
import com.monetra.app.utils.onTap
import com.monetra.app.utils.withAlpha

class BillAdapter(private val listener: Listener) : ListAdapter<BillUi, BillAdapter.VH>(Diff) {

    interface Listener {
        fun onPay(bill: BillEntity)
        fun onEdit(bill: BillEntity)
        fun onDelete(bill: BillEntity)
    }

    init { setHasStableIds(true) }
    override fun getItemId(position: Int) = getItem(position).bill.id.hashCode().toLong()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemBillBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position), listener)

    class VH(private val b: ItemBillBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: BillUi, listener: Listener) {
            val ctx = b.root.context
            val bill = item.bill
            val statusColor = ContextCompat.getColor(ctx, when (item.status) {
                BillStatus.PAID -> R.color.income; BillStatus.PENDING -> R.color.warning; BillStatus.OVERDUE -> R.color.expense
            })
            b.ivIcon.setImageResource(ctx.drawableByName(when (bill.category) {
                "Utilitas" -> "ic_bolt"; "Internet" -> "ic_wifi"; "Kesehatan" -> "ic_health"; "Pendidikan" -> "ic_school"; else -> "ic_receipt"
            }))
            b.tvName.text = bill.name
            b.tvDue.text = if (item.status == BillStatus.PAID) "Dibayar: ${DateUtils.formatDate(bill.paidMillis ?: bill.dueMillis)}"
            else "Jatuh tempo: ${DateUtils.formatDate(bill.dueMillis)}"
            b.tvAmount.text = CurrencyFormatter.format(bill.amount)
            b.tvStatus.text = when (item.status) {
                BillStatus.PAID -> "Lunas"
                BillStatus.OVERDUE -> "Terlambat ${-item.daysLeft} hari"
                BillStatus.PENDING -> if (item.daysLeft == 0) "Hari ini" else "${item.daysLeft} Hari Lagi"
            }
            b.tvStatus.setTextColor(statusColor)
            b.tvStatus.backgroundTintList = android.content.res.ColorStateList.valueOf(statusColor.withAlpha(36))
            b.btnPay.isVisible = item.status != BillStatus.PAID
            b.btnPay.isEnabled = true
            b.btnPay.onTap { it.isEnabled = false; listener.onPay(bill) }
            b.root.onTap { listener.onEdit(bill) }
            b.btnMore.setOnClickListener { v ->
                PopupMenu(v.context, v).apply {
                    menu.add(0, 1, 0, "Edit"); menu.add(0, 2, 1, "Hapus")
                    setOnMenuItemClickListener { m -> if (m.itemId == 1) listener.onEdit(bill) else listener.onDelete(bill); true }
                }.show()
            }
        }
    }

    private object Diff : DiffUtil.ItemCallback<BillUi>() {
        override fun areItemsTheSame(a: BillUi, b: BillUi) = a.bill.id == b.bill.id
        override fun areContentsTheSame(a: BillUi, b: BillUi) = a == b
    }
}
