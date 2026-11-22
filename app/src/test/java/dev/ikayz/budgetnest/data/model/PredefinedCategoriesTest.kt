package dev.ikayz.budgetnest.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PredefinedCategoriesTest {

    @Test
    fun allCategories_haveUniqueIds() {
        val ids = PredefinedCategories.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun incomeAndExpenseCategories_matchApprovedCountsAndTypes() {
        val income = PredefinedCategories.forType(TransactionType.INCOME)
        val expense = PredefinedCategories.forType(TransactionType.EXPENSE)

        assertEquals(5, income.size)
        assertTrue(income.all { it.type == TransactionType.INCOME })

        assertEquals(8, expense.size)
        assertTrue(expense.all { it.type == TransactionType.EXPENSE })
    }

    @Test
    fun findById_returnsMatchingCategoryOrNull() {
        val food = PredefinedCategories.findById("expense_food")
        assertNotNull(food)
        assertEquals("Food", food?.name)
        assertEquals(TransactionType.EXPENSE, food?.type)

        assertNull(PredefinedCategories.findById("non_existent_category"))
    }
}
