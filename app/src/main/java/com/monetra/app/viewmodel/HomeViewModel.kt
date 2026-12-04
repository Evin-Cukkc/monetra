package com.monetra.app.viewmodel

import androidx.lifecycle.viewModelScope
import com.monetra.app.data.entity.TransactionView
import com.monetra.app.data.remote.userMessage
import com.monetra.app.data.repository.FinanceRepository
import com.monetra.app.data.repository.UserRepository
import com.monetra.app.domain.model.*
import com.monetra.app.domain.usecase.*
import com.monetra.app.utils.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject

data class HomeState(
    val loading: Boolean = true, val name: String = "", val photoUrl: String = "", val greeting: String = "",
    val balance: Double = 0.0, val income: Double = 0.0, val expense: Double = 0.0,
    val incomeDelta: Double? = null, val monthly: List<Bucket> = emptyList(),
    val budget: BudgetUi? = null, val recent: List<TransactionView> = emptyList(),
    val unread: Int = 0, val pendingBills: Int = 0, val monthLabel: String = "",
    val error: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repo: FinanceRepository,
    users: UserRepository,
    private val summary: ComputeSummaryUseCase,
    private val analytics: BuildAnalyticsUseCase,
    private val buildBudget: BuildBudgetUseCase,
    private val reminders: ReminderChecker,
    private val alerts: BudgetAlertChecker
) : BaseViewModel() {

    val state: StateFlow<HomeState> = combine(
        combine(repo.observeTransactions(), repo.observeBudgets(), repo.observeCategories()) { a, b, c -> Triple(a, b, c) },
        combine(users.observeProfile(), repo.observeUnreadCount(), repo.observeBills()) { a, b, c -> Triple(a, b, c) }
    ) { (txs, budgets, cats), (profile, unread, bills) ->
        val now = System.currentTimeMillis()
        val s = summary(txs, now)
        val key = DateUtils.monthKey(now)
        val current = buildBudget(budgets, txs, cats).filter { it.month == key }
        HomeState(
            loading = false, name = profile?.name ?: "", photoUrl = profile?.photoUrl ?: "", greeting = DateUtils.greeting(now),
            balance = s.balance, income = s.monthIncome, expense = s.monthExpense,
            incomeDelta = pct(s.monthIncome, s.prevMonthIncome),
            monthly = analytics.monthly(txs, now, 6), budget = buildBudget.overall(current),
            recent = txs.take(5), unread = unread, pendingBills = bills.count { !it.paid },
            monthLabel = DateUtils.monthLabel(key)
        )
    }.catch { emit(HomeState(loading = false, error = it.userMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    /** Pull-to-refresh: re-evaluates reminders and budget thresholds against the server data. */
    suspend fun refresh() {
        runCatching { reminders.run(); alerts.check() }
        kotlinx.coroutines.delay(400)
    }
}
