package com.mmbazaar.admin.feature.supplier.domain

import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupplierFinanceAgingReportTest {
    @Test
    fun agingUsesConfirmedDueDateAndOnlyOutstandingConfirmedReceivables() {
        val snapshot = SupplierFinanceSnapshot(
            suppliers = listOf(profile("supplier-1", "Supplier One")),
            candidates = emptyList(),
            earnedProfits = listOf(
                profit("p30", "supplier-1", "30", "2026-11-30", true),
                profit("p31", "supplier-1", "31", "2026-11-29", true),
                profit("p61", "supplier-1", "61", "2026-10-30", true),
                profit("p91", "supplier-1", "91", "2026-09-30", true),
                profit("pending", "supplier-1", "9", "2026-10-01", false),
                profit("paid", "supplier-1", "10", "2026-11-01", true)
            ),
            remittances = emptyList(),
            allocations = listOf(
                SupplierRemittanceAllocation("a1", "r1", "paid", BigDecimal("10"), "2026-11-02")
            ),
            deliveryExpenses = emptyList()
        )

        val rows = SupplierFinanceAgingReport.agingRows(snapshot, LocalDate.parse("2026-12-30"))

        assertEquals(4, rows.size)
        assertEquals(
            listOf(
                SupplierReceivableAgeBucket.OVER_90,
                SupplierReceivableAgeBucket.DAYS_61_90,
                SupplierReceivableAgeBucket.DAYS_31_60,
                SupplierReceivableAgeBucket.DAYS_0_30
            ),
            rows.map { it.bucket }
        )
        assertEquals(BigDecimal("31"), SupplierFinanceAgingReport.agingTotals(rows)[SupplierReceivableAgeBucket.DAYS_31_60])
        assertFalse(rows.any { it.earnedProfitId == "pending" || it.earnedProfitId == "paid" })
    }

    @Test
    fun invalidConfirmationDateIsKeptInUndatedBucketRatherThanDropped() {
        val snapshot = snapshot(profit("undated", "supplier-1", "12", "not-a-date", true))
        val rows = SupplierFinanceAgingReport.agingRows(snapshot, LocalDate.parse("2026-12-30"))
        assertEquals(1, rows.size)
        assertEquals(SupplierReceivableAgeBucket.UNDATED, rows.single().bucket)
        assertEquals(null, rows.single().ageDays)
    }

    @Test
    fun statementContainsDistinctLedgerRowsAndNeutralizesFormulaText() {
        val snapshot = SupplierFinanceSnapshot(
            suppliers = listOf(profile("supplier-1", "Supplier")),
            candidates = emptyList(),
            earnedProfits = listOf(profit("p1", "supplier-1", "25", "2026-12-01", true)),
            remittances = listOf(SupplierRemittance("r1", "supplier-1", BigDecimal("10"), "bkash", "=CMD()", "", "2026-12-10")),
            allocations = listOf(SupplierRemittanceAllocation("a1", "r1", "p1", BigDecimal("10"), "2026-12-11")),
            deliveryExpenses = listOf(SupplierDeliveryExpense("d1", "supplier-1", "order-1", BigDecimal("3"), "cash", "", "", "2026-12-12"))
        )

        val csv = SupplierFinanceAgingReport.statementCsv(snapshot)

        assertTrue(csv.contains("EARNED_PROFIT"))
        assertTrue(csv.contains("REMITTANCE"))
        assertTrue(csv.contains("REMITTANCE_ALLOCATION"))
        assertTrue(csv.contains("DELIVERY_EXPENSE"))
        assertTrue(csv.contains("\"'=CMD()\""))
        assertFalse(csv.contains("SUPPLIER_COD_AS_CASH"))
    }

    @Test
    fun statementNeutralizesFormulaAfterControlOrBomPrefix() {
        val snapshot = SupplierFinanceSnapshot(
            suppliers = listOf(profile("supplier-1", "\u0001=HYPERLINK(\"https://example.invalid\",\"x\")")),
            candidates = emptyList(),
            earnedProfits = emptyList(),
            remittances = listOf(
                SupplierRemittance("r1", "supplier-1", BigDecimal("1"), "manual", "", "\uFEFF+SUM(1,1)", "2026-12-10")
            ),
            allocations = emptyList(),
            deliveryExpenses = emptyList()
        )

        val csv = SupplierFinanceAgingReport.statementCsv(snapshot)

        assertTrue(csv.contains("\"'\u0001=HYPERLINK("))
        assertTrue(csv.contains("\"'\uFEFF+SUM(1,1)\""))
    }
    private fun snapshot(profit: SupplierEarnedProfit) = SupplierFinanceSnapshot(
        listOf(profile("supplier-1", "Supplier")), emptyList(), listOf(profit),
        emptyList(), emptyList(), emptyList()
    )

    private fun profit(id: String, supplierId: String, amount: String, date: String, confirmed: Boolean) =
        SupplierEarnedProfit(id, supplierId, "order-$id", 0, "agreement", null, BigDecimal(amount), confirmed, date, date)

    private fun profile(id: String, name: String) = SupplierProfile(
        id, name, "", "", "", "", "manual", "configured", "manual", 0.0,
        "unconfigured", "unconfigured", false
    )
}
