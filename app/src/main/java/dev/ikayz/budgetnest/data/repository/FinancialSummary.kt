package dev.ikayz.budgetnest.data.repository

/**
 * Aggregated financial totals stored in minor units (ngwee for ZMW).
 * Kept completely independent of currency formatting so calculations stay pure.
 */
data class FinancialSummary(
    val totalIncomeMinorUnits: Long = 0L,
    val totalExpenseMinorUnits: Long = 0L
) {
    val availableBalanceMinorUnits: Long
        get() = totalIncomeMinorUnits - totalExpenseMinorUnits
}
