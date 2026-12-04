package com.monetra.app.adapter

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.monetra.app.R
import com.monetra.app.databinding.ItemOnboardingBinding

/** [isLogo] pages show the full-colour brand badge untinted; other pages show a tinted glyph on a soft circle. */
data class OnboardingPage(@DrawableRes val icon: Int, val title: String, val description: String, val isLogo: Boolean = false)

class OnboardingAdapter(private val pages: List<OnboardingPage>) : RecyclerView.Adapter<OnboardingAdapter.VH>() {
    override fun getItemCount() = pages.size
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemOnboardingBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(pages[position])

    class VH(private val b: ItemOnboardingBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(p: OnboardingPage) {
            val ctx = b.root.context
            val pad = (48 * ctx.resources.displayMetrics.density).toInt()
            b.ivArt.setImageResource(p.icon)
            if (p.isLogo) {
                b.ivArt.background = null; b.ivArt.imageTintList = null; b.ivArt.setPadding(0, 0, 0, 0)
            } else {
                b.ivArt.setBackgroundResource(R.drawable.bg_icon_circle)
                b.ivArt.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.primary_soft))
                b.ivArt.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.primary))
                b.ivArt.setPadding(pad, pad, pad, pad)
            }
            b.tvTitle.text = p.title; b.tvDesc.text = p.description
        }
    }
}
