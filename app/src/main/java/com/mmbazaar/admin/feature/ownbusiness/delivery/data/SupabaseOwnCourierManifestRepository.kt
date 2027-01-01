package com.mmbazaar.admin.feature.ownbusiness.delivery.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierManifest
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierManifestCandidate
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierManifestItem
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierManifestPackageReattempt
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierManifestRepository
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class SupabaseOwnCourierManifestRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnCourierManifestRepository {

    override suspend fun loadCandidates(): List<OwnCourierManifestCandidate> {
        val payload = execute("/rest/v1/rpc/admin_list_own_courier_manifest_candidates", JSONObject())
        val rows = payload.optJSONArray("shipments") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("shipment_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnCourierManifestCandidate(
                        shipmentId = id,
                        orderId = row.optString("order_id"),
                        shipmentVersion = row.optLong("shipment_version"),
                        courierId = row.optString("courier_id"),
                        courierCode = row.optString("courier_code"),
                        courierName = row.optString("courier_name"),
                        trackingReference = row.optString("tracking_reference"),
                        deliveryDistrict = row.optString("delivery_district"),
                        deliveryArea = row.optString("delivery_area"),
                        deliveryPostalCode = row.optString("delivery_postal_code"),
                        quotedDeliveryTotal = row.optString("quoted_delivery_total"),
                        currencyCode = row.optString("currency_code"),
                        customerConsentChannel = row.optString("customer_consent_channel"),
                        customerConsentedAt = row.optString("customer_consented_at")
                    )
                )
            }
        }
    }

    override suspend fun loadManifests(): List<OwnCourierManifest> {
        val payload = execute("/rest/v1/rpc/admin_list_own_courier_manifests", JSONObject())
        val rows = payload.optJSONArray("manifests") ?: JSONArray()
        val standardManifests = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("manifest_id").trim()
                if (id.isBlank()) continue
                val courier = row.optJSONObject("courier_snapshot") ?: JSONObject()
                val itemsJson = row.optJSONArray("items") ?: JSONArray()
                val items = buildList {
                    for (itemIndex in 0 until itemsJson.length()) {
                        val item = itemsJson.optJSONObject(itemIndex) ?: continue
                        val shipmentId = item.optString("shipment_id").trim()
                        if (shipmentId.isBlank()) continue
                        add(
                            OwnCourierManifestItem(
                                shipmentId = shipmentId,
                                orderId = item.optString("order_id"),
                                trackingReference = item.optString("tracking_reference"),
                                shipmentVersion = item.optLong("shipment_version"),
                                destinationSnapshot = item.optJSONObject("destination_snapshot")?.toString().orEmpty(),
                                customerDisclosureSnapshot = item.optJSONObject("customer_disclosure_snapshot")?.toString().orEmpty(),
                                packagesSnapshot = item.optJSONArray("packages_snapshot")?.toString().orEmpty()
                            )
                        )
                    }
                }
                add(
                    OwnCourierManifest(
                        id = id,
                        code = row.optString("manifest_code"),
                        courierId = row.optString("courier_id"),
                        courierName = courier.optString("name"),
                        courierCode = courier.optString("courier_code"),
                        routeCode = row.optString("route_code"),
                        pickupScheduledAt = row.optString("pickup_scheduled_at"),
                        status = row.optString("status"),
                        notes = row.optString("notes"),
                        version = row.optLong("version"),
                        pickupConfirmedAt = row.optString("pickup_confirmed_at").takeIf { it != "null" }.orEmpty(),
                        pickupConfirmationReference = row.optString("pickup_confirmation_reference").takeIf { it != "null" }.orEmpty(),
                        items = items
                    )
                )
            }
        }
        val reattemptPayload = execute("/rest/v1/rpc/admin_list_own_package_rto_reattempt_manifests", JSONObject())
        val reattemptRows = reattemptPayload.optJSONArray("manifests") ?: JSONArray()
        val manifestHistoryHasMore = reattemptPayload.optBoolean("has_more", false)
        val reattemptManifests = buildList {
            for (index in 0 until reattemptRows.length()) {
                val row = reattemptRows.optJSONObject(index) ?: continue
                val id = row.optString("manifest_id").trim()
                if (id.isBlank()) continue
                val courier = row.optJSONObject("courier_snapshot") ?: JSONObject()
                val packageRows = row.optJSONArray("package_reattempts") ?: JSONArray()
                val packageReattempts = buildList {
                    for (packageIndex in 0 until packageRows.length()) {
                        val item = packageRows.optJSONObject(packageIndex) ?: continue
                        val reattemptId = item.optString("reattempt_id").trim()
                        if (reattemptId.isBlank()) continue
                        add(
                            OwnCourierManifestPackageReattempt(
                                reattemptId = reattemptId,
                                packageId = item.optString("package_id"),
                                shipmentId = item.optString("shipment_id"),
                                orderId = item.optString("order_id"),
                                packageNumber = item.optInt("package_number"),
                                reattemptNumber = item.optInt("reattempt_number"),
                                trackingReference = item.optString("tracking_reference"),
                                status = item.optString("status"),
                                packageContentsSnapshot = item.optJSONArray("package_contents_snapshot")?.toString().orEmpty(),
                                destinationSnapshot = item.optJSONObject("destination_snapshot")?.toString().orEmpty()
                            )
                        )
                    }
                }
                add(
                    OwnCourierManifest(
                        id = id,
                        code = row.optString("manifest_code"),
                        courierId = row.optString("courier_id"),
                        courierName = courier.optString("name"),
                        courierCode = courier.optString("courier_code"),
                        routeCode = row.optString("route_code"),
                        pickupScheduledAt = row.optString("pickup_scheduled_at"),
                        status = row.optString("status"),
                        notes = row.optString("notes"),
                        version = row.optLong("version"),
                        pickupConfirmedAt = row.optString("pickup_confirmed_at").takeIf { it != "null" }.orEmpty(),
                        pickupConfirmationReference = row.optString("pickup_confirmation_reference").takeIf { it != "null" }.orEmpty(),
                        items = emptyList(),
                        packageReattempts = packageReattempts,
                        historyTruncated = row.optBoolean("history_truncated", false) || manifestHistoryHasMore,
                        packageReattemptTotalCount = row.optInt("package_reattempt_total_count", packageReattempts.size)
                    )
                )
            }
        }
        return standardManifests + reattemptManifests
    }

    override suspend fun createManifest(
        courierId: String,
        routeCode: String,
        pickupScheduledAt: String,
        notes: String,
        shipmentIds: List<String>,
        reason: String
    ) {
        require(courierId.isNotBlank() && routeCode.trim().length in 1..120)
        require(pickupScheduledAt.isNotBlank() && notes.length <= 2000)
        require(shipmentIds.size in 1..100 && shipmentIds.distinct().size == shipmentIds.size)
        require(reason.trim().length in 3..2000)
        execute(
            "/rest/v1/rpc/admin_create_own_courier_manifest",
            JSONObject()
                .put("p_request_id", UUID.randomUUID().toString())
                .put("p_courier_id", courierId)
                .put("p_route_code", routeCode.trim())
                .put("p_pickup_scheduled_at", pickupScheduledAt.trim())
                .put("p_notes", notes.trim())
                .put("p_shipment_ids", JSONArray(shipmentIds))
                .put("p_reason", reason.trim())
        )
    }

    override suspend fun confirmPickup(
        manifestId: String,
        expectedVersion: Long,
        reference: String,
        reason: String
    ) {
        require(manifestId.isNotBlank() && expectedVersion > 0L)
        require(reference.trim().length in 1..200 && reason.trim().length in 3..2000)
        val isPackageReattemptManifest = loadManifests()
            .firstOrNull { it.id == manifestId }?.packageReattempts?.isNotEmpty() == true
        execute(
            if (isPackageReattemptManifest) {
                "/rest/v1/rpc/admin_confirm_own_package_rto_reattempt_manifest_pickup"
            } else {
                "/rest/v1/rpc/admin_confirm_own_courier_manifest_pickup"
            },
            JSONObject()
                .put("p_request_id", UUID.randomUUID().toString())
                .put("p_manifest_id", manifestId)
                .put("p_expected_version", expectedVersion)
                .put("p_confirmation_reference", reference.trim())
                .put("p_reason", reason.trim())
        )
    }

    private suspend fun execute(path: String, body: JSONObject): JSONObject {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(method = "POST", pathAndQuery = path, body = body.toString())
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return JSONObject(response.body)
    }
}
