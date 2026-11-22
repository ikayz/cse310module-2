package dev.ikayz.budgetnest.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ikayz.budgetnest.data.repository.TransactionRepository
import dev.ikayz.budgetnest.ui.model.TransactionItemUi
import dev.ikayz.budgetnest.ui.model.toUiModel
import dev.ikayz.budgetnest.util.CurrencyFormatter
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DashboardUiState(
    val availableBalanceFormatted: String = "ZMW 0.00",
    val totalIncomeFormatted: String = "ZMW 0.00",
    val totalExpenseFormatted: String = "ZMW 0.00",
    val isNegativeBalance: Boolean = false,
    val recentTransactions: List<TransactionItemUi> = emptyList(),
    val isLoading: Boolean = true
)

class DashboardViewModel(
    repository: TransactionRepository,
    private val currencyFormatter: CurrencyFormatter
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.financialSummary,
        repository.observeRecentTransactions(limit = RECENT_LIMIT)
    ) { summary, recentEntities ->
        DashboardUiState(
            availableBalanceFormatted = currencyFormatter.format(summary.availableBalanceMinorUnits),
            totalIncomeFormatted = currencyFormatter.format(summary.totalIncomeMinorUnits),
            totalExpenseFormatted = currencyFormatter.format(summary.totalExpenseMinorUnits),
            isNegativeBalance = summary.availableBalanceMinorUnits < 0L,
            recentTransactions = recentEntities.map { it.toUiModel(currencyFormatter) },
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(
            availableBalanceFormatted = currencyFormatter.format(0L),
            totalIncomeFormatted = currencyFormatter.format(0L),
            totalExpenseFormatted = currencyFormatter.format(0L),
            isLoading = true
        )
    )

    companion object {
        const val RECENT_LIMIT = 5
    }
}
