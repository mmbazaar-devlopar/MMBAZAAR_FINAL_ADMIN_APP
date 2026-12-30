package com.mmbazaar.admin.feature.resellerbusiness.settlement.domain

import java.math.BigDecimal

data class ResellerSettlementReseller(
    val resellerId: String,
    val businessName: String,
    val phone: String,
    val unconfirmedMarginSnapshotTotal: BigDecimal,
    val confirmedPayableTotal: BigDecimal,
    val allocatedToConfirmedPayables: BigDecimal,
    val outstandingConfirmedPayable: BigDecimal,
    val overallocatedConfirmedPayable: BigDecimal,
    val payoutRecordedTotal: BigDecimal,
    val payoutUnallocatedTotal: BigDecimal,
    val payableRecordCount: Int,
    val payoutRecordCount: Int
)

data class ResellerSettlementPayable(
    val id: String,
    val orderId: String,
    val resellerId: String,
    val marginSnapshotAmount: BigDecimal,
    val payableConfirmed: Boolean,
    val payableConfirmedAt: String,
    val note: String,
    val createdAt: String,
    val allocatedAmount: BigDecimal,
    val remainingAmount: BigDecimal
)

data class ResellerSettlementPayout(
    val id: String,
    val resellerId: String,
    val amount: BigDecimal,
    val method: String,
    val transactionReference: String,
    val paidAt: String,
    val note: String,
    val allocatedAmount: BigDecimal,
    val unallocatedAmount: BigDecimal
)

data class ResellerSettlementOverview(
    val resellers: List<ResellerSettlementReseller>,
    val payables: List<ResellerSettlementPayable>,
    val payouts: List<ResellerSettlementPayout>,
    val payableRecordCount: Int,
    val payoutRecordCount: Int,
    val payablesTruncated: Boolean,
    val payoutsTruncated: Boolean,
    val generatedAt: String
) {
    val confirmedPayableTotal: BigDecimal
        get() = resellers.fold(BigDecimal.ZERO) { sum, row -> sum.add(row.confirmedPayableTotal) }
    val outstandingConfirmedPayableTotal: BigDecimal
        get() = resellers.fold(BigDecimal.ZERO) { sum, row -> sum.add(row.outstandingConfirmedPayable) }
    val payoutRecordedTotal: BigDecimal
        get() = resellers.fold(BigDecimal.ZERO) { sum, row -> sum.add(row.payoutRecordedTotal) }
}
