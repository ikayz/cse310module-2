package dev.ikayz.budgetnest.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ikayz.budgetnest.data.local.TransactionEntity
import dev.ikayz.budgetnest.data.model.TransactionType
import dev.ikayz.budgetnest.data.repository.TransactionRepository
import dev.ikayz.budgetnest.ui.model.TransactionItemUi
import dev.ikayz.budgetnest.ui.model.toUiModel
import dev.ikayz.budgetnest.util.CurrencyFormatter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TransactionFilter(val label: String) {
    ALL("All"),
    INCOME("Income"),
    EXPENSE("Expenses");

    /**
     * Maps this UI filter option to a Room [TransactionType], or `null` when showing all types.
     */
    fun toTransactionType(): TransactionType? = when (this) {
        ALL -> null
        INCOME -> TransactionType.INCOME
        EXPENSE -> TransactionType.EXPENSE
    }
}

data class TransactionsUiState(
    val searchQuery: String = "",
    val selectedFilter: TransactionFilter = TransactionFilter.ALL,
    val transactions: List<TransactionItemUi> = emptyList(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionsViewModel(
    private val repository: TransactionRepository,
    private val currencyFormatter: CurrencyFormatter
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(TransactionFilter.ALL)

    private var lastDeletedTransaction: TransactionEntity? = null

    val uiState: StateFlow<TransactionsUiState> = combine(
        selectedFilter,
        searchQuery
    ) { filter, query ->
        filter to query
    }.flatMapLatest { (filter, query) ->
        repository.observeFilteredTransactions(
            type = filter.toTransactionType(),
            searchQuery = query
        ).map { entities ->
            TransactionsUiState(
                searchQuery = query,
                selectedFilter = filter,
                transactions = entities.map { it.toUiModel(currencyFormatter) },
                isLoading = false
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionsUiState()
    )

    /**
     * Updates the active search text, triggering a fresh filtered Room query.
     */
    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    /**
     * Switches the active transaction type filter (`All`, `Income`, or `Expenses`).
     */
    fun onFilterSelected(filter: TransactionFilter) {
        selectedFilter.value = filter
    }

    /**
     * Deletes the transaction matching [id] while caching a copy in memory to support Undo.
     */
    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            val existing = repository.getTransactionById(id) ?: return@launch
            lastDeletedTransaction = existing
            repository.deleteTransactionById(id)
        }
    }

    /**
     * Restores the most recently deleted transaction if one is cached, then clears the undo cache.
     */
    fun undoLastDelete() {
        val deleted = lastDeletedTransaction ?: return
        lastDeletedTransaction = null
        viewModelScope.launch {
            repository.addTransaction(deleted)
        }
    }
}
