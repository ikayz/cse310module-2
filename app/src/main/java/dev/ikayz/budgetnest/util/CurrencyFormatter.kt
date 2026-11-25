package dev.ikayz.budgetnest.util

import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Describes how a currency is displayed. Keeping formatting configuration separate from
 * Room storage and financial calculations allows supporting multiple currencies later.
 */
data class CurrencyConfig(
    val code: String,
    val minorUnitDigits: Int = 2
) {
    companion object {
        val ZMW = CurrencyConfig(code = "ZMW", minorUnitDigits = 2)
    }
}

/**
 * Formats and parses monetary amounts stored as [Long] minor units (e.g., ngwee for ZMW).
 *
 * Uses [BigDecimal] instead of floating-point types ([Double]/[Float]) so decimal conversions
 * and rounding remain exact.
 */
class CurrencyFormatter(
    private val config: CurrencyConfig = CurrencyConfig.ZMW
) {
    private val validInputRegex = if (config.minorUnitDigits > 0) {
        Regex("^\\d+(\\.\\d{1,${config.minorUnitDigits}})?$")
    } else {
        Regex("^\\d+$")
    }

    /**
     * Formats [amountMinorUnits] for display, e.g. `125050L` -> `"ZMW 1,250.50"`.
     */
    fun format(
        amountMinorUnits: Long,
        showPlusSign: Boolean = false
    ): String {
        val isNegative = amountMinorUnits < 0L
        val absoluteDecimal = BigDecimal.valueOf(amountMinorUnits, config.minorUnitDigits).abs()
        val formattedNumber = createDisplayDecimalFormat().format(absoluteDecimal)

        val signPrefix = when {
            isNegative -> "-"
            showPlusSign && amountMinorUnits > 0L -> "+"
            else -> ""
        }

        return "$signPrefix${config.code} $formattedNumber"
    }

    /**
     * Formats [amountMinorUnits] as a plain decimal string suitable for text input fields
     * when editing an existing transaction, e.g. `125050L` -> `"1250.50"`.
     */
    fun formatForInput(amountMinorUnits: Long): String {
        return BigDecimal.valueOf(amountMinorUnits, config.minorUnitDigits)
            .abs()
            .toPlainString()
    }

    /**
     * Parses a user-entered decimal string (such as `"125"`, `"125.5"`, `"1,250.75"`) into
     * exact [Long] minor units, or returns `null` if the input is blank, negative, malformed,
     * has more decimal places than the currency supports, or overflows [Long].
     */
    fun parseToMinorUnits(rawInput: String): Long? {
        val normalized = rawInput.trim().replace(",", "")
        if (normalized.isEmpty() || !validInputRegex.matches(normalized)) {
            return null
        }

        return try {
            BigDecimal(normalized)
                .movePointRight(config.minorUnitDigits)
                .longValueExact()
        } catch (_: ArithmeticException) {
            null
        } catch (_: NumberFormatException) {
            null
        }
    }

    /**
     * Creates a thread-safe per-call [DecimalFormat] configured with comma grouping and the
     * currency's minor-unit decimal places.
     */
    private fun createDisplayDecimalFormat(): DecimalFormat {
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ','
            decimalSeparator = '.'
        }
        val fractionPattern = if (config.minorUnitDigits > 0) {
            "." + "0".repeat(config.minorUnitDigits)
        } else {
            ""
        }
        return DecimalFormat("#,##0$fractionPattern", symbols)
    }
}
