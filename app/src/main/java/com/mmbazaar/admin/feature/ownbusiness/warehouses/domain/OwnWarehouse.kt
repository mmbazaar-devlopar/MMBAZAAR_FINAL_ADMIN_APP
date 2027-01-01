package com.mmbazaar.admin.feature.ownbusiness.warehouses.domain

data class OwnWarehouse(
    val id: String,
    val warehouseCode: String,
    val name: String,
    val addressLine1: String,
    val addressLine2: String,
    val area: String,
    val city: String,
    val district: String,
    val postalCode: String,
    val countryCode: String,
    val contactName: String,
    val contactPhone: String,
    val status: String,
    val version: Long,
    val createdAt: String,
    val updatedAt: String
) {
    val formattedAddress: String
        get() = listOf(addressLine1, addressLine2, area, city, district, postalCode, countryCode)
            .filter(String::isNotBlank)
            .joinToString(", ")
}

data class OwnWarehouseDestinationOption(
    val id: String,
    val warehouseCode: String,
    val name: String,
    val addressLine1: String,
    val addressLine2: String,
    val area: String,
    val city: String,
    val district: String,
    val postalCode: String,
    val countryCode: String,
    val version: Long
) {
    val formattedAddress: String
        get() = listOf(addressLine1, addressLine2, area, city, district, postalCode, countryCode)
            .filter(String::isNotBlank)
            .joinToString(", ")
}

interface OwnWarehouseDestinationDirectory {
    suspend fun fetchActiveDestinations(): List<OwnWarehouseDestinationOption>
}

data class OwnWarehouseDraft(
    val warehouseCode: String,
    val name: String,
    val addressLine1: String,
    val addressLine2: String,
    val area: String,
    val city: String,
    val district: String,
    val postalCode: String,
    val countryCode: String,
    val contactName: String,
    val contactPhone: String,
    val reason: String
)

data class OwnWarehouseSnapshot(
    val warehouses: List<OwnWarehouse>,
    val totalCount: Int,
    val truncated: Boolean
)

data class OwnWarehouseEvent(
    val eventId: String,
    val eventType: String,
    val previousSnapshot: String?,
    val nextSnapshot: String,
    val reason: String,
    val actorId: String,
    val createdAt: String
)

interface OwnWarehouseRepository {
    suspend fun load(): OwnWarehouseSnapshot
    suspend fun loadHistory(warehouseId: String, limit: Int = 50): List<OwnWarehouseEvent>
    suspend fun save(
        warehouseId: String?,
        expectedVersion: Long,
        draft: OwnWarehouseDraft,
        requestId: String
    ): OwnWarehouse
    suspend fun transitionStatus(
        warehouseId: String,
        expectedVersion: Long,
        targetStatus: String,
        reason: String,
        requestId: String
    ): OwnWarehouse
}
