package com.monetra.app.utils

import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.core.graphics.ColorUtils
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.monetra.app.R
import com.monetra.app.viewmodel.BaseViewModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

fun View.haptic() { performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }

/** Click listener that also gives haptic feedback when the device supports it. */
fun View.onTap(action: (View) -> Unit) = setOnClickListener { it.haptic(); action(it) }

fun Context.drawableByName(name: String?): Int {
    val id = if (name == null) 0 else resources.getIdentifier(name, "drawable", packageName)
    return if (id == 0) R.drawable.ic_more else id
}

fun Int.withAlpha(alpha: Int): Int = ColorUtils.setAlphaComponent(this, alpha)

/** Collects [flow] only while the fragment's view is at least STARTED (no leaks, no work in background). */
fun <T> Fragment.collect(flow: Flow<T>, block: (T) -> Unit) {
    viewLifecycleOwner.lifecycleScope.launch {
        viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { flow.collect { block(it) } }
    }
}

/** Shows the ViewModel's messages (errors such as "koneksi diperlukan", success notes) as Snackbars. */
fun Fragment.showMessages(vm: BaseViewModel, anchor: View? = null) =
    collect(vm.messages) { msg -> (anchor ?: view)?.let { Snackbar.make(it, msg, Snackbar.LENGTH_LONG).show() } }
