package com.monetra.app.utils

import android.content.Context
import androidx.work.*
import com.monetra.app.di.WorkerEntryPoint
import com.google.firebase.FirebaseApp
import dagger.hilt.android.EntryPointAccessors
import java.util.concurrent.TimeUnit

/** Daily background check for due bills and budget thresholds of the signed-in user. */
class BillReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        if (FirebaseApp.getApps(applicationContext).isEmpty()) return Result.success()   // Firebase not configured
        return try {
            val ep = EntryPointAccessors.fromApplication(applicationContext, WorkerEntryPoint::class.java)
            if (ep.session().currentUid == null) return Result.success()                  // signed out: nothing to do
            ep.reminderChecker().run()
            ep.budgetAlertChecker().check()
            Result.success()
        } catch (e: Exception) {
            Result.retry()   // e.g. no internet right now
        }
    }
}

object ReminderScheduler {
    private const val NAME = "monetra_daily_reminder"
    fun update(ctx: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(ctx)
        if (!enabled) { wm.cancelUniqueWork(NAME); return }
        val req = PeriodicWorkRequestBuilder<BillReminderWorker>(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
    }
}
