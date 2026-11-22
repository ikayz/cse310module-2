package dev.ikayz.budgetnest.data.repository

import dev.ikayz.budgetnest.data.local.TransactionDao
import dev.ikayz.budgetnest.data.local.TransactionEntity
import dev.ikayz.budgetnest.data.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Single source of truth for transaction data.
 *
 * Wraps [TransactionDao] to enforce basic data invariants (trimmed text, positive amounts)
 * and combine raw SQLite totals into a reactive [FinancialSummary].
 */
class TransactionRepository(
    private val transactionDao: TransactionDao
) {
    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.observeAll()

    val financialSummary: Flow<FinancialSummary> = combine(
        transactionDao.observeTotalByType(TransactionType.INCOME),
        transactionDao.observeTotalByType(TransactionType.EXPENSE)
    ) { totalIncome, totalExpense ->
        FinancialSummary(
            totalIncomeMinorUnits = totalIncome,
            totalExpenseMinorUnits = totalExpense
        )
    }

    fun observeRecentTransactions(limit: Int = 5): Flow<List<TransactionEntity>> {
        require(limit > 0) { "Recent transaction limit must be positive." }
        return transactionDao.observeRecent(limit)
    }

    fun observeFilteredTransactions(
        type: TransactionType? = null,
        searchQuery: String = ""
    ): Flow<List<TransactionEntity>> {
        return transactionDao.observeFiltered(
            type = type,
            searchQuery = searchQuery.trim()
        )
    }

    fun observeTransactionById(id: Long): Flow<TransactionEntity?> =
        transactionDao.observeById(id)

    suspend fun getTransactionById(id: Long): TransactionEntity? =
        transactionDao.getById(id)

    suspend fun addTransaction(transaction: TransactionEntity): Long {
        val sanitized = sanitizeAndValidate(transaction)
        return transactionDao.insert(sanitized)
    }

    suspend fun updateTransaction(transaction: TransactionEntity) {
        require(transaction.id > 0L) { "Cannot update a transaction without a valid ID." }
        val sanitized = sanitizeAndValidate(transaction)
        transactionDao.update(sanitized)
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        transactionDao.delete(transaction)
    }

    suspend fun deleteTransactionById(id: Long) {
        transactionDao.deleteById(id)
    }

    private fun sanitizeAndValidate(transaction: TransactionEntity): TransactionEntity {
        val trimmedTitle = transaction.title.trim()
        val trimmedNote = transaction.note.trim()

        require(trimmedTitle.isNotEmpty()) { "Transaction title cannot be blank." }
        require(transaction.amountMinorUnits > 0L) { "Transaction amount must be greater than zero." }
        require(transaction.categoryId.isNotBlank()) { "Transaction category ID cannot be blank." }

        return transaction.copy(
            title = trimmedTitle,
            note = trimmedNote
        )
    }
}
