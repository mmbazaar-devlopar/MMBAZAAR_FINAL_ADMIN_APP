package com.mmbazaar.admin.feature.ownbusiness.purchases.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductDirectory
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.*
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseDestinationDirectory
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseDestinationOption
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnActiveBinDirectory
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnActiveBinOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnProcurementState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val permissionDenied: Boolean = false,
    val overview: OwnProcurementOverview? = null,
    val vendors: List<OwnProcurementVendor> = emptyList(),
    val products: List<OwnProduct> = emptyList(),
    val warehouseDestinations: List<OwnWarehouseDestinationOption> = emptyList(),
    val warehouseDestinationsLoading: Boolean = false,
    val warehouseDestinationsError: String? = null,
    val activeBins: List<OwnActiveBinOption> = emptyList(),
    val activeBinsLoading: Boolean = false,
    val activeBinsError: String? = null,
    val quotations: List<OwnVendorQuotationSummary> = emptyList(),
    val purchaseOrderDetail: OwnPurchaseOrderDetail? = null,
    val purchaseOrderReceiptHistoryLoading: Boolean = false,
    val purchaseOrderReceiptHistoryHasMore: Boolean = false,
    val purchaseOrderReceiptHistoryNextReceivedAt: String? = null,
    val purchaseOrderReceiptHistoryNextReceiptId: String? = null,
    val goodsReceiptDetail: OwnGoodsReceiptDetail? = null,
    val goodsReceiptDetailLoading: Boolean = false,
    val goodsReceiptAuditLoading: Boolean = false,
    val goodsReceiptAuditError: String? = null,
    val goodsReceiptPurchaseOrderDetail: OwnPurchaseOrderDetail? = null,
    val goodsReceiptPurchaseOrderError: String? = null,
    val requisitionDetail: OwnPurchaseRequisitionDetail? = null,
    val requisitionTimelineLoading: Boolean = false,
    val requisitionTimelineHasMore: Boolean = false,
    val requisitionTimelineNextOccurredAt: String? = null,
    val requisitionTimelineNextEventId: String? = null,
    val supplierInvoiceDetail: OwnSupplierInvoiceDetail? = null,
    val invoiceApprovalNeedsReconciliation: Boolean = false,
    val rfqDetail: OwnPurchaseRfqDetail? = null,
    val supplierPayables: List<OwnSupplierPayable> = emptyList(),
    val supplierDiscrepancies: List<OwnSupplierDiscrepancyRow> = emptyList(),
    val supplierDiscrepanciesLoading: Boolean = false,
    val supplierDiscrepanciesHasMore: Boolean = false,
    val supplierDiscrepanciesNextOffset: Int = 0,
    val supplierDiscrepanciesTotalCount: Int = 0,
    val supplierDiscrepanciesError: String? = null,
    val supplierClaims: List<OwnSupplierClaim> = emptyList(),
    val supplierClaimsLoading: Boolean = false,
    val supplierClaimsHasMore: Boolean = false,
    val supplierClaimsNextOffset: Int = 0,
    val supplierClaimsTotalCount: Int = 0,
    val supplierClaimsError: String? = null,
    val supplierClaimDetail: OwnSupplierClaimDetail? = null,
    val supplierClaimDetailLoading: Boolean = false,
    val supplierClaimDetailError: String? = null,
    val supplierDebitNotes: List<OwnSupplierDebitNote> = emptyList(),
    val supplierDebitNotesLoading: Boolean = false,
    val supplierDebitNotesHasMore: Boolean = false,
    val supplierDebitNotesNextOffset: Int = 0,
    val supplierDebitNotesTotalCount: Int = 0,
    val supplierDebitNotesError: String? = null,
    val supplierDebitNoteDetail: OwnSupplierDebitNoteDetail? = null,
    val supplierDebitNoteDetailLoading: Boolean = false,
    val supplierDebitNoteDetailError: String? = null,
    val supplierReturnCases: List<OwnSupplierReturnCase> = emptyList(),
    val supplierReturnCasesLoading: Boolean = false,
    val supplierReturnCasesHasMore: Boolean = false,
    val supplierReturnCasesNextOffset: Int = 0,
    val supplierReturnCasesTotalCount: Int = 0,
    val supplierReturnCasesError: String? = null,
    val supplierReturnCaseDetail: OwnSupplierReturnCaseDetail? = null,
    val supplierReturnCaseDetailLoading: Boolean = false,
    val supplierReturnCaseDetailError: String? = null,
    val supplierReplacementShipments: List<OwnSupplierReplacementShipment> = emptyList(),
    val supplierReplacementShipmentsLoading: Boolean = false,
    val supplierReplacementShipmentsHasMore: Boolean = false,
    val supplierReplacementShipmentsNextOffset: Int = 0,
    val supplierReplacementShipmentsTotalCount: Int = 0,
    val supplierReplacementShipmentsError: String? = null,
    val supplierReplacementShipmentDetail: OwnSupplierReplacementShipmentDetail? = null,
    val supplierReplacementShipmentDetailLoading: Boolean = false,
    val supplierReplacementShipmentDetailError: String? = null,
    val payablesLoading: Boolean = false,
    val payablesPermissionDenied: Boolean = false,
    val supplierPayableDetail: OwnSupplierPayableDetail? = null,
    val payableDetailLoading: Boolean = false,
    val payableDetailPermissionDenied: Boolean = false,
    val payableEvents: List<OwnSupplierPayableEvent> = emptyList(),
    val payableEventsLoading: Boolean = false,
    val payableEventsHasMore: Boolean = false,
    val payableEventsNextCreatedAt: String? = null,
    val payableEventsNextId: String? = null,
    val error: String? = null,
    val success: String? = null
)

class OwnProcurementController(
    private val repository: OwnProcurementRepository,
    private val productDirectory: OwnProductDirectory,
    private val warehouseDestinationDirectory: OwnWarehouseDestinationDirectory,
    private val activeBinDirectory: OwnActiveBinDirectory,
    private val scope: CoroutineScope
) {
    private var goodsReceiptDetailRequestSequence = 0L
    private var goodsReceiptAuditRequestSequence = 0L

    private val mutableState = MutableStateFlow(OwnProcurementState())
    val state: StateFlow<OwnProcurementState> = mutableState.asStateFlow()
    private var payableDetailRequestSequence = 0L
    private var payableEventsRequestSequence = 0L
    private var supplierDiscrepancyRequestSequence = 0L
    private var supplierClaimRequestSequence = 0L
    private var supplierClaimDetailRequestSequence = 0L
    private var supplierDebitNoteRequestSequence = 0L
    private var supplierDebitNoteDetailRequestSequence = 0L
    private var supplierReturnCaseRequestSequence = 0L
    private var supplierReturnCaseDetailRequestSequence = 0L
    private var supplierReplacementShipmentRequestSequence = 0L
    private var supplierReplacementShipmentDetailRequestSequence = 0L
    private var purchaseOrderDetailRequestSequence = 0L
    private var purchaseOrderReceiptHistoryRequestSequence = 0L
    private var requisitionDetailRequestSequence = 0L
    private var requisitionTimelineRequestSequence = 0L

    fun load() {
        if (mutableState.value.loading || mutableState.value.saving) return
        mutableState.value = mutableState.value.copy(
            loading = true, warehouseDestinationsLoading = true,
            warehouseDestinations = emptyList(), warehouseDestinationsError = null,
            activeBins = emptyList(), activeBinsLoading = true, activeBinsError = null,
            error = null, success = null
        )
        scope.launch {
            try {
                val overview = repository.fetchOverview()
                val vendors = repository.fetchVendors()
                val products = productDirectory.fetchProducts()
                val destinationResult = try {
                    Result.success(warehouseDestinationDirectory.fetchActiveDestinations())
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    Result.failure(failure)
                }
                val activeBinsResult = try {
                    Result.success(activeBinDirectory.fetchActiveBins())
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    Result.failure(failure)
                }
                mutableState.value = mutableState.value.copy(
                    loading = false, overview = overview, vendors = vendors, products = products,
                    warehouseDestinations = destinationResult.getOrDefault(emptyList()),
                    warehouseDestinationsLoading = false,
                    warehouseDestinationsError = destinationResult.exceptionOrNull()?.message,
                    activeBins = activeBinsResult.getOrDefault(emptyList()),
                    activeBinsLoading = false,
                    activeBinsError = activeBinsResult.exceptionOrNull()?.message,
                    permissionDenied = false, error = null
                )
                loadSupplierPayables()
                loadSupplierDiscrepancies(reset = true)
                loadSupplierClaims(reset = true)
                loadSupplierDebitNotes(reset = true)
                loadSupplierReturnCases(reset = true)
                loadSupplierReplacementShipments(reset = true)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    warehouseDestinations = emptyList(),
                    warehouseDestinationsLoading = false,
                    warehouseDestinationsError = failure.message ?: "Warehouse destinations could not be loaded.",
                    activeBins = emptyList(), activeBinsLoading = false,
                    activeBinsError = failure.message ?: "Active bins could not be loaded.",
                    permissionDenied = failure is SupabaseHttpException && failure.statusCode in 401..403,
                    error = failure.message ?: "Procurement তথ্য লোড করা যায়নি।"
                )
            }
        }
    }

    fun transitionVendor(id: String, targetStatus: String, reason: String) =
        mutate(if (targetStatus == "archived") "Vendor archive করা হয়েছে।" else "Vendor পুনরায় সক্রিয় করা হয়েছে।") {
            require(id.isNotBlank()) { "Vendor নির্বাচন করুন।" }
            require(targetStatus in setOf("active", "archived")) { "Vendor status সঠিক নয়।" }
            require(reason.isNotBlank() && reason.length <= 1000) { "কারণ লিখুন (সর্বোচ্চ ১০০০ অক্ষর)।" }
            val vendor = state.value.vendors.firstOrNull { it.id == id }
                ?: throw IllegalArgumentException("Vendor তালিকা refresh করে আবার চেষ্টা করুন।")
            require(vendor.status != targetStatus) { "Vendor ইতিমধ্যে এই status-এ আছে।" }
            require(targetStatus != "active" || vendor.status == "archived") {
                "শুধু archived vendor পুনরায় সক্রিয় করা যাবে।"
            }
            repository.transitionVendor(id, targetStatus, reason)
        }

    fun saveVendor(draft: OwnProcurementVendorDraft) = mutate("সরবরাহকারীর তথ্য সংরক্ষিত হয়েছে।") {
        require(draft.legalName.isNotBlank()) { "সরবরাহকারীর নাম লিখুন।" }
        require(draft.paymentTermsDays in 0..365 && draft.leadTimeDays in 0..365) {
            "Payment terms ও lead time ০ থেকে ৩৬৫ দিনের মধ্যে হতে হবে।"
        }
        require(draft.minimumOrderValue >= java.math.BigDecimal.ZERO) { "Minimum order value ঋণাত্মক হতে পারবে না।" }
        repository.saveVendor(draft)
    }

    fun createRequisition(input: OwnProcurementRequisitionInput) = mutate("Purchase requisition জমা হয়েছে।") {
        require(input.lines.isNotEmpty()) { "কমপক্ষে একটি পণ্য নির্বাচন করুন।" }
        input.lines.forEach { line ->
            require(state.value.products.any { it.id == line.productId }) { "শুধু Own Business-এর পণ্য requisition করা যাবে।" }
            require(line.quantity > 0) { "ক্রয়ের পরিমাণ শূন্যের বেশি হতে হবে।" }
        }
        repository.createRequisition(input)
    }

    fun reviewRequisition(id: String, approved: Boolean, lines: List<OwnProcurementLineInput>, note: String) =
        mutate(if (approved) "Requisition অনুমোদিত হয়েছে।" else "Requisition প্রত্যাখ্যান করা হয়েছে।") {
            require(id.isNotBlank())
            repository.reviewRequisition(id, approved, lines, note)
            id
        }

    fun issuePurchaseOrder(input: OwnProcurementOrderInput) = mutate("Purchase Order ইস্যু হয়েছে।") {
        require(input.lines.isNotEmpty())
        require(input.lines.all { it.unitCost != null && it.unitCost >= java.math.BigDecimal.ZERO && it.quantity > 0 })
        repository.issuePurchaseOrder(input)
    }

    fun receivePurchaseOrder(
        id: String, lines: List<OwnProcurementReceiptLineInput>, deliveryReference: String, note: String
    ) = mutate("Goods Receipt Note তৈরি হয়েছে। পণ্য এখনো inspection pending।") {
        require(lines.isNotEmpty() && lines.all { it.receivedQuantity > 0 })
        repository.receivePurchaseOrder(id, lines, deliveryReference, note)
    }

    fun inspectReceipt(id: String, lines: List<OwnProcurementInspectionLineInput>, binId: String?, note: String) =
        mutate("Goods inspection সম্পন্ন হয়েছে। Accepted quantity aggregate stock ও নির্বাচিত Bin-এ পোস্ট হয়েছে।") {
            require(lines.isNotEmpty())
            lines.forEach {
                require(it.receivedQuantity > 0)
                require(it.acceptedQuantity >= 0 && it.rejectedQuantity >= 0)
                require(it.acceptedQuantity + it.rejectedQuantity == it.receivedQuantity)
                require(it.sampleSize in 1..it.receivedQuantity)
                require(it.checklist.size == 4 && it.checklist.map { check -> check.checkId }.distinct().size == 4)
                require(it.checklist.all { check -> check.checkId.isNotBlank() && check.label.isNotBlank() &&
                    check.result in setOf("pass", "fail", "not_applicable") })
            }
            val acceptedTotal = lines.sumOf { it.acceptedQuantity }
            if (acceptedTotal > 0) {
                val warehouseId = state.value.goodsReceiptPurchaseOrderDetail?.deliveryAddressSnapshot?.warehouseId
                    ?: throw IllegalArgumentException("এই historical PO-তে recorded warehouse snapshot নেই; accepted stock পোস্ট করা যাবে না।")
                require(!binId.isNullOrBlank() && state.value.activeBins.any {
                    it.id == binId && it.warehouseId == warehouseId
                }) { "এই PO-এর destination warehouse-এর সক্রিয় Bin নির্বাচন করুন।" }
            } else {
                require(binId == null || state.value.activeBins.any { it.id == binId }) {
                    "নির্বাচিত Bin আর সক্রিয় নেই।"
                }
            }
            repository.inspectReceipt(id, lines, binId, note)
            id
        }

    fun registerInvoice(input: OwnSupplierInvoiceInput) = mutate("Supplier invoice সংরক্ষিত হয়েছে; match status review করুন।") {
        require(input.invoiceNumber.isNotBlank()) { "Invoice number লিখুন।" }
        require(input.lines.isNotEmpty())
        require(input.freightCost >= java.math.BigDecimal.ZERO && input.taxAmount >= java.math.BigDecimal.ZERO)
        repository.registerSupplierInvoice(input)
    }

    fun createRfq(input: OwnProcurementRfqDraft) = mutate("RFQ তৈরি হয়েছে।") {
        require(input.vendorIds.isNotEmpty()) { "কমপক্ষে একজন vendor নির্বাচন করুন।" }
        require(input.vendorIds.size == input.vendorIds.distinct().size) { "একই vendor একাধিকবার নির্বাচন করা যাবে না।" }
        val currentVendors = mutableState.value.vendors.associateBy { it.id }
        require(input.vendorIds.all { id -> currentVendors[id]?.status == "active" }) {
            "শুধু Active vendor দিয়ে নতুন RFQ তৈরি করা যাবে। Vendor তালিকা refresh করুন।"
        }
        repository.createRfq(input)
    }

    fun recordQuotation(input: OwnVendorQuotationInput) {
        if (mutableState.value.loading || mutableState.value.saving) return
        require(input.lines.isNotEmpty())
        require(input.lines.all { it.quantity > 0 && it.unitCost >= java.math.BigDecimal.ZERO })
        mutableState.value = mutableState.value.copy(saving = true, error = null, success = null)
        scope.launch {
            try {
                repository.recordQuotation(input)
                mutableState.value = mutableState.value.copy(saving = false, success = "Vendor quotation সংরক্ষিত হয়েছে।")
                loadQuotationComparison(input.rfqId)
                load()
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(saving = false, error = failure.message ?: "Quotation সংরক্ষণ হয়নি।")
            }
        }
    }

    fun loadQuotationComparison(rfqId: String) {
        if (mutableState.value.loading || mutableState.value.saving || rfqId.isBlank()) return
        scope.launch {
            try {
                mutableState.value = mutableState.value.copy(
                    quotations = repository.compareQuotations(rfqId), error = null
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    error = failure.message ?: "Quotation comparison লোড করা যায়নি।"
                )
            }
        }
    }

    fun awardQuotation(quotationId: String, warehouseId: String, notes: String) =
        mutate("নির্বাচিত quotation থেকে Purchase Order তৈরি হয়েছে।") {
            require(quotationId.isNotBlank()) { "Quotation নির্বাচন করুন।" }
            require(state.value.warehouseDestinations.any { it.id == warehouseId }) {
                "সক্রিয় Own warehouse নির্বাচন করুন এবং তালিকা refresh করুন।"
            }
            repository.awardQuotation(quotationId, warehouseId, notes)
        }

    fun reviewInvoice(invoiceId: String, approve: Boolean, reason: String) {
        if (mutableState.value.loading || mutableState.value.saving) return
        mutableState.value = mutableState.value.copy(saving = true, error = null, success = null)
        scope.launch {
            try {
                repository.reviewSupplierInvoice(invoiceId, approve, reason)
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    invoiceApprovalNeedsReconciliation = false,
                    success = if (approve) "Invoice অনুমোদিত হয়েছে।" else "Invoice dispute-এ পাঠানো হয়েছে।"
                )
                load()
                loadSupplierInvoiceDetail(invoiceId)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                val staleEvidence = approve && (
                    failure.message.orEmpty().contains("stale", ignoreCase = true) ||
                    failure.message.orEmpty().contains("mismatched", ignoreCase = true)
                )
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    invoiceApprovalNeedsReconciliation = staleEvidence,
                    permissionDenied = failure is SupabaseHttpException && failure.statusCode in 401..403,
                    error = if (staleEvidence) "PO/GRN evidence পরিবর্তিত হয়েছে। Invoice detail refresh করে তিন-পক্ষীয় মিল পুনরায় যাচাই করুন; matched evidence ঠিক না হওয়া পর্যন্ত approval বন্ধ থাকবে।"
                        else failure.message ?: "Invoice review সম্পন্ন হয়নি।"
                )
            }
        }
    }

    fun loadPurchaseOrderDetail(id: String) {
        if (id.isBlank()) return
        val request = ++purchaseOrderDetailRequestSequence
        ++purchaseOrderReceiptHistoryRequestSequence
        mutableState.value = mutableState.value.copy(
            purchaseOrderDetail = null,
            purchaseOrderReceiptHistoryLoading = false,
            purchaseOrderReceiptHistoryHasMore = false,
            purchaseOrderReceiptHistoryNextReceivedAt = null,
            purchaseOrderReceiptHistoryNextReceiptId = null,
            error = null
        )
        scope.launch {
            try {
                val detail = repository.fetchPurchaseOrderDetail(id)
                if (request == purchaseOrderDetailRequestSequence) {
                    val oldest = detail.receiptHistory.lastOrNull()
                    mutableState.value = mutableState.value.copy(
                        purchaseOrderDetail = detail,
                        purchaseOrderReceiptHistoryHasMore = detail.receiptHistory.size >= 100,
                        purchaseOrderReceiptHistoryNextReceivedAt = oldest?.receivedAt,
                        purchaseOrderReceiptHistoryNextReceiptId = oldest?.id,
                        error = null
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (request == purchaseOrderDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(error = failure.message ?: "PO detail লোড হয়নি।")
                }
            }
        }
    }

    fun loadMorePurchaseOrderReceiptHistory() {
        val current = mutableState.value
        val purchaseOrder = current.purchaseOrderDetail ?: return
        val beforeAt = current.purchaseOrderReceiptHistoryNextReceivedAt ?: return
        val beforeId = current.purchaseOrderReceiptHistoryNextReceiptId ?: return
        if (current.purchaseOrderReceiptHistoryLoading || !current.purchaseOrderReceiptHistoryHasMore) return
        val request = ++purchaseOrderReceiptHistoryRequestSequence
        mutableState.value = current.copy(purchaseOrderReceiptHistoryLoading = true, error = null)
        scope.launch {
            try {
                val page = repository.fetchPurchaseOrderReceiptHistoryPage(
                    purchaseOrder.id, beforeAt, beforeId, limit = 30
                )
                val active = mutableState.value
                if (request == purchaseOrderReceiptHistoryRequestSequence &&
                    active.purchaseOrderDetail?.id == purchaseOrder.id) {
                    val merged = (active.purchaseOrderDetail.receiptHistory + page.receipts)
                        .distinctBy { it.id }
                        .sortedWith(compareByDescending<OwnPurchaseOrderReceiptHistory> { it.receivedAt }
                            .thenByDescending { it.id })
                    mutableState.value = active.copy(
                        purchaseOrderDetail = active.purchaseOrderDetail.copy(receiptHistory = merged),
                        purchaseOrderReceiptHistoryLoading = false,
                        purchaseOrderReceiptHistoryHasMore = page.hasMore,
                        purchaseOrderReceiptHistoryNextReceivedAt = page.nextReceivedAt,
                        purchaseOrderReceiptHistoryNextReceiptId = page.nextReceiptId
                    )
                }
            } catch (cancelled: CancellationException) {
                if (request == purchaseOrderReceiptHistoryRequestSequence) {
                    mutableState.value = mutableState.value.copy(purchaseOrderReceiptHistoryLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (request == purchaseOrderReceiptHistoryRequestSequence &&
                    mutableState.value.purchaseOrderDetail?.id == purchaseOrder.id) {
                    mutableState.value = mutableState.value.copy(
                        purchaseOrderReceiptHistoryLoading = false,
                        error = failure.message ?: "পুরোনো GRN history লোড হয়নি।"
                    )
                }
            }
        }
    }

    fun loadGoodsReceiptDetail(id: String) {
        if (id.isBlank()) return
        val request = ++goodsReceiptDetailRequestSequence
        goodsReceiptAuditRequestSequence++
        mutableState.value = mutableState.value.copy(
            goodsReceiptAuditLoading = false,
            goodsReceiptAuditError = null,
            goodsReceiptDetailLoading = true,
            goodsReceiptDetail = null,
            goodsReceiptPurchaseOrderDetail = null,
            goodsReceiptPurchaseOrderError = null,
            error = null
        )
        scope.launch {
            try {
                val detail = repository.fetchGoodsReceiptDetail(id)
                val purchaseOrderResult = try {
                    require(detail.purchaseOrderId.isNotBlank()) { "GRN source Purchase Order reference is missing." }
                    Result.success(repository.fetchPurchaseOrderDetail(detail.purchaseOrderId))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    Result.failure(failure)
                }
                if (request == goodsReceiptDetailRequestSequence && detail.id == id) {
                    mutableState.value = mutableState.value.copy(
                        goodsReceiptDetail = detail,
                        goodsReceiptPurchaseOrderDetail = purchaseOrderResult.getOrNull(),
                        goodsReceiptPurchaseOrderError = purchaseOrderResult.exceptionOrNull()?.message,
                        goodsReceiptDetailLoading = false,
                        error = null
                    )
                    if (detail.sourceReplacementShipmentId.isNotBlank()) {
                        openSupplierReplacementShipment(detail.sourceReplacementShipmentId)
                    }
                }
            } catch (cancelled: CancellationException) {
                if (request == goodsReceiptDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(goodsReceiptDetailLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (request == goodsReceiptDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        goodsReceiptDetailLoading = false,
                        error = failure.message ?: "GRN detail লোড হয়নি।"
                    )
                }
            }
        }
    }

    fun loadSupplierPayables(status: String = "all") {
        if (mutableState.value.payablesLoading) return
        mutableState.value = mutableState.value.copy(payablesLoading = true)
        scope.launch {
            try {
                val rows = repository.fetchSupplierPayables(status)
                mutableState.value = mutableState.value.copy(
                    payablesLoading = false, supplierPayables = rows,
                    payablesPermissionDenied = false
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(payablesLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                val denied = failure is SupabaseHttpException && failure.statusCode in 401..403
                mutableState.value = mutableState.value.copy(
                    payablesLoading = false,
                    payablesPermissionDenied = denied,
                    error = if (denied) mutableState.value.error else
                        (failure.message ?: "Supplier payable ledger লোড হয়নি।")
                )
            }
        }
    }

    fun refreshSupplierDiscrepancies() = loadSupplierDiscrepancies(reset = true)

    fun loadMoreSupplierDiscrepancies() {
        val current = mutableState.value
        if (current.supplierDiscrepanciesLoading || !current.supplierDiscrepanciesHasMore) return
        loadSupplierDiscrepancies(reset = false)
    }

    private fun loadSupplierDiscrepancies(reset: Boolean) {
        val current = mutableState.value
        if (current.supplierDiscrepanciesLoading) return
        if (!reset && !current.supplierDiscrepanciesHasMore) return
        val requestOffset = if (reset) 0 else current.supplierDiscrepanciesNextOffset
        val sequence = ++supplierDiscrepancyRequestSequence
        mutableState.value = current.copy(
            supplierDiscrepanciesLoading = true,
            supplierDiscrepancies = if (reset) emptyList() else current.supplierDiscrepancies,
            supplierDiscrepanciesHasMore = if (reset) false else current.supplierDiscrepanciesHasMore,
            supplierDiscrepanciesNextOffset = if (reset) 0 else current.supplierDiscrepanciesNextOffset,
            supplierDiscrepanciesError = null
        )
        scope.launch {
            try {
                val page = repository.fetchSupplierDiscrepancyPage(requestOffset, 50)
                if (sequence == supplierDiscrepancyRequestSequence) {
                    val prior = if (reset) emptyList() else mutableState.value.supplierDiscrepancies
                    mutableState.value = mutableState.value.copy(
                        supplierDiscrepancies = (prior + page.rows).distinctBy { "${it.kind}:${it.lineId}" },
                        supplierDiscrepanciesLoading = false,
                        supplierDiscrepanciesHasMore = page.hasMore,
                        supplierDiscrepanciesNextOffset = page.nextOffset,
                        supplierDiscrepanciesTotalCount = page.totalCount,
                        supplierDiscrepanciesError = null
                    )
                }
            } catch (cancelled: CancellationException) {
                if (sequence == supplierDiscrepancyRequestSequence) {
                    mutableState.value = mutableState.value.copy(supplierDiscrepanciesLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (sequence == supplierDiscrepancyRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        supplierDiscrepanciesLoading = false,
                        supplierDiscrepanciesError = failure.message ?: "Supplier discrepancy queue লোড হয়নি।"
                    )
                }
            }
        }
    }

    fun refreshSupplierClaims() = loadSupplierClaims(reset = true)

    fun loadMoreSupplierClaims() {
        val current = mutableState.value
        if (current.supplierClaimsLoading || !current.supplierClaimsHasMore) return
        loadSupplierClaims(reset = false)
    }

    private fun loadSupplierClaims(reset: Boolean) {
        val current = mutableState.value
        if (current.supplierClaimsLoading) return
        if (!reset && !current.supplierClaimsHasMore) return
        val requestOffset = if (reset) 0 else current.supplierClaimsNextOffset
        val sequence = ++supplierClaimRequestSequence
        mutableState.value = current.copy(
            supplierClaimsLoading = true,
            supplierClaims = if (reset) emptyList() else current.supplierClaims,
            supplierClaimsHasMore = if (reset) false else current.supplierClaimsHasMore,
            supplierClaimsNextOffset = if (reset) 0 else current.supplierClaimsNextOffset,
            supplierClaimsError = null
        )
        scope.launch {
            try {
                val page = repository.fetchSupplierClaims(requestOffset, 50)
                if (sequence == supplierClaimRequestSequence) {
                    val prior = if (reset) emptyList() else mutableState.value.supplierClaims
                    mutableState.value = mutableState.value.copy(
                        supplierClaims = (prior + page.claims).distinctBy { it.id },
                        supplierClaimsLoading = false,
                        supplierClaimsHasMore = page.hasMore,
                        supplierClaimsNextOffset = page.nextOffset,
                        supplierClaimsTotalCount = page.totalCount,
                        supplierClaimsError = null
                    )
                }
            } catch (cancelled: CancellationException) {
                if (sequence == supplierClaimRequestSequence) {
                    mutableState.value = mutableState.value.copy(supplierClaimsLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (sequence == supplierClaimRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        supplierClaimsLoading = false,
                        supplierClaimsError = failure.message ?: "Supplier claim register লোড হয়নি।"
                    )
                }
            }
        }
    }

    fun openSupplierClaim(id: String) {
        if (id.isBlank()) return
        val sequence = ++supplierClaimDetailRequestSequence
        mutableState.value = mutableState.value.copy(
            supplierClaimDetail = null, supplierClaimDetailLoading = true,
            supplierClaimDetailError = null
        )
        scope.launch {
            try {
                val detail = repository.fetchSupplierClaimDetail(id)
                if (sequence == supplierClaimDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        supplierClaimDetail = detail, supplierClaimDetailLoading = false,
                        supplierClaimDetailError = null
                    )
                }
            } catch (cancelled: CancellationException) {
                if (sequence == supplierClaimDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(supplierClaimDetailLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (sequence == supplierClaimDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        supplierClaimDetailLoading = false,
                        supplierClaimDetailError = failure.message ?: "Supplier claim detail লোড হয়নি।"
                    )
                }
            }
        }
    }

    fun createSupplierClaim(sourceType: String, sourceLineId: String, reason: String) {
        if (mutableState.value.loading || mutableState.value.saving) return
        if (sourceType !in setOf("goods_receipt_item", "supplier_invoice_item") ||
            sourceLineId.isBlank() || reason.trim().length !in 3..2000) {
            mutableState.value = mutableState.value.copy(error = "Claim source এবং ৩–২০০০ অক্ষরের কারণ আবশ্যক।")
            return
        }
        mutableState.value = mutableState.value.copy(saving = true, error = null, success = null)
        scope.launch {
            try {
                val id = repository.createSupplierClaim(sourceType, sourceLineId, reason)
                mutableState.value = mutableState.value.copy(
                    saving = false, success = "Supplier claim ${id.take(8)} জমা হয়েছে।"
                )
                loadSupplierClaims(reset = true)
                openSupplierClaim(id)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    error = failure.message ?: "Supplier claim জমা করা যায়নি।"
                )
            }
        }
    }

    fun transitionSupplierClaim(input: OwnSupplierClaimTransitionInput) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val current = mutableState.value.supplierClaimDetail
        if (current == null || current.claim.id != input.claimId ||
            current.claim.updatedAt != input.expectedUpdatedAt) {
            mutableState.value = mutableState.value.copy(
                supplierClaimDetailError = "Supplier claim snapshot পরিবর্তিত হয়েছে। Refresh করে আবার চেষ্টা করুন।"
            )
            return
        }
        mutableState.value = mutableState.value.copy(saving = true, supplierClaimDetailError = null)
        scope.launch {
            try {
                repository.transitionSupplierClaim(input)
                mutableState.value = mutableState.value.copy(
                    saving = false, success = "Supplier claim response/status history সংরক্ষিত হয়েছে।"
                )
                openSupplierClaim(input.claimId)
                loadSupplierClaims(reset = true)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    supplierClaimDetailError = failure.message ?: "Supplier claim update সংরক্ষণ করা যায়নি।"
                )
                openSupplierClaim(input.claimId)
            }
        }
    }

    fun refreshSupplierDebitNotes() = loadSupplierDebitNotes(reset = true)

    fun loadMoreSupplierDebitNotes() {
        val current = mutableState.value
        if (current.supplierDebitNotesLoading || !current.supplierDebitNotesHasMore) return
        loadSupplierDebitNotes(reset = false)
    }

    private fun loadSupplierDebitNotes(reset: Boolean) {
        val current = mutableState.value
        if (current.supplierDebitNotesLoading) return
        if (!reset && !current.supplierDebitNotesHasMore) return
        val offset = if (reset) 0 else current.supplierDebitNotesNextOffset
        val sequence = ++supplierDebitNoteRequestSequence
        mutableState.value = current.copy(
            supplierDebitNotesLoading = true,
            supplierDebitNotes = if (reset) emptyList() else current.supplierDebitNotes,
            supplierDebitNotesHasMore = if (reset) false else current.supplierDebitNotesHasMore,
            supplierDebitNotesNextOffset = if (reset) 0 else current.supplierDebitNotesNextOffset,
            supplierDebitNotesError = null
        )
        scope.launch {
            try {
                val page = repository.fetchSupplierDebitNotes(offset, 50)
                if (sequence == supplierDebitNoteRequestSequence) {
                    val prior = if (reset) emptyList() else mutableState.value.supplierDebitNotes
                    mutableState.value = mutableState.value.copy(
                        supplierDebitNotes = (prior + page.notes).distinctBy { it.id },
                        supplierDebitNotesLoading = false,
                        supplierDebitNotesHasMore = page.hasMore,
                        supplierDebitNotesNextOffset = page.nextOffset,
                        supplierDebitNotesTotalCount = page.totalCount,
                        supplierDebitNotesError = null
                    )
                }
            } catch (cancelled: CancellationException) {
                if (sequence == supplierDebitNoteRequestSequence) {
                    mutableState.value = mutableState.value.copy(supplierDebitNotesLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (sequence == supplierDebitNoteRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        supplierDebitNotesLoading = false,
                        supplierDebitNotesError = failure.message ?: "Supplier debit-note register লোড হয়নি।"
                    )
                }
            }
        }
    }

    fun openSupplierDebitNote(id: String) {
        if (id.isBlank()) return
        val sequence = ++supplierDebitNoteDetailRequestSequence
        mutableState.value = mutableState.value.copy(
            supplierDebitNoteDetail = null, supplierDebitNoteDetailLoading = true,
            supplierDebitNoteDetailError = null
        )
        scope.launch {
            try {
                val detail = repository.fetchSupplierDebitNoteDetail(id)
                if (sequence == supplierDebitNoteDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        supplierDebitNoteDetail = detail, supplierDebitNoteDetailLoading = false,
                        supplierDebitNoteDetailError = null
                    )
                }
            } catch (cancelled: CancellationException) {
                if (sequence == supplierDebitNoteDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(supplierDebitNoteDetailLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (sequence == supplierDebitNoteDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        supplierDebitNoteDetailLoading = false,
                        supplierDebitNoteDetailError = failure.message ?: "Supplier debit-note detail লোড হয়নি।"
                    )
                }
            }
        }
    }

    fun createSupplierDebitNote(input: OwnSupplierDebitNoteCreateInput) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val claim = mutableState.value.supplierClaimDetail?.claim
        if (claim == null || claim.id != input.claimId || claim.status != "accepted" ||
            claim.updatedAt != input.expectedClaimUpdatedAt) {
            mutableState.value = mutableState.value.copy(
                error = "Debit note ইস্যুর আগে accepted supplier claim detail refresh করুন।"
            )
            return
        }
        if (input.amount <= java.math.BigDecimal.ZERO ||
            input.documentReference.trim().length !in 1..200 ||
            input.reason.trim().length !in 3..2000) {
            mutableState.value = mutableState.value.copy(error = "Debit note amount, document reference এবং কারণ সঠিকভাবে দিন।")
            return
        }
        mutableState.value = mutableState.value.copy(saving = true, error = null, success = null)
        scope.launch {
            try {
                val id = repository.createSupplierDebitNote(input)
                mutableState.value = mutableState.value.copy(
                    saving = false, success = "Supplier debit note ${id.take(8)} ইস্যু হয়েছে; payable/stock অপরিবর্তিত।"
                )
                loadSupplierDebitNotes(reset = true)
                openSupplierDebitNote(id)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false, error = failure.message ?: "Supplier debit note ইস্যু করা যায়নি।"
                )
            }
        }
    }

    fun transitionSupplierDebitNote(input: OwnSupplierDebitNoteTransitionInput) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val current = mutableState.value.supplierDebitNoteDetail
        if (current == null || current.note.id != input.debitNoteId ||
            current.note.updatedAt != input.expectedUpdatedAt) {
            mutableState.value = mutableState.value.copy(
                supplierDebitNoteDetailError = "Debit note snapshot পরিবর্তিত হয়েছে। Refresh করে আবার চেষ্টা করুন।"
            )
            return
        }
        mutableState.value = mutableState.value.copy(saving = true, supplierDebitNoteDetailError = null)
        scope.launch {
            try {
                repository.transitionSupplierDebitNote(input)
                mutableState.value = mutableState.value.copy(
                    saving = false, success = "Supplier debit note response/status history সংরক্ষিত হয়েছে।"
                )
                openSupplierDebitNote(input.debitNoteId)
                loadSupplierDebitNotes(reset = true)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    supplierDebitNoteDetailError = failure.message ?: "Supplier debit note update সংরক্ষণ করা যায়নি।"
                )
                openSupplierDebitNote(input.debitNoteId)
            }
        }
    }

    fun reconcileSupplierDebitNote(
        debitNoteId: String,
        payableId: String,
        supplierCreditNoteReference: String,
        reason: String
    ) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val note = mutableState.value.supplierDebitNoteDetail?.note
        if (note == null || note.id != debitNoteId || note.status != "accepted" ||
            note.payableReconciliation != null) {
            mutableState.value = mutableState.value.copy(
                supplierDebitNoteDetailError = "Supplier debit note অবশ্যই accepted এবং আগে unreconciled হতে হবে।"
            )
            return
        }
        val listedPayable = mutableState.value.supplierPayables.firstOrNull { it.id == payableId }
        if (listedPayable == null || listedPayable.vendorId != note.vendorId ||
            note.amount > listedPayable.outstandingAmount) {
            mutableState.value = mutableState.value.copy(
                supplierDebitNoteDetailError = "একই supplier-এর পর্যাপ্ত outstanding থাকা payable নির্বাচন করুন।"
            )
            return
        }
        mutableState.value = mutableState.value.copy(saving = true, supplierDebitNoteDetailError = null)
        scope.launch {
            try {
                val payableDetail = repository.fetchSupplierPayableDetail(payableId)
                if (payableDetail.payable.vendorId != note.vendorId ||
                    note.amount > payableDetail.payable.outstandingAmount) {
                    throw IllegalArgumentException("Supplier বা payable outstanding পরিবর্তিত হয়েছে; reconciliation করা যাবে না।")
                }
                repository.reconcileSupplierDebitNote(OwnSupplierDebitNoteReconcileInput(
                    debitNoteId = note.id,
                    payableId = payableId,
                    supplierCreditNoteReference = supplierCreditNoteReference.trim(),
                    expectedPayableCreditNoteAmount = payableDetail.payable.creditNoteAmount,
                    expectedPayableUpdatedAt = payableDetail.updatedAt,
                    expectedDebitNoteUpdatedAt = note.updatedAt,
                    reason = reason.trim()
                ))
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    success = "Supplier credit note payable-এর সঙ্গে reconcile হয়েছে; outstanding কমেছে।"
                )
                loadSupplierPayables()
                loadSupplierDebitNotes(reset = true)
                openSupplierDebitNote(note.id)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    supplierDebitNoteDetailError = failure.message ?: "Debit note payable reconciliation ব্যর্থ হয়েছে।"
                )
            }
        }
    }

    fun refreshSupplierReturnCases() = loadSupplierReturnCases(reset = true)

    fun loadMoreSupplierReturnCases() {
        val current = mutableState.value
        if (current.supplierReturnCasesLoading || !current.supplierReturnCasesHasMore) return
        loadSupplierReturnCases(reset = false)
    }

    private fun loadSupplierReturnCases(reset: Boolean) {
        val current = mutableState.value
        if (current.supplierReturnCasesLoading) return
        if (!reset && !current.supplierReturnCasesHasMore) return
        val offset = if (reset) 0 else current.supplierReturnCasesNextOffset
        val sequence = ++supplierReturnCaseRequestSequence
        mutableState.value = current.copy(
            supplierReturnCasesLoading = true,
            supplierReturnCases = if (reset) emptyList() else current.supplierReturnCases,
            supplierReturnCasesHasMore = if (reset) false else current.supplierReturnCasesHasMore,
            supplierReturnCasesNextOffset = if (reset) 0 else current.supplierReturnCasesNextOffset,
            supplierReturnCasesError = null
        )
        scope.launch {
            try {
                val page = repository.fetchSupplierReturnCases(offset, 50)
                if (sequence == supplierReturnCaseRequestSequence) {
                    val prior = if (reset) emptyList() else mutableState.value.supplierReturnCases
                    mutableState.value = mutableState.value.copy(
                        supplierReturnCases = (prior + page.cases).distinctBy { it.id },
                        supplierReturnCasesLoading = false,
                        supplierReturnCasesHasMore = page.hasMore,
                        supplierReturnCasesNextOffset = page.nextOffset,
                        supplierReturnCasesTotalCount = page.totalCount,
                        supplierReturnCasesError = null
                    )
                }
            } catch (cancelled: CancellationException) {
                if (sequence == supplierReturnCaseRequestSequence) {
                    mutableState.value = mutableState.value.copy(supplierReturnCasesLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (sequence == supplierReturnCaseRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        supplierReturnCasesLoading = false,
                        supplierReturnCasesError = failure.message ?: "Supplier return register লোড হয়নি।"
                    )
                }
            }
        }
    }

    fun openSupplierReturnCase(id: String) {
        if (id.isBlank()) return
        val sequence = ++supplierReturnCaseDetailRequestSequence
        mutableState.value = mutableState.value.copy(
            supplierReturnCaseDetail = null, supplierReturnCaseDetailLoading = true,
            supplierReturnCaseDetailError = null
        )
        scope.launch {
            try {
                val detail = repository.fetchSupplierReturnCaseDetail(id)
                if (sequence == supplierReturnCaseDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        supplierReturnCaseDetail = detail, supplierReturnCaseDetailLoading = false,
                        supplierReturnCaseDetailError = null
                    )
                }
            } catch (cancelled: CancellationException) {
                if (sequence == supplierReturnCaseDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(supplierReturnCaseDetailLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (sequence == supplierReturnCaseDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        supplierReturnCaseDetailLoading = false,
                        supplierReturnCaseDetailError = failure.message ?: "Supplier return case detail লোড হয়নি।"
                    )
                }
            }
        }
    }

    fun createSupplierReturnCase(input: OwnSupplierReturnCaseCreateInput) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val claim = mutableState.value.supplierClaimDetail?.claim
        if (claim == null || claim.id != input.claimId || claim.status != "accepted" ||
            claim.claimType != "quality_rejection" || claim.sourceType != "goods_receipt_item" ||
            claim.updatedAt != input.expectedClaimUpdatedAt) {
            mutableState.value = mutableState.value.copy(
                error = "Supplier return-এর আগে accepted quality claim detail refresh করুন।"
            )
            return
        }
        if (input.returnQuantity <= 0 || input.custodyBinId.isBlank() ||
            input.custodyNote.trim().length !in 3..2000 || input.reason.trim().length !in 3..2000) {
            mutableState.value = mutableState.value.copy(error = "Return quantity, custody bin এবং reason সঠিকভাবে দিন।")
            return
        }
        mutableState.value = mutableState.value.copy(saving = true, error = null, success = null)
        scope.launch {
            try {
                val id = repository.createSupplierReturnCase(input)
                mutableState.value = mutableState.value.copy(
                    saving = false, success = "Supplier return ${id.take(8)} custody register-এ জমা হয়েছে; stock অপরিবর্তিত।"
                )
                loadSupplierReturnCases(reset = true)
                openSupplierReturnCase(id)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false, error = failure.message ?: "Supplier return request জমা করা যায়নি।"
                )
            }
        }
    }

    fun transitionSupplierReturnCase(input: OwnSupplierReturnCaseTransitionInput) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val current = mutableState.value.supplierReturnCaseDetail
        if (current == null || current.returnCase.id != input.returnCaseId ||
            current.returnCase.updatedAt != input.expectedUpdatedAt) {
            mutableState.value = mutableState.value.copy(
                supplierReturnCaseDetailError = "Return case snapshot পরিবর্তিত হয়েছে। Refresh করে আবার চেষ্টা করুন।"
            )
            return
        }
        mutableState.value = mutableState.value.copy(saving = true, supplierReturnCaseDetailError = null)
        scope.launch {
            try {
                repository.transitionSupplierReturnCase(input)
                mutableState.value = mutableState.value.copy(
                    saving = false, success = "Supplier return status history সংরক্ষিত হয়েছে; stock অপরিবর্তিত।"
                )
                openSupplierReturnCase(input.returnCaseId)
                loadSupplierReturnCases(reset = true)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    supplierReturnCaseDetailError = failure.message ?: "Supplier return status সংরক্ষণ করা যায়নি।"
                )
                openSupplierReturnCase(input.returnCaseId)
            }
        }
    }

    fun refreshSupplierReplacementShipments() = loadSupplierReplacementShipments(reset = true)

    fun loadMoreSupplierReplacementShipments() {
        val current = mutableState.value
        if (current.supplierReplacementShipmentsLoading || !current.supplierReplacementShipmentsHasMore) return
        loadSupplierReplacementShipments(reset = false)
    }

    private fun loadSupplierReplacementShipments(reset: Boolean) {
        val current = mutableState.value
        if (current.supplierReplacementShipmentsLoading) return
        if (!reset && !current.supplierReplacementShipmentsHasMore) return
        val offset = if (reset) 0 else current.supplierReplacementShipmentsNextOffset
        val sequence = ++supplierReplacementShipmentRequestSequence
        mutableState.value = current.copy(
            supplierReplacementShipmentsLoading = true,
            supplierReplacementShipments = if (reset) emptyList() else current.supplierReplacementShipments,
            supplierReplacementShipmentsHasMore = if (reset) false else current.supplierReplacementShipmentsHasMore,
            supplierReplacementShipmentsNextOffset = if (reset) 0 else current.supplierReplacementShipmentsNextOffset,
            supplierReplacementShipmentsError = null
        )
        scope.launch {
            try {
                val page = repository.fetchSupplierReplacementShipments(offset, 50)
                if (sequence == supplierReplacementShipmentRequestSequence) {
                    val prior = if (reset) emptyList() else mutableState.value.supplierReplacementShipments
                    mutableState.value = mutableState.value.copy(
                        supplierReplacementShipments = (prior + page.shipments).distinctBy { it.id },
                        supplierReplacementShipmentsLoading = false,
                        supplierReplacementShipmentsHasMore = page.hasMore,
                        supplierReplacementShipmentsNextOffset = page.nextOffset,
                        supplierReplacementShipmentsTotalCount = page.totalCount,
                        supplierReplacementShipmentsError = null
                    )
                }
            } catch (cancelled: CancellationException) {
                if (sequence == supplierReplacementShipmentRequestSequence) {
                    mutableState.value = mutableState.value.copy(supplierReplacementShipmentsLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (sequence == supplierReplacementShipmentRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        supplierReplacementShipmentsLoading = false,
                        supplierReplacementShipmentsError = failure.message ?: "Replacement shipment register লোড হয়নি।"
                    )
                }
            }
        }
    }

    fun openSupplierReplacementShipment(id: String) {
        if (id.isBlank()) return
        val sequence = ++supplierReplacementShipmentDetailRequestSequence
        mutableState.value = mutableState.value.copy(
            supplierReplacementShipmentDetail = null, supplierReplacementShipmentDetailLoading = true,
            supplierReplacementShipmentDetailError = null
        )
        scope.launch {
            try {
                val detail = repository.fetchSupplierReplacementShipmentDetail(id)
                if (sequence == supplierReplacementShipmentDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        supplierReplacementShipmentDetail = detail,
                        supplierReplacementShipmentDetailLoading = false,
                        supplierReplacementShipmentDetailError = null
                    )
                }
            } catch (cancelled: CancellationException) {
                if (sequence == supplierReplacementShipmentDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(supplierReplacementShipmentDetailLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (sequence == supplierReplacementShipmentDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        supplierReplacementShipmentDetailLoading = false,
                        supplierReplacementShipmentDetailError = failure.message ?: "Replacement shipment detail লোড হয়নি।"
                    )
                }
            }
        }
    }

    fun createSupplierReplacementShipment(input: OwnSupplierReplacementShipmentCreateInput) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val returnCase = mutableState.value.supplierReturnCaseDetail?.returnCase
        if (returnCase == null || returnCase.id != input.returnCaseId ||
            returnCase.status !in setOf("approved", "packed", "dispatched", "supplier_received") ||
            returnCase.updatedAt != input.expectedReturnUpdatedAt) {
            mutableState.value = mutableState.value.copy(
                error = "Replacement shipment তৈরি করার আগে approved return case refresh করুন।"
            )
            return
        }
        if (input.expectedQuantity <= 0 || input.supplierShipmentReference.trim().length !in 1..200 ||
            input.reason.trim().length !in 3..2000) {
            mutableState.value = mutableState.value.copy(error = "Replacement quantity, supplier reference এবং reason সঠিকভাবে দিন।")
            return
        }
        mutableState.value = mutableState.value.copy(saving = true, error = null, success = null)
        scope.launch {
            try {
                val id = repository.createSupplierReplacementShipment(input)
                mutableState.value = mutableState.value.copy(
                    saving = false, success = "Replacement shipment ${id.take(8)} রেকর্ড হয়েছে; stock তৈরি হয়নি।"
                )
                loadSupplierReplacementShipments(reset = true)
                openSupplierReplacementShipment(id)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false, error = failure.message ?: "Replacement shipment রেকর্ড করা যায়নি।"
                )
            }
        }
    }

    fun transitionSupplierReplacementShipment(input: OwnSupplierReplacementShipmentTransitionInput) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val current = mutableState.value.supplierReplacementShipmentDetail
        if (current == null || current.shipment.id != input.shipmentId ||
            current.shipment.updatedAt != input.expectedUpdatedAt) {
            mutableState.value = mutableState.value.copy(
                supplierReplacementShipmentDetailError = "Replacement shipment snapshot পরিবর্তিত হয়েছে। Refresh করে আবার চেষ্টা করুন।"
            )
            return
        }
        mutableState.value = mutableState.value.copy(saving = true, supplierReplacementShipmentDetailError = null)
        scope.launch {
            try {
                repository.transitionSupplierReplacementShipment(input)
                mutableState.value = mutableState.value.copy(
                    saving = false, success = "Replacement shipment status সংরক্ষিত হয়েছে; stock অপরিবর্তিত।"
                )
                openSupplierReplacementShipment(input.shipmentId)
                loadSupplierReplacementShipments(reset = true)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    supplierReplacementShipmentDetailError = failure.message ?: "Replacement shipment status সংরক্ষণ করা যায়নি।"
                )
                openSupplierReplacementShipment(input.shipmentId)
            }
        }
    }

    fun recordSupplierReplacementReceipt(input: OwnSupplierReplacementReceiptInput) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val current = mutableState.value.supplierReplacementShipmentDetail?.shipment
        if (current == null || current.id != input.shipmentId || current.status != "in_transit" ||
            current.updatedAt != input.expectedUpdatedAt ||
            mutableState.value.activeBins.none { it.id == input.receiptBinId && it.warehouseId == current.warehouseId }) {
            mutableState.value = mutableState.value.copy(
                supplierReplacementShipmentDetailError = "Replacement receipt-এর জন্য in-transit shipment এবং source warehouse-এর active bin আবশ্যক।"
            )
            return
        }
        if (input.receivedQuantity <= 0 || input.receivedQuantity > current.expectedQuantity ||
            input.receiptNote.trim().length !in 3..2000) {
            mutableState.value = mutableState.value.copy(error = "Received quantity বা receipt note সঠিক নয়।")
            return
        }
        mutableState.value = mutableState.value.copy(saving = true, supplierReplacementShipmentDetailError = null)
        scope.launch {
            try {
                repository.recordSupplierReplacementReceipt(input)
                mutableState.value = mutableState.value.copy(
                    saving = false, success = "Replacement receipt evidence সংরক্ষিত হয়েছে; stock পোস্ট হয়নি।"
                )
                openSupplierReplacementShipment(input.shipmentId)
                loadSupplierReplacementShipments(reset = true)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    supplierReplacementShipmentDetailError = failure.message ?: "Replacement receipt evidence সংরক্ষণ করা যায়নি।"
                )
                openSupplierReplacementShipment(input.shipmentId)
            }
        }
    }

    fun inspectSupplierReplacementShipment(input: OwnSupplierReplacementInspectionInput) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val current = mutableState.value.supplierReplacementShipmentDetail?.shipment
        if (current == null || current.id != input.shipmentId || current.status != "received" ||
            current.updatedAt != input.expectedUpdatedAt) {
            mutableState.value = mutableState.value.copy(
                supplierReplacementShipmentDetailError = "Replacement shipment inspection-এর আগে received shipment refresh করুন।"
            )
            return
        }
        if (input.acceptedQuantity < 0 || input.rejectedQuantity < 0 ||
            input.acceptedQuantity + input.rejectedQuantity != current.receivedQuantity ||
            input.inspectionNote.trim().length !in 3..2000) {
            mutableState.value = mutableState.value.copy(
                supplierReplacementShipmentDetailError = "Accepted + rejected quantity received quantity-এর সমান হতে হবে; inspection note আবশ্যক।"
            )
            return
        }
        mutableState.value = mutableState.value.copy(saving = true, supplierReplacementShipmentDetailError = null)
        scope.launch {
            try {
                repository.inspectSupplierReplacementShipment(input)
                mutableState.value = mutableState.value.copy(
                    saving = false, success = "Replacement quality inspection evidence সংরক্ষিত হয়েছে; stock পোস্ট হয়নি।"
                )
                openSupplierReplacementShipment(input.shipmentId)
                loadSupplierReplacementShipments(reset = true)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    supplierReplacementShipmentDetailError = failure.message ?: "Replacement inspection evidence সংরক্ষণ করা যায়নি।"
                )
                openSupplierReplacementShipment(input.shipmentId)
            }
        }
    }

    fun postSupplierReplacementToStock(input: OwnSupplierReplacementStockPostInput) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val shipment = mutableState.value.supplierReplacementShipmentDetail?.shipment
        if (shipment == null || shipment.id != input.shipmentId ||
            shipment.status !in setOf("accepted", "partially_accepted") ||
            shipment.acceptedQuantity <= 0 || shipment.postedGrnNumber.isNotBlank() ||
            shipment.updatedAt != input.expectedUpdatedAt ||
            mutableState.value.activeBins.none { it.id == input.binId && it.warehouseId == shipment.warehouseId }) {
            mutableState.value = mutableState.value.copy(
                supplierReplacementShipmentDetailError = "Stock posting-এর জন্য inspected accepted quantity, unposted shipment এবং source warehouse-এর active bin আবশ্যক।"
            )
            return
        }
        if (input.reason.trim().length !in 3..2000) {
            mutableState.value = mutableState.value.copy(error = "Stock posting reason ৩–২০০০ অক্ষরের হতে হবে।")
            return
        }
        mutableState.value = mutableState.value.copy(saving = true, supplierReplacementShipmentDetailError = null)
        scope.launch {
            try {
                val grnId = repository.postSupplierReplacementToStock(input)
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    success = "Replacement accepted quantity existing GRN/bin ledger-এ পোস্ট হয়েছে: ${grnId.take(8)}।"
                )
                loadSupplierReplacementShipments(reset = true)
                openSupplierReplacementShipment(input.shipmentId)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    supplierReplacementShipmentDetailError = failure.message ?: "Replacement stock posting ব্যর্থ হয়েছে।"
                )
            }
        }
    }

    fun recordSupplierPayablePayment(input: OwnSupplierPayablePaymentInput) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val current = mutableState.value.supplierPayableDetail
        if (current == null || current.payable.id != input.payableId) {
            mutableState.value = mutableState.value.copy(error = "Payment-এর আগে সঠিক Supplier Payable detail refresh করুন।")
            return
        }
        if (!current.paymentEventsReconciled) {
            mutableState.value = mutableState.value.copy(error = "Payment event reconciliation mismatch থাকায় নতুন payment বন্ধ রাখা হয়েছে।")
            return
        }
        if (current.payable.paidAmount != input.expectedPaidAmount ||
            current.updatedAt != input.expectedUpdatedAt) {
            mutableState.value = mutableState.value.copy(error = "Payable snapshot পরিবর্তিত হয়েছে। নতুন detail refresh করে আবার চেষ্টা করুন।")
            return
        }
        if (input.amount <= java.math.BigDecimal.ZERO || input.amount > current.payable.outstandingAmount) {
            mutableState.value = mutableState.value.copy(error = "Payment amount শূন্যের বেশি এবং বর্তমান outstanding-এর মধ্যে হতে হবে।")
            return
        }
        val channel = input.paymentChannel.trim().lowercase()
        if (channel !in setOf("cash", "bank", "mobile_wallet", "card", "other")) {
            mutableState.value = mutableState.value.copy(error = "Payment channel cash, bank, mobile_wallet, card অথবা other হতে হবে।")
            return
        }
        if (channel in setOf("bank", "mobile_wallet", "card") && input.externalReference.isBlank()) {
            mutableState.value = mutableState.value.copy(error = "Bank, mobile wallet ও card payment-এর external reference বাধ্যতামূলক।")
            return
        }
        if (input.requestId.isBlank() || input.reason.isBlank()) {
            mutableState.value = mutableState.value.copy(error = "Payment request ID ও Finance reason বাধ্যতামূলক।")
            return
        }
        mutableState.value = mutableState.value.copy(saving = true, error = null, success = null)
        scope.launch {
            try {
                repository.recordSupplierPayablePayment(input)
                mutableState.value = mutableState.value.copy(saving = false, success = "Supplier payment record সংরক্ষিত হয়েছে।")
                loadSupplierPayableDetail(input.payableId)
                loadSupplierPayables()
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    payableDetailPermissionDenied = failure is SupabaseHttpException && failure.statusCode in 401..403,
                    error = failure.message ?: "Supplier payment record সংরক্ষণ করা যায়নি।"
                )
                loadSupplierPayableDetail(input.payableId)
            }
        }
    }

    fun recordSupplierPayableCreditNote(input: OwnSupplierPayableCreditNoteInput) {
        if (mutableState.value.loading || mutableState.value.saving) return
        val current = mutableState.value.supplierPayableDetail
        if (current == null || current.payable.id != input.payableId) {
            mutableState.value = mutableState.value.copy(error = "Credit note রেকর্ড করার আগে সঠিক Supplier Payable detail refresh করুন।")
            return
        }
        if (!current.paymentEventsReconciled || !current.creditNoteEventsReconciled) {
            mutableState.value = mutableState.value.copy(error = "Payment অথবা credit-note event reconciliation mismatch থাকায় নতুন credit note বন্ধ রাখা হয়েছে।")
            return
        }
        if (current.payable.creditNoteAmount != input.expectedCreditNoteAmount ||
            current.updatedAt != input.expectedUpdatedAt) {
            mutableState.value = mutableState.value.copy(error = "Payable snapshot পরিবর্তিত হয়েছে। নতুন detail refresh করে আবার চেষ্টা করুন।")
            return
        }
        if (input.amount <= java.math.BigDecimal.ZERO || input.amount > current.payable.outstandingAmount) {
            mutableState.value = mutableState.value.copy(error = "Credit note amount শূন্যের বেশি এবং বর্তমান outstanding-এর মধ্যে হতে হবে।")
            return
        }
        if (input.requestId.isBlank() || input.creditNoteReference.isBlank() ||
            input.creditNoteReference.length > 200 || input.reason.trim().length !in 3..2000) {
            mutableState.value = mutableState.value.copy(error = "Credit note request ID, reference এবং ৩–২০০০ অক্ষরের কারণ বাধ্যতামূলক।")
            return
        }
        mutableState.value = mutableState.value.copy(saving = true, error = null, success = null)
        scope.launch {
            try {
                repository.recordSupplierPayableCreditNote(input)
                mutableState.value = mutableState.value.copy(
                    saving = false, success = "Supplier credit note রেকর্ড হয়েছে; payable outstanding হালনাগাদ হয়েছে।"
                )
                loadSupplierPayableDetail(input.payableId)
                loadSupplierPayables()
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    payableDetailPermissionDenied = failure is SupabaseHttpException && failure.statusCode in 401..403,
                    error = failure.message ?: "Supplier credit note রেকর্ড করা যায়নি।"
                )
                loadSupplierPayableDetail(input.payableId)
            }
        }
    }

    fun loadSupplierPayableDetail(id: String) {
        if (id.isBlank()) return
        val requestSequence = ++payableDetailRequestSequence
        ++payableEventsRequestSequence
        mutableState.value = mutableState.value.copy(
            supplierPayableDetail = null,
            payableDetailLoading = true,
            payableDetailPermissionDenied = false,
            payableEvents = emptyList(), payableEventsLoading = false, payableEventsHasMore = false,
            payableEventsNextCreatedAt = null, payableEventsNextId = null,
            error = null
        )
        scope.launch {
            try {
                val detail = repository.fetchSupplierPayableDetail(id)
                if (requestSequence == payableDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        supplierPayableDetail = detail,
                        payableDetailLoading = false,
                        payableDetailPermissionDenied = false,
                        error = null
                    )
                    loadSupplierPayableEvents(id, reset = true)
                }
            } catch (cancelled: CancellationException) {
                if (requestSequence == payableDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(payableDetailLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestSequence == payableDetailRequestSequence) {
                    val denied = failure is SupabaseHttpException && failure.statusCode in 401..403
                    mutableState.value = mutableState.value.copy(
                        payableDetailLoading = false,
                        payableDetailPermissionDenied = denied,
                        error = if (denied) null else failure.message ?: "Supplier payable detail লোড হয়নি।"
                    )
                }
            }
        }
    }

    fun loadMoreSupplierPayableEvents() {
        val current = mutableState.value
        val detail = current.supplierPayableDetail ?: return
        if (current.payableEventsLoading || !current.payableEventsHasMore) return
        loadSupplierPayableEvents(detail.payable.id, reset = false)
    }

    private fun loadSupplierPayableEvents(payableId: String, reset: Boolean) {
        val current = mutableState.value
        if (current.payableEventsLoading) return
        val sequence = ++payableEventsRequestSequence
        val beforeCreatedAt = if (reset) null else current.payableEventsNextCreatedAt
        val beforeId = if (reset) null else current.payableEventsNextId
        mutableState.value = current.copy(
            payableEventsLoading = true,
            payableEvents = if (reset) emptyList() else current.payableEvents,
            payableEventsHasMore = if (reset) false else current.payableEventsHasMore,
            payableEventsNextCreatedAt = if (reset) null else current.payableEventsNextCreatedAt,
            payableEventsNextId = if (reset) null else current.payableEventsNextId
        )
        scope.launch {
            try {
                val page = repository.fetchSupplierPayableEventPage(payableId, beforeCreatedAt, beforeId)
                if (sequence == payableEventsRequestSequence &&
                    mutableState.value.supplierPayableDetail?.payable?.id == payableId) {
                    val prior = if (reset) emptyList() else mutableState.value.payableEvents
                    val merged = (prior + page.events).distinctBy { it.id }
                    mutableState.value = mutableState.value.copy(
                        payableEvents = merged,
                        payableEventsLoading = false,
                        payableEventsHasMore = page.hasMore,
                        payableEventsNextCreatedAt = page.nextCreatedAt,
                        payableEventsNextId = page.nextId
                    )
                }
            } catch (cancelled: CancellationException) {
                if (sequence == payableEventsRequestSequence) {
                    mutableState.value = mutableState.value.copy(payableEventsLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (sequence == payableEventsRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        payableEventsLoading = false,
                        error = failure.message ?: "Payable event history লোড হয়নি।"
                    )
                }
            }
        }
    }

    fun loadRequisitionDetail(id: String) {
        if (id.isBlank()) return
        val request = ++requisitionDetailRequestSequence
        ++requisitionTimelineRequestSequence
        mutableState.value = mutableState.value.copy(
            requisitionDetail = null, requisitionTimelineLoading = false,
            requisitionTimelineHasMore = false, requisitionTimelineNextOccurredAt = null,
            requisitionTimelineNextEventId = null, error = null
        )
        scope.launch {
            try {
                val detail = repository.fetchRequisitionDetail(id)
                if (request == requisitionDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(requisitionDetail = detail, error = null)
                    loadRequisitionTimelinePage(id, reset = true)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (request == requisitionDetailRequestSequence) {
                    mutableState.value = mutableState.value.copy(error = failure.message ?: "Requisition detail লোড হয়নি।")
                }
            }
        }
    }

    fun loadMoreRequisitionTimeline() {
        val detail = mutableState.value.requisitionDetail ?: return
        val current = mutableState.value
        if (current.requisitionTimelineLoading || !current.requisitionTimelineHasMore) return
        loadRequisitionTimelinePage(detail.id, reset = false)
    }

    private fun loadRequisitionTimelinePage(requisitionId: String, reset: Boolean) {
        val current = mutableState.value
        if (current.requisitionTimelineLoading) return
        val request = ++requisitionTimelineRequestSequence
        val beforeAt = if (reset) null else current.requisitionTimelineNextOccurredAt
        val beforeId = if (reset) null else current.requisitionTimelineNextEventId
        mutableState.value = current.copy(
            requisitionTimelineLoading = true,
            requisitionTimelineHasMore = if (reset) false else current.requisitionTimelineHasMore,
            requisitionTimelineNextOccurredAt = if (reset) null else current.requisitionTimelineNextOccurredAt,
            requisitionTimelineNextEventId = if (reset) null else current.requisitionTimelineNextEventId,
            requisitionDetail = if (reset) current.requisitionDetail?.copy(decisionTimeline = emptyList()) else current.requisitionDetail
        )
        scope.launch {
            try {
                val page = repository.fetchRequisitionTimelinePage(requisitionId, beforeAt, beforeId)
                val active = mutableState.value
                if (request == requisitionTimelineRequestSequence &&
                    active.requisitionDetail?.id == requisitionId) {
                    val prior = if (reset) emptyList() else active.requisitionDetail.decisionTimeline
                    val merged = (prior + page.events).distinctBy { it.eventId }
                        .sortedWith(compareBy<OwnRequisitionTimelineEvent> { it.occurredAt }.thenBy { it.eventId })
                    mutableState.value = active.copy(
                        requisitionDetail = active.requisitionDetail.copy(decisionTimeline = merged),
                        requisitionTimelineLoading = false,
                        requisitionTimelineHasMore = page.hasMore,
                        requisitionTimelineNextOccurredAt = page.nextOccurredAt,
                        requisitionTimelineNextEventId = page.nextEventId
                    )
                }
            } catch (cancelled: CancellationException) {
                if (request == requisitionTimelineRequestSequence) {
                    mutableState.value = mutableState.value.copy(requisitionTimelineLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (request == requisitionTimelineRequestSequence &&
                    mutableState.value.requisitionDetail?.id == requisitionId) {
                    mutableState.value = mutableState.value.copy(
                        requisitionTimelineLoading = false,
                        error = failure.message ?: "Requisition timeline লোড হয়নি।"
                    )
                }
            }
        }
    }

    fun loadRfqDetail(id: String) {
        scope.launch {
            try {
                mutableState.value = mutableState.value.copy(rfqDetail = repository.fetchRfqDetail(id), error = null)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(error = failure.message ?: "RFQ detail লোড হয়নি।")
            }
        }
    }

    fun recordInvoiceVariance(invoiceId: String, reason: String) {
        if (mutableState.value.loading || mutableState.value.saving) return
        if (reason.isBlank()) {
            mutableState.value = mutableState.value.copy(error = "Variance রেকর্ড করতে Finance reason দিতে হবে।")
            return
        }
        mutableState.value = mutableState.value.copy(saving = true, error = null, success = null)
        scope.launch {
            try {
                repository.recordSupplierInvoiceVariance(invoiceId, reason)
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    invoiceApprovalNeedsReconciliation = false,
                    success = "Invoice variance reason-সহ review queue-তে পাঠানো হয়েছে।"
                )
                load()
                loadSupplierInvoiceDetail(invoiceId)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    permissionDenied = failure is SupabaseHttpException && failure.statusCode in 401..403,
                    error = failure.message ?: "Invoice variance রেকর্ড করা যায়নি।"
                )
            }
        }
    }

    fun refreshGoodsReceiptAuditTimeline() {
        val detail = mutableState.value.goodsReceiptDetail ?: return
        if (mutableState.value.goodsReceiptAuditLoading) return
        val request = ++goodsReceiptAuditRequestSequence
        val receiptId = detail.id
        mutableState.value = mutableState.value.copy(goodsReceiptAuditLoading = true, goodsReceiptAuditError = null)
        scope.launch {
            try {
                val page = repository.fetchGoodsReceiptAuditPage(receiptId, null, null, 20)
                if (request == goodsReceiptAuditRequestSequence && mutableState.value.goodsReceiptDetail?.id == receiptId) {
                    val current = mutableState.value.goodsReceiptDetail ?: return@launch
                    val knownIds = current.auditEvents.map { it.id }.toSet()
                    val newlyArrived = page.events.filterNot { it.id in knownIds }
                    mutableState.value = mutableState.value.copy(
                        goodsReceiptDetail = current.copy(
                            auditEvents = current.auditEvents + newlyArrived,
                            auditEventsHasMore = current.auditEventsHasMore || page.hasMore,
                            auditEventsNextCreatedAt = current.auditEventsNextCreatedAt ?: page.nextCreatedAt,
                            auditEventsNextId = current.auditEventsNextId ?: page.nextId
                        ),
                        goodsReceiptAuditLoading = false,
                        goodsReceiptAuditError = null
                    )
                }
            } catch (cancelled: CancellationException) {
                if (request == goodsReceiptAuditRequestSequence) mutableState.value = mutableState.value.copy(goodsReceiptAuditLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (request == goodsReceiptAuditRequestSequence) mutableState.value = mutableState.value.copy(
                    goodsReceiptAuditLoading = false,
                    goodsReceiptAuditError = failure.message ?: "GRN audit timeline refresh failed."
                )
            }
        }
    }

    fun loadMoreGoodsReceiptAuditEvents() {
        val detail = mutableState.value.goodsReceiptDetail ?: return
        if (!detail.auditEventsHasMore || mutableState.value.goodsReceiptAuditLoading) return
        val beforeCreatedAt = detail.auditEventsNextCreatedAt ?: return
        val beforeId = detail.auditEventsNextId ?: return
        val request = ++goodsReceiptAuditRequestSequence
        val receiptId = detail.id
        mutableState.value = mutableState.value.copy(goodsReceiptAuditLoading = true, goodsReceiptAuditError = null)
        scope.launch {
            try {
                val page = repository.fetchGoodsReceiptAuditPage(receiptId, beforeCreatedAt, beforeId, 20)
                if (request == goodsReceiptAuditRequestSequence && mutableState.value.goodsReceiptDetail?.id == receiptId) {
                    val current = mutableState.value.goodsReceiptDetail ?: return@launch
                    val knownIds = current.auditEvents.map { it.id }.toSet()
                    val olderEvents = page.events.filterNot { it.id in knownIds }
                    mutableState.value = mutableState.value.copy(
                        goodsReceiptDetail = current.copy(
                            auditEvents = olderEvents + current.auditEvents,
                            auditEventsHasMore = page.hasMore,
                            auditEventsNextCreatedAt = page.nextCreatedAt,
                            auditEventsNextId = page.nextId
                        ),
                        goodsReceiptAuditLoading = false,
                        goodsReceiptAuditError = null
                    )
                }
            } catch (cancelled: CancellationException) {
                if (request == goodsReceiptAuditRequestSequence) {
                    mutableState.value = mutableState.value.copy(goodsReceiptAuditLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (request == goodsReceiptAuditRequestSequence) {
                    mutableState.value = mutableState.value.copy(
                        goodsReceiptAuditLoading = false,
                        goodsReceiptAuditError = failure.message ?: "GRN audit timeline লোড হয়নি।"
                    )
                }
            }
        }
    }

    fun loadSupplierInvoiceDetail(id: String) {
        scope.launch {
            try {
                mutableState.value = mutableState.value.copy(
                    supplierInvoiceDetail = repository.fetchSupplierInvoiceDetail(id),
                    invoiceApprovalNeedsReconciliation = false,
                    error = null
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(error = failure.message ?: "Invoice detail লোড হয়নি।")
            }
        }
    }

    private fun mutate(successMessage: String, operation: suspend () -> String) {
        if (mutableState.value.loading || mutableState.value.saving) return
        mutableState.value = mutableState.value.copy(saving = true, error = null, success = null)
        scope.launch {
            try {
                operation()
                mutableState.value = mutableState.value.copy(saving = false, success = successMessage)
                load()
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    permissionDenied = failure is SupabaseHttpException && failure.statusCode in 401..403,
                    error = failure.message ?: "Procurement operation সম্পন্ন হয়নি।"
                )
            }
        }
    }
}
