package dev.ikayz.budgetnest.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.ikayz.budgetnest.data.model.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TransactionDaoTest {

    private lateinit var database: BudgetNestDatabase
    private lateinit var dao: TransactionDao

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            BudgetNestDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.transactionDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun insertAndObserveAll_returnsTransactionsOrderedNewestFirst() = runTest {
        dao.insert(
            TransactionEntity(
                title = "Older Expense",
                amountMinorUnits = 5_000L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_food",
                timestampMillis = 1_000L
            )
        )
        dao.insert(
            TransactionEntity(
                title = "Newer Income",
                amountMinorUnits = 50_000L,
                type = TransactionType.INCOME,
                categoryId = "income_salary",
                timestampMillis = 2_000L
            )
        )

        val all = dao.observeAll().first()
        assertEquals(2, all.size)
        assertEquals("Newer Income", all[0].title)
        assertEquals("Older Expense", all[1].title)
    }

    @Test
    fun observeTotalByType_returnsZeroWhenEmptyAndAccurateSumAfterInserts() = runTest {
        assertEquals(0L, dao.observeTotalByType(TransactionType.INCOME).first())
        assertEquals(0L, dao.observeTotalByType(TransactionType.EXPENSE).first())

        dao.insert(
            TransactionEntity(
                title = "Salary",
                amountMinorUnits = 600_000L,
                type = TransactionType.INCOME,
                categoryId = "income_salary",
                timestampMillis = 1_000L
            )
        )
        dao.insert(
            TransactionEntity(
                title = "Dividend",
                amountMinorUnits = 25_050L,
                type = TransactionType.INCOME,
                categoryId = "income_investment",
                timestampMillis = 2_000L
            )
        )
        dao.insert(
            TransactionEntity(
                title = "Bus Fare",
                amountMinorUnits = 4_500L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_transport",
                timestampMillis = 3_000L
            )
        )

        assertEquals(625_050L, dao.observeTotalByType(TransactionType.INCOME).first())
        assertEquals(4_500L, dao.observeTotalByType(TransactionType.EXPENSE).first())
    }

    @Test
    fun updateAndDelete_persistChangesInRoom() = runTest {
        val id = dao.insert(
            TransactionEntity(
                title = "Clinic Visit",
                amountMinorUnits = 20_000L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_healthcare",
                timestampMillis = 1_000L
            )
        )

        val inserted = dao.getById(id)!!
        dao.update(inserted.copy(title = "Pharmacy", amountMinorUnits = 15_000L))

        val updated = dao.getById(id)!!
        assertEquals("Pharmacy", updated.title)
        assertEquals(15_000L, updated.amountMinorUnits)

        dao.deleteById(id)
        assertNull(dao.getById(id))
    }

    @Test
    fun observeFiltered_filtersByTypeAndCaseInsensitiveQuery() = runTest {
        dao.insert(
            TransactionEntity(
                title = "Shoprite Groceries",
                amountMinorUnits = 35_000L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_food",
                note = "Weekly food",
                timestampMillis = 1_000L
            )
        )
        dao.insert(
            TransactionEntity(
                title = "Freelance Website",
                amountMinorUnits = 250_000L,
                type = TransactionType.INCOME,
                categoryId = "income_freelance",
                note = "Client deposit",
                timestampMillis = 2_000L
            )
        )

        val foodOnly = dao.observeFiltered(
            type = TransactionType.EXPENSE,
            escapedQuery = "shoprite",
            matchingCategoryIds = emptyList()
        ).first()
        assertEquals(1, foodOnly.size)
        assertEquals("Shoprite Groceries", foodOnly.first().title)

        val noteMatch = dao.observeFiltered(
            type = null,
            escapedQuery = "deposit",
            matchingCategoryIds = emptyList()
        ).first()
        assertEquals(1, noteMatch.size)
        assertEquals("Freelance Website", noteMatch.first().title)

        val categoryMatch = dao.observeFiltered(
            type = null,
            escapedQuery = "food",
            matchingCategoryIds = listOf("expense_food")
        ).first()
        assertEquals(1, categoryMatch.size)
        assertEquals("Shoprite Groceries", categoryMatch.first().title)

        val recent = dao.observeRecent(1).first()
        assertEquals(1, recent.size)
        assertEquals("Freelance Website", recent.first().title)
    }

    @Test
    fun observeFiltered_escapesLikeWildcardsAndDoesNotMatchInternalCategoryIds() = runTest {
        dao.insert(
            TransactionEntity(
                title = "50% Off Jacket",
                amountMinorUnits = 45_000L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_shopping",
                note = "Store_A\\Main",
                timestampMillis = 1_000L
            )
        )
        dao.insert(
            TransactionEntity(
                title = "Regular Groceries",
                amountMinorUnits = 20_000L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_food",
                note = "Weekly market",
                timestampMillis = 2_000L
            )
        )

        // Escaped '%' only matches the literal '%' title, not all rows
        val percentMatches = dao.observeFiltered(
            type = null,
            escapedQuery = "\\%",
            matchingCategoryIds = emptyList()
        ).first()
        assertEquals(1, percentMatches.size)
        assertEquals("50% Off Jacket", percentMatches.first().title)

        // Escaped '_' only matches the literal '_' in note, not categoryId underscores
        val underscoreMatches = dao.observeFiltered(
            type = null,
            escapedQuery = "\\_",
            matchingCategoryIds = emptyList()
        ).first()
        assertEquals(1, underscoreMatches.size)
        assertEquals("50% Off Jacket", underscoreMatches.first().title)

        // Escaped '\' matches literal backslash in note
        val backslashMatches = dao.observeFiltered(
            type = null,
            escapedQuery = "\\\\",
            matchingCategoryIds = emptyList()
        ).first()
        assertEquals(1, backslashMatches.size)
        assertEquals("50% Off Jacket", backslashMatches.first().title)

        // Searching "expense" without matchingCategoryIds returns 0 rows (no categoryId prefix leak)
        val prefixMatches = dao.observeFiltered(
            type = null,
            escapedQuery = "expense",
            matchingCategoryIds = emptyList()
        ).first()
        assertEquals(0, prefixMatches.size)
    }
}
