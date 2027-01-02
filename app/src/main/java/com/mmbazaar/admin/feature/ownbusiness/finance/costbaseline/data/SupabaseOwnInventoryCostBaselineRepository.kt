package com.mmbazaar.admin.feature.ownbusiness.finance.costbaseline.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.finance.costbaseline.domain.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.math.BigDecimal

class SupabaseOwnInventoryCostBaselineRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnInventoryCostBaselineRepository {

    override suspend fun fetch(status: String, limit: Int): List<OwnInventoryCostBaseline> {
        require(status in setOf("all", "draft", "submitted", "approved", "rejected", "superseded"))
        require(limit in 1..100)
        val rows = JSONArray(call("/rest/v1/rpc/admin_get_own_inventory_cost_baselines",
            JSONObject().put("p_status", status).put("p_limit", limit)))
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("id").trim()
                if (id.isBlank()) continue
                val eventRows = row.optJSONArray("events") ?: JSONArray()
                val events = buildList {
                    for (eventIndex in 0 until eventRows.length()) {
                        val event = eventRows.optJSONObject(eventIndex) ?: continue
                        val eventId = event.optString("id").trim()
                        if (eventId.isBlank()) continue
                        add(OwnInventoryCostBaselineEvent(
                            id = eventId,
                            eventType = event.optString("event_type"),
                            actorId = event.optString("actor_id"),
                            reason = event.optString("reason"),
                            beforeStatus = event.optString("before_status"),
                            afterStatus = event.optString("after_status"),
                            occurredAt = event.optString("occurred_at")
                        ))
                    }
                }
                add(OwnInventoryCostBaseline(
                    id = id,
                    productId = row.optString("product_id"),
                    productTitle = row.optString("product_title"),
                    quantitySnapshot = row.optLong("quantity_snapshot"),
                    quantitySnapshotAt = row.optString("quantity_snapshot_at"),
                    valuationDate = row.optString("valuation_date"),
                    directAcquisitionTotal = decimal(row, "direct_acquisition_total"),
                    freightTotal = decimal(row, "freight_total"),
                    dutyTotal = decimal(row, "duty_total"),
                    handlingTotal = decimal(row, "handling_total"),
                    totalValue = decimal(row, "total_value"),
                    unitCost = decimal(row, "unit_cost"),
                    sourceType = row.optString("source_type"),
                    sourceReference = row.optString("source_reference"),
                    evidenceReference = row.optString("evidence_reference"),
                    reason = row.optString("reason"),
                    status = row.optString("status"),
                    createdBy = row.optString("created_by"),
                    submittedBy = row.optString("submitted_by"),
                    reviewedBy = row.optString("reviewed_by"),
                    reviewedQuantity = if (row.isNull("reviewed_quantity")) null else row.optLong("reviewed_quantity"),
                    reviewedTotalValue = if (row.isNull("reviewed_total_value")) null else decimal(row, "reviewed_total_value"),
                    reviewReason = row.optString("review_reason"),
                    createdAt = row.optString("created_at"),
                    submittedAt = row.optString("submitted_at"),
                    reviewedAt = row.optString("reviewed_at"),
                    events = events
                ))
            }
        }
    }

    override suspend fun fetchCoverage(limit: Int, offset: Int): OwnInventoryCostBaselineCoverage {
        require(limit in 1..500 && offset >= 0)
        val payload = JSONObject(call("/rest/v1/rpc/admin_get_own_inventory_cost_baseline_coverage",
            JSONObject().put("p_limit", limit).put("p_offset", offset)))
        val rows = payload.optJSONArray("rows") ?: JSONArray()
        val items = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val productId = row.optString("product_id").trim()
                if (productId.isBlank()) continue
                add(OwnInventoryCostBaselineCoverageRow(
                    productId = productId,
                    productTitle = row.optString("product_title"),
                    currentStock = row.optLong("current_stock"),
                    baselineId = row.optString("baseline_id").takeIf { it.isNotBlank() && it != "null" },
                    baselineQuantity = if (row.isNull("baseline_quantity")) null else row.optLong("baseline_quantity"),
                    valuationDate = row.optString("valuation_date").takeIf { it.isNotBlank() && it != "null" },
                    status = row.optString("coverage_status")
                ))
            }
        }
        return OwnInventoryCostBaselineCoverage(
            productCount = payload.optInt("product_count"),
            coveredCount = payload.optInt("covered_count"),
            missingBaselineCount = payload.optInt("missing_baseline_count"),
            quantityMismatchCount = payload.optInt("quantity_mismatch_count"),
            rows = items,
            hasMore = payload.optBoolean("has_more")
        )
    }

    override suspend fun create(draft: OwnInventoryCostBaselineDraft): String {
        val payload = JSONObject()
            .put("p_request_id", draft.requestId)
            .put("p_product_id", draft.productId)
            .put("p_quantity_snapshot", draft.quantitySnapshot)
            .put("p_valuation_date", draft.valuationDate)
            .put("p_direct_acquisition_total", draft.directAcquisitionTotal.toPlainString())
            .put("p_freight_total", draft.freightTotal.toPlainString())
            .put("p_duty_total", draft.dutyTotal.toPlainString())
            .put("p_handling_total", draft.handlingTotal.toPlainString())
            .put("p_source_type", draft.sourceType)
            .put("p_source_reference", draft.sourceReference)
            .put("p_evidence_reference", draft.evidenceReference)
            .put("p_reason", draft.reason)
        try {
            val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_create_own_inventory_cost_baseline",
                body = payload.toString()
            ))
            if (response.statusCode !in 200..299) {
                if (response.statusCode >= 500) {
                    throw OwnInventoryCostBaselineOutcomeUnknownException(SupabaseHttpException(response.statusCode))
                }
                throw SupabaseHttpException(response.statusCode)
            }
            return response.body.trim().trim('"').also {
                require(it.isNotBlank() && it != "null") { "Cost baseline ID missing from response." }
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (unknown: OwnInventoryCostBaselineOutcomeUnknownException) {
            throw unknown
        } catch (failure: SupabaseHttpException) {
            throw failure
        } catch (failure: IOException) {
            throw OwnInventoryCostBaselineOutcomeUnknownException(failure)
        }
    }

    override suspend fun submit(id: String, reason: String) {
        call("/rest/v1/rpc/admin_submit_own_inventory_cost_baseline",
            JSONObject().put("p_baseline_id", id).put("p_reason", reason))
    }

    override suspend fun review(id: String, decision: String, confirmedQuantity: Long, confirmedTotalValue: BigDecimal, reason: String) {
        require(decision in setOf("approved", "rejected"))
        call("/rest/v1/rpc/admin_review_own_inventory_cost_baseline",
            JSONObject().put("p_baseline_id", id).put("p_decision", decision)
                .put("p_confirmed_quantity", confirmedQuantity)
                .put("p_confirmed_total_value", confirmedTotalValue.toPlainString())
                .put("p_reason", reason))
    }

    private suspend fun call(path: String, body: JSONObject): String {
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = path, body = body.toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return response.body
    }

    private fun decimal(row: JSONObject, key: String): BigDecimal =
        row.optString(key, "0").toBigDecimalOrNull() ?: BigDecimal.ZERO
}
