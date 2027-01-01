package com.mmbazaar.admin.feature.ownbusiness.inventory.presentation

import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnBinStockDirectory
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnBinStockEvent
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnBinStockRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class OwnBinStockState(
    val directory: OwnBinStockDirectory? = null,
    val loading: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val historyLoading: Boolean = false,
    val history: List<OwnBinStockEvent> = emptyList(),
    val historyError: String? = null
)

class OwnBinStockController(
    private val repository: OwnBinStockRepository,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnBinStockState())
    val state: StateFlow<OwnBinStockState> = mutableState.asStateFlow()
    private var loadGeneration = 0L
    private var historyGeneration = 0L

    fun load(binId: String) {
        if (mutableState.value.saving) return
        val generation = ++loadGeneration
        ++historyGeneration
        mutableState.value = mutableState.value.copy(
            loading = true,
            directory = null,
            error = null,
            notice = null,
            historyLoading = false,
            history = emptyList(),
            historyError = null
        )
        scope.launch {
            try {
                val directory = repository.load(binId)
                if (generation != loadGeneration) return@launch
                mutableState.value = mutableState.value.copy(loading = false, directory = directory, error = null)
            } catch (cancelled: CancellationException) {
                if (generation == loadGeneration) mutableState.value = mutableState.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (generation == loadGeneration) mutableState.value = mutableState.value.copy(
                    loading = false,
                    error = failure.message ?: "Bin stock could not be loaded."
                )
            }
        }
    }

    fun allocate(productId: String, quantityText: String, reason: String) {
        val directory = mutableState.value.directory ?: return
        val quantity = quantityText.trim().toIntOrNull()
        if (!canMutate(directory) || quantity == null || quantity <= 0 || reason.trim().length !in 3..500) {
            mutableState.value = mutableState.value.copy(error = "Enter a positive quantity and a 3–500 character reason.")
            return
        }
        val product = directory.products.firstOrNull { it.productId == productId } ?: return
        if (product.allocationOverage > 0 || quantity > product.unallocatedStock) {
            mutableState.value = mutableState.value.copy(error = "Quantity exceeds unallocated aggregate stock. Resolve any allocation overage first.")
            return
        }
        mutate(directory.binId, "Stock allocated to bin.") {
            repository.allocate(directory.binId, productId, quantity, reason, UUID.randomUUID().toString())
        }
    }

    fun release(productId: String, quantityText: String, reason: String) {
        val directory = mutableState.value.directory ?: return
        val quantity = quantityText.trim().toIntOrNull()
        val product = directory.products.firstOrNull { it.productId == productId } ?: return
        if (quantity == null || quantity <= 0 || quantity > product.binQuantity || reason.trim().length !in 3..500) {
            mutableState.value = mutableState.value.copy(error = "Release quantity must be positive and no greater than this bin balance; a reason is required.")
            return
        }
        mutate(directory.binId, "Stock released from bin allocation.") {
            repository.release(directory.binId, productId, quantity, reason, UUID.randomUUID().toString())
        }
    }

    fun transfer(productId: String, destinationBinId: String, quantityText: String, reason: String) {
        val directory = mutableState.value.directory ?: return
        val quantity = quantityText.trim().toIntOrNull()
        val product = directory.products.firstOrNull { it.productId == productId } ?: return
        if (!canMutate(directory) || quantity == null || quantity <= 0 ||
            quantity > product.binQuantity || reason.trim().length !in 3..500 ||
            directory.activeBins.none { it.id == destinationBinId }) {
            mutableState.value = mutableState.value.copy(error = "Select an active destination and a valid quantity/reason.")
            return
        }
        if (product.allocationOverage > 0) {
            mutableState.value = mutableState.value.copy(error = "Aggregate stock is below allocated stock. Release the discrepancy before transferring.")
            return
        }
        mutate(directory.binId, "Bin-to-bin transfer recorded.") {
            repository.transfer(
                directory.binId, destinationBinId, productId, quantity, reason,
                UUID.randomUUID().toString()
            )
        }
    }

    fun loadHistory() {
        val binId = mutableState.value.directory?.binId ?: return
        val generation = ++historyGeneration
        mutableState.value = mutableState.value.copy(historyLoading = true, history = emptyList(), historyError = null)
        scope.launch {
            try {
                val events = repository.loadHistory(binId, 50)
                if (generation != historyGeneration) return@launch
                mutableState.value = mutableState.value.copy(historyLoading = false, history = events)
            } catch (cancelled: CancellationException) {
                if (generation == historyGeneration) mutableState.value = mutableState.value.copy(historyLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (generation == historyGeneration) mutableState.value = mutableState.value.copy(
                    historyLoading = false,
                    historyError = failure.message ?: "Bin stock history could not be loaded."
                )
            }
        }
    }

    private fun canMutate(directory: OwnBinStockDirectory) =
        directory.binStatus == "active" && directory.warehouseStatus == "active"

    private fun mutate(binId: String, successMessage: String, operation: suspend () -> Unit) {
        if (mutableState.value.loading || mutableState.value.saving) return
        ++loadGeneration
        mutableState.value = mutableState.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                operation()
                try {
                    val directory = repository.load(binId)
                    mutableState.value = mutableState.value.copy(
                        loading = false, saving = false, directory = directory,
                        error = null, notice = successMessage
                    )
                } catch (cancelled: CancellationException) {
                    mutableState.value = mutableState.value.copy(loading = false, saving = false)
                    throw cancelled
                } catch (failure: Exception) {
                    mutableState.value = mutableState.value.copy(
                        loading = false, saving = false,
                        error = failure.message ?: "Stock operation saved but the bin view could not refresh.",
                        notice = successMessage
                    )
                }
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    error = failure.message ?: "Bin stock operation failed."
                )
            }
        }
    }
}
