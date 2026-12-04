package com.monetra.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monetra.app.adapter.TransactionListItem
import com.monetra.app.data.entity.TransactionEntity
import com.monetra.app.data.repository.FinanceRepository
import com.monetra.app.data.remote.userMessage
import com.monetra.app.domain.model.*
import com.monetra.app.domain.usecase.BudgetAlertChecker
import com.monetra.app.domain.usecase.ReminderChecker
import com.monetra.app.utils.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TransactionsScreen(val items: List<TransactionListItem>, val count: Int)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val repo: FinanceRepository,
    private val reminders: ReminderChecker,
    private val alerts: BudgetAlertChecker
) : BaseViewModel() {

    private val query = MutableStateFlow("")
    private val type = MutableStateFlow<TransactionType?>(null)
    private val _range = MutableStateFlow<Pair<Long, Long>?>(null)
    private val _sort = MutableStateFlow(SortMode.NEWEST)
    private val retryTick = MutableStateFlow(0)
    private var lastDeleted: TransactionEntity? = null

    val range: StateFlow<Pair<Long, Long>?> = _range
    val sort: StateFlow<SortMode> = _sort

    val state: StateFlow<UiState<TransactionsScreen>> = retryTick.flatMapLatest {
        combine(repo.observeTransactions(), query, type, _range, _sort) { all, q, t, r, s -> build(all, q, t, r, s) }
            .map<TransactionsScreen, UiState<TransactionsScreen>> { UiState.Success(it) }
            .catch { emit(UiState.Error(it.userMessage())) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    private fun build(
        all: List<com.monetra.app.data.entity.TransactionView>, q: String, t: TransactionType?,
        r: Pair<Long, Long>?, s: SortMode
    ): TransactionsScreen {
        val needle = q.trim().lowercase()
        var list = all.filter { t == null || it.type == t.name }
            .filter { r == null || it.dateMillis in r.first..r.second }
            .filter { matches(it, needle) }
        list = when (s) {
            SortMode.NEWEST -> list.sortedByDescending { it.dateMillis }
            SortMode.OLDEST -> list.sortedBy { it.dateMillis }
            SortMode.AMOUNT_DESC -> list.sortedByDescending { it.amount }
            SortMode.AMOUNT_ASC -> list.sortedBy { it.amount }
        }
        val items: List<TransactionListItem> =
            if (s == SortMode.NEWEST || s == SortMode.OLDEST) {
                // Group by calendar day; header shows the day's net movement.
                list.groupBy { DateUtils.startOfDay(it.dateMillis) }.flatMap { (_, rows) ->
                    val net = rows.sumOf { if (it.isOutgoing) -it.amount else it.amount }
                    listOf<TransactionListItem>(TransactionListItem.Header(DateUtils.groupLabel(rows.first().dateMillis), net)) +
                        rows.map { TransactionListItem.Row(it) }
                }
            } else list.map { TransactionListItem.Row(it) }
        return TransactionsScreen(items, list.size)
    }

    private fun matches(t: com.monetra.app.data.entity.TransactionView, needle: String): Boolean {
        if (needle.isEmpty()) return true
        val text = listOfNotNull(t.name, t.categoryName, t.note, t.paymentMethod)
        if (text.any { it.lowercase().contains(needle) }) return true
        // numeric search tolerant to separators: "250.000" / "rp 250000"
        val digits = needle.removePrefix("rp").filter { it.isDigit() }
        return digits.isNotEmpty() && t.amount.toLong().toString().contains(digits)
    }

    fun setQuery(q: String) { query.value = q }
    fun setType(t: TransactionType?) { type.value = t }
    fun setRange(r: Pair<Long, Long>?) { _range.value = r }
    fun setSort(s: SortMode) { _sort.value = s }
    fun retry() { retryTick.value++ }

    fun delete(id: String, onDeleted: () -> Unit) = launchSafe {
        val e = repo.getTransaction(id) ?: return@launchSafe
        repo.deleteTransaction(e.id)
        lastDeleted = e
        onDeleted()
    }

    fun undoDelete() = launchSafe { lastDeleted?.let { repo.restoreTransaction(it) }; lastDeleted = null }

    suspend fun refresh() { runCatching { reminders.run(); alerts.check() }; kotlinx.coroutines.delay(400) }
}
