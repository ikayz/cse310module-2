package dev.ikayz.budgetnest.data.repository

import dev.ikayz.budgetnest.data.local.TransactionDao
import dev.ikayz.budgetnest.data.local.TransactionEntity
import dev.ikayz.budgetnest.data.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class TransactionRepositoryTest {

    private lateinit var fakeDao: FakeTransactionDao
    private lateinit var repository: TransactionRepository

    @Before
    fun setUp() {
        fakeDao = FakeTransactionDao()
        repository = TransactionRepository(fakeDao)
    }

    @Test
    fun financialSummary_emptyDatabase_emitsAllZeros() = runTest {
        val summary = repository.financialSummary.first()

        assertEquals(0L, summary.totalIncomeMinorUnits)
        assertEquals(0L, summary.totalExpenseMinorUnits)
        assertEquals(0L, summary.availableBalanceMinorUnits)
    }

    @Test
    fun financialSummary_calculatesIncomeExpenseAndAvailableBalance() = runTest {
        repository.addTransaction(
            TransactionEntity(
                title = "Monthly Salary",
                amountMinorUnits = 850_000L, // ZMW 8,500.00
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
        repository.addTransaction(
            TransactionEntity(
                title = "Electricity",
                amountMinorUnits = 30_000L, // ZMW 300.00
                type = TransactionType.EXPENSE,
                categoryId = "expense_utilities",
                timestampMillis = 3_000L
            )
        )

        val summary = repository.financialSummary.first()
        assertEquals(850_000L, summary.totalIncomeMinorUnits)
        assertEquals(155_050L, summary.totalExpenseMinorUnits)
        assertEquals(694_950L, summary.availableBalanceMinorUnits)
    }

    @Test
    fun financialSummary_whenExpensesExceedIncome_balanceIsNegative() = runTest {
        repository.addTransaction(
            TransactionEntity(
                title = "Freelance Gig",
                amountMinorUnits = 50_000L,
                type = TransactionType.INCOME,
                categoryId = "income_freelance",
                timestampMillis = 1_000L
            )
        )
        repository.addTransaction(
            TransactionEntity(
                title = "Rent",
                amountMinorUnits = 120_000L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_housing",
                timestampMillis = 2_000L
            )
        )

        val summary = repository.financialSummary.first()
        assertEquals(-70_000L, summary.availableBalanceMinorUnits)
    }

    @Test
    fun addAndUpdateTransaction_trimsTitleAndNote() = runTest {
        val id = repository.addTransaction(
            TransactionEntity(
                title = "  Fuel  ",
                amountMinorUnits = 40_000L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_transport",
                note = "  Lusaka CBD  ",
                timestampMillis = 1_000L
            )
        )

        val inserted = repository.getTransactionById(id)
        assertEquals("Fuel", inserted?.title)
        assertEquals("Lusaka CBD", inserted?.note)

        repository.updateTransaction(
            inserted!!.copy(title = "  Fuel Refill  ", amountMinorUnits = 45_000L)
        )

        val updated = repository.getTransactionById(id)
        assertEquals("Fuel Refill", updated?.title)
        assertEquals(45_000L, updated?.amountMinorUnits)
    }

    @Test
    fun deleteTransactionById_removesItemAndUpdatesSummary() = runTest {
        val id = repository.addTransaction(
            TransactionEntity(
                title = "Bonus",
                amountMinorUnits = 100_000L,
                type = TransactionType.INCOME,
                categoryId = "income_salary",
                timestampMillis = 1_000L
            )
        )

        repository.deleteTransactionById(id)

        assertNull(repository.getTransactionById(id))
        assertEquals(0L, repository.financialSummary.first().availableBalanceMinorUnits)
    }

    @Test(expected = IllegalArgumentException::class)
    fun addTransaction_withBlankTitle_throwsIllegalArgumentException() = runTest {
        repository.addTransaction(
            TransactionEntity(
                title = "   ",
                amountMinorUnits = 10_000L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_other",
                timestampMillis = 1_000L
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun addTransaction_withZeroAmount_throwsIllegalArgumentException() = runTest {
        repository.addTransaction(
            TransactionEntity(
                title = "Free sample",
                amountMinorUnits = 0L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_other",
                timestampMillis = 1_000L
            )
        )
    }

    @Test
    fun observeFilteredTransactions_filtersByTypeAndTrimmedQuery() = runTest {
        repository.addTransaction(
            TransactionEntity(
                title = "Market Vegetables",
                amountMinorUnits = 15_000L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_food",
                timestampMillis = 1_000L
            )
        )
        repository.addTransaction(
            TransactionEntity(
                title = "Market Stall Profit",
                amountMinorUnits = 90_000L,
                type = TransactionType.INCOME,
                categoryId = "income_business",
                timestampMillis = 2_000L
            )
        )

        val expenseMatches = repository.observeFilteredTransactions(
            type = TransactionType.EXPENSE,
            searchQuery = "  market  "
        ).first()

        assertEquals(1, expenseMatches.size)
        assertEquals("Market Vegetables", expenseMatches.first().title)
    }

    @Test
    fun escapeLikeQuery_escapesPercentUnderscoreAndBackslash() {
        assertEquals("100\\%", repository.escapeLikeQuery("100%"))
        assertEquals("item\\_1", repository.escapeLikeQuery("item_1"))
        assertEquals("a\\\\b\\%c\\_d", repository.escapeLikeQuery("a\\b%c_d"))
    }

    @Test
    fun observeFilteredTransactions_matchesUserVisibleCategoryNameAndNotInternalIdPrefix() = runTest {
        repository.addTransaction(
            TransactionEntity(
                title = "Shoprite",
                amountMinorUnits = 20_000L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_food",
                timestampMillis = 1_000L
            )
        )
        repository.addTransaction(
            TransactionEntity(
                title = "Payroll",
                amountMinorUnits = 500_000L,
                type = TransactionType.INCOME,
                categoryId = "income_salary",
                timestampMillis = 2_000L
            )
        )

        // Searching by display category name ("Food") finds Shoprite
        val foodMatches = repository.observeFilteredTransactions(searchQuery = "food").first()
        assertEquals(1, foodMatches.size)
        assertEquals("Shoprite", foodMatches.first().title)

        // Searching internal ID prefix ("expense" or "_") does NOT leak unrelated rows
        val prefixMatches = repository.observeFilteredTransactions(searchQuery = "expense").first()
        assertEquals(0, prefixMatches.size)

        val underscoreMatches = repository.observeFilteredTransactions(searchQuery = "_").first()
        assertEquals(0, underscoreMatches.size)
    }

    @Test
    fun observeFilteredTransactions_treatsWildcardsAsLiteralCharacters() = runTest {
        repository.addTransaction(
            TransactionEntity(
                title = "50% Discount Shoes",
                amountMinorUnits = 30_000L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_shopping",
                timestampMillis = 1_000L
            )
        )
        repository.addTransaction(
            TransactionEntity(
                title = "Regular Lunch",
                amountMinorUnits = 10_000L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_food",
                timestampMillis = 2_000L
            )
        )

        val percentMatches = repository.observeFilteredTransactions(searchQuery = "%").first()
        assertEquals(1, percentMatches.size)
        assertEquals("50% Discount Shoes", percentMatches.first().title)
    }
}

/**
 * Lightweight in-memory [TransactionDao] fake for fast JVM unit tests.
 */
private class FakeTransactionDao : TransactionDao {
    private val items = MutableStateFlow<List<TransactionEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<TransactionEntity>> =
        items.map { list -> list.sortedWith(compareByDescending<TransactionEntity> { it.timestampMillis }.thenByDescending { it.id }) }

    override fun observeRecent(limit: Int): Flow<List<TransactionEntity>> =
        observeAll().map { it.take(limit) }

    override fun observeFiltered(
        type: TransactionType?,
        escapedQuery: String,
        matchingCategoryIds: List<String>
    ): Flow<List<TransactionEntity>> =
        observeAll().map { list ->
            val literalQuery = unescapeLikeQuery(escapedQuery)
            list.filter { entity ->
                val matchesType = type == null || entity.type == type
                val matchesQuery = literalQuery.isEmpty() ||
                    entity.title.contains(literalQuery, ignoreCase = true) ||
                    entity.note.contains(literalQuery, ignoreCase = true) ||
                    entity.categoryId in matchingCategoryIds
                matchesType && matchesQuery
            }
        }

    private fun unescapeLikeQuery(escaped: String): String {
        val result = StringBuilder(escaped.length)
        var i = 0
        while (i < escaped.length) {
            if (escaped[i] == '\\' && i + 1 < escaped.length) {
                result.append(escaped[i + 1])
                i += 2
            } else {
                result.append(escaped[i])
                i += 1
            }
        }
        return result.toString()
    }

    override fun observeTotalByType(type: TransactionType): Flow<Long> =
        items.map { list -> list.filter { it.type == type }.sumOf { it.amountMinorUnits } }

    override fun observeById(id: Long): Flow<TransactionEntity?> =
        items.map { list -> list.find { it.id == id } }

    override suspend fun getById(id: Long): TransactionEntity? =
        items.value.find { it.id == id }

    override suspend fun insert(transaction: TransactionEntity): Long {
        val assignedId = if (transaction.id == 0L) nextId++ else transaction.id
        val saved = transaction.copy(id = assignedId)
        items.value = items.value + saved
        return assignedId
    }

    override suspend fun update(transaction: TransactionEntity) {
        items.value = items.value.map { if (it.id == transaction.id) transaction else it }
    }

    override suspend fun delete(transaction: TransactionEntity) {
        items.value = items.value.filterNot { it.id == transaction.id }
    }

    override suspend fun deleteById(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun getByCloudId(cloudId: String): TransactionEntity? =
        items.value.find { it.cloudId == cloudId }

    override suspend fun deleteByCloudId(cloudId: String) {
        items.value = items.value.filterNot { it.cloudId == cloudId }
    }

    override suspend fun getAllOnce(): List<TransactionEntity> = items.value

    override suspend fun clearAll() {
        items.value = emptyList()
    }
}
