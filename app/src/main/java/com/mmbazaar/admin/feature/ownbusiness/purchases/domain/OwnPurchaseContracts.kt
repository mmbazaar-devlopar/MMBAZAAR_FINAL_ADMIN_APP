package com.mmbazaar.admin.feature.ownbusiness.purchases.domain

import java.math.BigDecimal
import com.mmbazaar.admin.integration.ownbusiness.cost.OwnProductCostEvidenceProvider
import com.mmbazaar.admin.integration.ownbusiness.cost.OwnProductCostEvidenceSnapshot

data class OwnPurchaseRequest(
    val productId: String,
    val quantity: Int,
    val unitCost: BigDecimal,
    val vendorName: String,
    val invoiceRef: String = "",
    val note: String = ""
)

object OwnPurchasePolicy {
    private val MAX_UNIT_COST = BigDecimal("9999999999.99")
    private val MAX_TOTAL_COST = BigDecimal("999999999999.99")

    fun normalize(request: OwnPurchaseRequest): OwnPurchaseRequest {
        require(request.productId.isNotBlank()) { "পণ্য নির্বাচন করুন।" }
        require(request.quantity > 0) { "ক্রয়ের পরিমাণ শূন্যের বেশি হতে হবে।" }
        require(request.unitCost >= BigDecimal.ZERO) { "একক ক্রয়মূল্য ঋণাত্মক হতে পারবে না।" }
        val unitCost = request.unitCost.setScale(2, java.math.RoundingMode.HALF_UP)
        require(unitCost <= MAX_UNIT_COST) {
            "একক ক্রয়মূল্য নির্ধারিত সীমার মধ্যে হতে হবে।"
        }
        require(unitCost.multiply(BigDecimal.valueOf(request.quantity.toLong())) <= MAX_TOTAL_COST) {
            "মোট ক্রয়মূল্য নির্ধারিত সীমার বেশি।"
        }
        val vendor = request.vendorName.trim()
        require(vendor.isNotEmpty() && vendor.length <= 200) {
            "সরবরাহকারীর নাম লিখুন (সর্বোচ্চ ২০০ অক্ষর)।"
        }
        val invoice = request.invoiceRef.trim()
        val note = request.note.trim()
        require(invoice.length <= 200 && note.length <= 2000) {
            "ইনভয়েস বা নোট নির্ধারিত সীমার বেশি।"
        }
        return request.copy(
            unitCost = unitCost,
            vendorName = vendor,
            invoiceRef = invoice,
            note = note
        )
    }
}

data class OwnPurchaseRecord(
    val id: String,
    val productId: String,
    val productTitle: String,
    val quantity: Int,
    val unitCost: BigDecimal,
    val totalCost: BigDecimal,
    val vendorName: String,
    val invoiceRef: String,
    val note: String,
    val createdAt: String
)

typealias OwnProductCostEvidence = OwnProductCostEvidenceSnapshot

/** The server may have committed the purchase even though the client did not receive a usable result. */
class OwnPurchaseOutcomeUnknownException(cause: Throwable? = null) :
    Exception("Purchase outcome is unknown; reconcile the ledger before retrying.", cause)

interface OwnPurchaseRepository : OwnProductCostEvidenceProvider {
    suspend fun recordPurchase(request: OwnPurchaseRequest): String
    suspend fun fetchHistory(offset: Int = 0, limit: Int = 100): List<OwnPurchaseRecord>
}
