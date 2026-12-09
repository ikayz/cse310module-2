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
    val timestampMillis: Long = DateFormatter.todayUtcMidnightMillis(),
    val formattedDate: String = DateFormatter.formatLongDate(timestampMillis),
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
    initialTimestampMillis: Long = DateFormatter.todayUtcMidnightMillis()
) : ViewModel() {

    private val normalizedInitialTimestamp = DateFormatter.toUtcMidnightMillis(initialTimestampMillis)

    private val _uiState = MutableStateFlow(
        TransactionEntryUiState(
            isEditMode = transactionId != null,
            timestampMillis = normalizedInitialTimestamp,
            formattedDate = DateFormatter.formatLongDate(normalizedInitialTimestamp),
            isLoading = transactionId != null
        )
    )
    val uiState: StateFlow<TransactionEntryUiState> = _uiState.asStateFlow()

    private var existingCloudId: String? = null

    init {
        if (transactionId != null) {
            loadExistingTransaction(transactionId)
        }
    }

    /**
     * Loads an existing transaction by [id] from Room and populates the form state for editing.
     */
    private fun loadExistingTransaction(id: Long) {
        viewModelScope.launch {
            val entity = repository.getTransactionById(id)
            if (entity != null) {
                existingCloudId = entity.cloudId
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

    /**
     * Updates the transaction title input and clears any previous title validation error.
     */
    fun onTitleChange(newTitle: String) {
        _uiState.update { it.copy(title = newTitle, titleError = null) }
    }

    /**
     * Updates the raw amount input string and clears any previous amount validation error.
     */
    fun onAmountChange(newAmount: String) {
        _uiState.update { it.copy(amountInput = newAmount, amountError = null) }
    }

    /**
     * Switches between [TransactionType.INCOME] and [TransactionType.EXPENSE], updating the
     * selectable categories and resetting the chosen category to the new type's first option.
     */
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

    /**
     * Selects the category identified by [categoryId].
     */
    fun onCategorySelected(categoryId: String) {
        _uiState.update { it.copy(selectedCategoryId = categoryId) }
    }

    /**
     * Normalizes the picked [timestampMillis] to UTC midnight and refreshes the formatted date label.
     */
    fun onDateSelected(timestampMillis: Long) {
        val normalizedMillis = DateFormatter.toUtcMidnightMillis(timestampMillis)
        _uiState.update {
            it.copy(
                timestampMillis = normalizedMillis,
                formattedDate = DateFormatter.formatLongDate(normalizedMillis)
            )
        }
    }

    /**
     * Resets the one-shot `isSaved` flag after the UI has triggered back navigation.
     */
    fun onSaveNavigationHandled() {
        _uiState.update { it.copy(isSaved = false) }
    }

    /**
     * Updates the optional transaction note text.
     */
    fun onNoteChange(newNote: String) {
        _uiState.update { it.copy(note = newNote) }
    }

    /**
     * Validates title and amount inputs, then inserts a new transaction or updates the existing
     * transaction in Room and signals save completion via `isSaved = true`.
     */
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
                timestampMillis = current.timestampMillis,
                cloudId = existingCloudId ?: java.util.UUID.randomUUID().toString()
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
