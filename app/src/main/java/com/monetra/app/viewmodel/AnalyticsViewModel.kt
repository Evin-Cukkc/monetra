package com.monetra.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monetra.app.data.repository.FinanceRepository
import com.monetra.app.domain.model.AnalyticsResult
import com.monetra.app.domain.usecase.BuildAnalyticsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject

@HiltViewModel
class AnalyticsViewModel @Inject constructor(repo: FinanceRepository, build: BuildAnalyticsUseCase) : ViewModel() {
    private val days = MutableStateFlow(30)
    val result: StateFlow<AnalyticsResult?> = combine(repo.observeTransactions(), days) { txs, d ->
        build(txs, d, System.currentTimeMillis())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setDays(d: Int) { days.value = d }
}
