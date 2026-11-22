package dev.ikayz.budgetnest.di

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.ikayz.budgetnest.data.local.BudgetNestDatabase
import dev.ikayz.budgetnest.data.repository.TransactionRepository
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

    val transactionRepository: TransactionRepository by lazy {
        TransactionRepository(database.transactionDao())
    }

    val currencyFormatter: CurrencyFormatter by lazy {
        CurrencyFormatter(CurrencyConfig.ZMW)
    }

    fun dashboardViewModelFactory(): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            DashboardViewModel(
                repository = transactionRepository,
                currencyFormatter = currencyFormatter
            )
        }
    }

    fun transactionsViewModelFactory(): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            TransactionsViewModel(
                repository = transactionRepository,
                currencyFormatter = currencyFormatter
            )
        }
    }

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
