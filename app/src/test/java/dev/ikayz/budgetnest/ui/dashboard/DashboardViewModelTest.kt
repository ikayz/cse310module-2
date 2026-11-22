package dev.ikayz.budgetnest.ui.dashboard

import dev.ikayz.budgetnest.data.local.TransactionEntity
import dev.ikayz.budgetnest.data.model.TransactionType
import dev.ikayz.budgetnest.data.repository.TransactionRepository
import dev.ikayz.budgetnest.testutil.FakeTransactionDao
import dev.ikayz.budgetnest.testutil.MainDispatcherRule
import dev.ikayz.budgetnest.util.CurrencyConfig
import dev.ikayz.budgetnest.util.CurrencyFormatter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: TransactionRepository
    private lateinit var viewModel: DashboardViewModel

    @Before
    fun setUp() {
        repository = TransactionRepository(FakeTransactionDao())
        viewModel = DashboardViewModel(
            repository = repository,
            currencyFormatter = CurrencyFormatter(CurrencyConfig.ZMW)
        )
    }

    @Test
    fun uiState_whenEmpty_formatsZeroTotalsAndEmptyRecentList() = runTest {
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertEquals("ZMW 0.00", state.availableBalanceFormatted)
        assertEquals("ZMW 0.00", state.totalIncomeFormatted)
        assertEquals("ZMW 0.00", state.totalExpenseFormatted)
        assertFalse(state.isNegativeBalance)
        assertTrue(state.recentTransactions.isEmpty())
        assertFalse(state.isLoading)

        job.cancel()
    }

    @Test
    fun uiState_updatesReactivelyWhenTransactionsAreAdded() = runTest {
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        repository.addTransaction(
            TransactionEntity(
                title = "Salary",
                amountMinorUnits = 500_000L, // ZMW 5,000.00
                type = TransactionType.INCOME,
                categoryId = "income_salary",
                timestampMillis = 1_000L
            )
        )
        repository.addTransaction(
            TransactionEntity(
                title = "Groceries",
                amountMinorUnits = 125_050L, // ZMW 1,250.50
                type = TransactionType.EXPENSE,
                categoryId = "expense_food",
                timestampMillis = 2_000L
            )
        )

        val state = viewModel.uiState.value
        assertEquals("ZMW 3,749.50", state.availableBalanceFormatted)
        assertEquals("ZMW 5,000.00", state.totalIncomeFormatted)
        assertEquals("ZMW 1,250.50", state.totalExpenseFormatted)
        assertFalse(state.isNegativeBalance)
        assertEquals(2, state.recentTransactions.size)
        assertEquals("Groceries", state.recentTransactions.first().title)

        job.cancel()
    }

    @Test
    fun uiState_marksNegativeBalanceAndCapsRecentTransactionsAtFive() = runTest {
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        repeat(7) { index ->
            repository.addTransaction(
                TransactionEntity(
                    title = "Expense $index",
                    amountMinorUnits = 10_000L,
                    type = TransactionType.EXPENSE,
                    categoryId = "expense_other",
                    timestampMillis = (index + 1) * 1_000L
                )
            )
        }

        val state = viewModel.uiState.value
        assertTrue(state.isNegativeBalance)
        assertEquals("-ZMW 700.00", state.availableBalanceFormatted)
        assertEquals(DashboardViewModel.RECENT_LIMIT, state.recentTransactions.size)
        assertEquals("Expense 6", state.recentTransactions.first().title)

        job.cancel()
    }
}
