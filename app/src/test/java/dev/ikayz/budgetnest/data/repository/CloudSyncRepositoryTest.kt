package dev.ikayz.budgetnest.data.repository

import dev.ikayz.budgetnest.data.local.TransactionEntity
import dev.ikayz.budgetnest.data.model.TransactionType
import dev.ikayz.budgetnest.data.remote.CloudTransactionDataSource
import dev.ikayz.budgetnest.data.remote.RemoteChangeType
import dev.ikayz.budgetnest.data.remote.RemoteSnapshotBatch
import dev.ikayz.budgetnest.data.remote.RemoteTransactionChange
import dev.ikayz.budgetnest.testutil.FakeTransactionDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CloudSyncRepositoryTest {

    private lateinit var fakeDao: FakeTransactionDao
    private lateinit var fakeCloud: FakeCloudTransactionDataSource
    private lateinit var repository: TransactionRepository

    @Before
    fun setUp() {
        fakeDao = FakeTransactionDao()
        fakeCloud = FakeCloudTransactionDataSource()
        repository = TransactionRepository(
            transactionDao = fakeDao,
            cloudDataSource = fakeCloud
        )
    }

    @Test
    fun startCloudSync_upsertsProfileAndPushesLocalCrudToCloud() = runTest {
        repository.startCloudSync(backgroundScope, uid = "user-1", email = "ikayz@example.com")
        runCurrent()

        assertEquals("user-1" to "ikayz@example.com", fakeCloud.lastProfile)

        val id = repository.addTransaction(
            TransactionEntity(
                title = "Salary",
                amountMinorUnits = 800_000L,
                type = TransactionType.INCOME,
                categoryId = "income_salary",
                timestampMillis = 1_700_000_000_000L,
                cloudId = "tx-1"
            )
        )
        assertTrue(fakeCloud.upsertedCloudIds.contains("tx-1"))

        val inserted = repository.getTransactionById(id)!!
        repository.updateTransaction(inserted.copy(title = "Updated Salary"))
        assertEquals("Updated Salary", fakeCloud.stored["tx-1"]?.title)

        repository.deleteTransactionById(id)
        assertTrue(fakeCloud.deletedCloudIds.contains("tx-1"))
    }

    @Test
    fun remoteSnapshotChanges_syncIntoRoomAndEmitNotifications() = runTest {
        val notifications = mutableListOf<String>()
        val notifJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            repository.cloudChangeNotifications.collect { notifications.add(it) }
        }

        repository.startCloudSync(backgroundScope, uid = "user-1", email = "ikayz@example.com")
        runCurrent()

        // Initial server snapshot establishes baseline without noisy notifications
        fakeCloud.remoteBatches.emit(
            RemoteSnapshotBatch(changes = emptyList(), isFromCache = false)
        )
        runCurrent()

        val remoteEntity = TransactionEntity(
            title = "Cloud Added Rent",
            amountMinorUnits = 250_000L,
            type = TransactionType.EXPENSE,
            categoryId = "expense_housing",
            timestampMillis = 1_700_000_000_000L,
            cloudId = "cloud-doc-99"
        )

        // Remote ADDED
        fakeCloud.remoteBatches.emit(
            RemoteSnapshotBatch(
                changes = listOf(
                    RemoteTransactionChange(
                        changeType = RemoteChangeType.ADDED,
                        cloudId = "cloud-doc-99",
                        entity = remoteEntity,
                        hasPendingWrites = false
                    )
                ),
                isFromCache = false
            )
        )
        runCurrent()

        assertEquals(1, repository.allTransactions.first().size)
        assertEquals("Cloud Added Rent", repository.allTransactions.first().first().title)
        assertTrue(notifications.last().contains("added"))

        // Remote MODIFIED
        fakeCloud.remoteBatches.emit(
            RemoteSnapshotBatch(
                changes = listOf(
                    RemoteTransactionChange(
                        changeType = RemoteChangeType.MODIFIED,
                        cloudId = "cloud-doc-99",
                        entity = remoteEntity.copy(title = "Cloud Updated Rent"),
                        hasPendingWrites = false
                    )
                ),
                isFromCache = false
            )
        )
        runCurrent()

        assertEquals("Cloud Updated Rent", repository.allTransactions.first().first().title)
        assertTrue(notifications.last().contains("updated"))

        // Remote REMOVED
        fakeCloud.remoteBatches.emit(
            RemoteSnapshotBatch(
                changes = listOf(
                    RemoteTransactionChange(
                        changeType = RemoteChangeType.REMOVED,
                        cloudId = "cloud-doc-99",
                        entity = null,
                        hasPendingWrites = false
                    )
                ),
                isFromCache = false
            )
        )
        runCurrent()

        assertTrue(repository.allTransactions.first().isEmpty())
        assertTrue(notifications.last().contains("removed"))

        notifJob.cancel()
    }

    @Test
    fun stopCloudSyncAndClearLocal_wipesLocalCache() = runTest {
        repository.addTransaction(
            TransactionEntity(
                title = "Groceries",
                amountMinorUnits = 25_000L,
                type = TransactionType.EXPENSE,
                categoryId = "expense_food",
                timestampMillis = 1_700_000_000_000L
            )
        )
        assertEquals(1, repository.allTransactions.first().size)

        repository.stopCloudSyncAndClearLocal()

        assertTrue(repository.allTransactions.first().isEmpty())
    }
}

private class FakeCloudTransactionDataSource : CloudTransactionDataSource {
    var lastProfile: Pair<String, String>? = null
    val stored = mutableMapOf<String, TransactionEntity>()
    val upsertedCloudIds = mutableListOf<String>()
    val deletedCloudIds = mutableListOf<String>()
    val remoteBatches = MutableSharedFlow<RemoteSnapshotBatch>(extraBufferCapacity = 16)

    override suspend fun upsertUserProfile(uid: String, email: String, currencyCode: String) {
        lastProfile = uid to email
    }

    override suspend fun upsertTransaction(uid: String, transaction: TransactionEntity) {
        stored[transaction.cloudId] = transaction
        upsertedCloudIds.add(transaction.cloudId)
    }

    override suspend fun deleteTransaction(uid: String, cloudId: String) {
        stored.remove(cloudId)
        deletedCloudIds.add(cloudId)
    }

    override fun observeRemoteChanges(uid: String): Flow<RemoteSnapshotBatch> = remoteBatches
}
