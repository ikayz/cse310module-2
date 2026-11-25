package dev.ikayz.budgetnest.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.ikayz.budgetnest.di.AppContainer
import dev.ikayz.budgetnest.ui.dashboard.DashboardRoute
import dev.ikayz.budgetnest.ui.dashboard.DashboardViewModel
import dev.ikayz.budgetnest.ui.entry.TransactionEntryRoute
import dev.ikayz.budgetnest.ui.entry.TransactionEntryViewModel
import dev.ikayz.budgetnest.ui.transactions.TransactionsRoute
import dev.ikayz.budgetnest.ui.transactions.TransactionsViewModel

private object Routes {
    const val DASHBOARD = "dashboard"
    const val TRANSACTIONS = "transactions"
    const val ENTRY_ADD = "entry"
    const val ENTRY_EDIT = "entry/{transactionId}"
    const val TRANSACTION_ID_ARG = "transactionId"

    /**
     * Builds the concrete navigation route for editing the transaction with the given [id].
     */
    fun editTransaction(id: Long): String = "entry/$id"
}

private enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    DASHBOARD(Routes.DASHBOARD, "Dashboard", Icons.Rounded.AccountBalanceWallet),
    TRANSACTIONS(Routes.TRANSACTIONS, "History", Icons.AutoMirrored.Rounded.ReceiptLong)
}

/**
 * Root Compose container that hosts the bottom [NavigationBar] and single-activity [NavHost]
 * connecting Dashboard, Transaction History, and Add/Edit Transaction screens.
 */
@Composable
fun BudgetNestApp(
    appContainer: AppContainer,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute == Routes.DASHBOARD || currentRoute == Routes.TRANSACTIONS

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label
                                )
                            },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.DASHBOARD,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            composable(Routes.DASHBOARD) {
                val viewModel: DashboardViewModel = viewModel(
                    factory = appContainer.dashboardViewModelFactory()
                )
                DashboardRoute(
                    viewModel = viewModel,
                    onAddTransactionClick = {
                        navController.navigateSingleTopIfResumed(Routes.ENTRY_ADD)
                    },
                    onViewAllTransactionsClick = {
                        navController.navigate(Routes.TRANSACTIONS) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onTransactionClick = { id ->
                        navController.navigateSingleTopIfResumed(Routes.editTransaction(id))
                    }
                )
            }

            composable(Routes.TRANSACTIONS) {
                val viewModel: TransactionsViewModel = viewModel(
                    factory = appContainer.transactionsViewModelFactory()
                )
                TransactionsRoute(
                    viewModel = viewModel,
                    onAddTransactionClick = {
                        navController.navigateSingleTopIfResumed(Routes.ENTRY_ADD)
                    },
                    onTransactionClick = { id ->
                        navController.navigateSingleTopIfResumed(Routes.editTransaction(id))
                    }
                )
            }

            composable(Routes.ENTRY_ADD) {
                val viewModel: TransactionEntryViewModel = viewModel(
                    factory = appContainer.transactionEntryViewModelFactory(transactionId = null)
                )
                TransactionEntryRoute(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStackIfResumed() }
                )
            }

            composable(
                route = Routes.ENTRY_EDIT,
                arguments = listOf(
                    navArgument(Routes.TRANSACTION_ID_ARG) { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val transactionId = backStackEntry.arguments?.getLong(Routes.TRANSACTION_ID_ARG)
                val viewModel: TransactionEntryViewModel = viewModel(
                    factory = appContainer.transactionEntryViewModelFactory(
                        transactionId = transactionId
                    )
                )
                TransactionEntryRoute(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStackIfResumed() }
                )
            }
        }
    }
}

/**
 * Navigates to [route] with `launchSingleTop = true` only when the current destination is
 * [Lifecycle.State.RESUMED], preventing duplicate screens from rapid taps.
 */
private fun NavHostController.navigateSingleTopIfResumed(route: String) {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
        navigate(route) {
            launchSingleTop = true
        }
    }
}

/**
 * Pops the top back-stack entry only when the current destination is [Lifecycle.State.RESUMED],
 * preventing accidental double pops from rapid back taps or save-completion races.
 */
private fun NavHostController.popBackStackIfResumed() {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
        popBackStack()
    }
}
