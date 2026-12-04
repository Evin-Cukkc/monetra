package com.monetra.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.monetra.app.data.entity.BudgetEntity
import com.monetra.app.data.entity.CategoryEntity
import com.monetra.app.data.entity.TransactionView
import com.monetra.app.data.remote.userMessage
import com.monetra.app.data.repository.FinanceRepository
import com.monetra.app.domain.model.BudgetUi
import com.monetra.app.domain.model.isOutgoing
import com.monetra.app.domain.usecase.BudgetAlertChecker
import com.monetra.app.domain.usecase.BuildBudgetUseCase
import com.monetra.app.navigation.Args
import com.monetra.app.utils.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject

data class BudgetScreen(val current: List<BudgetUi>, val history: List<BudgetUi>, val overall: BudgetUi?, val monthLabel: String)

@HiltViewModel
class BudgetViewModel @Inject constructor(
    private val repo: FinanceRepository,
    private val build: BuildBudgetUseCase,
    private val alerts: BudgetAlertChecker
) : BaseViewModel() {
    val categories: StateFlow<List<CategoryEntity>> =
        repo.observeCategories().catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val state: StateFlow<BudgetScreen?> = combine(repo.observeBudgets(), repo.observeTransactions(), repo.observeCategories()) { b, t, c ->
        val key = DateUtils.monthKey(System.currentTimeMillis())
        val ui = build(b, t, c)
        val current = ui.filter { it.month == key }
        BudgetScreen(current, ui.filter { it.month < key }.sortedByDescending { it.month }, build.overall(current), DateUtils.monthLabel(key))
    }.catch { say(it.userMessage()); emit(BudgetScreen(emptyList(), emptyList(), null, DateUtils.monthLabel(DateUtils.monthKey(System.currentTimeMillis())))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** [categoryId] == null saves the overall monthly budget. The document id is derived from month + category. */
    fun save(categoryId: String?, limit: Double, month: Int = DateUtils.monthKey(System.currentTimeMillis())) = launchSafe {
        repo.saveBudget(BudgetEntity(categoryId = categoryId, limitAmount = limit, month = month))
        runCatching { alerts.check() }
    }

    fun delete(id: String) = launchSafe { repo.deleteBudget(id) }
}

data class BudgetDetail(val budget: BudgetUi, val transactions: List<TransactionView>)

@HiltViewModel
class BudgetDetailViewModel @Inject constructor(
    savedState: SavedStateHandle, private val repo: FinanceRepository, build: BuildBudgetUseCase
) : BaseViewModel() {
    private val id: String = savedState.get<String>(Args.ID) ?: ""
    val categories: StateFlow<List<CategoryEntity>> =
        repo.observeCategories().catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val detail: StateFlow<BudgetDetail?> = combine(repo.observeBudget(id), repo.observeTransactions(), repo.observeCategories()) { b, t, c ->
        if (b == null) null else {
            val ui = build(listOf(b), t, c).first()
            BudgetDetail(ui, t.filter {
                it.isOutgoing && it.dateMillis <= DateUtils.endOfDay(System.currentTimeMillis()) && DateUtils.monthKey(it.dateMillis) == b.month &&
                    (b.categoryId == null || it.categoryId == b.categoryId)
            })
        }
    }.catch { say(it.userMessage()); emit(null) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun update(limit: Double) = launchSafe {
        detail.value?.budget?.let { repo.saveBudget(BudgetEntity(categoryId = it.categoryId, limitAmount = limit, month = it.month)) }
    }

    fun delete(onDone: () -> Unit) = launchSafe { repo.deleteBudget(id); onDone() }
}
