package dev.ikayz.budgetnest.di

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.ikayz.budgetnest.data.local.BudgetNestDatabase
import dev.ikayz.budgetnest.data.remote.AuthRepository
import dev.ikayz.budgetnest.data.remote.CloudTransactionDataSource
import dev.ikayz.budgetnest.data.remote.FirebaseAuthRepository
import dev.ikayz.budgetnest.data.remote.FirestoreTransactionDataSource
import dev.ikayz.budgetnest.data.repository.TransactionRepository
import dev.ikayz.budgetnest.ui.auth.AuthViewModel
import dev.ikayz.budgetnest.ui.dashboard.DashboardViewModel
import dev.ikayz.budgetnest.ui.entry.TransactionEntryViewModel
import dev.ikayz.budgetnest.ui.transactions.TransactionsViewModel
import dev.ikayz.budgetnest.util.CurrencyConfig
import dev.ikayz.budgetnest.util.CurrencyFormatter

/**
 * Manual dependency container owned by [dev.ikayz.budgetnest.BudgetNestApplication].
 *
 * Creating app-wide dependencies and ViewModel factories explicitly here keeps object lifecycles
 * easy to trace and avoids hidden annotation-generated dependency graphs.
 */
class AppContainer(context: Context) {

    private val appContext: Context = context.applicationContext

    private val database: BudgetNestDatabase by lazy {
        BudgetNestDatabase.create(appContext)
    }

    val authRepository: AuthRepository by lazy {
        FirebaseAuthRepository()
    }

    private val cloudTransactionDataSource: CloudTransactionDataSource by lazy {
        FirestoreTransactionDataSource()
    }

    val transactionRepository: TransactionRepository by lazy {
        TransactionRepository(
            transactionDao = database.transactionDao(),
            cloudDataSource = cloudTransactionDataSource
        )
    }

    val currencyFormatter: CurrencyFormatter by lazy {
        CurrencyFormatter(CurrencyConfig.ZMW)
    }

    /**
     * Creates a [ViewModelProvider.Factory] that constructs [AuthViewModel] with [authRepository].
     */
    fun authViewModelFactory(): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            AuthViewModel(authRepository = authRepository)
        }
    }

    /**
     * Creates a [ViewModelProvider.Factory] that constructs [DashboardViewModel] with shared dependencies.
     */
    fun dashboardViewModelFactory(): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            DashboardViewModel(
                repository = transactionRepository,
                currencyFormatter = currencyFormatter
            )
        }
    }

    /**
     * Creates a [ViewModelProvider.Factory] that constructs [TransactionsViewModel] with shared dependencies.
     */
    fun transactionsViewModelFactory(): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            TransactionsViewModel(
                repository = transactionRepository,
                currencyFormatter = currencyFormatter
            )
        }
    }

    /**
     * Creates a [ViewModelProvider.Factory] that constructs [TransactionEntryViewModel] for adding
     * (`transactionId == null`) or editing (`transactionId != null`) a transaction.
     */
    fun transactionEntryViewModelFactory(
        transactionId: Long?
    ): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            TransactionEntryViewModel(
                repository = transactionRepository,
                currencyFormatter = currencyFormatter,
                transactionId = transactionId
            )
        }
    }
}
