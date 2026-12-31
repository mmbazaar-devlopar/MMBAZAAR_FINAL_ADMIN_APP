package com.mmbazaar.admin.feature.ownbusiness.purchases.domain

import java.math.BigDecimal

data class OwnProcurementVendor(
    val id: String,
    val vendorCode: String,
    val legalName: String,
    val displayName: String,
    val contactName: String,
    val phone: String,
    val email: String,
    val address: String,
    val paymentTermsDays: Int,
    val minimumOrderValue: BigDecimal,
    val leadTimeDays: Int,
    val status: String
)

data class OwnProcurementLineInput(
    val productId: String,
    val quantity: Int,
    val unitCost: BigDecimal? = null,
    val note: String = ""
)

data class OwnProcurementRequisitionInput(
    val lines: List<OwnProcurementLineInput>,
    val reason: String,
    val priority: String = "normal",
    val requiredBy: String? = null
)

data class OwnProcurementOrderInput(
    val requisitionId: String,
    val vendorId: String,
    val lines: List<OwnProcurementLineInput>,
    val expectedAt: String? = null,
    val freightCost: BigDecimal = BigDecimal.ZERO,
    val handlingCost: BigDecimal = BigDecimal.ZERO,
    val otherCost: BigDecimal = BigDecimal.ZERO,
    val notes: String = ""
)

data class OwnProcurementReceiptLineInput(
    val purchaseOrderItemId: String,
    val receivedQuantity: Int
)

data class OwnProcurementInspectionLineInput(
    val receiptItemId: String,
    val acceptedQuantity: Int,
    val rejectedQuantity: Int,
    val note: String = ""
)

data class OwnProcurementOverview(
    val activeVendorCount: Int,
    val pendingRequisitionCount: Int,
    val openPurchaseOrderCount: Int,
    val pendingInspectionCount: Int,
    val recentRequisitions: List<OwnProcurementSummaryRow>,
    val recentPurchaseOrders: List<OwnProcurementSummaryRow>,
    val recentReceipts: List<OwnProcurementSummaryRow>
)

data class OwnProcurementSummaryRow(
    val id: String,
    val reference: String,
    val status: String,
    val description: String,
    val amount: BigDecimal = BigDecimal.ZERO,
    val createdAt: String = ""
)

interface OwnProcurementRepository {
    suspend fun fetchOverview(): OwnProcurementOverview
    suspend fun fetchVendors(): List<OwnProcurementVendor>
    suspend fun saveVendor(vendor: OwnProcurementVendorDraft): String
    suspend fun createRequisition(input: OwnProcurementRequisitionInput): String
    suspend fun reviewRequisition(id: String, approved: Boolean, approvedLines: List<OwnProcurementLineInput>, note: String)
    suspend fun issuePurchaseOrder(input: OwnProcurementOrderInput): String
    suspend fun receivePurchaseOrder(id: String, lines: List<OwnProcurementReceiptLineInput>, deliveryReference: String, note: String): String
    suspend fun inspectReceipt(id: String, lines: List<OwnProcurementInspectionLineInput>, note: String)
    suspend fun registerSupplierInvoice(input: OwnSupplierInvoiceInput): String
}

data class OwnProcurementVendorDraft(
    val id: String? = null,
    val legalName: String,
    val displayName: String = "",
    val contactName: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val paymentTermsDays: Int = 0,
    val minimumOrderValue: BigDecimal = BigDecimal.ZERO,
    val leadTimeDays: Int = 0,
    val notes: String = ""
)

data class OwnSupplierInvoiceLineInput(
    val purchaseOrderItemId: String,
    val productId: String,
    val quantity: Int,
    val unitCost: BigDecimal
)

data class OwnSupplierInvoiceInput(
    val vendorId: String,
    val purchaseOrderId: String,
    val invoiceNumber: String,
    val invoiceDate: String,
    val dueDate: String? = null,
    val freightCost: BigDecimal = BigDecimal.ZERO,
    val taxAmount: BigDecimal = BigDecimal.ZERO,
    val lines: List<OwnSupplierInvoiceLineInput>,
    val vendorReference: String = "",
    val note: String = ""
)
