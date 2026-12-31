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

data class ResellerSettlementDisputeEvent(
    val id: String,
    val eventType: String,
    val previousStatus: String,
    val newStatus: String,
    val note: String,
    val actorId: String,
    val createdAt: String
)

data class ResellerSettlementDispute(
    val id: String,
    val resellerId: String,
    val resellerName: String,
    val payableId: String,
    val payoutId: String,
    val subject: String,
    val description: String,
    val status: String,
    val resolutionNote: String,
    val submittedBy: String,
    val reviewedBy: String,
    val reviewedAt: String,
    val createdAt: String,
    val events: List<ResellerSettlementDisputeEvent>,
    val archivedAt: String = "",
    val archivedBy: String = "",
    val archiveReason: String = ""
)

data class ResellerSettlementDisputePage(
    val disputes: List<ResellerSettlementDispute>,
    val recordCount: Int,
    val truncated: Boolean,
    val generatedAt: String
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

data class ResellerPayoutEvidenceEvent(
    val id: String,
    val eventType: String,
    val previousStatus: String,
    val newStatus: String,
    val note: String,
    val actorId: String,
    val createdAt: String
)

data class ResellerPayoutEvidence(
    val id: String,
    val payoutId: String,
    val resellerId: String,
    val resellerName: String,
    val evidenceType: String,
    val referenceValue: String,
    val description: String,
    val storageObjectPath: String,
    val status: String,
    val submittedBy: String,
    val reviewedBy: String,
    val reviewedAt: String,
    val reviewNote: String,
    val createdAt: String,
    val events: List<ResellerPayoutEvidenceEvent>,
    val archivedAt: String = "",
    val archivedBy: String = "",
    val archiveReason: String = ""
)

data class ResellerPayoutEvidencePage(
    val evidence: List<ResellerPayoutEvidence>,
    val recordCount: Int,
    val truncated: Boolean,
    val generatedAt: String
)

data class ResellerSettlementStatementEntry(
    val entryAt: String,
    val entryType: String,
    val recordId: String,
    val reference: String,
    val amount: BigDecimal,
    val confirmed: Boolean,
    val allocatedAmount: BigDecimal,
    val description: String
)

data class ResellerSettlementStatement(
    val resellerId: String,
    val resellerName: String,
    val entries: List<ResellerSettlementStatementEntry>,
    val confirmedPayableTotal: BigDecimal,
    val recordedPayoutTotal: BigDecimal,
    val recordCount: Int,
    val generatedAt: String,
    val disclaimer: String
)


data class ResellerPayoutEvidenceReviewPolicy(
    val configured: Boolean,
    val reviewAfterDays: Int?,
    val reviewDueCount: Int,
    val updatedAt: String,
    val updatedBy: String,
    val changeReason: String,
    val generatedAt: String,
    val notice: String,
    val reviewQueue: List<ResellerPayoutEvidenceReviewQueueItem>,
    val reviewQueueOffset: Int = 0,
    val reviewQueueLimit: Int = 50,
    val reviewQueueHasMore: Boolean = false,
    val reviewStatusFilter: String = "all",
    val reviewSearch: String = "",
    val policyEvents: List<ResellerPayoutEvidenceReviewPolicyEvent> = emptyList()
)

data class ResellerPayoutEvidenceReviewQueueItem(
    val evidenceId: String,
    val payoutId: String,
    val resellerId: String,
    val resellerName: String,
    val evidenceType: String,
    val status: String,
    val createdAt: String,
    val ageDays: Int
)


data class ResellerPayoutEvidenceReviewPolicyEvent(
    val id: String,
    val previousReviewAfterDays: Int?,
    val newReviewAfterDays: Int,
    val reason: String,
    val actorId: String,
    val createdAt: String
)
