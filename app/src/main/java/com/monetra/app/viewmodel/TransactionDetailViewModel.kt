package com.monetra.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.monetra.app.data.entity.TransactionView
import com.monetra.app.data.remote.userMessage
import com.monetra.app.data.repository.FinanceRepository
import com.monetra.app.navigation.Args
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class TransactionDetailViewModel @Inject constructor(savedState: SavedStateHandle, private val repo: FinanceRepository) : BaseViewModel() {
    val id: String = savedState.get<String>(Args.ID) ?: ""
    val tx: StateFlow<TransactionView?> = repo.observeTransaction(id)
        .catch { say(it.userMessage()); emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun delete(onDone: () -> Unit) = launchSafe {
        repo.deleteTransaction(id)
        onDone()
    }
}
