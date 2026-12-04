package com.monetra.app.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.monetra.app.data.entity.TransactionView
import com.monetra.app.databinding.ItemTransactionBinding
import com.monetra.app.databinding.ItemTransactionHeaderBinding
import com.monetra.app.utils.CurrencyFormatter
import com.monetra.app.utils.onTap

/** Items of the multi-type transaction list: a date header followed by its rows. */
sealed interface TransactionListItem {
    val key: String
    data class Header(val label: String, val net: Double) : TransactionListItem { override val key = "h_$label" }
    data class Row(val tx: TransactionView) : TransactionListItem { override val key = "t_${tx.id}" }
}

class TransactionAdapter(private val listener: Listener) :
    ListAdapter<TransactionListItem, RecyclerView.ViewHolder>(Diff) {

    fun interface Listener { fun onTransactionClick(t: TransactionView) }

    init { setHasStableIds(true) }

    override fun getItemId(position: Int): Long = getItem(position).key.hashCode().toLong()

    override fun getItemViewType(position: Int) = when (getItem(position)) {
        is TransactionListItem.Header -> TYPE_HEADER
        is TransactionListItem.Row -> TYPE_ROW
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) HeaderVH(ItemTransactionHeaderBinding.inflate(inflater, parent, false))
        else RowVH(ItemTransactionBinding.inflate(inflater, parent, false))
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is TransactionListItem.Header -> (holder as HeaderVH).bind(item)
            is TransactionListItem.Row -> (holder as RowVH).bind(item.tx, listener)
        }
    }

    fun rowAt(position: Int): TransactionView? = (getItemOrNull(position) as? TransactionListItem.Row)?.tx
    private fun getItemOrNull(position: Int) = if (position in 0 until itemCount) getItem(position) else null

    class HeaderVH(private val b: ItemTransactionHeaderBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(h: TransactionListItem.Header) {
            b.tvHeader.text = h.label
            b.tvHeaderNet.text = (if (h.net >= 0) "+" else "") + CurrencyFormatter.format(h.net)
        }
    }

    class RowVH(private val b: ItemTransactionBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(t: TransactionView, listener: Listener) {
            TransactionBinder.bind(b, t)
            b.root.onTap { listener.onTransactionClick(t) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<TransactionListItem>() {
        override fun areItemsTheSame(a: TransactionListItem, b: TransactionListItem) = a.key == b.key
        override fun areContentsTheSame(a: TransactionListItem, b: TransactionListItem) = a == b
    }

    private companion object { const val TYPE_HEADER = 0; const val TYPE_ROW = 1 }
}
