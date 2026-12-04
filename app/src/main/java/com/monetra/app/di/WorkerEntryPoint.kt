package com.monetra.app.di

import com.monetra.app.data.repository.SessionManager
import com.monetra.app.domain.usecase.BudgetAlertChecker
import com.monetra.app.domain.usecase.ReminderChecker
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Lets the WorkManager worker reach Hilt-managed singletons without extra Hilt-Work dependencies. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WorkerEntryPoint {
    fun session(): SessionManager
    fun reminderChecker(): ReminderChecker
    fun budgetAlertChecker(): BudgetAlertChecker
}
