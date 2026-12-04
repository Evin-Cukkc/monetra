package com.monetra.app.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.monetra.app.databinding.ItemStatBinding
import com.monetra.app.domain.model.StatItem

/** Grid of KPI cards on the analytics screen. */
class AnalyticsAdapter : ListAdapter<StatItem, AnalyticsAdapter.VH>(Diff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemStatBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

    class VH(private val b: ItemStatBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(s: StatItem) {
            b.tvLabel.text = s.label
            b.tvValue.text = s.value
            b.tvValue.setTextColor(Color.parseColor(s.color))
            b.tvCaption.text = s.caption
        }
    }

    private object Diff : DiffUtil.ItemCallback<StatItem>() {
        override fun areItemsTheSame(a: StatItem, b: StatItem) = a.id == b.id
        override fun areContentsTheSame(a: StatItem, b: StatItem) = a == b
    }
}
