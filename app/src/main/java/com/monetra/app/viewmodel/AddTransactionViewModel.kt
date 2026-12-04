package com.monetra.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.monetra.app.data.entity.CategoryEntity
import com.monetra.app.data.entity.TransactionEntity
import com.monetra.app.data.remote.userMessage
import com.monetra.app.data.repository.FinanceRepository
import com.monetra.app.domain.model.TransactionInput
import com.monetra.app.domain.model.TransactionType
import com.monetra.app.domain.model.ValidationResult
import com.monetra.app.domain.usecase.BudgetAlertChecker
import com.monetra.app.domain.usecase.ValidateTransactionUseCase
import com.monetra.app.navigation.Args
import com.monetra.app.utils.parseAmount
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repo: FinanceRepository,
    private val validate: ValidateTransactionUseCase,
    private val alerts: BudgetAlertChecker
) : BaseViewModel() {
    /** Firestore document id of the transaction being edited; empty = creating a new one. */
    val editId: String = savedState.get<String>(Args.ID) ?: ""
    val presetType: TransactionType? = savedState.get<String>(Args.TYPE)?.let { TransactionType.from(it) }

    val categories: StateFlow<List<CategoryEntity>> =
        repo.observeCategories().catch { say(it.userMessage()); emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    suspend fun load(): TransactionEntity? = if (editId.isEmpty()) null else repo.getTransaction(editId)

    fun submit(input: TransactionInput, onDone: (ValidationResult) -> Unit) {
        val v = validate(input)
        if (!v.ok) { onDone(v); return }
        viewModelScope.launch {
            val result = try {
                repo.saveTransaction(
                    TransactionEntity(
                        id = editId, name = input.name.trim(), amount = parseAmount(input.amountText),
                        categoryId = input.category?.id, type = input.type.name, dateMillis = input.dateMillis,
                        note = input.note.trim(), paymentMethod = input.payment
                    )
                )
                if (input.type != TransactionType.INCOME) runCatching { alerts.check() }   // a failed alert check never fails the save
                v
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ValidationResult(mapOf("general" to e.userMessage()))
            }
            onDone(result)
        }
    }

    fun delete(onDone: () -> Unit) = launchSafe {
        repo.deleteTransaction(editId)
        onDone()
    }
}
