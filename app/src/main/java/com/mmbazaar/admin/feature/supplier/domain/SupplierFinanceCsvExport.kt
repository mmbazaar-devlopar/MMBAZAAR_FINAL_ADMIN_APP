package com.mmbazaar.admin.feature.supplier.domain

/**
 * Creates a spreadsheet-safe, auditable export from the Supplier-owned finance snapshot.
 * Supplier-held customer COD is intentionally absent: it is not MM BAZAAR cash or revenue.
 */
object SupplierFinanceCsvExport {
    fun toCsv(snapshot: SupplierFinanceSnapshot): String {
        val supplierNames = snapshot.suppliers.associate { it.id to it.name }
        val rows = mutableListOf<List<String>>()
        rows += listOf("Record Type", "Supplier", "Order ID", "Reference ID", "Status / Method", "Amount (BDT)", "Allocated (BDT)", "Outstanding / Unallocated (BDT)", "Commission Basis", "Commission Rate", "Timestamp", "Note")
        rows += listOf("SUMMARY", "", "", "", "Confirmed Earned Profit", snapshot.confirmedEarnedProfit.toPlainString(), "", "", "", "", "", "Supplier COD excluded; actual remittance is not recognized as new profit.")
        rows += listOf("SUMMARY", "", "", "", "Actual Remittance / Cash Received", snapshot.cashReceived.toPlainString(), snapshot.allocatedRemittance.toPlainString(), snapshot.unallocatedRemittance.toPlainString(), "", "", "", "")
        rows += listOf("SUMMARY", "", "", "", "Supplier Receivable", snapshot.outstandingReceivable.toPlainString(), "", "", "", "", "", "")
        rows += listOf("SUMMARY", "", "", "", "Supplier Delivery Expense", snapshot.deliveryExpenseTotal.toPlainString(), "", "", "", "", "", "")

        snapshot.earnedProfits.forEach { profit ->
            val allocated = snapshot.allocatedToProfit(profit.id)
            rows += listOf("EARNED_PROFIT", supplierNames[profit.supplierId] ?: profit.supplierId, profit.orderId, profit.id, if (profit.dueConfirmed) "DUE_CONFIRMED" else "PENDING_CONFIRMATION", profit.commissionAmount.toPlainString(), allocated.toPlainString(), snapshot.outstandingForProfit(profit).toPlainString(), profit.commissionBasis, profit.commissionRate?.toPlainString().orEmpty(), profit.confirmedAt.ifBlank { profit.createdAt }, "")
        }
        snapshot.remittances.forEach { remittance ->
            rows += listOf("REMITTANCE", supplierNames[remittance.supplierId] ?: remittance.supplierId, "", remittance.id, remittance.method, remittance.amount.toPlainString(), snapshot.allocatedFromRemittance(remittance.id).toPlainString(), snapshot.unallocatedForRemittance(remittance).toPlainString(), "", "", remittance.receivedAt, listOf(remittance.transactionRef, remittance.note).filter(String::isNotBlank).joinToString(" | "))
        }
        snapshot.allocations.forEach { allocation ->
            rows += listOf("REMITTANCE_ALLOCATION", "", "", allocation.id, "", allocation.amount.toPlainString(), "", "", allocation.earnedProfitId, allocation.remittanceId, allocation.allocatedAt, "")
        }
        snapshot.deliveryExpenses.forEach { expense ->
            rows += listOf("DELIVERY_EXPENSE", supplierNames[expense.supplierId] ?: expense.supplierId, expense.orderId, expense.id, expense.method, expense.amount.toPlainString(), "", "", "", "", expense.paidAt, listOf(expense.transactionRef, expense.note).filter(String::isNotBlank).joinToString(" | "))
        }
        return "\uFEFF" + rows.joinToString("\r\n") { row -> row.joinToString(",") { value -> csvCell(value) } } + "\r\n"
    }

    private fun csvCell(value: String): String {
        val firstMeaningful = value.firstOrNull { !it.isWhitespace() }
        val safe = if (firstMeaningful != null && firstMeaningful in FORMULA_PREFIXES) "'$value" else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }

    private val FORMULA_PREFIXES = setOf('=', '+', '-', '@')
}