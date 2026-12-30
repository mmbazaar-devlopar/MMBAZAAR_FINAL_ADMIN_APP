package com.mmbazaar.admin.feature.supplier.domain

import java.math.BigDecimal

data class SupplierFinanceCandidate(
    val supplierId: String,
    val supplierName: String,
    val orderId: String,
    val itemIndex: Int,
    val productTitle: String,
    val quantity: Int,
    val orderCreatedAt: String,
    val itemSnapshotJson: String
)

data class SupplierEarnedProfit(
    val id: String,
    val supplierId: String,
    val orderId: String,
    val itemIndex: Int,
    val commissionBasis: String,
    val commissionRate: BigDecimal?,
    val commissionAmount: BigDecimal,
    val dueConfirmed: Boolean,
    val confirmedAt: String,
    val createdAt: String
)

data class SupplierRemittance(
    val id: String,
    val supplierId: String,
    val amount: BigDecimal,
    val method: String,
    val transactionRef: String,
    val note: String,
    val receivedAt: String
)

data class SupplierRemittanceAllocation(
    val id: String,
    val remittanceId: String,
    val earnedProfitId: String,
    val amount: BigDecimal,
    val allocatedAt: String
)

data class SupplierDeliveryExpense(
    val id: String,
    val supplierId: String,
    val orderId: String,
    val amount: BigDecimal,
    val method: String,
    val transactionRef: String,
    val note: String,
    val paidAt: String
)

data class SupplierFinanceSnapshot(
    val suppliers: List<SupplierProfile>,
    val candidates: List<SupplierFinanceCandidate>,
    val earnedProfits: List<SupplierEarnedProfit>,
    val remittances: List<SupplierRemittance>,
    val allocations: List<SupplierRemittanceAllocation>,
    val deliveryExpenses: List<SupplierDeliveryExpense>
) {
    fun allocatedToProfit(profitId: String): BigDecimal =
        allocations.filter { it.earnedProfitId == profitId }.fold(BigDecimal.ZERO) { total, row -> total + row.amount }

    fun outstandingForProfit(profit: SupplierEarnedProfit): BigDecimal =
        (profit.commissionAmount - allocatedToProfit(profit.id)).max(BigDecimal.ZERO)

    fun allocatedFromRemittance(remittanceId: String): BigDecimal =
        allocations.filter { it.remittanceId == remittanceId }.fold(BigDecimal.ZERO) { total, row -> total + row.amount }

    fun unallocatedForRemittance(remittance: SupplierRemittance): BigDecimal =
        (remittance.amount - allocatedFromRemittance(remittance.id)).max(BigDecimal.ZERO)

    val confirmedEarnedProfit: BigDecimal
        get() = earnedProfits.filter { it.dueConfirmed }.fold(BigDecimal.ZERO) { total, row -> total + row.commissionAmount }

    val cashReceived: BigDecimal
        get() = remittances.fold(BigDecimal.ZERO) { total, row -> total + row.amount }

    val allocatedRemittance: BigDecimal
        get() = allocations.fold(BigDecimal.ZERO) { total, row -> total + row.amount }

    val outstandingReceivable: BigDecimal
        get() = earnedProfits.filter { it.dueConfirmed }
            .fold(BigDecimal.ZERO) { total, row -> total + outstandingForProfit(row) }

    val unallocatedRemittance: BigDecimal
        get() = remittances.fold(BigDecimal.ZERO) { total, row -> total + unallocatedForRemittance(row) }

    val deliveryExpenseTotal: BigDecimal
        get() = deliveryExpenses.fold(BigDecimal.ZERO) { total, row -> total + row.amount }
}


data class SupplierRemittanceEvidence(
    val evidenceId: String,
    val remittanceId: String,
    val supplierId: String,
    val evidenceType: String,
    val fileName: String,
    val mimeType: String,
    val byteSize: Long,
    val sha256: String,
    val storageObjectPath: String,
    val note: String,
    val verifiedAt: String,
    val uploadedBy: String,
    val createdAt: String
)

interface SupplierFinanceRepository {
    suspend fun fetchSnapshot(): SupplierFinanceSnapshot
    suspend fun confirmEarnedProfit(candidate: SupplierFinanceCandidate, basis: String, rate: BigDecimal?, amount: BigDecimal)
    suspend fun recordRemittance(supplierId: String, amount: BigDecimal, method: String, transactionRef: String, note: String)
    suspend fun recordRemittanceIdempotent(
        requestId: String,
        supplierId: String,
        amount: BigDecimal,
        method: String,
        transactionRef: String,
        note: String
    ) {
        recordRemittance(supplierId, amount, method, transactionRef, note)
    }
    suspend fun fetchRemittanceEvidence(remittanceId: String): List<SupplierRemittanceEvidence> = emptyList()
    suspend fun uploadRemittanceEvidence(
        remittanceId: String,
        supplierId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        evidenceType: String,
        note: String
    ): SupplierRemittanceEvidence {
        throw UnsupportedOperationException("Supplier remittance evidence upload is not supported by this repository.")
    }
    suspend fun createRemittanceEvidenceSignedUrl(objectPath: String): String {
        throw UnsupportedOperationException("Supplier remittance evidence preview is not supported by this repository.")
    }
    suspend fun allocateRemittance(remittanceId: String, earnedProfitId: String, amount: BigDecimal)
    suspend fun recordDeliveryExpense(
        supplierId: String,
        orderId: String,
        amount: BigDecimal,
        paymentMethod: String,
        transactionReference: String,
        note: String
    ) {
        throw UnsupportedOperationException("Supplier delivery expense recording is not supported by this repository.")
    }
}
