package com.monetra.app.adapter

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.monetra.app.databinding.ItemCategoryBinding
import com.monetra.app.domain.model.CategorySlice
import com.monetra.app.utils.CurrencyFormatter

/** Spending-by-category breakdown rows (color dot, name, share bar, amount). */
class CategoryAdapter : ListAdapter<CategorySlice, CategoryAdapter.VH>(Diff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

    class VH(private val b: ItemCategoryBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(s: CategorySlice) {
            val color = Color.parseColor(s.color)
            b.dot.backgroundTintList = ColorStateList.valueOf(color)
            b.tvName.text = s.name
            b.tvPercent.text = "%.0f%%".format(s.percent)
            b.tvAmount.text = CurrencyFormatter.format(s.amount)
            b.progress.setIndicatorColor(color)
            b.progress.setProgressCompat(s.percent.toInt().coerceIn(0, 100), false)
        }
    }

    private object Diff : DiffUtil.ItemCallback<CategorySlice>() {
        override fun areItemsTheSame(a: CategorySlice, b: CategorySlice) = a.name == b.name
        override fun areContentsTheSame(a: CategorySlice, b: CategorySlice) = a == b
    }
}
