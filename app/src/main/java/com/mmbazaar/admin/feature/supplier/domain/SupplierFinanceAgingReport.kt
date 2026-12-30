package com.mmbazaar.admin.feature.supplier.domain

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeParseException

enum class SupplierReceivableAgeBucket(val label: String) {
    DAYS_0_30("0-30 days"),
    DAYS_31_60("31-60 days"),
    DAYS_61_90("61-90 days"),
    OVER_90("Over 90 days"),
    UNDATED("Undated")
}

data class SupplierReceivableAgingRow(
    val supplierId: String,
    val supplierName: String,
    val earnedProfitId: String,
    val orderId: String,
    val confirmedAt: String,
    val ageDays: Long?,
    val bucket: SupplierReceivableAgeBucket,
    val originalAmount: BigDecimal,
    val allocatedAmount: BigDecimal,
    val outstandingAmount: BigDecimal
)

object SupplierFinanceAgingReport {
    fun agingRows(
        snapshot: SupplierFinanceSnapshot,
        asOf: LocalDate,
        zoneId: ZoneId = ZoneId.of("Asia/Dhaka")
    ): List<SupplierReceivableAgingRow> {
        val supplierNames = snapshot.suppliers.associate { it.id to it.name }
        return snapshot.earnedProfits.asSequence()
            .filter { it.dueConfirmed }
            .mapNotNull { profit ->
                val outstanding = snapshot.outstandingForProfit(profit)
                if (outstanding <= BigDecimal.ZERO) return@mapNotNull null
                val confirmedAt = profit.confirmedAt.ifBlank { profit.createdAt }
                val dueDate = parseDate(confirmedAt, zoneId)
                val ageDays = dueDate?.let { java.time.temporal.ChronoUnit.DAYS.between(it, asOf).coerceAtLeast(0) }
                SupplierReceivableAgingRow(
                    supplierId = profit.supplierId,
                    supplierName = supplierNames[profit.supplierId] ?: profit.supplierId,
                    earnedProfitId = profit.id,
                    orderId = profit.orderId,
                    confirmedAt = confirmedAt,
                    ageDays = ageDays,
                    bucket = when {
                        ageDays == null -> SupplierReceivableAgeBucket.UNDATED
                        ageDays <= 30 -> SupplierReceivableAgeBucket.DAYS_0_30
                        ageDays <= 60 -> SupplierReceivableAgeBucket.DAYS_31_60
                        ageDays <= 90 -> SupplierReceivableAgeBucket.DAYS_61_90
                        else -> SupplierReceivableAgeBucket.OVER_90
                    },
                    originalAmount = profit.commissionAmount,
                    allocatedAmount = profit.commissionAmount - outstanding,
                    outstandingAmount = outstanding
                )
            }
            .sortedWith(compareByDescending<SupplierReceivableAgingRow> { it.ageDays ?: -1L }.thenBy { it.supplierName })
            .toList()
    }

    fun agingTotals(rows: List<SupplierReceivableAgingRow>): Map<SupplierReceivableAgeBucket, BigDecimal> =
        SupplierReceivableAgeBucket.entries.associateWith { bucket ->
            rows.filter { it.bucket == bucket }.fold(BigDecimal.ZERO) { total, row -> total + row.outstandingAmount }
        }

    fun statementCsv(snapshot: SupplierFinanceSnapshot): String {
        val supplierNames = snapshot.suppliers.associate { it.id to it.name }
        val rows = mutableListOf(
            listOf("Record Type", "Supplier", "Order ID", "Record ID", "Date", "Amount (BDT)", "Allocated (BDT)", "Outstanding (BDT)", "Method / Status", "Reference / Note")
        )
        snapshot.earnedProfits.forEach { profit ->
            val outstanding = if (profit.dueConfirmed) snapshot.outstandingForProfit(profit) else BigDecimal.ZERO
            rows += listOf(
                "EARNED_PROFIT", supplierNames[profit.supplierId] ?: profit.supplierId, profit.orderId,
                profit.id, profit.confirmedAt.ifBlank { profit.createdAt }, profit.commissionAmount.toPlainString(),
                (profit.commissionAmount - outstanding).toPlainString(), outstanding.toPlainString(),
                if (profit.dueConfirmed) "DUE_CONFIRMED" else "PENDING_CONFIRMATION",
                "Basis: ${profit.commissionBasis}; rate: ${profit.commissionRate?.toPlainString() ?: "not recorded"}"
            )
        }
        snapshot.remittances.forEach { remittance ->
            rows += listOf(
                "REMITTANCE", supplierNames[remittance.supplierId] ?: remittance.supplierId, "",
                remittance.id, remittance.receivedAt, remittance.amount.toPlainString(),
                snapshot.allocatedFromRemittance(remittance.id).toPlainString(),
                snapshot.unallocatedForRemittance(remittance).toPlainString(), remittance.method,
                listOf(remittance.transactionRef, remittance.note).filter(String::isNotBlank).joinToString(" | ")
            )
        }
        snapshot.allocations.forEach { allocation ->
            rows += listOf(
                "REMITTANCE_ALLOCATION", "", "", allocation.id, allocation.allocatedAt,
                allocation.amount.toPlainString(), allocation.amount.toPlainString(), "0",
                "ALLOCATED", "Profit: ${allocation.earnedProfitId}; remittance: ${allocation.remittanceId}"
            )
        }
        snapshot.deliveryExpenses.forEach { expense ->
            rows += listOf(
                "DELIVERY_EXPENSE", supplierNames[expense.supplierId] ?: expense.supplierId,
                expense.orderId, expense.id, expense.paidAt, expense.amount.toPlainString(), "0", "0",
                expense.method, listOf(expense.transactionRef, expense.note).filter(String::isNotBlank).joinToString(" | ")
            )
        }
        return "\uFEFF" + rows.joinToString("\r\n") { row ->
            row.joinToString(",") { csvCell(it) }
        } + "\r\n"
    }

    private fun parseDate(value: String, zoneId: ZoneId): LocalDate? {
        if (value.isBlank()) return null
        return try {
            Instant.parse(value).atZone(zoneId).toLocalDate()
        } catch (_: DateTimeParseException) {
            try {
                OffsetDateTime.parse(value).atZoneSameInstant(zoneId).toLocalDate()
            } catch (_: DateTimeParseException) {
                try {
                    LocalDate.parse(value.take(10))
                } catch (_: DateTimeParseException) {
                    null
                }
            }
        }
    }

    private fun csvCell(value: String): String {
        val firstMeaningful = value.firstOrNull {
            !it.isWhitespace() && !it.isISOControl() && it != '\uFEFF'
        }
        val safe = if (firstMeaningful != null && firstMeaningful in setOf('=', '+', '-', '@')) "'$value" else value
        return "\"${safe.replace("\"", "\"\"")}\""
    }
}
