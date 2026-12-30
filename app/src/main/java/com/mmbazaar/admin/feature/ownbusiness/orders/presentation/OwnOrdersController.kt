package com.mmbazaar.admin.feature.ownbusiness.orders.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrder
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderFilter
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRepository
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockOperation
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderLifecycleSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderDetail
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderFulfilmentSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentSnapshot
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentDraft
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockRecoveryRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockRecoveryLineRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class OwnOrdersState(
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val orders: List<OwnOrder> = emptyList(),
    val hasMore: Boolean = true,
    val query: String = "",
    val selectedStatus: String = "all",
    val permissionDenied: Boolean = false,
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
    val error: String? = null
) {
    val visibleOrders: List<OwnOrder>
        get() = OwnOrderFilter.filter(orders, query, selectedStatus)

    val availableStatuses: List<String>
        get() = orders.map { it.status.trim() }
            .filter(String::isNotBlank)
            .distinct()
            .sorted()
}

class OwnOrdersController(
    private val repository: OwnOrderRepository,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnOrdersState())
    val state: StateFlow<OwnOrdersState> = mutableState.asStateFlow()

    fun load() {
        val current = mutableState.value
        if (current.loading || current.loadingMore) return
        mutableState.value = current.copy(
            loading = true,
            loadingMore = false,
            orders = emptyList(),
            hasMore = true,
            error = null,
            permissionDenied = false
        )
        scope.launch {
            try {
                val page = repository.fetchOrdersPage(offset = 0, limit = PAGE_SIZE)
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    orders = page,
                    hasMore = page.size == PAGE_SIZE,
                    error = null,
                    permissionDenied = false
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    loading = false,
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
                val page = repository.fetchOrdersPage(offset = offset, limit = PAGE_SIZE)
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
        if (orderId.isBlank() || mutableState.value.detailLoadingOrderId != null) return
        mutableState.value = mutableState.value.copy(
            detailLoadingOrderId = orderId,
            orderDetailErrors = mutableState.value.orderDetailErrors - orderId
        )
        scope.launch {
            try {
                val detail = repository.fetchOrderDetail(orderId)
                val current = mutableState.value
                mutableState.value = current.copy(
                    detailLoadingOrderId = null,
                    orderDetails = current.orderDetails + (orderId to detail),
                    lifecycleSnapshots = current.lifecycleSnapshots + (orderId to detail.lifecycle),
                    stockSnapshots = current.stockSnapshots + (orderId to detail.stock)
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(detailLoadingOrderId = null)
                throw cancelled
            } catch (failure: Exception) {
                val current = mutableState.value
                mutableState.value = current.copy(
                    detailLoadingOrderId = null,
                    orderDetailErrors = current.orderDetailErrors +
                        (orderId to (failure.message ?: "অর্ডারের বিস্তারিত লোড করা যায়নি।"))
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

    fun consumeStock(orderId: String) = runStockOperation(orderId, OwnOrderStockOperation.CONSUME)

    private fun runStockOperation(
        orderId: String,
        operation: OwnOrderStockOperation,
        reason: String = "Own order stock reservation released"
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
                    OwnOrderStockOperation.CONSUME -> repository.consumeOrderStock(orderId)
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

    fun search(query: String) {
        mutableState.value = mutableState.value.copy(query = query)
    }

    fun filterStatus(status: String) {
        mutableState.value = mutableState.value.copy(selectedStatus = status)
    }

    private companion object {
        const val PAGE_SIZE = 50
    }
}
