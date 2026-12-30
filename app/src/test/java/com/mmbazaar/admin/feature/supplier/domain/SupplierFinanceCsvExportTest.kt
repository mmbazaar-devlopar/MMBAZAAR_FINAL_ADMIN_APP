package com.mmbazaar.admin.feature.supplier.domain

import java.math.BigDecimal
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupplierFinanceCsvExportTest {
    @Test
    fun exportKeepsFinanceLedgersSeparateAndExcludesSupplierCod() {
        val snapshot = SupplierFinanceSnapshot(
            suppliers = emptyList(),
            candidates = emptyList(),
            earnedProfits = listOf(
                SupplierEarnedProfit("profit-1", "supplier-1", "order-1", 0, "supplier agreement", BigDecimal("5"), BigDecimal("25.00"), true, "2026-12-30", "2026-12-29")
            ),
            remittances = listOf(
                SupplierRemittance("remit-1", "supplier-1", BigDecimal("10.00"), "bkash", "TX-1", "received", "2026-12-30")
            ),
            allocations = listOf(
                SupplierRemittanceAllocation("allocation-1", "remit-1", "profit-1", BigDecimal("10.00"), "2026-12-30")
            ),
            deliveryExpenses = listOf(
                SupplierDeliveryExpense("expense-1", "supplier-1", "order-1", BigDecimal("3.00"), "cash", "EXP-1", "courier", "2026-12-30")
            )
        )

        val csv = SupplierFinanceCsvExport.toCsv(snapshot)

        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("EARNED_PROFIT"))
        assertTrue(csv.contains("REMITTANCE"))
        assertTrue(csv.contains("REMITTANCE_ALLOCATION"))
        assertTrue(csv.contains("DELIVERY_EXPENSE"))
        assertTrue(csv.contains("25.00"))
        assertTrue(csv.contains("10.00"))
        assertTrue(csv.contains("15.00"))
        assertTrue(csv.contains("Supplier COD excluded"))
        assertFalse(csv.contains("SUPPLIER_COD_AS_CASH"))
    }

    @Test
    fun exportNeutralizesFormulaLeadingTextAndQuotesCsvFields() {
        val snapshot = SupplierFinanceSnapshot(
            suppliers = emptyList(),
            candidates = emptyList(),
            earnedProfits = emptyList(),
            remittances = listOf(
                SupplierRemittance("remit-2", "supplier-2", BigDecimal("1.00"), "cash", "TX-2", "=HYPERLINK(\"https://example.invalid\",\"click\")", "2026-12-30")
            ),
            allocations = emptyList(),
            deliveryExpenses = emptyList()
        )

        val csv = SupplierFinanceCsvExport.toCsv(snapshot)

        assertTrue(csv.contains("'=HYPERLINK("))
        assertTrue(csv.contains("\"\"https://example.invalid\"\""))
    }

    @Test
    fun exportNeutralizesFormulaAfterLeadingWhitespace() {
        val snapshot = SupplierFinanceSnapshot(
            suppliers = emptyList(),
            candidates = emptyList(),
            earnedProfits = emptyList(),
            remittances = listOf(
                SupplierRemittance("remit-3", "supplier-3", BigDecimal("1.00"), "cash", "TX-3", "\t@SUM(1,1)", "2026-12-30")
            ),
            allocations = emptyList(),
            deliveryExpenses = emptyList()
        )

        val csv = SupplierFinanceCsvExport.toCsv(snapshot)

        assertTrue(csv.contains("'\t@SUM(1,1)"))
    }
}