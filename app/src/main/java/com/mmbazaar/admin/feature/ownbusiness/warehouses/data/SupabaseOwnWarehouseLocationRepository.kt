package com.mmbazaar.admin.feature.ownbusiness.warehouses.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseLocation
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseLocationDirectory
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseLocationDraft
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseLocationEvent
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseLocationRepository
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class SupabaseOwnWarehouseLocationRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnWarehouseLocationRepository {

    override suspend fun load(warehouseId: String): OwnWarehouseLocationDirectory {
        requireUuid(warehouseId)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = LIST_RPC,
                body = JSONObject().put("p_warehouse_id", warehouseId).toString()
            )
        )
        requireSuccess(response.statusCode)
        val root = JSONObject(response.body)
        val warehouse = root.optJSONObject("warehouse") ?: JSONObject()
        val rows = root.optJSONArray("locations") ?: JSONArray()
        val locations = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                if (row.optString("id").isNotBlank()) add(row.toLocation())
            }
        }
        return OwnWarehouseLocationDirectory(
            warehouseId = warehouse.optString("id"),
            warehouseCode = warehouse.optString("warehouse_code"),
            warehouseName = warehouse.optString("name"),
            warehouseStatus = warehouse.optString("status"),
            locations = locations
        )
    }

    override suspend fun save(
        locationId: String?,
        expectedVersion: Long,
        draft: OwnWarehouseLocationDraft,
        requestId: String
    ): OwnWarehouseLocation {
        requireUuid(requestId)
        requireUuid(draft.warehouseId)
        locationId?.let(::requireUuid)
        draft.parentId?.let(::requireUuid)
        require(expectedVersion >= 0L)
        val type = draft.locationType.trim().lowercase()
        val code = draft.locationCode.trim().uppercase()
        val name = draft.name.trim()
        val reason = draft.reason.trim()
        require(type in setOf("zone", "aisle", "shelf", "bin"))
        require(code.matches(Regex("^[A-Z0-9][A-Z0-9_-]{1,29}$")))
        require(name.length in 2..120 && reason.length in 3..500)
        require((type == "zone" && draft.parentId == null) || (type != "zone" && draft.parentId != null))
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = SAVE_RPC,
                body = JSONObject()
                    .put("p_request_id", requestId)
                    .put("p_location_id", locationId ?: JSONObject.NULL)
                    .put("p_expected_version", expectedVersion)
                    .put("p_warehouse_id", draft.warehouseId)
                    .put("p_parent_id", draft.parentId ?: JSONObject.NULL)
                    .put("p_location_type", type)
                    .put("p_location_code", code)
                    .put("p_name", name)
                    .put("p_reason", reason)
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        return JSONObject(response.body).getJSONObject("location").toLocation()
    }

    override suspend fun transitionStatus(
        locationId: String,
        expectedVersion: Long,
        targetStatus: String,
        reason: String,
        requestId: String
    ): OwnWarehouseLocation {
        requireUuid(locationId)
        requireUuid(requestId)
        require(expectedVersion > 0L && targetStatus in setOf("active", "archived"))
        require(reason.trim().length in 3..500)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = TRANSITION_RPC,
                body = JSONObject()
                    .put("p_request_id", requestId)
                    .put("p_location_id", locationId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_target_status", targetStatus)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        return JSONObject(response.body).getJSONObject("location").toLocation()
    }

    override suspend fun loadHistory(locationId: String, limit: Int): List<OwnWarehouseLocationEvent> {
        requireUuid(locationId)
        require(limit in 1..100)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = HISTORY_RPC,
                body = JSONObject().put("p_location_id", locationId).put("p_limit", limit).toString()
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONObject(response.body).optJSONArray("events") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("event_id").trim()
                if (id.isNotBlank()) add(
                    OwnWarehouseLocationEvent(
                        eventId = id,
                        eventType = row.optString("event_type"),
                        previousSnapshot = row.optJSONObject("previous_snapshot")?.toString(),
                        nextSnapshot = row.optJSONObject("next_snapshot")?.toString().orEmpty(),
                        reason = row.optString("reason"),
                        actorId = row.optString("actor_id"),
                        createdAt = row.optString("created_at")
                    )
                )
            }
        }
    }

    private fun JSONObject.toLocation() = OwnWarehouseLocation(
        id = optString("id"),
        warehouseId = optString("warehouse_id"),
        parentId = optString("parent_id").takeIf { it.isNotBlank() && it != "null" },
        locationType = optString("location_type"),
        locationCode = optString("location_code"),
        name = optString("name"),
        status = optString("status"),
        version = optLong("version"),
        depth = optInt("depth"),
        locationPath = optString("location_path"),
        parentName = optString("parent_name").takeIf { it.isNotBlank() && it != "null" },
        parentType = optString("parent_type").takeIf { it.isNotBlank() && it != "null" },
        createdAt = optString("created_at"),
        updatedAt = optString("updated_at")
    )

    private fun requireUuid(value: String) {
        require(UUID.fromString(value).toString() == value.lowercase())
    }

    private fun requireSuccess(statusCode: Int) {
        if (statusCode !in 200..299) throw SupabaseHttpException(statusCode)
    }

    private companion object {
        const val LIST_RPC = "/rest/v1/rpc/admin_list_own_warehouse_locations"
        const val SAVE_RPC = "/rest/v1/rpc/admin_save_own_warehouse_location"
        const val TRANSITION_RPC = "/rest/v1/rpc/admin_transition_own_warehouse_location"
        const val HISTORY_RPC = "/rest/v1/rpc/admin_get_own_warehouse_location_history"
    }
}
