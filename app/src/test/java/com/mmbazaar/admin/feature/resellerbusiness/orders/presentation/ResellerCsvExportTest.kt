package com.mmbazaar.admin.feature.resellerbusiness.orders.presentation

import org.junit.Assert.assertEquals
import org.junit.Test

class ResellerCsvExportTest {
    @Test
    fun quotesAndEscapesCsvCells() {
        assertEquals("\"plain\"", encodeResellerCsvCell("plain"))
        assertEquals("\"a\"\"b\"", encodeResellerCsvCell("a\"b"))
        assertEquals("\"\"", encodeResellerCsvCell(null))
    }

    @Test
    fun neutralizesFormulaPrefixesAfterLeadingWhitespace() {
        assertEquals("\"'=1+1\"", encodeResellerCsvCell("=1+1"))
        assertEquals("\"'  =1+1\"", encodeResellerCsvCell("  =1+1"))
        assertEquals("\"'@SUM(A1:A2)\"", encodeResellerCsvCell("@SUM(A1:A2)"))
        assertEquals("\"'+cmd|' /C calc'!A0\"", encodeResellerCsvCell("+cmd|' /C calc'!A0"))
        assertEquals("\"'-cmd|' /C calc'!A0\"", encodeResellerCsvCell("-cmd|' /C calc'!A0"))
    }

    @Test
    fun neutralizesLeadingControlCharacters() {
        assertEquals("\"'\t=1+1\"", encodeResellerCsvCell("\t=1+1"))
        assertEquals("\"'\r=1+1\"", encodeResellerCsvCell("\r=1+1"))
    }

    @Test
    fun preservesNegativeNumericValuesAsTextWithoutTreatingThemAsFormula() {
        // CSV export receives typed financial values as BigDecimal; their textual
        // representation is not a formula expression when it starts with a digit.
        assertEquals("\"-12.50\"", encodeResellerCsvCell("-12.50"))
    }
}
