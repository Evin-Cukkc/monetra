package com.monetra.app.navigation

import android.os.Bundle
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.navOptions
import com.monetra.app.R

/** Argument keys shared between fragments and ViewModels (SavedStateHandle). */
object Args {
    const val ID = "id"
    const val TYPE = "type"
    const val OPEN_ADD = "openAdd"
    const val FOCUS_SEARCH = "focusSearch"
}

private val slideOptions: NavOptions = NavOptions.Builder()
    .setEnterAnim(R.anim.slide_in_right).setExitAnim(R.anim.slide_out_left)
    .setPopEnterAnim(R.anim.slide_in_left).setPopExitAnim(R.anim.slide_out_right)
    .build()

/** Navigate to a detail/secondary destination with the app-wide slide transition. */
fun NavController.go(destination: Int, args: Bundle? = null) = navigate(destination, args, slideOptions)

/**
 * Switch to a bottom-navigation tab exactly like tapping the tab (single instance, state saved), so the back stack
 * stays consistent whether the user changes tab from the bar or from a shortcut inside a screen.
 */
fun NavController.goTab(destination: Int, args: Bundle? = null) = navigate(destination, args, navOptions {
    popUpTo(R.id.homeFragment) { saveState = true }
    launchSingleTop = true
    restoreState = args == null
})
