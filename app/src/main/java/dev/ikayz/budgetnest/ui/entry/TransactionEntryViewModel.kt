package dev.ikayz.budgetnest.ui.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ikayz.budgetnest.data.local.TransactionEntity
import dev.ikayz.budgetnest.data.model.Category
import dev.ikayz.budgetnest.data.model.PredefinedCategories
import dev.ikayz.budgetnest.data.model.TransactionType
import dev.ikayz.budgetnest.data.repository.TransactionRepository
import dev.ikayz.budgetnest.util.CurrencyFormatter
import dev.ikayz.budgetnest.util.DateFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TransactionEntryUiState(
    val isEditMode: Boolean = false,
    val title: String = "",
    val amountInput: String = "",
    val type: TransactionType = TransactionType.EXPENSE,
    val selectedCategoryId: String = PredefinedCategories.forType(TransactionType.EXPENSE).first().id,
    val availableCategories: List<Category> = PredefinedCategories.forType(TransactionType.EXPENSE),
    val timestampMillis: Long = System.currentTimeMillis(),
    val formattedDate: String = DateFormatter.formatLongDate(System.currentTimeMillis()),
    val note: String = "",
    val titleError: String? = null,
    val amountError: String? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false
)

class TransactionEntryViewModel(
    private val repository: TransactionRepository,
    private val currencyFormatter: CurrencyFormatter,
    private val transactionId: Long? = null,
    initialTimestampMillis: Long = System.currentTimeMillis()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TransactionEntryUiState(
            isEditMode = transactionId != null,
            timestampMillis = initialTimestampMillis,
            formattedDate = DateFormatter.formatLongDate(initialTimestampMillis),
            isLoading = transactionId != null
        )
    )
    val uiState: StateFlow<TransactionEntryUiState> = _uiState.asStateFlow()

    init {
        if (transactionId != null) {
            loadExistingTransaction(transactionId)
        }
    }

    private fun loadExistingTransaction(id: Long) {
        viewModelScope.launch {
            val entity = repository.getTransactionById(id)
            if (entity != null) {
                val categories = PredefinedCategories.forType(entity.type)
                val validCategoryId = categories.find { it.id == entity.categoryId }?.id
                    ?: PredefinedCategories.defaultFor(entity.type).id

                _uiState.update { current ->
                    current.copy(
                        isEditMode = true,
                        title = entity.title,
                        amountInput = currencyFormatter.formatForInput(entity.amountMinorUnits),
                        type = entity.type,
                        selectedCategoryId = validCategoryId,
                        availableCategories = categories,
                        timestampMillis = entity.timestampMillis,
                        formattedDate = DateFormatter.formatLongDate(entity.timestampMillis),
                        note = entity.note,
                        isLoading = false
                    )
                }
            } else {
                _uiState.update { it.copy(isEditMode = false, isLoading = false) }
            }
        }
    }

    fun onTitleChange(newTitle: String) {
        _uiState.update { it.copy(title = newTitle, titleError = null) }
    }

    fun onAmountChange(newAmount: String) {
        _uiState.update { it.copy(amountInput = newAmount, amountError = null) }
    }

    fun onTypeChange(newType: TransactionType) {
        _uiState.update { current ->
            if (current.type == newType) {
                current
            } else {
                val categories = PredefinedCategories.forType(newType)
                current.copy(
                    type = newType,
                    availableCategories = categories,
                    selectedCategoryId = categories.first().id
                )
            }
        }
    }

    fun onCategorySelected(categoryId: String) {
        _uiState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun onDateSelected(timestampMillis: Long) {
        _uiState.update {
            it.copy(
                timestampMillis = timestampMillis,
                formattedDate = DateFormatter.formatLongDate(timestampMillis)
            )
        }
    }

    fun onNoteChange(newNote: String) {
        _uiState.update { it.copy(note = newNote) }
    }

    fun saveTransaction() {
        val current = _uiState.value
        if (current.isSaving) return

        val trimmedTitle = current.title.trim()
        val parsedAmount = currencyFormatter.parseToMinorUnits(current.amountInput)

        val titleError = if (trimmedTitle.isEmpty()) "Enter a transaction title" else null
        val amountError = if (parsedAmount == null || parsedAmount <= 0L) {
            "Enter a valid amount greater than 0"
        } else {
            null
        }

        if (titleError != null || amountError != null) {
            _uiState.update {
                it.copy(titleError = titleError, amountError = amountError)
            }
            return
        }

        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            val entity = TransactionEntity(
                id = transactionId ?: 0L,
                title = trimmedTitle,
                amountMinorUnits = parsedAmount!!,
                type = current.type,
                categoryId = current.selectedCategoryId,
                note = current.note.trim(),
                timestampMillis = current.timestampMillis
            )

            if (transactionId != null && current.isEditMode) {
                repository.updateTransaction(entity)
            } else {
                repository.addTransaction(entity)
            }

            _uiState.update { it.copy(isSaving = false, isSaved = true) }
        }
    }
}
