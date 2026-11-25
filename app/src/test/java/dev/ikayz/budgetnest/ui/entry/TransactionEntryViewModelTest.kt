package dev.ikayz.budgetnest.ui.entry

import dev.ikayz.budgetnest.data.local.TransactionEntity
import dev.ikayz.budgetnest.data.model.PredefinedCategories
import dev.ikayz.budgetnest.data.model.TransactionType
import dev.ikayz.budgetnest.data.repository.TransactionRepository
import dev.ikayz.budgetnest.testutil.FakeTransactionDao
import dev.ikayz.budgetnest.testutil.MainDispatcherRule
import dev.ikayz.budgetnest.util.CurrencyConfig
import dev.ikayz.budgetnest.util.CurrencyFormatter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class TransactionEntryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: TransactionRepository
    private val currencyFormatter = CurrencyFormatter(CurrencyConfig.ZMW)

    @Before
    fun setUp() {
        repository = TransactionRepository(FakeTransactionDao())
    }

    @Test
    fun saveTransaction_withInvalidInputs_setsValidationErrorsAndDoesNotSave() = runTest {
        val viewModel = TransactionEntryViewModel(
            repository = repository,
            currencyFormatter = currencyFormatter
        )

        viewModel.onTitleChange("   ")
        viewModel.onAmountChange("0")
        viewModel.saveTransaction()

        val state = viewModel.uiState.value
        assertNotNull(state.titleError)
        assertNotNull(state.amountError)
        assertFalse(state.isSaved)
        assertTrue(repository.allTransactions.first().isEmpty())
    }

    @Test
    fun onTypeChange_updatesAvailableCategoriesAndSelectedCategory() {
        val viewModel = TransactionEntryViewModel(
            repository = repository,
            currencyFormatter = currencyFormatter
        )

        assertEquals(TransactionType.EXPENSE, viewModel.uiState.value.type)
        assertEquals(
            PredefinedCategories.expenseCategories,
            viewModel.uiState.value.availableCategories
        )

        viewModel.onTypeChange(TransactionType.INCOME)

        val state = viewModel.uiState.value
        assertEquals(TransactionType.INCOME, state.type)
        assertEquals(PredefinedCategories.incomeCategories, state.availableCategories)
        assertEquals("income_salary", state.selectedCategoryId)
    }

    @Test
    fun saveTransaction_inAddMode_persistsNewTransactionAndMarksSaved() = runTest {
        val viewModel = TransactionEntryViewModel(
            repository = repository,
            currencyFormatter = currencyFormatter,
            initialTimestampMillis = 1_700_000_000_000L
        )

        viewModel.onTypeChange(TransactionType.INCOME)
        viewModel.onTitleChange("Consulting Project")
        viewModel.onAmountChange("1,450.75")
        viewModel.onCategorySelected("income_freelance")
        viewModel.onNoteChange("Phase 1 milestone")

        viewModel.saveTransaction()

        assertTrue(viewModel.uiState.value.isSaved)
        assertNull(viewModel.uiState.value.titleError)
        assertNull(viewModel.uiState.value.amountError)

        val saved = repository.allTransactions.first().single()
        assertEquals("Consulting Project", saved.title)
        assertEquals(145_075L, saved.amountMinorUnits)
        assertEquals(TransactionType.INCOME, saved.type)
        assertEquals("income_freelance", saved.categoryId)
        assertEquals("Phase 1 milestone", saved.note)
    }

    @Test
    fun editMode_loadsExistingTransactionAndUpdatesOnSave() = runTest {
        val existingId = repository.addTransaction(
            TransactionEntity(
                title = "Clinic",
                amountMinorUnits = 25_000L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_healthcare",
                note = "Checkup",
                timestampMillis = 1_700_000_000_000L
            )
        )

        val viewModel = TransactionEntryViewModel(
            repository = repository,
            currencyFormatter = currencyFormatter,
            transactionId = existingId
        )

        val loaded = viewModel.uiState.value
        assertTrue(loaded.isEditMode)
        assertEquals("Clinic", loaded.title)
        assertEquals("250.00", loaded.amountInput)
        assertEquals("expense_healthcare", loaded.selectedCategoryId)

        viewModel.onTitleChange("Pharmacy")
        viewModel.onAmountChange("180.50")
        viewModel.saveTransaction()

        assertTrue(viewModel.uiState.value.isSaved)

        val updated = repository.getTransactionById(existingId)!!
        assertEquals("Pharmacy", updated.title)
        assertEquals(18_050L, updated.amountMinorUnits)
    }

    @Test
    fun onDateSelected_normalizesToUtcMidnightAndFormatsConsistently() {
        val viewModel = TransactionEntryViewModel(
            repository = repository,
            currencyFormatter = currencyFormatter
        )

        val midDayUtc = java.time.Instant.parse("2026-11-22T18:15:00Z").toEpochMilli()
        val expectedUtcMidnight = java.time.Instant.parse("2026-11-22T00:00:00Z").toEpochMilli()

        viewModel.onDateSelected(midDayUtc)

        assertEquals(expectedUtcMidnight, viewModel.uiState.value.timestampMillis)
        assertEquals("Sun, 22 Nov 2026", viewModel.uiState.value.formattedDate)
    }

    @Test
    fun onSaveNavigationHandled_resetsIsSavedSignal() = runTest {
        val viewModel = TransactionEntryViewModel(
            repository = repository,
            currencyFormatter = currencyFormatter
        )

        viewModel.onTitleChange("Bus Ticket")
        viewModel.onAmountChange("25.00")
        viewModel.saveTransaction()

        assertTrue(viewModel.uiState.value.isSaved)

        viewModel.onSaveNavigationHandled()

        assertFalse(viewModel.uiState.value.isSaved)
    }
}
