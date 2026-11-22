package dev.ikayz.budgetnest.ui.transactions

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
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: TransactionRepository
    private lateinit var viewModel: TransactionsViewModel

    @Before
    fun setUp() {
        repository = TransactionRepository(FakeTransactionDao())
        viewModel = TransactionsViewModel(
            repository = repository,
            currencyFormatter = CurrencyFormatter(CurrencyConfig.ZMW)
        )
    }

    @Test
    fun filteringAndSearch_updatesDisplayedTransactions() = runTest {
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        repository.addTransaction(
            TransactionEntity(
                title = "Monthly Salary",
                amountMinorUnits = 800_000L,
                type = TransactionType.INCOME,
                categoryId = "income_salary",
                timestampMillis = 1_000L
            )
        )
        repository.addTransaction(
            TransactionEntity(
                title = "Shoprite Food",
                amountMinorUnits = 50_000L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_food",
                timestampMillis = 2_000L
            )
        )
        repository.addTransaction(
            TransactionEntity(
                title = "Bus Fare",
                amountMinorUnits = 4_500L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_transport",
                timestampMillis = 3_000L
            )
        )

        assertEquals(3, viewModel.uiState.value.transactions.size)

        viewModel.onFilterSelected(TransactionFilter.INCOME)
        assertEquals(1, viewModel.uiState.value.transactions.size)
        assertEquals("Monthly Salary", viewModel.uiState.value.transactions.first().title)

        viewModel.onFilterSelected(TransactionFilter.EXPENSE)
        assertEquals(2, viewModel.uiState.value.transactions.size)

        viewModel.onSearchQueryChange("shoprite")
        assertEquals(1, viewModel.uiState.value.transactions.size)
        assertEquals("Shoprite Food", viewModel.uiState.value.transactions.first().title)

        job.cancel()
    }

    @Test
    fun deleteAndUndo_removesAndRestoresTransaction() = runTest {
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val id = repository.addTransaction(
            TransactionEntity(
                title = "ZESCO Units",
                amountMinorUnits = 30_000L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_utilities",
                timestampMillis = 1_000L
            )
        )

        assertEquals(1, viewModel.uiState.value.transactions.size)

        viewModel.deleteTransaction(id)
        assertEquals(0, viewModel.uiState.value.transactions.size)

        viewModel.undoLastDelete()
        assertEquals(1, viewModel.uiState.value.transactions.size)
        assertEquals("ZESCO Units", viewModel.uiState.value.transactions.first().title)

        job.cancel()
    }
}
