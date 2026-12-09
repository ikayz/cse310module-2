package dev.ikayz.budgetnest.testutil

import dev.ikayz.budgetnest.data.local.TransactionDao
import dev.ikayz.budgetnest.data.local.TransactionEntity
import dev.ikayz.budgetnest.data.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeTransactionDao : TransactionDao {
    private val items = MutableStateFlow<List<TransactionEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<TransactionEntity>> =
        items.map { list ->
            list.sortedWith(
                compareByDescending<TransactionEntity> { it.timestampMillis }
                    .thenByDescending { it.id }
            )
        }

    override fun observeRecent(limit: Int): Flow<List<TransactionEntity>> =
        observeAll().map { it.take(limit) }

    override fun observeFiltered(
        type: TransactionType?,
        escapedQuery: String,
        matchingCategoryIds: List<String>
    ): Flow<List<TransactionEntity>> = observeAll().map { list ->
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
