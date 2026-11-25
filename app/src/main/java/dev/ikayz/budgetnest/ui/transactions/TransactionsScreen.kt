package dev.ikayz.budgetnest.ui.transactions

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ikayz.budgetnest.data.model.TransactionType
import dev.ikayz.budgetnest.ui.components.EmptyStateCard
import dev.ikayz.budgetnest.ui.components.TransactionRow
import dev.ikayz.budgetnest.ui.model.TransactionItemUi
import dev.ikayz.budgetnest.ui.theme.BudgetNestTheme
import kotlinx.coroutines.launch

/**
 * Stateful entry point for the Transaction History destination that collects
 * [TransactionsViewModel.uiState] and coordinates delete-with-Undo snackbar actions.
 */
@Composable
fun TransactionsRoute(
    viewModel: TransactionsViewModel,
    onAddTransactionClick: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    TransactionsScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onFilterSelected = viewModel::onFilterSelected,
        onAddTransactionClick = onAddTransactionClick,
        onTransactionClick = onTransactionClick,
        onDeleteClick = { item ->
            viewModel.deleteTransaction(item.id)
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = "Deleted \"${item.title}\"",
                    actionLabel = "Undo",
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.undoLastDelete()
                }
            }
        },
        modifier = modifier
    )
}

/**
 * Stateless Transaction History UI providing search, type filter chips, transaction cards with
 * edit/delete actions, empty states, and an Undo snackbar host.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    uiState: TransactionsUiState,
    snackbarHostState: SnackbarHostState,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelected: (TransactionFilter) -> Unit,
    onAddTransactionClick: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onDeleteClick: (TransactionItemUi) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Transactions",
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddTransactionClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add transaction"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                placeholder = { Text("Search title, note, or category") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search"
                            )
                        }
                    }
                },
                singleLine = true
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TransactionFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = uiState.selectedFilter == filter,
                        onClick = { onFilterSelected(filter) },
                        label = { Text(filter.label) }
                    )
                }
            }

            if (uiState.transactions.isEmpty() && !uiState.isLoading) {
                val isFiltered = uiState.searchQuery.isNotBlank() ||
                    uiState.selectedFilter != TransactionFilter.ALL
                EmptyStateCard(
                    icon = if (isFiltered) Icons.Rounded.SearchOff else Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = if (isFiltered) "No matching transactions" else "No transactions yet",
                    message = if (isFiltered) {
                        "Try adjusting your search query or switching the filter."
                    } else {
                        "Tap the + button below to record your first income or expense."
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = uiState.transactions,
                        key = { it.id }
                    ) { item ->
                        TransactionRow(
                            item = item,
                            onClick = { onTransactionClick(item.id) },
                            onDeleteClick = { onDeleteClick(item) }
                        )
                    }
                }
            }
        }
    }
}

private val SampleTransactionsState = TransactionsUiState(
    searchQuery = "",
    selectedFilter = TransactionFilter.ALL,
    transactions = listOf(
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
            note = "Weekly groceries"
        ),
        TransactionItemUi(
            id = 3L,
            title = "Freelance App Consulting",
            categoryId = "income_freelance",
            categoryName = "Freelance",
            type = TransactionType.INCOME,
            formattedAmount = "+ZMW 2,400.00",
            formattedDate = "21 Nov 2026",
            note = "Client milestone payment"
        ),
        TransactionItemUi(
            id = 4L,
            title = "Lusaka Bus Fare",
            categoryId = "expense_transport",
            categoryName = "Transport",
            type = TransactionType.EXPENSE,
            formattedAmount = "-ZMW 85.00",
            formattedDate = "22 Nov 2026",
            note = ""
        )
    ),
    isLoading = false
)

@Preview(name = "Transactions Populated - Light", showBackground = true)
@Composable
private fun TransactionsScreenPopulatedLightPreview() {
    BudgetNestTheme(darkTheme = false) {
        TransactionsScreen(
            uiState = SampleTransactionsState,
            snackbarHostState = remember { SnackbarHostState() },
            onSearchQueryChange = {},
            onFilterSelected = {},
            onAddTransactionClick = {},
            onTransactionClick = {},
            onDeleteClick = {}
        )
    }
}

@Preview(
    name = "Transactions Populated - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun TransactionsScreenPopulatedDarkPreview() {
    BudgetNestTheme(darkTheme = true) {
        TransactionsScreen(
            uiState = SampleTransactionsState,
            snackbarHostState = remember { SnackbarHostState() },
            onSearchQueryChange = {},
            onFilterSelected = {},
            onAddTransactionClick = {},
            onTransactionClick = {},
            onDeleteClick = {}
        )
    }
}

@Preview(name = "Transactions Empty - Light", showBackground = true)
@Composable
private fun TransactionsScreenEmptyLightPreview() {
    BudgetNestTheme(darkTheme = false) {
        TransactionsScreen(
            uiState = TransactionsUiState(isLoading = false),
            snackbarHostState = remember { SnackbarHostState() },
            onSearchQueryChange = {},
            onFilterSelected = {},
            onAddTransactionClick = {},
            onTransactionClick = {},
            onDeleteClick = {}
        )
    }
}

@Preview(name = "Transactions No Search Results - Light", showBackground = true)
@Composable
private fun TransactionsScreenNoSearchResultsPreview() {
    BudgetNestTheme(darkTheme = false) {
        TransactionsScreen(
            uiState = TransactionsUiState(
                searchQuery = "airtime",
                selectedFilter = TransactionFilter.EXPENSE,
                transactions = emptyList(),
                isLoading = false
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onSearchQueryChange = {},
            onFilterSelected = {},
            onAddTransactionClick = {},
            onTransactionClick = {},
            onDeleteClick = {}
        )
    }
}
