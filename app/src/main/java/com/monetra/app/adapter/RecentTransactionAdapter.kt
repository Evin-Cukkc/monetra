package com.monetra.app.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.monetra.app.data.entity.TransactionView
import com.monetra.app.databinding.ItemTransactionBinding
import com.monetra.app.utils.onTap

/** Compact list used on the dashboard and inside the budget detail sheet. */
class RecentTransactionAdapter(private val onClick: (TransactionView) -> Unit) :
    ListAdapter<TransactionView, RecentTransactionAdapter.VH>(Diff) {

    init { setHasStableIds(true) }
    override fun getItemId(position: Int) = getItem(position).id.hashCode().toLong()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemTransactionBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position), onClick)

    class VH(private val b: ItemTransactionBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(t: TransactionView, onClick: (TransactionView) -> Unit) {
            TransactionBinder.bind(b, t)
            b.root.onTap { onClick(t) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<TransactionView>() {
        override fun areItemsTheSame(a: TransactionView, b: TransactionView) = a.id == b.id
        override fun areContentsTheSame(a: TransactionView, b: TransactionView) = a == b
    }
}
