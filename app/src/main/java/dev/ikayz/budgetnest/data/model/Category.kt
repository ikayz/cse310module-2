package dev.ikayz.budgetnest.data.model

/**
 * Represents a transaction category.
 *
 * Using a plain data class with a stable [id] rather than an enum makes it straightforward
 * to support user-defined Room-backed categories in a future version without changing the
 * database column type or breaking existing transactions.
 */
data class Category(
    val id: String,
    val name: String,
    val type: TransactionType
)

object PredefinedCategories {

    val incomeCategories: List<Category> = listOf(
        Category(id = "income_salary", name = "Salary", type = TransactionType.INCOME),
        Category(id = "income_freelance", name = "Freelance", type = TransactionType.INCOME),
        Category(id = "income_business", name = "Business", type = TransactionType.INCOME),
        Category(id = "income_investment", name = "Investment", type = TransactionType.INCOME),
        Category(id = "income_other", name = "Other", type = TransactionType.INCOME)
    )

    val expenseCategories: List<Category> = listOf(
        Category(id = "expense_food", name = "Food", type = TransactionType.EXPENSE),
        Category(id = "expense_transport", name = "Transport", type = TransactionType.EXPENSE),
        Category(id = "expense_housing", name = "Housing", type = TransactionType.EXPENSE),
        Category(id = "expense_utilities", name = "Utilities", type = TransactionType.EXPENSE),
        Category(id = "expense_healthcare", name = "Healthcare", type = TransactionType.EXPENSE),
        Category(id = "expense_entertainment", name = "Entertainment", type = TransactionType.EXPENSE),
        Category(id = "expense_shopping", name = "Shopping", type = TransactionType.EXPENSE),
        Category(id = "expense_other", name = "Other", type = TransactionType.EXPENSE)
    )

    val all: List<Category> = incomeCategories + expenseCategories

    private val byId: Map<String, Category> = all.associateBy { it.id }

    /**
     * Returns all predefined categories that belong to the given [type].
     */
    fun forType(type: TransactionType): List<Category> = when (type) {
        TransactionType.INCOME -> incomeCategories
        TransactionType.EXPENSE -> expenseCategories
    }

    /**
     * Looks up a predefined category by its stable [id], or returns `null` if unknown.
     */
    fun findById(id: String): Category? = byId[id]

    /**
     * Returns the fallback "Other" category for the given [type].
     */
    fun defaultFor(type: TransactionType): Category = when (type) {
        TransactionType.INCOME -> incomeCategories.last()
        TransactionType.EXPENSE -> expenseCategories.last()
    }
}
