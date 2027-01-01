package com.mmbazaar.admin.feature.ownbusiness.warehouses.domain

data class OwnWarehouseLocation(
    val id: String,
    val warehouseId: String,
    val parentId: String?,
    val locationType: String,
    val locationCode: String,
    val name: String,
    val status: String,
    val version: Long,
    val depth: Int,
    val locationPath: String,
    val parentName: String?,
    val parentType: String?,
    val createdAt: String,
    val updatedAt: String
)

data class OwnWarehouseLocationDirectory(
    val warehouseId: String,
    val warehouseCode: String,
    val warehouseName: String,
    val warehouseStatus: String,
    val locations: List<OwnWarehouseLocation>
)

data class OwnWarehouseLocationDraft(
    val warehouseId: String,
    val parentId: String?,
    val locationType: String,
    val locationCode: String,
    val name: String,
    val reason: String
)

data class OwnWarehouseLocationEvent(
    val eventId: String,
    val eventType: String,
    val previousSnapshot: String?,
    val nextSnapshot: String,
    val reason: String,
    val actorId: String,
    val createdAt: String
)

interface OwnWarehouseLocationRepository {
    suspend fun load(warehouseId: String): OwnWarehouseLocationDirectory
    suspend fun save(
        locationId: String?,
        expectedVersion: Long,
        draft: OwnWarehouseLocationDraft,
        requestId: String
    ): OwnWarehouseLocation
    suspend fun transitionStatus(
        locationId: String,
        expectedVersion: Long,
        targetStatus: String,
        reason: String,
        requestId: String
    ): OwnWarehouseLocation
    suspend fun loadHistory(locationId: String, limit: Int = 50): List<OwnWarehouseLocationEvent>
}
