package dev.ikayz.budgetnest.ui.dashboard

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ikayz.budgetnest.data.model.TransactionType
import dev.ikayz.budgetnest.ui.components.EmptyStateCard
import dev.ikayz.budgetnest.ui.components.TransactionRow
import dev.ikayz.budgetnest.ui.model.TransactionItemUi
import dev.ikayz.budgetnest.ui.theme.BudgetNestTheme
import dev.ikayz.budgetnest.ui.theme.ExpenseRed
import dev.ikayz.budgetnest.ui.theme.ExpenseRedDark
import dev.ikayz.budgetnest.ui.theme.IncomeGreen
import dev.ikayz.budgetnest.ui.theme.IncomeGreenDark

/**
 * Stateful entry point for the Dashboard destination that collects [DashboardViewModel.uiState]
 * with lifecycle awareness and delegates rendering to [DashboardScreen].
 */
@Composable
fun DashboardRoute(
    viewModel: DashboardViewModel,
    onAddTransactionClick: () -> Unit,
    onViewAllTransactionsClick: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    userEmail: String? = null,
    onSignOutClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DashboardScreen(
        uiState = uiState,
        onAddTransactionClick = onAddTransactionClick,
        onViewAllTransactionsClick = onViewAllTransactionsClick,
        onTransactionClick = onTransactionClick,
        userEmail = userEmail,
        onSignOutClick = onSignOutClick,
        modifier = modifier
    )
}

/**
 * Stateless Dashboard UI displaying the available balance card, income/expense summary cards,
 * recent transactions list, and an Add action button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onAddTransactionClick: () -> Unit,
    onViewAllTransactionsClick: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    userEmail: String? = null,
    onSignOutClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val incomeColor = if (isDark) IncomeGreenDark else IncomeGreen
    val expenseColor = if (isDark) ExpenseRedDark else ExpenseRed

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "BudgetNest",
                            fontWeight = FontWeight.Bold
                        )
                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = "Synced • $userEmail",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (onSignOutClick != null) {
                        IconButton(onClick = onSignOutClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Sign out"
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddTransactionClick,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null
                    )
                },
                text = { Text("Add") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                BalanceCard(
                    balanceFormatted = uiState.availableBalanceFormatted,
                    isNegative = uiState.isNegativeBalance
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryMetricCard(
                        label = "Total Income",
                        amountFormatted = uiState.totalIncomeFormatted,
                        icon = Icons.Rounded.ArrowDownward,
                        accentColor = incomeColor,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMetricCard(
                        label = "Total Expenses",
                        amountFormatted = uiState.totalExpenseFormatted,
                        icon = Icons.Rounded.ArrowUpward,
                        accentColor = expenseColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Transactions",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = onViewAllTransactionsClick) {
                        Text("View all")
                    }
                }
            }

            if (uiState.recentTransactions.isEmpty() && !uiState.isLoading) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "No transactions yet",
                        message = "Record your first income or expense to start tracking your balance."
                    )
                }
            } else {
                items(
                    items = uiState.recentTransactions,
                    key = { it.id }
                ) { item ->
                    TransactionRow(
                        item = item,
                        onClick = { onTransactionClick(item.id) }
                    )
                }
            }
        }
    }
}

/**
 * Hero card displaying the formatted available balance, using error container styling when
 * [isNegative] is true.
 */
@Composable
private fun BalanceCard(
    balanceFormatted: String,
    isNegative: Boolean,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isNegative) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = if (isNegative) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Available Balance",
                style = MaterialTheme.typography.labelMedium,
                color = contentColor.copy(alpha = 0.8f)
            )
            Text(
                text = balanceFormatted,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

/**
 * Compact summary card showing either total income or total expenses with a directional icon.
 */
@Composable
private fun SummaryMetricCard(
    label: String,
    amountFormatted: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = amountFormatted,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
    }
}

private val SampleDashboardState = DashboardUiState(
    availableBalanceFormatted = "ZMW 6,549.50",
    totalIncomeFormatted = "ZMW 8,500.00",
    totalExpenseFormatted = "ZMW 1,950.50",
    isNegativeBalance = false,
    recentTransactions = listOf(
        TransactionItemUi(
            id = 1L,
            title = "Monthly Salary",
            categoryId = "income_salary",
            categoryName = "Salary",
            type = TransactionType.INCOME,
            formattedAmount = "+ZMW 8,500.00",
            formattedDate = "20 Nov 2026",
            note = "November payroll"
        ),
        TransactionItemUi(
            id = 2L,
            title = "Shoprite Groceries",
            categoryId = "expense_food",
            categoryName = "Food",
            type = TransactionType.EXPENSE,
            formattedAmount = "-ZMW 1,250.50",
            formattedDate = "21 Nov 2026",
            note = "Weekly household food"
        ),
        TransactionItemUi(
            id = 3L,
            title = "ZESCO Prepaid Units",
            categoryId = "expense_utilities",
            categoryName = "Utilities",
            type = TransactionType.EXPENSE,
            formattedAmount = "-ZMW 700.00",
            formattedDate = "22 Nov 2026",
            note = ""
        )
    ),
    isLoading = false
)

@Preview(name = "Dashboard Populated - Light", showBackground = true)
@Composable
private fun DashboardScreenPopulatedLightPreview() {
    BudgetNestTheme(darkTheme = false) {
        DashboardScreen(
            uiState = SampleDashboardState,
            onAddTransactionClick = {},
            onViewAllTransactionsClick = {},
            onTransactionClick = {}
        )
    }
}

@Preview(
    name = "Dashboard Populated - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun DashboardScreenPopulatedDarkPreview() {
    BudgetNestTheme(darkTheme = true) {
        DashboardScreen(
            uiState = SampleDashboardState,
            onAddTransactionClick = {},
            onViewAllTransactionsClick = {},
            onTransactionClick = {}
        )
    }
}

@Preview(name = "Dashboard Empty - Light", showBackground = true)
@Composable
private fun DashboardScreenEmptyLightPreview() {
    BudgetNestTheme(darkTheme = false) {
        DashboardScreen(
            uiState = DashboardUiState(isLoading = false),
            onAddTransactionClick = {},
            onViewAllTransactionsClick = {},
            onTransactionClick = {}
        )
    }
}
