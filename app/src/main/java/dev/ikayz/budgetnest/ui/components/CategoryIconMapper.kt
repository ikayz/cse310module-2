package dev.ikayz.budgetnest.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Returns the Material 3 vector icon associated with a stable [categoryId], falling back to a
 * generic category icon for any unrecognized or future custom category ID.
 */
fun categoryIconFor(categoryId: String): ImageVector = when (categoryId) {
    "income_salary" -> Icons.Rounded.Payments
    "income_freelance" -> Icons.Rounded.Laptop
    "income_business" -> Icons.Rounded.Storefront
    "income_investment" -> Icons.AutoMirrored.Rounded.TrendingUp
    "income_other" -> Icons.Rounded.AccountBalance
    "expense_food" -> Icons.Rounded.Restaurant
    "expense_transport" -> Icons.Rounded.DirectionsBus
    "expense_housing" -> Icons.Rounded.Home
    "expense_utilities" -> Icons.Rounded.Bolt
    "expense_healthcare" -> Icons.Rounded.MedicalServices
    "expense_entertainment" -> Icons.Rounded.Movie
    "expense_shopping" -> Icons.Rounded.ShoppingBag
    else -> Icons.Rounded.Category
}
