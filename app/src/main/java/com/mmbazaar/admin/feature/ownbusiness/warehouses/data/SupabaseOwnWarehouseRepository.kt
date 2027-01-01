package com.mmbazaar.admin.feature.ownbusiness.warehouses.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouse
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseDraft
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseEvent
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseDestinationDirectory
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseDestinationOption
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseRepository
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseSnapshot
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class SupabaseOwnWarehouseRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnWarehouseRepository, OwnWarehouseDestinationDirectory {

    override suspend fun load(): OwnWarehouseSnapshot {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = LIST_RPC,
                body = "{}"
            )
        )
        requireSuccess(response.statusCode)
        val root = JSONObject(response.body)
        val rows = root.optJSONArray("warehouses") ?: JSONArray()
        val warehouses = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("id").trim()
                val code = row.optString("warehouse_code").trim()
                if (id.isNotBlank() && code.isNotBlank()) add(row.toWarehouse())
            }
        }
        return OwnWarehouseSnapshot(
            warehouses = warehouses,
            totalCount = root.optInt("total_count", warehouses.size),
            truncated = root.optBoolean("truncated", false)
        )
    }

    override suspend fun fetchActiveDestinations(): List<OwnWarehouseDestinationOption> =
        load().warehouses.filter { it.status == "active" }.map { warehouse ->
            OwnWarehouseDestinationOption(
                id = warehouse.id,
                warehouseCode = warehouse.warehouseCode,
                name = warehouse.name,
                addressLine1 = warehouse.addressLine1,
                addressLine2 = warehouse.addressLine2,
                area = warehouse.area,
                city = warehouse.city,
                district = warehouse.district,
                postalCode = warehouse.postalCode,
                countryCode = warehouse.countryCode,
                version = warehouse.version
            )
        }

    override suspend fun loadHistory(warehouseId: String, limit: Int): List<OwnWarehouseEvent> {
        require(UUID.fromString(warehouseId).toString() == warehouseId.lowercase())
        require(limit in 1..100)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = HISTORY_RPC,
                body = JSONObject()
                    .put("p_warehouse_id", warehouseId)
                    .put("p_limit", limit)
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONObject(response.body).optJSONArray("events") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val eventId = row.optString("event_id").trim()
                if (eventId.isBlank()) continue
                add(
                    OwnWarehouseEvent(
                        eventId = eventId,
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

    override suspend fun save(
        warehouseId: String?,
        expectedVersion: Long,
        draft: OwnWarehouseDraft,
        requestId: String
    ): OwnWarehouse {
        require(expectedVersion >= 0L)
        require(UUID.fromString(requestId).toString() == requestId.lowercase())
        warehouseId?.let { require(UUID.fromString(it).toString() == it.lowercase()) }
        val code = draft.warehouseCode.trim().uppercase()
        val name = draft.name.trim()
        val line1 = draft.addressLine1.trim()
        val line2 = draft.addressLine2.trim()
        val area = draft.area.trim()
        val city = draft.city.trim()
        val district = draft.district.trim()
        val postal = draft.postalCode.trim()
        val country = draft.countryCode.trim().uppercase()
        val contact = draft.contactName.trim()
        val phone = draft.contactPhone.trim()
        val reason = draft.reason.trim()
        require(code.matches(Regex("^[A-Z0-9][A-Z0-9_-]{1,29}$")))
        require(name.length in 2..120)
        require(line1.length in 3..180 && line2.length <= 180 && area.length <= 120)
        require(city.length in 2..100 && district.length in 2..100)
        require(postal.length <= 20 && country.matches(Regex("^[A-Z]{2}$")))
        require(contact.length <= 120)
        require(phone.isEmpty() || (phone.length in 7..24 && phone.matches(Regex("^[0-9+() .-]+$"))))
        require(reason.length in 3..500)

        val body = JSONObject()
            .put("p_request_id", requestId)
            .put("p_warehouse_id", warehouseId ?: JSONObject.NULL)
            .put("p_expected_version", expectedVersion)
            .put("p_warehouse_code", code)
            .put("p_name", name)
            .put("p_address_line1", line1)
            .put("p_address_line2", line2)
            .put("p_area", area)
            .put("p_city", city)
            .put("p_district", district)
            .put("p_postal_code", postal)
            .put("p_country_code", country)
            .put("p_contact_name", contact)
            .put("p_contact_phone", phone)
            .put("p_reason", reason)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(method = "POST", pathAndQuery = SAVE_RPC, body = body.toString())
        )
        requireSuccess(response.statusCode)
        return JSONObject(response.body).getJSONObject("warehouse").toWarehouse()
    }

    override suspend fun transitionStatus(
        warehouseId: String,
        expectedVersion: Long,
        targetStatus: String,
        reason: String,
        requestId: String
    ): OwnWarehouse {
        require(UUID.fromString(warehouseId).toString() == warehouseId.lowercase())
        require(UUID.fromString(requestId).toString() == requestId.lowercase())
        require(expectedVersion > 0L && targetStatus in setOf("active", "archived"))
        require(reason.trim().length in 3..500)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = TRANSITION_RPC,
                body = JSONObject()
                    .put("p_request_id", requestId)
                    .put("p_warehouse_id", warehouseId)
                    .put("p_expected_version", expectedVersion)
                    .put("p_target_status", targetStatus)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        return JSONObject(response.body).getJSONObject("warehouse").toWarehouse()
    }

    private fun JSONObject.toWarehouse() = OwnWarehouse(
        id = optString("id"),
        warehouseCode = optString("warehouse_code"),
        name = optString("name"),
        addressLine1 = optString("address_line1"),
        addressLine2 = optString("address_line2"),
        area = optString("area"),
        city = optString("city"),
        district = optString("district"),
        postalCode = optString("postal_code"),
        countryCode = optString("country_code", "BD"),
        contactName = optString("contact_name"),
        contactPhone = optString("contact_phone"),
        status = optString("status"),
        version = optLong("version"),
        createdAt = optString("created_at"),
        updatedAt = optString("updated_at")
    )

    private fun requireSuccess(statusCode: Int) {
        if (statusCode !in 200..299) throw SupabaseHttpException(statusCode)
    }

    private companion object {
        const val LIST_RPC = "/rest/v1/rpc/admin_list_own_warehouses"
        const val SAVE_RPC = "/rest/v1/rpc/admin_save_own_warehouse"
        const val TRANSITION_RPC = "/rest/v1/rpc/admin_transition_own_warehouse"
        const val HISTORY_RPC = "/rest/v1/rpc/admin_get_own_warehouse_history"
    }
}
