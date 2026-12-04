package com.monetra.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import java.io.File

/**
 * Application class of Monetra.
 * Application data lives in Firebase. This class deliberately does not touch Firebase, so a build without
 * google-services.json can still start and show the setup screen.
 */
@HiltAndroidApp
class MonetraApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Export files are temporary share artifacts; never let leftovers survive a process restart.
        File(cacheDir, "exports").deleteRecursively()
        // One-time purge of storage left behind by v1.x (local Room database + SharedPreferences). From v2.0 on, no
        // financial data or setting is kept on the device.
        deleteDatabase("monetra.db")
        deleteSharedPreferences("monetra_prefs")
    }
}
