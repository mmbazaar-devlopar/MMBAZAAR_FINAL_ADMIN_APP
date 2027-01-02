package com.mmbazaar.admin.feature.ownbusiness.orders.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrder
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderOperationsSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSlaSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSlaQueueRow
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderBulkOperationJob
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSavedView
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderAttachment
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderAttachmentDownload
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderDeliveryException
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderFilter
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRepository
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockOperation
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderBinAssignment
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnActiveBinDirectory
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnActiveBinOption
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderLifecycleSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderDetail
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderAttributionTouchDraft
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderFulfilmentSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentDraft
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockRecoveryRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockRecoveryLineRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnLineRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnQcLineRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnLogisticsRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRefundEligibilitySnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerRefundRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerRefundApproval
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerRefundApprovalItemAllocation
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerRefundApprovalRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerCollectionRecordRequest
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionOutcomeUnknownException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class OwnOrdersState(
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val activeBins: List<OwnActiveBinOption> = emptyList(),
    val activeBinsLoading: Boolean = false,
    val activeBinsError: String? = null,
    val orders: List<OwnOrder> = emptyList(),
    val hasMore: Boolean = true,
    val query: String = "",
    val selectedStatus: String = "all",
    val selectedPriority: String = "all",
    val selectedSlaFilter: String = "all",
    val assignedToMeOnly: Boolean = false,
    val savedViews: List<OwnOrderSavedView> = emptyList(),
    val savedViewsLoading: Boolean = false,
    val savedViewsError: String? = null,
    val permissionDenied: Boolean = false,
    val operationLoadingOrderId: String? = null,
    val operationActionOrderId: String? = null,
    val operationSnapshots: Map<String, OwnOrderOperationsSnapshot> = emptyMap(),
    val operationErrors: Map<String, String> = emptyMap(),
    val operationMessages: Map<String, String> = emptyMap(),
    val slaSnapshots: Map<String, OwnOrderSlaSnapshot> = emptyMap(),
    val slaQueueRows: List<OwnOrderSlaQueueRow> = emptyList(),
    val slaQueueFilter: String = "overdue",
    val slaLoadingOrderId: String? = null,
    val slaQueueLoading: Boolean = false,
    val slaErrors: Map<String, String> = emptyMap(),
    val selectedOrderIds: Set<String> = emptySet(),
    val bulkOperationJob: OwnOrderBulkOperationJob? = null,
    val bulkOperationHistory: List<OwnOrderBulkOperationJob> = emptyList(),
    val bulkOperationLoading: Boolean = false,
    val bulkOperationError: String? = null,
    val orderAttachments: Map<String, List<OwnOrderAttachment>> = emptyMap(),
    val attachmentLoadingOrderId: String? = null,
    val attachmentErrors: Map<String, String> = emptyMap(),
    val attachmentDownloadErrors: Map<String, String> = emptyMap(),
    val exportLoading: Boolean = false,
    val exportError: String? = null,
    val deliveryExceptions: List<OwnOrderDeliveryException> = emptyList(),
    val deliveryExceptionQuery: String = "",
    val deliveryExceptionOutcome: String = "all",
    val deliveryExceptionLoading: Boolean = false,
    val deliveryExceptionTotalCount: Int = 0,
    val deliveryExceptionHasMore: Boolean = false,
    val deliveryExceptionError: String? = null,
    val stockOperationOrderId: String? = null,
    val stockOperationMessage: String? = null,
    val stockOperationError: String? = null,
    val stockSnapshotLoadingOrderId: String? = null,
    val stockSnapshots: Map<String, OwnOrderStockSnapshot> = emptyMap(),
    val stockSnapshotErrors: Map<String, String> = emptyMap(),
    val lifecycleLoadingOrderId: String? = null,
    val lifecycleActionOrderId: String? = null,
    val lifecycleActionMessage: String? = null,
    val lifecycleActionError: String? = null,
    val lifecycleSnapshots: Map<String, OwnOrderLifecycleSnapshot> = emptyMap(),
    val lifecycleErrors: Map<String, String> = emptyMap(),
    val detailLoadingOrderId: String? = null,
    val orderDetails: Map<String, OwnOrderDetail> = emptyMap(),
    val orderDetailErrors: Map<String, String> = emptyMap(),
    val attributionActionOrderId: String? = null,
    val attributionActionResultOrderId: String? = null,
    val attributionActionMessage: String? = null,
    val attributionActionError: String? = null,
    val fulfilmentActionOrderId: String? = null,
    val fulfilmentActionMessage: String? = null,
    val fulfilmentActionError: String? = null,
    val shipmentActionOrderId: String? = null,
    val shipmentActionMessage: String? = null,
    val shipmentActionError: String? = null,
    val cancellationActionOrderId: String? = null,
    val cancellationActionMessage: String? = null,
    val cancellationActionError: String? = null,
    val recoveryActionOrderId: String? = null,
    val recoveryActionMessage: String? = null,
    val recoveryActionError: String? = null,
    val recoveryRetryRequest: OwnOrderStockRecoveryRequest? = null,
    val returnActionOrderId: String? = null,
    val returnActionMessage: String? = null,
    val returnActionError: String? = null,
    val returnRetryRequestId: String? = null,
    val returnRetryFingerprint: String? = null,
    val refundEligibilityLoadingOrderId: String? = null,
    val refundEligibility: Map<String, OwnOrderRefundEligibilitySnapshot> = emptyMap(),
    val refundEligibilityErrors: Map<String, String> = emptyMap(),
    val refundActionOrderId: String? = null,
    val refundActionMessage: String? = null,
    val refundActionError: String? = null,
    val refundRetryRequest: OwnCustomerRefundRequest? = null,
    val refundApprovalRetryRequest: OwnCustomerRefundApprovalRequest? = null,
    val refundApprovalRetryOrderId: String? = null,
    val collectionActionOrderId: String? = null,
    val collectionActionMessage: String? = null,
    val collectionActionError: String? = null,
    val collectionRetryRequest: OwnCustomerCollectionRecordRequest? = null,
    val collectionRetryOrderId: String? = null,
    val error: String? = null
) {
    val visibleOrders: List<OwnOrder>
        get() = OwnOrderFilter.filter(orders, query, selectedStatus)

    val availableStatuses: List<String>
        get() = listOf("pending", "confirmed", "processing", "packed", "dispatched", "partially_delivered", "delivered", "returned_to_origin", "cancelled")
}

class OwnOrdersController(
    private val repository: OwnOrderRepository,
    private val activeBinDirectory: OwnActiveBinDirectory,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnOrdersState())
    private var searchJob: Job? = null
    private var detailRequestSequence: Long = 0L
    private var refundEligibilityRequestSequence: Long = 0L
    private var nextDeliveryExceptionOffset = 0
    val state: StateFlow<OwnOrdersState> = mutableState.asStateFlow()

    fun loadActiveBins() {
        val current = mutableState.value
        if (current.activeBins.isNotEmpty() || current.activeBinsLoading) return
        mutableState.value = current.copy(activeBinsLoading = true, activeBinsError = null)
        scope.launch {
            try {
                val bins = activeBinDirectory.fetchActiveBins()
                mutableState.value = mutableState.value.copy(
                    activeBins = bins,
                    activeBinsLoading = false,
                    activeBinsError = null
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(activeBinsLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    activeBinsLoading = false,
                    activeBinsError = failure.message ?: "Active bin directory could not be loaded."
                )
            }
        }
    }

    fun load() {
        val current = mutableState.value
        if (current.loading || current.loadingMore) return
        mutableState.value = current.copy(
            loading = true,
            loadingMore = false,
            activeBins = emptyList(),
            activeBinsLoading = true,
            activeBinsError = null,
            orders = emptyList(),
            hasMore = true,
            error = null,
            permissionDenied = false
        )
        scope.launch {
            try {
                val page = repository.fetchOrdersPage(
                    query = mutableState.value.query, status = mutableState.value.selectedStatus,
                    priority = mutableState.value.selectedPriority, assignedToMe = mutableState.value.assignedToMeOnly,
                    slaFilter = mutableState.value.selectedSlaFilter, offset = 0, limit = PAGE_SIZE
                )
                val activeBinsResult = try {
                    Result.success(activeBinDirectory.fetchActiveBins())
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    Result.failure(failure)
                }
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    activeBins = activeBinsResult.getOrDefault(emptyList()),
                    activeBinsLoading = false,
                    activeBinsError = activeBinsResult.exceptionOrNull()?.message,
                    orders = page,
                    hasMore = page.size == PAGE_SIZE,
                    error = null,
                    permissionDenied = false
                )
                loadOrderSlaQueue(mutableState.value.slaQueueFilter)
                loadSavedOrderViews()
                loadBulkOperationHistory()
                loadDeliveryExceptions()
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    activeBins = emptyList(),
                    activeBinsLoading = false,
                    activeBinsError = failure.message ?: "Active bins could not be loaded.",
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    error = failure.message ?: "নিজস্ব অর্ডার লোড করা যায়নি।"
                )
            }
        }
    }

    fun loadMore() {
        val current = mutableState.value
        if (!current.hasMore || current.loading || current.loadingMore) return
        val offset = current.orders.size
        mutableState.value = current.copy(loadingMore = true, error = null, permissionDenied = false)
        scope.launch {
            try {
                val page = repository.fetchOrdersPage(
                    query = current.query, status = current.selectedStatus,
                    priority = current.selectedPriority, assignedToMe = current.assignedToMeOnly,
                    slaFilter = current.selectedSlaFilter, offset = offset, limit = PAGE_SIZE
                )
                val latest = mutableState.value
                val merged = (latest.orders + page).distinctBy(OwnOrder::id)
                mutableState.value = latest.copy(
                    loadingMore = false,
                    orders = merged,
                    hasMore = page.size == PAGE_SIZE,
                    error = null
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(loadingMore = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    loadingMore = false,
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    error = failure.message ?: "আরও নিজস্ব অর্ডার লোড করা যায়নি।"
                )
            }
        }
    }

    fun loadOrderDetail(orderId: String) {
        if (orderId.isBlank()) return
        val requestSequence = ++detailRequestSequence
        mutableState.value = mutableState.value.copy(
            detailLoadingOrderId = orderId,
            orderDetailErrors = mutableState.value.orderDetailErrors - orderId
        )
        scope.launch {
            try {
                val detail = repository.fetchOrderDetail(orderId)
                if (requestSequence != detailRequestSequence) return@launch
                val current = mutableState.value
                mutableState.value = current.copy(
                    detailLoadingOrderId = null,
                    orderDetails = current.orderDetails + (orderId to detail),
                    lifecycleSnapshots = current.lifecycleSnapshots + (orderId to detail.lifecycle),
                    stockSnapshots = current.stockSnapshots + (orderId to detail.stock)
                )
            } catch (cancelled: CancellationException) {
                if (requestSequence == detailRequestSequence) {
                    mutableState.value = mutableState.value.copy(detailLoadingOrderId = null)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestSequence != detailRequestSequence) return@launch
                val current = mutableState.value
                mutableState.value = current.copy(
                    detailLoadingOrderId = null,
                    orderDetailErrors = current.orderDetailErrors +
                        (orderId to (failure.message ?: "অর্ডারের বিস্তারিত লোড করা যায়নি।"))
                )
            }
        }
    }

    fun recordOrderAttributionTouch(
        orderId: String, draft: OwnOrderAttributionTouchDraft
    ) {
        if (orderId.isBlank() || mutableState.value.attributionActionOrderId != null) return
        mutableState.value = mutableState.value.copy(
            attributionActionOrderId = orderId,
            attributionActionResultOrderId = orderId,
            attributionActionMessage = null,
            attributionActionError = null
        )
        scope.launch {
            try {
                repository.recordOwnOrderAttributionTouch(orderId, draft)
                val current = mutableState.value
                mutableState.value = current.copy(
                    attributionActionOrderId = null,
                    attributionActionResultOrderId = orderId,
                    attributionActionMessage = "Manual attribution touch recorded.",
                    attributionActionError = null
                )
                loadOrderDetail(orderId)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(attributionActionOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    attributionActionOrderId = null,
                    attributionActionResultOrderId = orderId,
                    attributionActionError = failure.message ?: "Attribution touch could not be recorded."
                )
            }
        }
    }

    fun updateOrderDeliveryDestination(
        orderId: String,
        district: String,
        area: String,
        postalCode: String,
        reason: String
    ) {
        val current = mutableState.value.orderDetails[orderId] ?: return
        if (mutableState.value.detailLoadingOrderId != null) return
        mutableState.value = mutableState.value.copy(
            detailLoadingOrderId = orderId,
            orderDetailErrors = mutableState.value.orderDetailErrors - orderId
        )
        scope.launch {
            try {
                val updated = repository.updateOwnOrderDeliveryDestination(
                    orderId, current.deliveryDestinationVersion, district, area, postalCode, reason
                )
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    detailLoadingOrderId = null,
                    orderDetails = latest.orderDetails + (orderId to updated),
                    orderDetailErrors = latest.orderDetailErrors - orderId,
                    lifecycleSnapshots = latest.lifecycleSnapshots + (orderId to updated.lifecycle),
                    stockSnapshots = latest.stockSnapshots + (orderId to updated.stock)
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(detailLoadingOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    detailLoadingOrderId = null,
                    orderDetailErrors = latest.orderDetailErrors +
                        (orderId to (failure.message ?: "ডেলিভারি গন্তব্য আপডেট করা যায়নি।"))
                )
            }
        }
    }

    fun createCustomerReturn(
        orderId: String,
        reason: String,
        evidenceReference: String,
        items: List<OwnCustomerReturnLineRequest>,
        evidenceAttachmentIds: List<String> = emptyList()
    ) {
        if (items.isEmpty() || evidenceAttachmentIds.size > 10 ||
            evidenceAttachmentIds.distinct().size != evidenceAttachmentIds.size ||
            mutableState.value.returnActionOrderId != null) return
        val fingerprint = listOf(
            orderId, reason.trim(), evidenceReference.trim(),
            evidenceAttachmentIds.sorted().joinToString("|"),
            items.sortedBy { it.orderItemId }.joinToString("|") {
                "${it.orderItemId}:${it.returnedQuantity}"
            }
        ).joinToString("::")
        val current = mutableState.value
        val requestId = if (current.returnRetryFingerprint == fingerprint) {
            current.returnRetryRequestId ?: UUID.randomUUID().toString()
        } else UUID.randomUUID().toString()
        mutableState.value = current.copy(
            returnActionOrderId = orderId,
            returnActionMessage = null,
            returnActionError = null,
            returnRetryFingerprint = fingerprint,
            returnRetryRequestId = requestId
        )
        scope.launch {
            try {
                repository.createOwnCustomerReturn(
                    orderId, requestId, reason, evidenceReference, items, evidenceAttachmentIds
                )
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    returnActionOrderId = null,
                    returnActionMessage = "Customer return intake সংরক্ষিত হয়েছে; QC pending।",
                    returnActionError = null,
                    returnRetryFingerprint = null,
                    returnRetryRequestId = null
                )
                loadOrderDetail(orderId)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(returnActionOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    returnActionOrderId = null,
                    returnActionMessage = null,
                    returnActionError = failure.message ?: "Return intake সংরক্ষণ হয়নি। একই তথ্য দিয়ে retry করুন।"
                )
            }
        }
    }

    fun createCustomerReturnLogistics(
        orderId: String,
        method: String,
        reason: String,
        items: List<OwnCustomerReturnLineRequest>
    ) {
        if (orderId.isBlank() || method !in setOf("pickup", "dropoff") ||
            reason.trim().length !in 3..2000 || items.isEmpty() ||
            mutableState.value.returnActionOrderId != null) return
        val fingerprint = listOf(
            "return-logistics", orderId, method, reason.trim(),
            items.sortedBy { it.orderItemId }.joinToString("|") {
                "${it.orderItemId}:${it.returnedQuantity}"
            }
        ).joinToString("::")
        val current = mutableState.value
        val requestId = if (current.returnRetryFingerprint == fingerprint) {
            current.returnRetryRequestId ?: UUID.randomUUID().toString()
        } else UUID.randomUUID().toString()
        mutableState.value = current.copy(
            returnActionOrderId = orderId,
            returnActionMessage = null,
            returnActionError = null,
            returnRetryFingerprint = fingerprint,
            returnRetryRequestId = requestId
        )
        scope.launch {
            try {
                repository.createOwnCustomerReturnLogisticsRequest(orderId, requestId, method, reason, items)
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    returnActionOrderId = null,
                    returnActionMessage = "Customer return pickup/drop-off request saved.",
                    returnActionError = null,
                    returnRetryFingerprint = null,
                    returnRetryRequestId = null
                )
                loadOrderDetail(orderId)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(returnActionOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    returnActionOrderId = null,
                    returnActionMessage = null,
                    returnActionError = failure.message ?: "Return pickup/drop-off request could not be saved."
                )
            }
        }
    }

    fun transitionCustomerReturnLogistics(
        orderId: String,
        request: OwnCustomerReturnLogisticsRequest,
        targetStatus: String,
        carrierName: String = "",
        trackingReference: String = "",
        pickupScheduledAt: String = "",
        warehouseReceiptReference: String = "",
        reason: String
    ) {
        if (orderId.isBlank() || request.logisticsRequestId.isBlank() ||
            mutableState.value.returnActionOrderId != null || reason.trim().length !in 3..2000) return
        mutableState.value = mutableState.value.copy(
            returnActionOrderId = orderId,
            returnActionMessage = null,
            returnActionError = null
        )
        scope.launch {
            try {
                repository.transitionOwnCustomerReturnLogistics(
                    orderId, request.logisticsRequestId, request.version, targetStatus,
                    carrierName, trackingReference, pickupScheduledAt, warehouseReceiptReference, reason
                )
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    returnActionOrderId = null,
                    returnActionMessage = "Customer return logistics updated.",
                    returnActionError = null
                )
                loadOrderDetail(orderId)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(returnActionOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    returnActionOrderId = null,
                    returnActionMessage = null,
                    returnActionError = failure.message ?: "Return logistics could not be updated."
                )
            }
        }
    }

    fun recordCustomerReturnQc(returnId: String, items: List<OwnCustomerReturnQcLineRequest>) {
        val current = mutableState.value
        val orderId = current.orderDetails.values
            .firstOrNull { detail -> detail.customerReturns.returns.any { it.returnId == returnId } }
            ?.orderId ?: return
        if (current.returnActionOrderId != null) return
        mutableState.value = current.copy(
            returnActionOrderId = orderId,
            returnActionMessage = null,
            returnActionError = null
        )
        scope.launch {
            try {
                repository.recordOwnCustomerReturnQc(returnId, items)
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    returnActionOrderId = null,
                    returnActionMessage = "Return QC decision সংরক্ষিত হয়েছে।",
                    returnActionError = null
                )
                loadOrderDetail(orderId)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(returnActionOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    returnActionOrderId = null,
                    returnActionMessage = null,
                    returnActionError = failure.message ?: "Return QC সংরক্ষণ হয়নি।"
                )
            }
        }
    }

    fun loadRefundEligibility(orderId: String) {
        if (orderId.isBlank()) return
        val requestSequence = ++refundEligibilityRequestSequence
        mutableState.value = mutableState.value.copy(
            refundEligibilityLoadingOrderId = orderId,
            refundEligibilityErrors = mutableState.value.refundEligibilityErrors - orderId
        )
        scope.launch {
            try {
                val eligibility = repository.fetchOwnOrderRefundEligibility(orderId)
                if (requestSequence != refundEligibilityRequestSequence) return@launch
                val current = mutableState.value
                mutableState.value = current.copy(
                    refundEligibilityLoadingOrderId = null,
                    refundEligibility = current.refundEligibility + (orderId to eligibility)
                )
            } catch (cancelled: CancellationException) {
                if (requestSequence == refundEligibilityRequestSequence) {
                    mutableState.value = mutableState.value.copy(refundEligibilityLoadingOrderId = null)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestSequence != refundEligibilityRequestSequence) return@launch
                val current = mutableState.value
                mutableState.value = current.copy(
                    refundEligibilityLoadingOrderId = null,
                    refundEligibilityErrors = current.refundEligibilityErrors +
                        (orderId to (failure.message ?: "Refund eligibility লোড করা যায়নি।"))
                )
            }
        }
    }

    fun recordCustomerCollection(
        orderId: String,
        amountText: String,
        paymentChannel: String,
        method: String,
        transactionReference: String,
        note: String
    ) {
        val amount = runCatching { java.math.BigDecimal(amountText.trim()) }.getOrNull()
        val current = mutableState.value
        if (current.collectionActionOrderId != null || amount == null ||
            amount <= java.math.BigDecimal.ZERO || amount.scale() > 2 ||
            method.trim().isBlank()
        ) {
            mutableState.value = current.copy(
                collectionActionError = "Positive actual amount, payment method এবং transaction reference আবশ্যক।"
            )
            return
        }
        val previous = current.collectionRetryRequest
        val matches = previous != null && current.collectionRetryOrderId == orderId &&
            previous.amount == amount &&
            previous.paymentChannel == paymentChannel &&
            previous.method == method.trim() &&
            previous.transactionReference == transactionReference.trim() &&
            previous.note == note.trim()
        val request = if (matches) requireNotNull(previous) else OwnCustomerCollectionRecordRequest(
            requestId = UUID.randomUUID().toString(),
            amount = amount,
            paymentChannel = paymentChannel,
            method = method.trim(),
            transactionReference = transactionReference.trim(),
            note = note.trim()
        )
        mutableState.value = current.copy(
            collectionActionOrderId = orderId,
            collectionActionMessage = null,
            collectionActionError = null,
            collectionRetryRequest = request,
            collectionRetryOrderId = orderId
        )
        scope.launch {
            try {
                repository.recordOwnCustomerCollection(orderId, request)
                val eligibility = repository.fetchOwnOrderRefundEligibility(orderId)
                val detail = repository.fetchOrderDetail(orderId)
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    collectionActionOrderId = null,
                    collectionActionMessage = "প্রকৃত customer collection append-only Own ledger-এ সংরক্ষিত হয়েছে।",
                    collectionActionError = null,
                    collectionRetryRequest = null,
                    collectionRetryOrderId = null,
                    refundEligibility = latest.refundEligibility + (orderId to eligibility),
                    orderDetails = latest.orderDetails + (orderId to detail)
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(collectionActionOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                val unknown = failure is OwnCollectionOutcomeUnknownException ||
                    failure is java.io.IOException
                mutableState.value = mutableState.value.copy(
                    collectionActionOrderId = null,
                    collectionActionMessage = null,
                    collectionActionError = if (unknown) {
                        "Collection request commit হয়েছে কি না নিশ্চিত নয়। একই তথ্য দিয়ে একই request ID পুনরায় ব্যবহার করুন।"
                    } else failure.message ?: "Customer collection সংরক্ষণ করা যায়নি।"
                )
            }
        }
    }

    fun requestCustomerRefundApproval(
        orderId: String,
        returnId: String,
        collectionId: String,
        amount: java.math.BigDecimal,
        paymentChannel: String,
        method: String,
        reason: String,
        itemAllocations: List<OwnCustomerRefundApprovalItemAllocation>,
        deliveryRefundAmount: java.math.BigDecimal,
        feeRefundAmount: java.math.BigDecimal,
        otherAdjustmentAmount: java.math.BigDecimal,
        allocationReason: String
    ) {
        val current = mutableState.value
        if (current.refundActionOrderId != null || amount <= java.math.BigDecimal.ZERO ||
            method.trim().isBlank() || reason.trim().isBlank() || itemAllocations.isEmpty() ||
            allocationReason.trim().length !in 3..2000) return
        val previous = current.refundApprovalRetryRequest
        val matches = previous != null && current.refundApprovalRetryOrderId == orderId &&
            previous.returnId == returnId && previous.collectionId == collectionId &&
            previous.amount == amount && previous.paymentChannel == paymentChannel &&
            previous.method == method.trim() && previous.reason == reason.trim() &&
            previous.itemAllocations == itemAllocations &&
            previous.deliveryRefundAmount == deliveryRefundAmount &&
            previous.feeRefundAmount == feeRefundAmount &&
            previous.otherAdjustmentAmount == otherAdjustmentAmount &&
            previous.allocationReason == allocationReason.trim()
        val request = if (matches) requireNotNull(previous) else OwnCustomerRefundApprovalRequest(
            requestId = UUID.randomUUID().toString(),
            returnId = returnId,
            collectionId = collectionId,
            amount = amount,
            method = method.trim(),
            paymentChannel = paymentChannel,
            reason = reason.trim(),
            itemAllocations = itemAllocations,
            deliveryRefundAmount = deliveryRefundAmount,
            feeRefundAmount = feeRefundAmount,
            otherAdjustmentAmount = otherAdjustmentAmount,
            allocationReason = allocationReason.trim()
        )
        mutableState.value = current.copy(
            refundActionOrderId = orderId,
            refundActionMessage = null,
            refundActionError = null,
            refundApprovalRetryRequest = request,
            refundApprovalRetryOrderId = orderId
        )
        scope.launch {
            try {
                val eligibility = repository.requestOwnCustomerRefundApproval(orderId, request)
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    refundActionOrderId = null,
                    refundActionMessage = "Refund approval request submitted. An independent finance approver must decide it.",
                    refundActionError = null,
                    refundApprovalRetryRequest = null,
                    refundApprovalRetryOrderId = null,
                    refundEligibility = latest.refundEligibility + (orderId to eligibility)
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(refundActionOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    refundActionOrderId = null,
                    refundActionMessage = null,
                    refundActionError = failure.message ?: "Refund approval request could not be saved."
                )
            }
        }
    }

    fun decideCustomerRefundApproval(
        orderId: String,
        approval: OwnCustomerRefundApproval,
        decision: String,
        reason: String
    ) {
        val current = mutableState.value
        if (current.refundActionOrderId != null || approval.status != "pending") return
        mutableState.value = current.copy(
            refundActionOrderId = orderId,
            refundActionMessage = null,
            refundActionError = null
        )
        scope.launch {
            try {
                val eligibility = repository.decideOwnCustomerRefundApproval(
                    orderId, approval.approvalRequestId, approval.version, decision, reason
                )
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    refundActionOrderId = null,
                    refundActionMessage = "Refund approval decision saved.",
                    refundActionError = null,
                    refundEligibility = latest.refundEligibility + (orderId to eligibility)
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(refundActionOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    refundActionOrderId = null,
                    refundActionMessage = null,
                    refundActionError = failure.message ?: "Refund approval decision could not be saved."
                )
            }
        }
    }

    fun recordCustomerRefund(
        orderId: String,
        approvalRequestId: String,
        returnId: String,
        collectionId: String,
        amount: java.math.BigDecimal,
        paymentChannel: String,
        method: String,
        transactionReference: String,
        reason: String
    ) {
        val current = mutableState.value
        if (current.refundActionOrderId != null) return
        val previous = current.refundRetryRequest
        val matches = previous != null &&
            previous.approvalRequestId == approvalRequestId &&
            previous.returnId == returnId &&
            previous.collectionId == collectionId &&
            previous.amount == amount &&
            previous.paymentChannel == paymentChannel &&
            previous.method == method.trim() &&
            previous.transactionReference == transactionReference.trim() &&
            previous.reason == reason.trim()
        val request = if (matches) requireNotNull(previous) else OwnCustomerRefundRequest(
            requestId = UUID.randomUUID().toString(),
            approvalRequestId = approvalRequestId,
            returnId = returnId,
            collectionId = collectionId,
            amount = amount,
            method = method.trim(),
            paymentChannel = paymentChannel,
            transactionReference = transactionReference.trim(),
            reason = reason.trim()
        )
        mutableState.value = current.copy(
            refundActionOrderId = orderId,
            refundActionMessage = null,
            refundActionError = null,
            refundRetryRequest = request
        )
        scope.launch {
            try {
                val eligibility = repository.recordOwnCustomerRefund(orderId, request)
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    refundActionOrderId = null,
                    refundActionMessage = "Actual refund ledger entry সংরক্ষিত হয়েছে।",
                    refundActionError = null,
                    refundRetryRequest = null,
                    refundEligibility = latest.refundEligibility + (orderId to eligibility)
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(refundActionOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    refundActionOrderId = null,
                    refundActionMessage = null,
                    refundActionError = failure.message
                        ?: "Refund ledger entry সংরক্ষিত হয়নি। একই তথ্য দিয়ে নিরাপদ retry করুন।"
                )
            }
        }
    }

    fun receiveStockRecovery(
        orderId: String,
        source: String,
        reason: String,
        evidenceReference: String,
        items: List<OwnOrderStockRecoveryLineRequest>
    ) {
        val current = mutableState.value
        if (current.recoveryActionOrderId != null || items.isEmpty()) return
        val normalizedReason = reason.trim()
        val normalizedEvidence = evidenceReference.trim()
        val invalidBinAssignment = items.any { line ->
            if (line.acceptedQuantity > 0) {
                line.binId.isNullOrBlank() || current.activeBins.none { it.id == line.binId }
            } else {
                line.binId != null
            }
        }
        if (invalidBinAssignment) {
            mutableState.value = current.copy(
                recoveryActionError = "প্রতিটি accepted recovery quantity-এর জন্য সক্রিয় Bin নির্বাচন করুন। Rejected quantity-এর জন্য Bin দেবেন না।"
            )
            return
        }
        val previous = current.recoveryRetryRequest
        val sameRequest = previous != null &&
            previous.source == source &&
            previous.reason == normalizedReason &&
            previous.evidenceReference == normalizedEvidence &&
            previous.items == items
        val request = if (sameRequest) requireNotNull(previous) else OwnOrderStockRecoveryRequest(
            idempotencyKey = UUID.randomUUID().toString(),
            source = source,
            reason = normalizedReason,
            evidenceReference = normalizedEvidence,
            items = items
        )
        mutableState.value = current.copy(
            recoveryActionOrderId = orderId,
            recoveryActionMessage = null,
            recoveryActionError = null,
            recoveryRetryRequest = request
        )
        scope.launch {
            try {
                repository.receiveOwnOrderStockRecovery(orderId, request)
                val detail = repository.fetchOrderDetail(orderId)
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    recoveryActionOrderId = null,
                    recoveryActionMessage = "QC-accepted quantity Own inventory-তে ফেরত যোগ হয়েছে।",
                    recoveryActionError = null,
                    recoveryRetryRequest = null,
                    orderDetails = latest.orderDetails + (orderId to detail)
                )
                load()
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(recoveryActionOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    recoveryActionOrderId = null,
                    recoveryActionMessage = null,
                    recoveryActionError = failure.message
                        ?: "Stock recovery সম্পন্ন হয়নি। একই তথ্য দিয়ে নিরাপদ retry করুন।"
                )
            }
        }
    }

    fun cancelOrder(orderId: String, reason: String) {
        val detail = mutableState.value.orderDetails[orderId] ?: return
        if (detail.lifecycle.status !in listOf("pending", "confirmed", "processing", "packed")) return
        if (mutableState.value.cancellationActionOrderId != null) return
        mutableState.value = mutableState.value.copy(
            cancellationActionOrderId = orderId,
            cancellationActionMessage = null,
            cancellationActionError = null
        )
        scope.launch {
            try {
                repository.cancelOwnOrder(
                    orderId, detail.lifecycle.status, detail.lifecycle.version, reason
                )
                val updated = repository.fetchOrderDetail(orderId)
                val current = mutableState.value
                mutableState.value = current.copy(
                    cancellationActionOrderId = null,
                    cancellationActionMessage = "অর্ডার বাতিল হয়েছে এবং সক্রিয় reservation recovery সম্পন্ন হয়েছে।",
                    cancellationActionError = null,
                    orderDetails = current.orderDetails + (orderId to updated),
                    lifecycleSnapshots = current.lifecycleSnapshots + (orderId to updated.lifecycle),
                    stockSnapshots = current.stockSnapshots + (orderId to updated.stock)
                )
                load()
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(cancellationActionOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    cancellationActionOrderId = null,
                    cancellationActionMessage = null,
                    cancellationActionError = failure.message
                        ?: "Order cancellation সম্পন্ন হয়নি। সর্বশেষ order state refresh করুন।"
                )
            }
        }
    }

    fun saveShipment(orderId: String, draft: OwnOrderShipmentDraft) {
        val detail = mutableState.value.orderDetails[orderId] ?: return
        val expectedShipmentVersion = detail.shipment.shipment?.version ?: 0L
        runShipmentAction(orderId) {
            repository.saveOrderShipment(
                orderId, detail.lifecycle.version, expectedShipmentVersion, draft
            )
        }
    }

    fun dispatchShipment(orderId: String, reason: String, evidenceReference: String) {
        val detail = mutableState.value.orderDetails[orderId] ?: return
        val shipmentVersion = detail.shipment.shipment?.version ?: return
        runShipmentAction(orderId) {
            repository.dispatchOwnOrderShipment(
                orderId, detail.lifecycle.version, shipmentVersion, reason, evidenceReference
            )
        }
    }

    fun recordDeliveryAttempt(
        orderId: String,
        outcome: String,
        recipientName: String,
        receiverPhone: String,
        evidenceReference: String,
        note: String,
        reason: String
    ) {
        val detail = mutableState.value.orderDetails[orderId] ?: return
        val shipmentVersion = detail.shipment.shipment?.version ?: return
        runShipmentAction(orderId) {
            repository.recordDeliveryAttempt(
                orderId,
                detail.lifecycle.version,
                shipmentVersion,
                outcome,
                recipientName,
                receiverPhone,
                evidenceReference,
                note,
                reason
            )
        }
    }

    fun createPackageRtoReturn(
        orderId: String,
        packageId: String,
        expectedPackageVersion: Long,
        reason: String,
        evidenceReference: String
    ) {
        val detail = mutableState.value.orderDetails[orderId] ?: return
        val packageItem = detail.shipment.packages.firstOrNull { it.packageId == packageId } ?: return
        if (packageItem.status != "returned_to_origin" || packageItem.rtoReturnId.isNotBlank()) return
        runShipmentAction(orderId) {
            repository.createOwnPackageRtoReturn(
                orderId, packageId, expectedPackageVersion, reason, evidenceReference
            )
            repository.fetchOrderShipment(orderId)
        }
    }

    fun createPackageRtoReattempt(
        orderId: String,
        packageId: String,
        expectedPackageVersion: Long,
        trackingReference: String,
        routeCode: String,
        pickupScheduledAt: String,
        notes: String,
        reason: String
    ) {
        val detail = mutableState.value.orderDetails[orderId] ?: return
        val packageItem = detail.shipment.packages.firstOrNull { it.packageId == packageId } ?: return
        if (packageItem.status != "returned_to_origin" || packageItem.rtoReturnId.isNotBlank() ||
            packageItem.reattempts.any { it.status in setOf("prepared", "pickup_confirmed", "dispatched", "delivered") }) return
        runShipmentAction(orderId) {
            repository.createOwnPackageRtoReattempt(
                orderId, packageId, expectedPackageVersion, trackingReference,
                routeCode, pickupScheduledAt, notes, reason
            )
            repository.fetchOrderShipment(orderId)
        }
    }

    fun recordPackageRtoReattemptTrackingEvent(
        orderId: String,
        reattemptId: String,
        expectedVersion: Long,
        eventType: String,
        eventLocation: String,
        description: String,
        occurredAt: String
    ) {
        val reattempt = mutableState.value.orderDetails[orderId]?.shipment?.packages
            ?.asSequence()?.flatMap { it.reattempts.asSequence() }?.firstOrNull { it.reattemptId == reattemptId }
            ?: return
        if (reattempt.status !in setOf("pickup_confirmed", "dispatched")) return
        runShipmentAction(orderId) {
            repository.recordOwnPackageRtoReattemptTrackingEvent(
                orderId, reattemptId, expectedVersion, eventType, eventLocation, description, occurredAt
            )
        }
    }

    fun dispatchPackageRtoReattempt(
        orderId: String, reattemptId: String, expectedVersion: Long,
        dispatchReference: String, reason: String
    ) {
        val reattempt = mutableState.value.orderDetails[orderId]?.shipment?.packages
            ?.asSequence()?.flatMap { it.reattempts.asSequence() }?.firstOrNull { it.reattemptId == reattemptId }
            ?: return
        if (reattempt.status != "pickup_confirmed") return
        runShipmentAction(orderId) {
            repository.dispatchOwnPackageRtoReattempt(
                orderId, reattemptId, expectedVersion, dispatchReference, reason
            )
        }
    }

    fun recordPackageRtoReattemptAttempt(
        orderId: String, reattemptId: String, expectedVersion: Long, outcome: String,
        recipientName: String, receiverPhone: String, evidenceReference: String, note: String, reason: String
    ) {
        val reattempt = mutableState.value.orderDetails[orderId]?.shipment?.packages
            ?.asSequence()?.flatMap { it.reattempts.asSequence() }?.firstOrNull { it.reattemptId == reattemptId }
            ?: return
        if (reattempt.status != "dispatched") return
        runShipmentAction(orderId) {
            repository.recordOwnPackageRtoReattemptAttempt(
                orderId, reattemptId, expectedVersion, outcome, recipientName,
                receiverPhone, evidenceReference, note, reason
            )
        }
    }

    fun setShipmentPackageContents(
        orderId: String,
        packageId: String,
        items: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageContentDraft>,
        reason: String
    ) {
        val shipment = mutableState.value.orderDetails[orderId]?.shipment?.shipment ?: return
        if (shipment.status != "prepared") return
        runShipmentAction(orderId) {
            repository.setOwnOrderPackageContents(orderId, shipment.version, packageId, items, reason)
        }
    }

    fun recordPackageDeliveryAttempt(
        orderId: String,
        packageId: String,
        expectedPackageVersion: Long,
        outcome: String,
        recipientName: String,
        receiverPhone: String,
        evidenceReference: String,
        note: String,
        reason: String
    ) {
        val detail = mutableState.value.orderDetails[orderId] ?: return
        val shipment = detail.shipment.shipment ?: return
        if (shipment.status !in setOf("dispatched", "partially_delivered")) return
        runShipmentAction(orderId) {
            repository.recordOwnPackageDeliveryAttempt(
                orderId, detail.lifecycle.version, shipment.version,
                packageId, expectedPackageVersion, outcome, recipientName,
                receiverPhone, evidenceReference, note, reason
            )
        }
    }

    fun recordPackageTrackingEvent(
        orderId: String,
        packageId: String,
        expectedPackageVersion: Long,
        eventType: String,
        eventLocation: String,
        description: String,
        occurredAt: String
    ) {
        val shipment = mutableState.value.orderDetails[orderId]?.shipment?.shipment ?: return
        if (shipment.status != "dispatched") return
        runShipmentAction(orderId) {
            repository.recordOwnPackageTrackingEvent(
                orderId, packageId, expectedPackageVersion, eventType, eventLocation, description, occurredAt
            )
        }
    }

    fun addShipmentPackages(
        orderId: String,
        packages: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageDraft>,
        reason: String
    ) {
        val shipment = mutableState.value.orderDetails[orderId]?.shipment?.shipment ?: return
        if (shipment.status != "prepared" || shipment.carrierType != "courier") return
        runShipmentAction(orderId) {
            repository.addOwnShipmentPackages(orderId, shipment.version, packages, reason)
        }
    }

    fun recordShipmentTrackingEvent(
        orderId: String,
        eventType: String,
        eventLocation: String,
        description: String
    ) {
        val shipmentVersion = mutableState.value.orderDetails[orderId]?.shipment?.shipment?.version ?: return
        runShipmentAction(orderId) {
            repository.recordOwnShipmentTrackingEvent(
                orderId, shipmentVersion, eventType, eventLocation, description
            )
        }
    }

    fun createCourierClaim(
        orderId: String,
        claimType: String,
        requestedAmount: java.math.BigDecimal,
        currencyCode: String,
        reason: String,
        evidenceAttachmentIds: List<String>
    ) {
        val detail = mutableState.value.orderDetails[orderId] ?: return
        val shipment = detail.shipment.shipment ?: return
        runShipmentAction(orderId) {
            repository.createOwnCourierClaim(
                orderId, shipment.shipmentId, claimType, requestedAmount,
                currencyCode, reason, evidenceAttachmentIds
            )
        }
    }

    fun transitionCourierClaim(
        orderId: String,
        claimId: String,
        targetStatus: String,
        approvedAmount: java.math.BigDecimal?,
        decisionNote: String
    ) {
        val claim = mutableState.value.orderDetails[orderId]?.shipment?.courierClaims
            ?.firstOrNull { it.id == claimId } ?: return
        runShipmentAction(orderId) {
            repository.transitionOwnCourierClaim(
                orderId, claimId, claim.version, targetStatus, approvedAmount, decisionNote
            )
        }
    }

    fun recordCourierClaimRecovery(
        orderId: String,
        claimId: String,
        recoveredAmount: java.math.BigDecimal,
        reference: String,
        reason: String
    ) {
        val claim = mutableState.value.orderDetails[orderId]?.shipment?.courierClaims
            ?.firstOrNull { it.id == claimId } ?: return
        runShipmentAction(orderId) {
            repository.recordOwnCourierClaimRecovery(
                orderId, claimId, claim.version, recoveredAmount, reference, reason
            )
        }
    }

    private fun runShipmentAction(
        orderId: String,
        action: suspend () -> OwnOrderShipmentSnapshot
    ) {
        if (orderId.isBlank() || mutableState.value.shipmentActionOrderId != null) return
        mutableState.value = mutableState.value.copy(
            shipmentActionOrderId = orderId,
            shipmentActionMessage = null,
            shipmentActionError = null
        )
        scope.launch {
            try {
                action()
                val detail = repository.fetchOrderDetail(orderId)
                val current = mutableState.value
                mutableState.value = current.copy(
                    shipmentActionOrderId = null,
                    shipmentActionMessage = "Shipment information সংরক্ষিত হয়েছে।",
                    shipmentActionError = null,
                    orderDetails = current.orderDetails + (orderId to detail),
                    lifecycleSnapshots = current.lifecycleSnapshots + (orderId to detail.lifecycle)
                )
                load()
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(shipmentActionOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    shipmentActionOrderId = null,
                    shipmentActionMessage = null,
                    shipmentActionError = failure.message
                        ?: "Shipment action সম্পন্ন হয়নি। সর্বশেষ state refresh করুন।"
                )
            }
        }
    }

    fun startPicking(orderId: String) = runFulfilmentAction(orderId) {
        repository.startOrderPicking(orderId)
    }

    fun updatePickedQuantity(
        orderId: String,
        orderItemId: String,
        quantity: Int,
        reason: String
    ) {
        val detail = mutableState.value.orderDetails[orderId] ?: return
        runFulfilmentAction(orderId) {
            repository.updatePickedQuantity(
                orderId, orderItemId, quantity, detail.fulfilment.version, reason
            )
        }
    }

    fun updatePackCheck(orderId: String, checkKey: String, checked: Boolean, note: String) {
        val detail = mutableState.value.orderDetails[orderId] ?: return
        runFulfilmentAction(orderId) {
            repository.updatePackCheck(
                orderId, checkKey, checked, detail.fulfilment.version, note
            )
        }
    }

    fun recordQc(orderId: String, passed: Boolean, reason: String) {
        val detail = mutableState.value.orderDetails[orderId] ?: return
        runFulfilmentAction(orderId) {
            repository.recordOrderQc(orderId, passed, detail.fulfilment.version, reason)
        }
    }

    fun completePacking(orderId: String, reason: String) {
        val detail = mutableState.value.orderDetails[orderId] ?: return
        runFulfilmentAction(orderId) {
            repository.completeOrderPacking(
                orderId,
                detail.lifecycle.version,
                detail.fulfilment.version,
                reason
            )
        }
    }

    private fun runFulfilmentAction(
        orderId: String,
        action: suspend () -> OwnOrderFulfilmentSnapshot
    ) {
        if (orderId.isBlank() || mutableState.value.fulfilmentActionOrderId != null) return
        mutableState.value = mutableState.value.copy(
            fulfilmentActionOrderId = orderId,
            fulfilmentActionMessage = null,
            fulfilmentActionError = null
        )
        scope.launch {
            try {
                action()
                val detail = repository.fetchOrderDetail(orderId)
                val current = mutableState.value
                mutableState.value = current.copy(
                    fulfilmentActionOrderId = null,
                    fulfilmentActionMessage = "Pick/pack/QC তথ্য সংরক্ষিত হয়েছে।",
                    fulfilmentActionError = null,
                    orderDetails = current.orderDetails + (orderId to detail),
                    lifecycleSnapshots = current.lifecycleSnapshots + (orderId to detail.lifecycle),
                    stockSnapshots = current.stockSnapshots + (orderId to detail.stock)
                )
                load()
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(fulfilmentActionOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    fulfilmentActionOrderId = null,
                    fulfilmentActionMessage = null,
                    fulfilmentActionError = failure.message
                        ?: "Pick/pack/QC action সম্পন্ন হয়নি। সর্বশেষ state refresh করে পুনরায় চেষ্টা করুন।"
                )
            }
        }
    }

    fun loadLifecycle(orderId: String) {
        if (orderId.isBlank() || mutableState.value.lifecycleLoadingOrderId != null) return
        mutableState.value = mutableState.value.copy(
            lifecycleLoadingOrderId = orderId,
            lifecycleErrors = mutableState.value.lifecycleErrors - orderId
        )
        scope.launch {
            try {
                val snapshot = repository.fetchOrderLifecycle(orderId)
                val current = mutableState.value
                mutableState.value = current.copy(
                    lifecycleLoadingOrderId = null,
                    lifecycleSnapshots = current.lifecycleSnapshots + (orderId to snapshot)
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(lifecycleLoadingOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                val current = mutableState.value
                mutableState.value = current.copy(
                    lifecycleLoadingOrderId = null,
                    lifecycleErrors = current.lifecycleErrors +
                        (orderId to (failure.message ?: "Order lifecycle লোড করা যায়নি।"))
                )
            }
        }
    }

    fun transitionStatus(orderId: String, nextStatus: String, reason: String) {
        val snapshot = mutableState.value.lifecycleSnapshots[orderId] ?: return
        if (mutableState.value.lifecycleActionOrderId != null) return
        mutableState.value = mutableState.value.copy(
            lifecycleActionOrderId = orderId,
            lifecycleActionMessage = null,
            lifecycleActionError = null
        )
        scope.launch {
            try {
                val updated = repository.transitionOrderStatus(
                    orderId = orderId,
                    expectedStatus = snapshot.status,
                    expectedVersion = snapshot.version,
                    nextStatus = nextStatus,
                    reason = reason
                )
                val current = mutableState.value
                mutableState.value = current.copy(
                    lifecycleActionOrderId = null,
                    lifecycleActionMessage = "অর্ডার status ${updated.status}-এ পরিবর্তিত হয়েছে।",
                    lifecycleActionError = null,
                    lifecycleSnapshots = current.lifecycleSnapshots + (orderId to updated)
                )
                loadOrderDetail(orderId)
                load()
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(lifecycleActionOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    lifecycleActionOrderId = null,
                    lifecycleActionMessage = null,
                    lifecycleActionError = failure.message
                        ?: "Status পরিবর্তন হয়নি। সর্বশেষ order state refresh করুন।"
                )
            }
        }
    }

    fun loadStockSnapshot(orderId: String) {
        if (orderId.isBlank() || mutableState.value.stockSnapshotLoadingOrderId != null) return
        mutableState.value = mutableState.value.copy(
            stockSnapshotLoadingOrderId = orderId,
            stockSnapshotErrors = mutableState.value.stockSnapshotErrors - orderId
        )
        scope.launch {
            try {
                val snapshot = repository.fetchOrderStockSnapshot(orderId)
                val current = mutableState.value
                mutableState.value = current.copy(
                    stockSnapshotLoadingOrderId = null,
                    stockSnapshots = current.stockSnapshots + (orderId to snapshot)
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(stockSnapshotLoadingOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                val current = mutableState.value
                mutableState.value = current.copy(
                    stockSnapshotLoadingOrderId = null,
                    stockSnapshotErrors = current.stockSnapshotErrors +
                        (orderId to (failure.message ?: "Reservation history লোড করা যায়নি।"))
                )
            }
        }
    }

    fun reserveStock(orderId: String) = runStockOperation(orderId, OwnOrderStockOperation.RESERVE)

    fun releaseStock(orderId: String, reason: String) =
        runStockOperation(orderId, OwnOrderStockOperation.RELEASE, reason)

    fun consumeStock(orderId: String, assignments: List<OwnOrderBinAssignment>) {
        val current = mutableState.value
        val detail = current.orderDetails[orderId] ?: return
        val expected = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.mapValues { (_, rows) -> rows.sumOf { it.quantity } }
        val supplied = assignments.groupBy { it.productId }.mapValues { (_, rows) -> rows.sumOf { it.quantity } }
        if (assignments.isEmpty() || assignments.any {
                it.productId.isBlank() || it.quantity <= 0 || current.activeBins.none { bin -> bin.id == it.binId }
            } || expected != supplied
        ) {
            mutableState.value = current.copy(
                stockOperationError = "প্রতিটি পণ্যের সম্পূর্ণ পরিমাণের জন্য সক্রিয় Bin নির্বাচন করুন।"
            )
            return
        }
        runStockOperation(orderId, OwnOrderStockOperation.CONSUME, binAssignments = assignments)
    }

    private fun runStockOperation(
        orderId: String,
        operation: OwnOrderStockOperation,
        reason: String = "Own order stock reservation released",
        binAssignments: List<OwnOrderBinAssignment> = emptyList()
    ) {
        if (orderId.isBlank() || mutableState.value.stockOperationOrderId != null) return
        mutableState.value = mutableState.value.copy(
            stockOperationOrderId = orderId,
            stockOperationMessage = null,
            stockOperationError = null
        )
        scope.launch {
            try {
                val result = when (operation) {
                    OwnOrderStockOperation.RESERVE -> repository.reserveOrderStock(orderId)
                    OwnOrderStockOperation.RELEASE -> repository.releaseOrderStock(orderId, reason)
                    OwnOrderStockOperation.CONSUME -> repository.consumeOrderStock(orderId, binAssignments)
                }
                mutableState.value = mutableState.value.copy(
                    stockOperationOrderId = null,
                    stockOperationMessage = result.message,
                    stockOperationError = null
                )
                loadOrderDetail(orderId)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(stockOperationOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    stockOperationOrderId = null,
                    stockOperationMessage = null,
                    stockOperationError = failure.message ?: "স্টক অপারেশন সম্পন্ন করা যায়নি।"
                )
            }
        }
    }

    fun exportOwnOrders(
        status: String,
        from: String?,
        to: String?,
        columns: List<String>,
        includePii: Boolean,
        reason: String,
        onReady: (String) -> Unit
    ) {
        if (mutableState.value.exportLoading) return
        mutableState.value = mutableState.value.copy(exportLoading = true, exportError = null)
        scope.launch {
            try {
                val csv = repository.exportOwnOrders(status, from, to, columns, includePii, reason)
                mutableState.value = mutableState.value.copy(exportLoading = false, exportError = null)
                onReady(csv)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    exportLoading = false,
                    exportError = failure.message ?: "Own order export তৈরি করা যায়নি।"
                )
            }
        }
    }

    fun exportRefundApprovalAudit(
        orderId: String,
        from: String?,
        to: String?,
        reason: String,
        onReady: (String) -> Unit
    ) {
        if (mutableState.value.exportLoading || orderId.isBlank()) return
        mutableState.value = mutableState.value.copy(exportLoading = true, exportError = null)
        scope.launch {
            try {
                val csv = repository.exportOwnRefundApprovalAudit(orderId, from, to, reason)
                mutableState.value = mutableState.value.copy(exportLoading = false, exportError = null)
                onReady(csv)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    exportLoading = false,
                    exportError = failure.message ?: "Refund approval audit export তৈরি করা যায়নি।"
                )
            }
        }
    }

    fun loadOrderAttachments(orderId: String) {
        if (mutableState.value.attachmentLoadingOrderId == orderId) return
        mutableState.value = mutableState.value.copy(attachmentLoadingOrderId = orderId)
        scope.launch {
            try {
                val attachments = repository.fetchOrderAttachments(orderId)
                val operations = repository.fetchOrderOperations(orderId)
                mutableState.value = mutableState.value.copy(
                    attachmentLoadingOrderId = null,
                    orderAttachments = mutableState.value.orderAttachments + (orderId to attachments),
                    operationSnapshots = mutableState.value.operationSnapshots + (orderId to operations),
                    attachmentErrors = mutableState.value.attachmentErrors - orderId
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    attachmentLoadingOrderId = null,
                    attachmentErrors = mutableState.value.attachmentErrors + (orderId to (failure.message ?: "Order evidence লোড করা যায়নি।"))
                )
            }
        }
    }

    fun uploadOrderAttachment(orderId: String, fileName: String, mimeType: String, bytes: ByteArray) {
        if (mutableState.value.attachmentLoadingOrderId == orderId) return
        mutableState.value = mutableState.value.copy(attachmentLoadingOrderId = orderId)
        scope.launch {
            try {
                repository.uploadOrderAttachment(orderId, fileName, mimeType, bytes)
                val attachments = repository.fetchOrderAttachments(orderId)
                mutableState.value = mutableState.value.copy(
                    attachmentLoadingOrderId = null,
                    orderAttachments = mutableState.value.orderAttachments + (orderId to attachments),
                    attachmentErrors = mutableState.value.attachmentErrors - orderId
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    attachmentLoadingOrderId = null,
                    attachmentErrors = mutableState.value.attachmentErrors + (orderId to (failure.message ?: "Order evidence upload হয়নি।"))
                )
            }
        }
    }

    fun downloadOrderAttachment(
        attachmentId: String,
        onDownloaded: (OwnOrderAttachmentDownload) -> Unit
    ) {
        scope.launch {
            try {
                val download = repository.downloadOrderAttachment(attachmentId)
                onDownloaded(download)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    attachmentDownloadErrors = mutableState.value.attachmentDownloadErrors +
                        (attachmentId to (failure.message ?: "Order evidence download হয়নি।"))
                )
            }
        }
    }

    fun loadDeliveryExceptions(query: String = mutableState.value.deliveryExceptionQuery, outcome: String = mutableState.value.deliveryExceptionOutcome) {
        if (mutableState.value.deliveryExceptionLoading) return
        nextDeliveryExceptionOffset = 0
        mutableState.value = mutableState.value.copy(
            deliveryExceptionLoading = true, deliveryExceptionQuery = query,
            deliveryExceptionOutcome = outcome, deliveryExceptions = emptyList(),
            deliveryExceptionError = null
        )
        scope.launch {
            try {
                val page = repository.fetchDeliveryExceptions(query, outcome, 0, PAGE_SIZE)
                nextDeliveryExceptionOffset = page.rows.size
                mutableState.value = mutableState.value.copy(
                    deliveryExceptionLoading = false, deliveryExceptions = page.rows,
                    deliveryExceptionTotalCount = page.totalCount,
                    deliveryExceptionHasMore = page.rows.size < page.totalCount
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(deliveryExceptionLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    deliveryExceptionLoading = false,
                    deliveryExceptionError = failure.message ?: "Delivery exception queue লোড হয়নি।"
                )
            }
        }
    }

    fun loadMoreDeliveryExceptions() {
        val current = mutableState.value
        if (current.deliveryExceptionLoading || !current.deliveryExceptionHasMore) return
        mutableState.value = current.copy(deliveryExceptionLoading = true, deliveryExceptionError = null)
        val offset = nextDeliveryExceptionOffset
        scope.launch {
            try {
                val page = repository.fetchDeliveryExceptions(
                    current.deliveryExceptionQuery, current.deliveryExceptionOutcome, offset, PAGE_SIZE
                )
                val latest = mutableState.value
                val merged = (latest.deliveryExceptions + page.rows).distinctBy { it.shipmentId }
                nextDeliveryExceptionOffset = offset + page.rows.size
                mutableState.value = latest.copy(
                    deliveryExceptionLoading = false, deliveryExceptions = merged,
                    deliveryExceptionTotalCount = page.totalCount,
                    deliveryExceptionHasMore = merged.size < page.totalCount
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(deliveryExceptionLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    deliveryExceptionLoading = false,
                    deliveryExceptionError = failure.message ?: "আরও delivery exception লোড হয়নি।"
                )
            }
        }
    }

    fun loadBulkOperationHistory() {
        scope.launch {
            try {
                val history = repository.fetchOrderBulkOperationHistory(50)
                mutableState.value = mutableState.value.copy(bulkOperationHistory = history)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    bulkOperationError = failure.message ?: "Bulk operation history পাওয়া যায়নি।"
                )
            }
        }
    }

    fun openBulkOperationJob(jobId: String) {
        if (mutableState.value.bulkOperationLoading) return
        mutableState.value = mutableState.value.copy(bulkOperationLoading = true, bulkOperationError = null)
        scope.launch {
            try {
                val job = repository.fetchOrderBulkOperation(jobId)
                mutableState.value = mutableState.value.copy(
                    bulkOperationJob = job, bulkOperationLoading = false
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    bulkOperationLoading = false,
                    bulkOperationError = failure.message ?: "Bulk job detail পাওয়া যায়নি।"
                )
            }
        }
    }

    fun exportBulkOperationJob(jobId: String, onReady: (String) -> Unit) {
        if (mutableState.value.bulkOperationLoading) return
        mutableState.value = mutableState.value.copy(bulkOperationLoading = true, bulkOperationError = null)
        scope.launch {
            try {
                val csv = repository.exportOrderBulkOperationCsv(jobId)
                mutableState.value = mutableState.value.copy(bulkOperationLoading = false)
                onReady(csv)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    bulkOperationLoading = false,
                    bulkOperationError = failure.message ?: "Bulk audit export তৈরি হয়নি।"
                )
            }
        }
    }

    fun selectOrderForBulk(orderId: String, selected: Boolean) {
        val current = mutableState.value.selectedOrderIds
        if (selected && current.size >= 100 && orderId !in current) {
            mutableState.value = mutableState.value.copy(bulkOperationError = "একটি bulk dry-run-এ সর্বোচ্চ ১০০টি order নির্বাচন করা যাবে।")
            return
        }
        mutableState.value = mutableState.value.copy(
            selectedOrderIds = if (selected) current + orderId else current - orderId,
            bulkOperationJob = null, bulkOperationError = null
        )
    }

    fun clearBulkSelection() {
        mutableState.value = mutableState.value.copy(
            selectedOrderIds = emptySet(), bulkOperationJob = null, bulkOperationError = null
        )
    }

    fun previewBulkOperation(action: String, payload: Map<String, String>) {
        val selected = mutableState.value.selectedOrderIds.toList()
        if (selected.isEmpty() || mutableState.value.bulkOperationLoading) {
            mutableState.value = mutableState.value.copy(bulkOperationError = "আগে এক বা একাধিক Own order নির্বাচন করুন।")
            return
        }
        mutableState.value = mutableState.value.copy(bulkOperationLoading = true, bulkOperationError = null)
        scope.launch {
            try {
                val job = repository.previewOrderBulkOperation(selected, action, payload)
                mutableState.value = mutableState.value.copy(
                    bulkOperationJob = job, bulkOperationLoading = false, bulkOperationError = null
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    bulkOperationLoading = false,
                    bulkOperationError = failure.message ?: "Bulk dry-run তৈরি করা যায়নি।"
                )
            }
        }
    }

    fun applyBulkOperation(jobId: String) {
        if (mutableState.value.bulkOperationLoading) return
        mutableState.value = mutableState.value.copy(bulkOperationLoading = true, bulkOperationError = null)
        scope.launch {
            try {
                val job = repository.applyOrderBulkOperation(jobId)
                mutableState.value = mutableState.value.copy(
                    bulkOperationJob = job, bulkOperationLoading = false,
                    bulkOperationError = null, selectedOrderIds = emptySet()
                )
                loadBulkOperationHistory()
                load()
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    bulkOperationLoading = false,
                    bulkOperationError = failure.message ?: "Bulk operation apply হয়নি।"
                )
            }
        }
    }

    fun loadOrderSlaQueue(filter: String = "overdue") {
        if (mutableState.value.slaQueueLoading) return
        mutableState.value = mutableState.value.copy(slaQueueLoading = true, slaQueueFilter = filter)
        scope.launch {
            try {
                val rows = repository.fetchOrderSlaQueue(filter, 0, 100)
                mutableState.value = mutableState.value.copy(slaQueueRows = rows, slaQueueLoading = false)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(slaQueueLoading = false)
            }
        }
    }

    fun loadOrderSla(orderId: String) {
        if (mutableState.value.slaLoadingOrderId == orderId) return
        mutableState.value = mutableState.value.copy(slaLoadingOrderId = orderId)
        scope.launch {
            try {
                val snapshot = repository.fetchOrderSla(orderId)
                mutableState.value = mutableState.value.copy(
                    slaLoadingOrderId = null,
                    slaSnapshots = mutableState.value.slaSnapshots + (orderId to snapshot),
                    slaErrors = mutableState.value.slaErrors - orderId
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    slaLoadingOrderId = null,
                    slaErrors = mutableState.value.slaErrors + (orderId to (failure.message ?: "SLA state লোড করা যায়নি।"))
                )
            }
        }
    }

    fun setOrderSla(orderId: String, dueAt: String, expectedVersion: Long, reason: String) {
        if (mutableState.value.slaLoadingOrderId == orderId) return
        mutableState.value = mutableState.value.copy(slaLoadingOrderId = orderId)
        scope.launch {
            try {
                val snapshot = repository.setOrderSla(orderId, dueAt, expectedVersion, reason)
                mutableState.value = mutableState.value.copy(
                    slaLoadingOrderId = null,
                    slaSnapshots = mutableState.value.slaSnapshots + (orderId to snapshot),
                    slaErrors = mutableState.value.slaErrors - orderId
                )
                loadOrderSlaQueue(mutableState.value.slaQueueFilter)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    slaLoadingOrderId = null,
                    slaErrors = mutableState.value.slaErrors + (orderId to (failure.message ?: "SLA target save হয়নি।"))
                )
            }
        }
    }

    fun escalateOrderSla(orderId: String, expectedVersion: Long, reason: String) {
        if (mutableState.value.slaLoadingOrderId == orderId) return
        mutableState.value = mutableState.value.copy(slaLoadingOrderId = orderId)
        scope.launch {
            try {
                val snapshot = repository.escalateOrderSla(orderId, expectedVersion, reason)
                mutableState.value = mutableState.value.copy(
                    slaLoadingOrderId = null,
                    slaSnapshots = mutableState.value.slaSnapshots + (orderId to snapshot),
                    slaErrors = mutableState.value.slaErrors - orderId
                )
                loadOrderSlaQueue(mutableState.value.slaQueueFilter)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    slaLoadingOrderId = null,
                    slaErrors = mutableState.value.slaErrors + (orderId to (failure.message ?: "SLA escalation হয়নি।"))
                )
            }
        }
    }

    fun resolveOrderSla(orderId: String, resolved: Boolean, expectedVersion: Long, reason: String) {
        if (mutableState.value.slaLoadingOrderId == orderId) return
        mutableState.value = mutableState.value.copy(slaLoadingOrderId = orderId)
        scope.launch {
            try {
                val snapshot = repository.resolveOrderSla(orderId, resolved, expectedVersion, reason)
                mutableState.value = mutableState.value.copy(
                    slaLoadingOrderId = null,
                    slaSnapshots = mutableState.value.slaSnapshots + (orderId to snapshot),
                    slaErrors = mutableState.value.slaErrors - orderId
                )
                loadOrderSlaQueue(mutableState.value.slaQueueFilter)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    slaLoadingOrderId = null,
                    slaErrors = mutableState.value.slaErrors + (orderId to (failure.message ?: "SLA state update হয়নি।"))
                )
            }
        }
    }

    fun loadOrderOperations(orderId: String) {
        if (mutableState.value.operationLoadingOrderId == orderId) return
        mutableState.value = mutableState.value.copy(
            operationLoadingOrderId = orderId,
            operationErrors = mutableState.value.operationErrors - orderId
        )
        scope.launch {
            try {
                val snapshot = repository.fetchOrderOperations(orderId)
                mutableState.value = mutableState.value.copy(
                    operationLoadingOrderId = null,
                    operationSnapshots = mutableState.value.operationSnapshots + (orderId to snapshot),
                    operationErrors = mutableState.value.operationErrors - orderId
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    operationLoadingOrderId = null,
                    operationErrors = mutableState.value.operationErrors + (orderId to (failure.message ?: "Order operations লোড করা যায়নি।"))
                )
            }
        }
    }

    fun updateOrderOperations(
        orderId: String,
        assigneeId: String?,
        assignToMe: Boolean,
        priority: String,
        tags: List<String>,
        expectedVersion: Long,
        reason: String
    ) {
        if (mutableState.value.operationActionOrderId == orderId) return
        mutableState.value = mutableState.value.copy(
            operationActionOrderId = orderId,
            operationErrors = mutableState.value.operationErrors - orderId,
            operationMessages = mutableState.value.operationMessages - orderId
        )
        scope.launch {
            try {
                val snapshot = repository.updateOrderOperations(
                    orderId, assigneeId, assignToMe, priority, tags, expectedVersion, reason
                )
                mutableState.value = mutableState.value.copy(
                    operationActionOrderId = null,
                    operationSnapshots = mutableState.value.operationSnapshots + (orderId to snapshot),
                    operationMessages = mutableState.value.operationMessages + (orderId to "Queue assignment/priority/tags সংরক্ষিত হয়েছে।"),
                    operationErrors = mutableState.value.operationErrors - orderId
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    operationActionOrderId = null,
                    operationErrors = mutableState.value.operationErrors + (orderId to (failure.message ?: "Queue operations update হয়নি।"))
                )
            }
        }
    }

    fun addOrderInternalNote(orderId: String, note: String) {
        if (mutableState.value.operationActionOrderId == orderId) return
        mutableState.value = mutableState.value.copy(
            operationActionOrderId = orderId,
            operationErrors = mutableState.value.operationErrors - orderId,
            operationMessages = mutableState.value.operationMessages - orderId
        )
        scope.launch {
            try {
                val snapshot = repository.addOrderInternalNote(orderId, note)
                mutableState.value = mutableState.value.copy(
                    operationActionOrderId = null,
                    operationSnapshots = mutableState.value.operationSnapshots + (orderId to snapshot),
                    operationMessages = mutableState.value.operationMessages + (orderId to "Internal note append-only timeline-এ যোগ হয়েছে।"),
                    operationErrors = mutableState.value.operationErrors - orderId
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    operationActionOrderId = null,
                    operationErrors = mutableState.value.operationErrors + (orderId to (failure.message ?: "Internal note যোগ করা যায়নি।"))
                )
            }
        }
    }

    fun filterPriority(priority: String) {
        mutableState.value = mutableState.value.copy(selectedPriority = priority)
        scheduleFilteredReload()
    }

    fun filterSla(slaFilter: String) {
        mutableState.value = mutableState.value.copy(selectedSlaFilter = slaFilter)
        scheduleFilteredReload()
    }

    fun setAssignedToMeOnly(enabled: Boolean) {
        mutableState.value = mutableState.value.copy(assignedToMeOnly = enabled)
        scheduleFilteredReload()
    }

    private fun scheduleFilteredReload() {
        searchJob?.cancel()
        searchJob = scope.launch {
            while (mutableState.value.loading || mutableState.value.loadingMore) delay(50)
            load()
        }
    }

    fun loadSavedOrderViews() {
        if (mutableState.value.savedViewsLoading) return
        mutableState.value = mutableState.value.copy(savedViewsLoading = true, savedViewsError = null)
        scope.launch {
            try {
                val views = repository.fetchOwnOrderSavedViews()
                mutableState.value = mutableState.value.copy(savedViews = views, savedViewsLoading = false)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    savedViewsLoading = false,
                    savedViewsError = failure.message ?: "Saved queue views লোড করা যায়নি।"
                )
            }
        }
    }

    fun saveCurrentOrderView(name: String) {
        if (mutableState.value.savedViewsLoading) return
        val current = mutableState.value
        mutableState.value = current.copy(savedViewsLoading = true, savedViewsError = null)
        scope.launch {
            try {
                repository.saveOwnOrderSavedView(
                    name, current.selectedStatus, current.selectedPriority,
                    current.selectedSlaFilter, current.assignedToMeOnly
                )
                val views = repository.fetchOwnOrderSavedViews()
                mutableState.value = mutableState.value.copy(savedViews = views, savedViewsLoading = false)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    savedViewsLoading = false,
                    savedViewsError = failure.message ?: "Saved queue view সংরক্ষণ করা যায়নি।"
                )
            }
        }
    }

    fun deleteSavedOrderView(viewId: String) {
        if (mutableState.value.savedViewsLoading) return
        mutableState.value = mutableState.value.copy(savedViewsLoading = true, savedViewsError = null)
        scope.launch {
            try {
                repository.deleteOwnOrderSavedView(viewId)
                val views = repository.fetchOwnOrderSavedViews()
                mutableState.value = mutableState.value.copy(savedViews = views, savedViewsLoading = false)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    savedViewsLoading = false,
                    savedViewsError = failure.message ?: "Saved queue view মুছে ফেলা যায়নি।"
                )
            }
        }
    }

    fun applySavedOrderView(view: OwnOrderSavedView) {
        mutableState.value = mutableState.value.copy(
            selectedStatus = view.statusFilter,
            selectedPriority = view.priorityFilter,
            selectedSlaFilter = view.slaFilter,
            assignedToMeOnly = view.assignedToMe
        )
        scheduleFilteredReload()
    }

    fun search(query: String) {
        mutableState.value = mutableState.value.copy(query = query)
        searchJob?.cancel()
        searchJob = scope.launch {
            delay(350)
            while (mutableState.value.loading || mutableState.value.loadingMore) delay(50)
            load()
        }
    }

    fun filterStatus(status: String) {
        mutableState.value = mutableState.value.copy(selectedStatus = status)
        searchJob?.cancel()
        searchJob = scope.launch {
            while (mutableState.value.loading || mutableState.value.loadingMore) delay(50)
            load()
        }
    }

    private companion object {
        const val PAGE_SIZE = 50
    }
}
