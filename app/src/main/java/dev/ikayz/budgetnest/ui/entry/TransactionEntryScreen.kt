package dev.ikayz.budgetnest.ui.entry

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ikayz.budgetnest.data.model.PredefinedCategories
import dev.ikayz.budgetnest.data.model.TransactionType
import dev.ikayz.budgetnest.ui.components.categoryIconFor
import dev.ikayz.budgetnest.ui.theme.BudgetNestTheme

/**
 * Stateful entry point for the Add/Edit Transaction destination that observes
 * [TransactionEntryViewModel.uiState] and triggers back navigation once a save succeeds.
 */
@Composable
fun TransactionEntryRoute(
    viewModel: TransactionEntryViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            viewModel.onSaveNavigationHandled()
            onNavigateBack()
        }
    }

    TransactionEntryScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onTypeChange = viewModel::onTypeChange,
        onAmountChange = viewModel::onAmountChange,
        onTitleChange = viewModel::onTitleChange,
        onCategorySelected = viewModel::onCategorySelected,
        onDateSelected = viewModel::onDateSelected,
        onNoteChange = viewModel::onNoteChange,
        onSaveClick = viewModel::saveTransaction,
        modifier = modifier
    )
}

/**
 * Stateless Add/Edit Transaction form UI with income/expense toggle, amount and title validation,
 * category chips, Material 3 date picker dialog, optional note, and save button.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEntryScreen(
    uiState: TransactionEntryUiState,
    onNavigateBack: () -> Unit,
    onTypeChange: (TransactionType) -> Unit,
    onAmountChange: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onDateSelected: (Long) -> Unit,
    onNoteChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.timestampMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let(onDateSelected)
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.isEditMode) "Edit Transaction" else "Add Transaction",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val types = listOf(TransactionType.EXPENSE, TransactionType.INCOME)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                types.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = uiState.type == type,
                        onClick = { onTypeChange(type) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = types.size
                        ),
                        label = {
                            Text(if (type == TransactionType.EXPENSE) "Expense" else "Income")
                        }
                    )
                }
            }

            OutlinedTextField(
                value = uiState.amountInput,
                onValueChange = onAmountChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Amount") },
                prefix = { Text("ZMW ") },
                placeholder = { Text("0.00") },
                isError = uiState.amountError != null,
                supportingText = uiState.amountError?.let { error -> { Text(error) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true
            )

            OutlinedTextField(
                value = uiState.title,
                onValueChange = onTitleChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Title") },
                placeholder = { Text("e.g., Shoprite Groceries, Salary") },
                isError = uiState.titleError != null,
                supportingText = uiState.titleError?.let { error -> { Text(error) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                singleLine = true
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    uiState.availableCategories.forEach { category ->
                        FilterChip(
                            selected = uiState.selectedCategoryId == category.id,
                            onClick = { onCategorySelected(category.id) },
                            leadingIcon = {
                                Icon(
                                    imageVector = categoryIconFor(category.id),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            label = { Text(category.name) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Date",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = uiState.formattedDate,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = "Select date",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            OutlinedTextField(
                value = uiState.note,
                onValueChange = onNoteChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Note (optional)") },
                placeholder = { Text("Add extra details...") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                minLines = 2,
                maxLines = 4
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onSaveClick,
                enabled = !uiState.isSaving && !uiState.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (uiState.isEditMode) "Update Transaction" else "Save Transaction",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Preview(name = "Add Transaction - Light", showBackground = true)
@Composable
private fun TransactionEntryAddLightPreview() {
    BudgetNestTheme(darkTheme = false) {
        TransactionEntryScreen(
            uiState = TransactionEntryUiState(
                isEditMode = false,
                title = "Shoprite Groceries",
                amountInput = "450.00",
                type = TransactionType.EXPENSE,
                selectedCategoryId = "expense_food",
                availableCategories = PredefinedCategories.forType(TransactionType.EXPENSE),
                formattedDate = "Sun, 22 Nov 2026",
                note = "Fruits, milk, and bread"
            ),
            onNavigateBack = {},
            onTypeChange = {},
            onAmountChange = {},
            onTitleChange = {},
            onCategorySelected = {},
            onDateSelected = {},
            onNoteChange = {},
            onSaveClick = {}
        )
    }
}

@Preview(
    name = "Edit Transaction - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun TransactionEntryEditDarkPreview() {
    BudgetNestTheme(darkTheme = true) {
        TransactionEntryScreen(
            uiState = TransactionEntryUiState(
                isEditMode = true,
                title = "Monthly Salary",
                amountInput = "8500.00",
                type = TransactionType.INCOME,
                selectedCategoryId = "income_salary",
                availableCategories = PredefinedCategories.forType(TransactionType.INCOME),
                formattedDate = "Fri, 20 Nov 2026",
                note = "November payroll"
            ),
            onNavigateBack = {},
            onTypeChange = {},
            onAmountChange = {},
            onTitleChange = {},
            onCategorySelected = {},
            onDateSelected = {},
            onNoteChange = {},
            onSaveClick = {}
        )
    }
}

@Preview(name = "Entry Validation Errors - Light", showBackground = true)
@Composable
private fun TransactionEntryValidationErrorPreview() {
    BudgetNestTheme(darkTheme = false) {
        TransactionEntryScreen(
            uiState = TransactionEntryUiState(
                isEditMode = false,
                title = "",
                amountInput = "0",
                titleError = "Enter a transaction title",
                amountError = "Enter a valid amount greater than 0",
                formattedDate = "Sun, 22 Nov 2026"
            ),
            onNavigateBack = {},
            onTypeChange = {},
            onAmountChange = {},
            onTitleChange = {},
            onCategorySelected = {},
            onDateSelected = {},
            onNoteChange = {},
            onSaveClick = {}
        )
    }
}
