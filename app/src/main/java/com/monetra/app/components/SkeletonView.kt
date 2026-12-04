package com.monetra.app.components

import android.animation.ValueAnimator
import android.content.Context
import android.util.AttributeSet
import android.view.View
import com.monetra.app.R

/** Pulsing placeholder block used by the skeleton loading state. */
class SkeletonView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private var animator: ValueAnimator? = null

    init { setBackgroundResource(R.drawable.bg_skeleton) }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        animator = ValueAnimator.ofFloat(0.35f, 1f).apply {
            duration = 900; repeatMode = ValueAnimator.REVERSE; repeatCount = ValueAnimator.INFINITE
            addUpdateListener { alpha = it.animatedValue as Float }
            start()
        }
    }

    override fun onDetachedFromWindow() { animator?.cancel(); super.onDetachedFromWindow() }
}
