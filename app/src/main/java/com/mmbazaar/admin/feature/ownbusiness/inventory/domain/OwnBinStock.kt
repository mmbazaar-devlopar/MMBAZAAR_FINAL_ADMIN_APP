package com.mmbazaar.admin.feature.ownbusiness.inventory.domain

data class OwnBinStockProductBalance(
    val productId: String,
    val productTitle: String,
    val aggregateStock: Int,
    val binQuantity: Int,
    val allocatedTotal: Int,
    val unallocatedStock: Int,
    val allocationOverage: Int
)

data class OwnActiveBinOption(
    val id: String,
    val warehouseId: String,
    val warehouseName: String,
    val warehouseCode: String,
    val locationCode: String,
    val name: String,
    val locationPath: String
) {
    val displayName: String
        get() = warehouseName + " • " + warehouseCode + " / " + locationPath
}

data class OwnBinStockDirectory(
    val binId: String,
    val warehouseId: String,
    val warehouseName: String,
    val warehouseCode: String,
    val binName: String,
    val binCode: String,
    val binStatus: String,
    val warehouseStatus: String,
    val locationPath: String,
    val products: List<OwnBinStockProductBalance>,
    val activeBins: List<OwnActiveBinOption>,
    val productCount: Int,
    val productsTruncated: Boolean
)

data class OwnBinStockEvent(
    val eventId: String,
    val eventType: String,
    val productId: String,
    val productTitle: String,
    val fromBinId: String?,
    val toBinId: String?,
    val fromBinLabel: String? = null,
    val toBinLabel: String? = null,
    val quantity: Int,
    val aggregateStockSnapshot: Int,
    val allocatedTotalBefore: Int,
    val allocatedTotalAfter: Int,
    val reason: String,
    val actorId: String,
    val createdAt: String
)

interface OwnActiveBinDirectory {
    suspend fun fetchActiveBins(): List<OwnActiveBinOption>
}

interface OwnBinStockRepository {
    suspend fun load(binId: String): OwnBinStockDirectory
    suspend fun allocate(binId: String, productId: String, quantity: Int, reason: String, requestId: String)
    suspend fun release(binId: String, productId: String, quantity: Int, reason: String, requestId: String)
    suspend fun transfer(sourceBinId: String, destinationBinId: String, productId: String, quantity: Int, reason: String, requestId: String)
    suspend fun loadHistory(binId: String, limit: Int = 50): List<OwnBinStockEvent>
}
