package com.mmbazaar.admin.feature.ownbusiness.delivery.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourier
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierCoverage
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierCoverageDraft
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierDraft
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierPerformance
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierPerformanceSnapshot
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierCoveragePerformance
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierRepository
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.util.UUID

class SupabaseOwnCourierRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnCourierRepository {

    override suspend fun load(): List<OwnCourier> {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(method = "POST", pathAndQuery = LIST_RPC, body = "{}")
        )
        requireSuccess(response.statusCode)
        val rows = JSONObject(response.body).optJSONArray("couriers") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val item = rows.optJSONObject(index) ?: continue
                val courier = item.optJSONObject("courier") ?: continue
                val id = courier.optString("id").trim()
                if (id.isBlank()) continue
                val coverageRows = item.optJSONArray("coverage") ?: JSONArray()
                val coverage = buildList {
                    for (coverageIndex in 0 until coverageRows.length()) {
                        val row = coverageRows.optJSONObject(coverageIndex) ?: continue
                        if (row.optString("id").isNotBlank()) add(row.toCoverage())
                    }
                }
                add(courier.toCourier(coverage))
            }
        }
    }

    override suspend fun loadPerformance(): OwnCourierPerformanceSnapshot {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = PERFORMANCE_RPC,
                body = "{}"
            )
        )
        requireSuccess(response.statusCode)
        val payload = JSONObject(response.body)
        val rows = payload.optJSONArray("couriers") ?: JSONArray()
        val couriers = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val courier = row.optJSONObject("courier") ?: continue
                val id = courier.optString("id").trim()
                if (id.isBlank()) continue
                val coverageRows = row.optJSONArray("coverage") ?: JSONArray()
                val coverage = buildList {
                    for (coverageIndex in 0 until coverageRows.length()) {
                        val item = coverageRows.optJSONObject(coverageIndex) ?: continue
                        val coverageId = item.optString("coverage_id").trim()
                        if (coverageId.isBlank()) continue
                        add(
                            OwnCourierCoveragePerformance(
                                coverageId = coverageId,
                                district = item.optString("district"),
                                area = item.optString("area"),
                                postalCode = item.optString("postal_code"),
                                status = item.optString("status"),
                                shipmentCount = item.optInt("shipment_count").coerceAtLeast(0)
                            )
                        )
                    }
                }
                add(
                    OwnCourierPerformance(
                        courierId = id,
                        courierCode = courier.optString("courier_code"),
                        courierName = courier.optString("name"),
                        status = courier.optString("status"),
                        shipmentCount = row.optInt("shipment_count").coerceAtLeast(0),
                        dispatchedCount = row.optInt("dispatched_count").coerceAtLeast(0),
                        deliveredCount = row.optInt("delivered_count").coerceAtLeast(0),
                        returnToOriginCount = row.optInt("return_to_origin_count").coerceAtLeast(0),
                        terminalCount = row.optInt("terminal_count").coerceAtLeast(0),
                        deliverySuccessRate = optionalDecimal(row, "delivery_success_rate"),
                        averageDeliveryHours = optionalDecimal(row, "average_delivery_hours"),
                        totalAttemptCount = row.optInt("total_attempt_count").coerceAtLeast(0),
                        failedAttemptCount = row.optInt("failed_attempt_count").coerceAtLeast(0),
                        trackingEventCount = row.optInt("tracking_event_count").coerceAtLeast(0),
                        slaEvaluableCount = row.optInt("sla_evaluable_count").coerceAtLeast(0),
                        slaOnTimeCount = row.optInt("sla_on_time_count").coerceAtLeast(0),
                        slaOnTimeRate = optionalDecimal(row, "sla_on_time_rate"),
                        missingSlaSnapshotCount = row.optInt("missing_sla_snapshot_count").coerceAtLeast(0),
                        missingDeliveryTimestampCount = row.optInt("missing_delivery_timestamp_count").coerceAtLeast(0),
                        claimCount = row.optInt("claim_count").coerceAtLeast(0),
                        approvedClaimAmount = optionalDecimal(row, "approved_claim_amount"),
                        recoveredClaimAmount = optionalDecimal(row, "recovered_claim_amount"),
                        codSettlementCount = row.optInt("cod_settlement_count").takeIf { !row.isNull("cod_settlement_count") },
                        codFeeVariance = optionalDecimal(row, "cod_fee_variance"),
                        codRemittanceVariance = optionalDecimal(row, "cod_remittance_variance"),
                        coverage = coverage
                    )
                )
            }
        }
        return OwnCourierPerformanceSnapshot(
            generatedAt = payload.optString("generated_at"),
            period = payload.optString("period", "all_time"),
            financeMetricsAvailable = payload.optBoolean("finance_metrics_available"),
            couriers = couriers
        )
    }

    override suspend fun saveCourier(
        courierId: String?,
        expectedVersion: Long,
        draft: OwnCourierDraft
    ) {
        require(expectedVersion >= 0L)
        courierId?.let(::requireUuid)
        val code = draft.code.trim().uppercase()
        val name = draft.name.trim()
        val contactName = draft.contactName.trim()
        val phone = draft.contactPhone.trim()
        val email = draft.contactEmail.trim().lowercase()
        val website = draft.websiteUrl.trim()
        val notes = draft.operationalNotes.trim()
        val reason = draft.reason.trim()
        require(code.matches(Regex("^[A-Z0-9][A-Z0-9_-]{1,29}$")))
        require(name.length in 2..120 && contactName.length <= 120)
        require(phone.length in 7..24 && phone.matches(Regex("^[0-9+() .-]+$")))
        require(email.length <= 254 && (email.isEmpty() || email.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))))
        require(website.length <= 500 && notes.length <= 2000 && reason.length in 3..500)
        val body = JSONObject()
            .put("p_request_id", UUID.randomUUID().toString())
            .put("p_courier_id", courierId ?: JSONObject.NULL)
            .put("p_expected_version", expectedVersion)
            .put("p_courier_code", code)
            .put("p_name", name)
            .put("p_contact_name", contactName)
            .put("p_contact_phone", phone)
            .put("p_contact_email", email)
            .put("p_website_url", website)
            .put("p_operational_notes", notes)
            .put("p_reason", reason)
        execute(SAVE_COURIER_RPC, body)
    }

    override suspend fun transitionCourier(
        courierId: String,
        expectedVersion: Long,
        targetStatus: String,
        reason: String
    ) {
        requireUuid(courierId)
        require(expectedVersion > 0L && targetStatus in setOf("active", "archived"))
        require(reason.trim().length in 3..500)
        execute(
            TRANSITION_COURIER_RPC,
            JSONObject().put("p_request_id", UUID.randomUUID().toString())
                .put("p_courier_id", courierId).put("p_expected_version", expectedVersion)
                .put("p_target_status", targetStatus).put("p_reason", reason.trim())
        )
    }

    override suspend fun saveCoverage(
        courierId: String,
        coverageId: String?,
        expectedVersion: Long,
        draft: OwnCourierCoverageDraft
    ) {
        requireUuid(courierId)
        coverageId?.let(::requireUuid)
        require(expectedVersion >= 0L)
        val district = draft.district.trim()
        val area = draft.area.trim()
        val postal = draft.postalCode.trim()
        val currency = draft.currencyCode.trim().uppercase()
        val reason = draft.reason.trim()
        require(district.length in 2..100 && area.length <= 120 && postal.length <= 20)
        require(draft.deliveryFee >= BigDecimal.ZERO && draft.remoteAreaSurcharge >= BigDecimal.ZERO)
        require(draft.codFixedFee >= BigDecimal.ZERO && draft.codPercentage >= BigDecimal.ZERO &&
            draft.codPercentage <= BigDecimal("100"))
        require(draft.minimumSlaDays in 0..365 && draft.maximumSlaDays in draft.minimumSlaDays..365)
        require(currency.matches(Regex("^[A-Z]{3}$")) && reason.length in 3..500)
        val body = JSONObject()
            .put("p_request_id", UUID.randomUUID().toString())
            .put("p_coverage_id", coverageId ?: JSONObject.NULL)
            .put("p_courier_id", courierId)
            .put("p_expected_version", expectedVersion)
            .put("p_district", district)
            .put("p_area", area)
            .put("p_postal_code", postal)
            .put("p_delivery_fee", draft.deliveryFee.toPlainString())
            .put("p_remote_area_surcharge", draft.remoteAreaSurcharge.toPlainString())
            .put("p_cod_fixed_fee", draft.codFixedFee.toPlainString())
            .put("p_cod_percentage", draft.codPercentage.toPlainString())
            .put("p_minimum_sla_days", draft.minimumSlaDays)
            .put("p_maximum_sla_days", draft.maximumSlaDays)
            .put("p_currency_code", currency)
            .put("p_reason", reason)
        execute(SAVE_COVERAGE_RPC, body)
    }

    override suspend fun transitionCoverage(
        courierId: String,
        coverageId: String,
        expectedVersion: Long,
        targetStatus: String,
        reason: String
    ) {
        requireUuid(courierId)
        requireUuid(coverageId)
        require(expectedVersion > 0L && targetStatus in setOf("active", "archived"))
        require(reason.trim().length in 3..500)
        execute(
            TRANSITION_COVERAGE_RPC,
            JSONObject().put("p_request_id", UUID.randomUUID().toString())
                .put("p_coverage_id", coverageId).put("p_courier_id", courierId)
                .put("p_expected_version", expectedVersion).put("p_target_status", targetStatus)
                .put("p_reason", reason.trim())
        )
    }

    private suspend fun execute(rpc: String, body: JSONObject) {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(method = "POST", pathAndQuery = rpc, body = body.toString())
        )
        requireSuccess(response.statusCode)
    }

    private fun JSONObject.toCourier(coverage: List<OwnCourierCoverage>) = OwnCourier(
        id = optString("id"),
        code = optString("courier_code"),
        name = optString("name"),
        contactName = optString("contact_name"),
        contactPhone = optString("contact_phone"),
        contactEmail = optString("contact_email"),
        websiteUrl = optString("website_url"),
        operationalNotes = optString("operational_notes"),
        status = optString("status"),
        version = optLong("version"),
        updatedAt = optString("updated_at"),
        coverage = coverage
    )

    private fun JSONObject.toCoverage() = OwnCourierCoverage(
        id = optString("id"),
        courierId = optString("courier_id"),
        district = optString("district"),
        area = optString("area"),
        postalCode = optString("postal_code"),
        deliveryFee = decimal("delivery_fee"),
        remoteAreaSurcharge = decimal("remote_area_surcharge"),
        codFixedFee = decimal("cod_fixed_fee"),
        codPercentage = decimal("cod_percentage"),
        minimumSlaDays = optInt("minimum_sla_days"),
        maximumSlaDays = optInt("maximum_sla_days"),
        currencyCode = optString("currency_code", "BDT"),
        status = optString("status"),
        version = optLong("version"),
        updatedAt = optString("updated_at")
    )

    private fun optionalDecimal(row: JSONObject, key: String): BigDecimal? =
        row.optString(key).takeIf { it.isNotBlank() && it != "null" }?.let { BigDecimal(it) }

    private fun JSONObject.decimal(key: String): BigDecimal =
        BigDecimal(optString(key).ifBlank { "0" })

    private fun requireUuid(value: String) {
        require(UUID.fromString(value).toString() == value.lowercase())
    }

    private fun requireSuccess(statusCode: Int) {
        if (statusCode !in 200..299) throw SupabaseHttpException(statusCode)
    }

    private companion object {
        const val LIST_RPC = "/rest/v1/rpc/admin_list_own_couriers"
        const val SAVE_COURIER_RPC = "/rest/v1/rpc/admin_save_own_courier"
        const val TRANSITION_COURIER_RPC = "/rest/v1/rpc/admin_transition_own_courier"
        const val SAVE_COVERAGE_RPC = "/rest/v1/rpc/admin_save_own_courier_coverage"
        const val TRANSITION_COVERAGE_RPC = "/rest/v1/rpc/admin_transition_own_courier_coverage"
        const val PERFORMANCE_RPC = "/rest/v1/rpc/admin_get_own_courier_performance"
    }
}
