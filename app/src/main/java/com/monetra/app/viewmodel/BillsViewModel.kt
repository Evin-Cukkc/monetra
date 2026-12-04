package com.monetra.app.viewmodel

import androidx.lifecycle.viewModelScope
import com.monetra.app.data.entity.BillEntity
import com.monetra.app.data.remote.userMessage
import com.monetra.app.data.repository.FinanceRepository
import com.monetra.app.domain.model.BillStatus
import com.monetra.app.domain.model.BillUi
import com.monetra.app.domain.usecase.ReminderChecker
import com.monetra.app.utils.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject

data class BillsScreen(val upcoming: List<BillUi>, val overdue: List<BillUi>, val paid: List<BillUi>)

@HiltViewModel
class BillsViewModel @Inject constructor(
    private val repo: FinanceRepository,
    private val reminders: ReminderChecker
) : BaseViewModel() {
    val state: StateFlow<BillsScreen?> = repo.observeBills().map { bills ->
        val today = DateUtils.startOfDay(System.currentTimeMillis())
        val ui = bills.map {
            val left = DateUtils.daysBetween(today, DateUtils.startOfDay(it.dueMillis))
            val status = when { it.paid -> BillStatus.PAID; left < 0 -> BillStatus.OVERDUE; else -> BillStatus.PENDING }
            BillUi(it, status, left)
        }
        BillsScreen(
            ui.filter { it.status == BillStatus.PENDING }.sortedBy { it.bill.dueMillis },
            ui.filter { it.status == BillStatus.OVERDUE }.sortedBy { it.bill.dueMillis },
            ui.filter { it.status == BillStatus.PAID }.sortedByDescending { it.bill.paidMillis ?: 0L }
        )
    }.catch { say(it.userMessage()); emit(BillsScreen(emptyList(), emptyList(), emptyList())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Saving re-runs the reminder check, so a changed due date is picked up immediately. */
    fun save(b: BillEntity) = launchSafe { repo.saveBill(b); runCatching { reminders.run() } }
    fun delete(b: BillEntity) = launchSafe { repo.deleteBill(b.id) }

    /** [onResult] receives false when the bill had already been paid (double tap / stale list). */
    fun pay(b: BillEntity, onResult: (Boolean) -> Unit) = launchSafe(onError = { onResult(false) }) {
        onResult(repo.payBill(b.id))
    }
}
