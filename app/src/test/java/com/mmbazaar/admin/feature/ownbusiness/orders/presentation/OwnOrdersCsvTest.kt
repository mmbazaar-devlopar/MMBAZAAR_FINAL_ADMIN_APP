package com.mmbazaar.admin.feature.ownbusiness.orders.presentation

import org.junit.Assert.assertEquals
import org.junit.Test

class OwnOrdersCsvTest {
    @Test fun quotesCsvFieldsAndEscapesEmbeddedQuotes() {
        assertEquals("\"Customer, \"\"A\"\"\"", OwnOrdersCsv.cell("Customer, \"A\""))
    }

    @Test fun prefixesSpreadsheetFormulaTriggers() {
        listOf("=1+1", "+SUM(A1:A2)", "-1+2", "@SUM(A1)", "  =1+1", "\t@SUM(A1)")
            .forEach { value ->
                assertEquals("\"'$value\"", OwnOrdersCsv.cell(value))
            }
    }

    @Test fun leavesOrdinaryTextAndNumericCellsUnchanged() {
        assertEquals("\"Dhaka North\"", OwnOrdersCsv.cell("Dhaka North"))
        assertEquals("\"-125.50\"", OwnOrdersCsv.cell("-125.50", protectFormula = false))
    }

    @Test fun preservesEmptyAndWhitespaceOnlyCells() {
        assertEquals("\"\"", OwnOrdersCsv.cell(""))
        assertEquals("\"   \"", OwnOrdersCsv.cell("   "))
    }
}
