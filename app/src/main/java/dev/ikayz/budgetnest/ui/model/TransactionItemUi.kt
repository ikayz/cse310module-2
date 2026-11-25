package dev.ikayz.budgetnest.ui.model

import dev.ikayz.budgetnest.data.local.TransactionEntity
import dev.ikayz.budgetnest.data.model.PredefinedCategories
import dev.ikayz.budgetnest.data.model.TransactionType
import dev.ikayz.budgetnest.util.CurrencyFormatter
import dev.ikayz.budgetnest.util.DateFormatter

/**
 * Immutable display model consumed by Compose screens.
 *
 * Formatting currency, dates, and category names in the ViewModel keeps Composables
 * stateless, fast to recompose, and easy to preview with sample data.
 */
data class TransactionItemUi(
    val id: Long,
    val title: String,
    val categoryId: String,
    val categoryName: String,
    val type: TransactionType,
    val formattedAmount: String,
    val formattedDate: String,
    val note: String
)

/**
 * Maps a persisted [TransactionEntity] into a formatted [TransactionItemUi] ready for Compose display.
 */
fun TransactionEntity.toUiModel(currencyFormatter: CurrencyFormatter): TransactionItemUi {
    val categoryName = PredefinedCategories.findById(categoryId)?.name ?: "Other"
    val signedAmount = when (type) {
        TransactionType.INCOME -> amountMinorUnits
        TransactionType.EXPENSE -> -amountMinorUnits
    }
    return TransactionItemUi(
        id = id,
        title = title,
        categoryId = categoryId,
        categoryName = categoryName,
        type = type,
        formattedAmount = currencyFormatter.format(signedAmount, showPlusSign = true),
        formattedDate = DateFormatter.formatShortDate(timestampMillis),
        note = note
    )
}
