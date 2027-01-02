package com.mmbazaar.admin.feature.ownbusiness.inventory.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryProjection
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryReconciliation
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnReturnRecoveryReconciliation
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnBinTransferReconciliation
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnOrderStockConsumptionReconciliation
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnStocktakeApplicationReconciliation
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnGrnPurchaseBinReconciliation
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySnapshot
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryVariantReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.UUID
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnActiveBinOption

enum class OwnInventoryMessage {
    MOVEMENT_LOAD_FAILED,
    INVENTORY_LOAD_FAILED,
    LOAD_MORE_MOVEMENTS_FAILED,
    MOVEMENT_FILTER_INVALID,
    ADJUSTMENT_INPUT_REQUIRED,
    ADJUSTMENT_INVALID,
    ADJUSTMENT_SAVED,
    ADJUSTMENT_OUTCOME_UNKNOWN,
    ADJUSTMENT_FAILED
}

data class OwnInventoryState(
    val isLoading: Boolean = false,
    val movementLoading: Boolean = false,
    val movementsHasMore: Boolean = true,
    val movementError: String? = null,
    val movementErrorMessage: OwnInventoryMessage? = null,
    val products: List<com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryProduct> = emptyList(),
    val activeBins: List<OwnActiveBinOption> = emptyList(),
    val activeBinsLoading: Boolean = false,
    val activeBinsError: String? = null,
    val snapshot: OwnInventorySnapshot? = null,
    val query: String = "",
    val movementTypeFilter: String = "all",
    val movementFromDate: String = "",
    val movementToDate: String = "",
    val movementFilterErrorMessage: OwnInventoryMessage? = null,
    val busyProductIds: Set<String> = emptySet(),
    val permissionDenied: Boolean = false,
    val error: String? = null,
    val success: String? = null,
    val errorMessage: OwnInventoryMessage? = null,
    val successMessage: OwnInventoryMessage? = null,
    val requiresRefresh: Boolean = false,
    val adjustmentOutcomeUnknown: Boolean = false,
    val variantReferencesByProduct: Map<String, List<OwnInventoryVariantReference>> = emptyMap(),
    val variantReferencesLoadingProductId: String? = null,
    val variantReferencesErrors: Map<String, String> = emptyMap(),
    val exportLoading: Boolean = false,
    val exportError: String? = null,
    val exportTruncated: Boolean = false,
    val exportRowCount: Int = 0,
    val exportTotalCount: Int = 0,
    val reconciliation: OwnInventoryReconciliation? = null,
    val reconciliationLoading: Boolean = false,
    val reconciliationError: String? = null,
    val returnRecoveryReconciliation: OwnReturnRecoveryReconciliation? = null,
    val returnRecoveryLoading: Boolean = false,
    val returnRecoveryError: String? = null,
    val binTransferReconciliation: OwnBinTransferReconciliation? = null,
    val binTransferLoading: Boolean = false,
    val binTransferError: String? = null,
    val orderStockReconciliation: OwnOrderStockConsumptionReconciliation? = null,
    val orderStockReconciliationLoading: Boolean = false,
    val orderStockReconciliationError: String? = null,
    val orderStockConsumptionLoadedAt: String? = null,
    val stocktakeApplicationReconciliation: OwnStocktakeApplicationReconciliation? = null,
    val stocktakeApplicationLoading: Boolean = false,
    val stocktakeApplicationError: String? = null,
    val grnPurchaseBinReconciliation: OwnGrnPurchaseBinReconciliation? = null,
    val grnPurchaseBinLoading: Boolean = false,
    val grnPurchaseBinError: String? = null,
) {
    val visibleProducts
        get() = products.filter {
            query.isBlank() || it.title.contains(query.trim(), ignoreCase = true)
        }
    val visibleMovements
        get() = snapshot?.movements.orEmpty().filter { movement ->
            val matchesQuery = query.isBlank() ||
                movement.productTitle.contains(query.trim(), ignoreCase = true) ||
                movement.vendorName.contains(query.trim(), ignoreCase = true) ||
                movement.invoiceRef.contains(query.trim(), ignoreCase = true) ||
                movement.reason.contains(query.trim(), ignoreCase = true)
            val movementDate = movement.createdAt.take(10)
            matchesQuery &&
                (movementTypeFilter == "all" || movement.type == movementTypeFilter) &&
                (movementFromDate.isBlank() || movementDate >= movementFromDate) &&
                (movementToDate.isBlank() || movementDate <= movementToDate)
        }
}

class OwnInventoryController(
    private val repository: OwnInventoryRepository,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnInventoryState())
    val state: StateFlow<OwnInventoryState> = mutableState.asStateFlow()
    private val movementPageSize = 50
    private var nextMovementOffset = 0
    private var reconciliationRequestId = 0L
    private var movementRequestId = 0L
    private var nextOrderStockConsumptionOffset = 0
    private var orderStockConsumptionRequestId = 0L
    private var nextGrnPurchaseBinOffset = 0
    private var grnPurchaseBinRequestId = 0L

    fun load() {
        loadReconciliation()
        loadReturnRecoveryReconciliation()
        loadBinTransferReconciliation()
        loadOrderStockConsumptionReconciliation()
        loadStocktakeApplicationReconciliation()
        loadGrnPurchaseBinReconciliation()
        if (mutableState.value.isLoading || mutableState.value.busyProductIds.isNotEmpty()) return
        val movementLoadId = ++movementRequestId
        mutableState.value = mutableState.value.copy(
            isLoading = true, activeBins = emptyList(), activeBinsLoading = true, activeBinsError = null,
            error = null, success = null, errorMessage = null, successMessage = null, permissionDenied = false,
            movementError = null, movementErrorMessage = null, movementLoading = false
        )
        scope.launch {
            try {
                val snapshot = repository.fetchSnapshot()
                val activeBinsResult = try {
                    Result.success(repository.fetchActiveBins())
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    Result.failure(failure)
                }
                try {
                    val filters = mutableState.value
                    val movements = repository.fetchMovementsPage(
                        0, movementPageSize, filters.query, filters.movementTypeFilter,
                        filters.movementFromDate, filters.movementToDate
                    )
                    val latestState = mutableState.value
                    if (movementLoadId == movementRequestId) nextMovementOffset = movements.size
                    mutableState.value = latestState.copy(
                        isLoading = false,
                        products = snapshot.products,
                        activeBins = activeBinsResult.getOrDefault(emptyList()),
                        activeBinsLoading = false,
                        activeBinsError = activeBinsResult.exceptionOrNull()?.message,
                        snapshot = snapshot.copy(movements = if (movementLoadId == movementRequestId)
                            movements else latestState.snapshot?.movements.orEmpty()),
                        movementsHasMore = if (movementLoadId == movementRequestId)
                            movements.size == movementPageSize else latestState.movementsHasMore,
                        movementLoading = if (movementLoadId == movementRequestId) false else latestState.movementLoading,
                        movementError = if (movementLoadId == movementRequestId) null else latestState.movementError,
                        movementErrorMessage = if (movementLoadId == movementRequestId) null else latestState.movementErrorMessage,
                        error = null,
                        errorMessage = null,
                        requiresRefresh = false,
                        adjustmentOutcomeUnknown = false
                    )
                } catch (historyFailure: CancellationException) {
                    throw historyFailure
                } catch (historyFailure: Exception) {
                    val latestState = mutableState.value
                    if (movementLoadId == movementRequestId) nextMovementOffset = 0
                    mutableState.value = latestState.copy(
                        isLoading = false,
                        products = snapshot.products,
                        activeBins = activeBinsResult.getOrDefault(emptyList()),
                        activeBinsLoading = false,
                        activeBinsError = activeBinsResult.exceptionOrNull()?.message,
                        snapshot = snapshot.copy(movements = if (movementLoadId == movementRequestId)
                            emptyList() else latestState.snapshot?.movements.orEmpty()),
                        movementsHasMore = if (movementLoadId == movementRequestId) true else latestState.movementsHasMore,
                        movementLoading = if (movementLoadId == movementRequestId) false else latestState.movementLoading,
                        movementError = if (movementLoadId == movementRequestId) historyFailure.message else latestState.movementError,
                        movementErrorMessage = if (movementLoadId == movementRequestId && historyFailure.message == null)
                            OwnInventoryMessage.MOVEMENT_LOAD_FAILED else latestState.movementErrorMessage,
                        error = null,
                        requiresRefresh = false,
                        adjustmentOutcomeUnknown = false
                    )
                }
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(isLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    isLoading = false,
                    activeBins = emptyList(), activeBinsLoading = false,
                    activeBinsError = failure.message ?: "Active bins could not be loaded.",
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    error = failure.message, errorMessage = if (failure.message == null) OwnInventoryMessage.INVENTORY_LOAD_FAILED else null
                )
            }
        }
    }

    fun loadReconciliation() {
        if (mutableState.value.reconciliationLoading) return
        val requestId = ++reconciliationRequestId
        mutableState.value = mutableState.value.copy(
            reconciliationLoading = true,
            reconciliationError = null
        )
        scope.launch {
            try {
                val result = repository.fetchReconciliation()
                if (requestId != reconciliationRequestId) return@launch
                mutableState.value = mutableState.value.copy(
                    reconciliation = result,
                    reconciliationLoading = false,
                    reconciliationError = null
                )
            } catch (cancelled: CancellationException) {
                if (requestId == reconciliationRequestId) {
                    mutableState.value = mutableState.value.copy(reconciliationLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestId == reconciliationRequestId) {
                    mutableState.value = mutableState.value.copy(
                        reconciliationLoading = false,
                        reconciliationError = failure.message ?: "Stock reconciliation লোড করা যায়নি।"
                    )
                }
            }
        }
    }

    fun loadStocktakeApplicationReconciliation() {
        if (mutableState.value.stocktakeApplicationLoading) return
        mutableState.value = mutableState.value.copy(stocktakeApplicationLoading = true, stocktakeApplicationError = null)
        scope.launch {
            try {
                val result = repository.fetchStocktakeApplicationReconciliation(200, 0)
                mutableState.value = mutableState.value.copy(
                    stocktakeApplicationReconciliation = result, stocktakeApplicationLoading = false,
                    stocktakeApplicationError = null
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(stocktakeApplicationLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    stocktakeApplicationLoading = false,
                    stocktakeApplicationError = failure.message ?: "Stocktake application reconciliation লোড করা যায়নি।"
                )
            }
        }
    }

    fun loadGrnPurchaseBinReconciliation() {
        if (mutableState.value.grnPurchaseBinLoading) return
        val requestId = ++grnPurchaseBinRequestId
        nextGrnPurchaseBinOffset = 0
        mutableState.value = mutableState.value.copy(
            grnPurchaseBinLoading = true,
            grnPurchaseBinError = null,
            grnPurchaseBinReconciliation = null
        )
        scope.launch {
            try {
                val result = repository.fetchGrnPurchaseBinReconciliation(200, 0)
                if (requestId != grnPurchaseBinRequestId) return@launch
                nextGrnPurchaseBinOffset = result.rows.size
                mutableState.value = mutableState.value.copy(
                    grnPurchaseBinReconciliation = result,
                    grnPurchaseBinLoading = false,
                    grnPurchaseBinError = null
                )
            } catch (cancelled: CancellationException) {
                if (requestId == grnPurchaseBinRequestId) {
                    mutableState.value = mutableState.value.copy(grnPurchaseBinLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestId == grnPurchaseBinRequestId) {
                    mutableState.value = mutableState.value.copy(
                        grnPurchaseBinLoading = false,
                        grnPurchaseBinError = failure.message ?: "GRN purchase/bin reconciliation লোড করা যায়নি।"
                    )
                }
            }
        }
    }

    fun loadMoreGrnPurchaseBinReconciliation() {
        val current = mutableState.value
        val existing = current.grnPurchaseBinReconciliation ?: return
        if (current.grnPurchaseBinLoading || !existing.hasMore) return
        val requestId = grnPurchaseBinRequestId
        val offset = nextGrnPurchaseBinOffset
        mutableState.value = current.copy(grnPurchaseBinLoading = true, grnPurchaseBinError = null)
        scope.launch {
            try {
                val page = repository.fetchGrnPurchaseBinReconciliation(200, offset)
                if (requestId != grnPurchaseBinRequestId) return@launch
                nextGrnPurchaseBinOffset = offset + page.rows.size
                val latest = mutableState.value
                val previous = latest.grnPurchaseBinReconciliation ?: page
                mutableState.value = latest.copy(
                    grnPurchaseBinLoading = false,
                    grnPurchaseBinError = null,
                    grnPurchaseBinReconciliation = page.copy(rows = previous.rows + page.rows)
                )
            } catch (cancelled: CancellationException) {
                if (requestId == grnPurchaseBinRequestId) {
                    mutableState.value = mutableState.value.copy(grnPurchaseBinLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestId == grnPurchaseBinRequestId) {
                    mutableState.value = mutableState.value.copy(
                        grnPurchaseBinLoading = false,
                        grnPurchaseBinError = failure.message ?: "আরও GRN reconciliation লোড করা যায়নি।"
                    )
                }
            }
        }
    }

    fun loadOrderStockConsumptionReconciliation() {
        if (mutableState.value.orderStockReconciliationLoading) return
        val requestId = ++orderStockConsumptionRequestId
        nextOrderStockConsumptionOffset = 0
        mutableState.value = mutableState.value.copy(
            orderStockReconciliationLoading = true,
            orderStockReconciliationError = null
        )
        scope.launch {
            try {
                val result = repository.fetchOrderStockConsumptionReconciliation(200, 0)
                if (requestId != orderStockConsumptionRequestId) return@launch
                nextOrderStockConsumptionOffset = result.rows.size
                mutableState.value = mutableState.value.copy(
                    orderStockReconciliation = result,
                    orderStockReconciliationLoading = false,
                    orderStockReconciliationError = null,
                    orderStockConsumptionLoadedAt = java.time.Instant.now().toString()
                )
            } catch (cancelled: CancellationException) {
                if (requestId == orderStockConsumptionRequestId) {
                    mutableState.value = mutableState.value.copy(orderStockReconciliationLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestId == orderStockConsumptionRequestId) {
                    mutableState.value = mutableState.value.copy(
                        orderStockReconciliationLoading = false,
                        orderStockReconciliationError = failure.message ?: "Order stock consumption reconciliation লোড করা যায়নি।"
                    )
                }
            }
        }
    }

    fun loadMoreOrderStockConsumptionReconciliation() {
        val current = mutableState.value
        val existing = current.orderStockReconciliation ?: return
        if (current.orderStockReconciliationLoading || !existing.hasMore) return
        val requestId = orderStockConsumptionRequestId
        val offset = nextOrderStockConsumptionOffset
        mutableState.value = current.copy(orderStockReconciliationLoading = true, orderStockReconciliationError = null)
        scope.launch {
            try {
                val page = repository.fetchOrderStockConsumptionReconciliation(200, offset)
                if (requestId != orderStockConsumptionRequestId) return@launch
                nextOrderStockConsumptionOffset = offset + page.rows.size
                val latest = mutableState.value
                val previous = latest.orderStockReconciliation ?: page
                mutableState.value = latest.copy(
                    orderStockReconciliationLoading = false,
                    orderStockReconciliationError = null,
                    orderStockReconciliation = page.copy(rows = previous.rows + page.rows)
                )
            } catch (cancelled: CancellationException) {
                if (requestId == orderStockConsumptionRequestId) {
                    mutableState.value = mutableState.value.copy(orderStockReconciliationLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestId == orderStockConsumptionRequestId) {
                    mutableState.value = mutableState.value.copy(
                        orderStockReconciliationLoading = false,
                        orderStockReconciliationError = failure.message ?: "আরও order stock reconciliation লোড করা যায়নি।"
                    )
                }
            }
        }
    }

    fun loadBinTransferReconciliation() {
        if (mutableState.value.binTransferLoading) return
        mutableState.value = mutableState.value.copy(binTransferLoading = true, binTransferError = null)
        scope.launch {
            try {
                val result = repository.fetchBinTransferReconciliation(200, 0)
                mutableState.value = mutableState.value.copy(
                    binTransferReconciliation = result, binTransferLoading = false, binTransferError = null
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(binTransferLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    binTransferLoading = false,
                    binTransferError = failure.message ?: "Bin transfer reconciliation লোড করা যায়নি।"
                )
            }
        }
    }

    fun loadReturnRecoveryReconciliation() {
        if (mutableState.value.returnRecoveryLoading) return
        mutableState.value = mutableState.value.copy(returnRecoveryLoading = true, returnRecoveryError = null)
        scope.launch {
            try {
                val result = repository.fetchReturnRecoveryReconciliation(200, 0)
                mutableState.value = mutableState.value.copy(
                    returnRecoveryReconciliation = result, returnRecoveryLoading = false, returnRecoveryError = null
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(returnRecoveryLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    returnRecoveryLoading = false,
                    returnRecoveryError = failure.message ?: "Customer return recovery reconciliation লোড করা যায়নি।"
                )
            }
        }
    }

    fun loadMoreMovements() {
        val current = mutableState.value
        if (current.isLoading || current.movementLoading || !current.movementsHasMore) return
        val requestId = movementRequestId
        mutableState.value = current.copy(movementLoading = true, movementError = null, movementErrorMessage = null)
        scope.launch {
            try {
                val filters = mutableState.value
                val page = repository.fetchMovementsPage(
                    nextMovementOffset, movementPageSize, filters.query, filters.movementTypeFilter,
                    filters.movementFromDate, filters.movementToDate
                )
                if (requestId != movementRequestId) return@launch
                nextMovementOffset += page.size
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    movementLoading = false,
                    snapshot = latest.snapshot?.copy(movements = latest.snapshot.movements + page),
                    movementsHasMore = page.size == movementPageSize,
                    movementError = null
                )
            } catch (cancelled: CancellationException) {
                if (requestId == movementRequestId) {
                    mutableState.value = mutableState.value.copy(movementLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestId == movementRequestId) {
                    mutableState.value = mutableState.value.copy(
                        movementLoading = false,
                        movementError = failure.message,
                        movementErrorMessage = if (failure.message == null) OwnInventoryMessage.LOAD_MORE_MOVEMENTS_FAILED else null
                    )
                }
            }
        }
    }

    fun exportMovements(reason: String, onReady: (String) -> Unit) {
        val current = mutableState.value
        if (current.exportLoading) return
        if (reason.trim().length !in 3..500) {
            mutableState.value = current.copy(exportError = "Export reason ৩–৫০০ অক্ষরের মধ্যে হতে হবে।")
            return
        }
        val querySnapshot = current.query
        mutableState.value = current.copy(
            exportLoading = true,
            exportError = null,
            exportTruncated = false,
            exportRowCount = 0,
            exportTotalCount = 0
        )
        scope.launch {
            try {
                val result = repository.exportMovementsCsv(
                    querySnapshot, current.movementTypeFilter, current.movementFromDate, current.movementToDate, reason.trim()
                )
                mutableState.value = mutableState.value.copy(
                    exportLoading = false,
                    exportError = null,
                    exportTruncated = result.truncated,
                    exportRowCount = result.exportedRowCount,
                    exportTotalCount = result.totalRowCount
                )
                onReady(result.csv)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(exportLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    exportLoading = false,
                    exportError = failure.message ?: "Inventory movement export তৈরি হয়নি।",
                    exportTruncated = false,
                    exportRowCount = 0,
                    exportTotalCount = 0
                )
            }
        }
    }

    fun loadProductVariantReferences(productId: String) {
        if (productId.isBlank() || mutableState.value.variantReferencesLoadingProductId == productId) return
        mutableState.value = mutableState.value.copy(
            variantReferencesLoadingProductId = productId,
            variantReferencesErrors = mutableState.value.variantReferencesErrors - productId
        )
        scope.launch {
            try {
                val references = repository.fetchProductVariantReferences(productId)
                mutableState.value = mutableState.value.copy(
                    variantReferencesLoadingProductId = null,
                    variantReferencesByProduct = mutableState.value.variantReferencesByProduct + (productId to references),
                    variantReferencesErrors = mutableState.value.variantReferencesErrors - productId
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(variantReferencesLoadingProductId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    variantReferencesLoadingProductId = null,
                    variantReferencesErrors = mutableState.value.variantReferencesErrors +
                        (productId to (failure.message ?: "Variant reference লোড করা যায়নি।"))
                )
            }
        }
    }

    fun search(query: String) {
        if (mutableState.value.query == query) return
        mutableState.value = mutableState.value.copy(query = query)
        refreshMovements()
    }

    private fun refreshMovements() {
        val current = mutableState.value
        val requestId = ++movementRequestId
        nextMovementOffset = 0
        mutableState.value = current.copy(
            movementLoading = true,
            movementError = null,
            movementErrorMessage = null
        )
        scope.launch {
            try {
                val latest = mutableState.value
                val page = repository.fetchMovementsPage(
                    0, movementPageSize, latest.query, latest.movementTypeFilter,
                    latest.movementFromDate, latest.movementToDate
                )
                if (requestId != movementRequestId) return@launch
                nextMovementOffset = page.size
                val state = mutableState.value
                mutableState.value = state.copy(
                    movementLoading = false,
                    snapshot = state.snapshot?.copy(movements = page),
                    movementsHasMore = page.size == movementPageSize,
                    movementError = null,
                    movementErrorMessage = null
                )
            } catch (cancelled: CancellationException) {
                if (requestId == movementRequestId) {
                    mutableState.value = mutableState.value.copy(movementLoading = false)
                }
                throw cancelled
            } catch (failure: Exception) {
                if (requestId == movementRequestId) {
                    mutableState.value = mutableState.value.copy(
                        movementLoading = false,
                        movementError = failure.message,
                        movementErrorMessage = if (failure.message == null) OwnInventoryMessage.MOVEMENT_LOAD_FAILED else null
                    )
                }
            }
        }
    }

    fun filterMovements(type: String, fromDate: String, toDate: String) {
        if (type !in setOf("all", "purchase", "adjustment")) return
        val from = fromDate.trim()
        val to = toDate.trim()
        if (from.isNotEmpty() && runCatching { java.time.LocalDate.parse(from) }.isFailure ||
            to.isNotEmpty() && runCatching { java.time.LocalDate.parse(to) }.isFailure ||
            (from.isNotEmpty() && to.isNotEmpty() && from > to)
        ) {
            mutableState.value = mutableState.value.copy(
                movementFilterErrorMessage = OwnInventoryMessage.MOVEMENT_FILTER_INVALID
            )
            return
        }
        val current = mutableState.value
        if (current.movementTypeFilter == type && current.movementFromDate == from &&
            current.movementToDate == to) return
        mutableState.value = current.copy(
            movementTypeFilter = type,
            movementFromDate = from,
            movementToDate = to,
            movementFilterErrorMessage = null
        )
        refreshMovements()
    }

    fun adjustStock(productId: String, binId: String, deltaText: String, reason: String) {
        val current = mutableState.value
        val product = current.products.firstOrNull { it.id == productId } ?: return
        if (current.busyProductIds.isNotEmpty() || current.isLoading) return
        if (current.adjustmentOutcomeUnknown) return
        if (current.activeBins.none { it.id == binId }) {
            mutableState.value = current.copy(error = null, errorMessage = OwnInventoryMessage.ADJUSTMENT_INPUT_REQUIRED)
            return
        }
        val delta = deltaText.trim().toIntOrNull()
        if (delta == null || delta == 0 || reason.trim().length !in 3..500) {
            mutableState.value = current.copy(error = null, errorMessage = OwnInventoryMessage.ADJUSTMENT_INPUT_REQUIRED)
            return
        }
        runCatching { OwnInventoryProjection.afterAdjustment(product, delta) }
            .onFailure {
                mutableState.value = current.copy(error = it.message, errorMessage = if (it.message == null) OwnInventoryMessage.ADJUSTMENT_INVALID else null)
                return
            }
        mutableState.value = current.copy(
            busyProductIds = current.busyProductIds + productId,
            error = null, success = null, errorMessage = null, successMessage = null, permissionDenied = false
        )
        scope.launch {
            try {
                repository.adjustStock(productId, binId, delta, reason.trim(), UUID.randomUUID().toString())
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    busyProductIds = latest.busyProductIds - productId,
                    success = null, successMessage = OwnInventoryMessage.ADJUSTMENT_SAVED,
                    requiresRefresh = true
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(
                    busyProductIds = mutableState.value.busyProductIds - productId
                )
                throw cancelled
            } catch (failure: Exception) {
                val outcomeUnknown = failure is IOException &&
                    !(failure is SupabaseHttpException && failure.statusCode < 500)
                mutableState.value = mutableState.value.copy(
                    busyProductIds = mutableState.value.busyProductIds - productId,
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    adjustmentOutcomeUnknown = outcomeUnknown,
                    error = if (outcomeUnknown) null else failure.message,
                    errorMessage = if (outcomeUnknown) OwnInventoryMessage.ADJUSTMENT_OUTCOME_UNKNOWN
                        else if (failure.message == null) OwnInventoryMessage.ADJUSTMENT_FAILED else null
                )
            }
        }
    }
}
