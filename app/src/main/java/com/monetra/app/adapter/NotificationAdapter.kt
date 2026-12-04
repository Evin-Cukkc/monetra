package com.monetra.app.adapter

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.monetra.app.R
import com.monetra.app.data.entity.NotificationEntity
import com.monetra.app.databinding.ItemNotificationBinding
import com.monetra.app.utils.DateUtils
import com.monetra.app.utils.drawableByName
import com.monetra.app.utils.onTap
import com.monetra.app.utils.withAlpha

class NotificationAdapter(private val onClick: (NotificationEntity) -> Unit) :
    ListAdapter<NotificationEntity, NotificationAdapter.VH>(Diff) {

    init { setHasStableIds(true) }
    override fun getItemId(position: Int) = getItem(position).id.hashCode().toLong()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position), onClick)

    class VH(private val b: ItemNotificationBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(n: NotificationEntity, onClick: (NotificationEntity) -> Unit) {
            val ctx = b.root.context
            val (icon, colorRes) = when (n.kind) {
                "BUDGET" -> "ic_warning" to R.color.warning
                "BILL" -> "ic_receipt" to R.color.expense
                else -> "ic_info" to R.color.primary
            }
            val color = ContextCompat.getColor(ctx, colorRes)
            b.ivIcon.setImageResource(ctx.drawableByName(icon))
            b.ivIcon.imageTintList = ColorStateList.valueOf(color)
            b.ivIcon.backgroundTintList = ColorStateList.valueOf(color.withAlpha(40))
            b.tvTitle.text = n.title
            b.tvMessage.text = n.message
            b.tvTime.text = DateUtils.timeAgo(n.createdMillis)
            b.dotUnread.isVisible = !n.isRead
            b.root.onTap { onClick(n) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<NotificationEntity>() {
        override fun areItemsTheSame(a: NotificationEntity, b: NotificationEntity) = a.id == b.id
        override fun areContentsTheSame(a: NotificationEntity, b: NotificationEntity) = a == b
    }
}
