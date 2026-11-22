package dev.ikayz.budgetnest.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CurrencyFormatterTest {

    private val formatter = CurrencyFormatter(CurrencyConfig.ZMW)

    @Test
    fun format_zeroAmount_returnsFormattedZero() {
        assertEquals("ZMW 0.00", formatter.format(0L))
        assertEquals("ZMW 0.00", formatter.format(0L, showPlusSign = true))
    }

    @Test
    fun format_positiveAmounts_formatsNgweeAndGroupingAccurately() {
        assertEquals("ZMW 0.05", formatter.format(5L))
        assertEquals("ZMW 12.50", formatter.format(1_250L))
        assertEquals("ZMW 1,250.75", formatter.format(125_075L))
        assertEquals("ZMW 1,000,000.00", formatter.format(100_000_000L))
    }

    @Test
    fun format_withShowPlusSign_prependsPlusForPositiveAmountsOnly() {
        assertEquals("+ZMW 250.00", formatter.format(25_000L, showPlusSign = true))
        assertEquals("-ZMW 250.00", formatter.format(-25_000L, showPlusSign = true))
    }

    @Test
    fun format_negativeAmount_placesMinusBeforeCurrencyCode() {
        assertEquals("-ZMW 45.90", formatter.format(-4_590L))
    }

    @Test
    fun formatForInput_returnsPlainDecimalWithoutGroupingOrCode() {
        assertEquals("0.00", formatter.formatForInput(0L))
        assertEquals("1250.50", formatter.formatForInput(125_050L))
        assertEquals("0.05", formatter.formatForInput(5L))
    }

    @Test
    fun parseToMinorUnits_validInputs_returnsExactNgwee() {
        assertEquals(0L, formatter.parseToMinorUnits("0"))
        assertEquals(12_500L, formatter.parseToMinorUnits("125"))
        assertEquals(12_550L, formatter.parseToMinorUnits("125.5"))
        assertEquals(12_550L, formatter.parseToMinorUnits("125.50"))
        assertEquals(125_075L, formatter.parseToMinorUnits(" 1,250.75 "))
        assertEquals(5L, formatter.parseToMinorUnits("0.05"))
        assertEquals(1999L, formatter.parseToMinorUnits("19.99"))
    }

    @Test
    fun parseToMinorUnits_invalidInputs_returnsNull() {
        assertNull(formatter.parseToMinorUnits(""))
        assertNull(formatter.parseToMinorUnits("   "))
        assertNull(formatter.parseToMinorUnits("-10.00"))
        assertNull(formatter.parseToMinorUnits("12.345"))
        assertNull(formatter.parseToMinorUnits("12."))
        assertNull(formatter.parseToMinorUnits(".50"))
        assertNull(formatter.parseToMinorUnits("abc"))
        assertNull(formatter.parseToMinorUnits("12.3.4"))
    }

    @Test
    fun format_withAlternateCurrencyConfig_usesConfiguredCode() {
        val usdFormatter = CurrencyFormatter(CurrencyConfig(code = "USD", minorUnitDigits = 2))
        assertEquals("USD 99.95", usdFormatter.format(9_995L))
    }
}
