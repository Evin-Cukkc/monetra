package com.monetra.app.components

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.core.view.isVisible
import com.monetra.app.R
import com.monetra.app.databinding.ViewStateBinding

/** Reusable empty / error illustration block. */
class StateView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val b = ViewStateBinding.inflate(LayoutInflater.from(context), this, true)

    init { orientation = VERTICAL; gravity = Gravity.CENTER; isVisible = false }

    fun showEmpty(@DrawableRes icon: Int, title: String, message: String) {
        b.ivState.setImageResource(icon); b.tvStateTitle.text = title; b.tvStateMessage.text = message
        b.btnState.isVisible = false; isVisible = true
    }

    fun showError(message: String, onRetry: () -> Unit) {
        b.ivState.setImageResource(R.drawable.ic_warning); b.tvStateTitle.text = "Terjadi kesalahan"
        b.tvStateMessage.text = message
        b.btnState.isVisible = true; b.btnState.setOnClickListener { onRetry() }; isVisible = true
    }

    fun hide() { isVisible = false }
}
