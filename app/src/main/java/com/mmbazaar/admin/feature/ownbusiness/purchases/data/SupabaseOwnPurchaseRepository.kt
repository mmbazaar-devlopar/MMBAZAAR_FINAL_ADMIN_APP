package com.mmbazaar.admin.feature.ownbusiness.purchases.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseOutcomeUnknownException
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchasePolicy
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRepository
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRequest
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRecord
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import kotlinx.coroutines.CancellationException

/** Purchases-only writer for the verified Own purchase ledger RPC. */
class SupabaseOwnPurchaseRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnPurchaseRepository {
    override suspend fun recordPurchase(request: OwnPurchaseRequest): String {
        val normalized = OwnPurchasePolicy.normalize(request)
        val response = try {
            gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "POST",
                    pathAndQuery = PURCHASE_RPC,
                    body = JSONObject()
                        .put("p_product_id", normalized.productId)
                        .put("p_quantity", normalized.quantity)
                        .put("p_unit_cost", normalized.unitCost)
                        .put("p_vendor_name", normalized.vendorName)
                        .put("p_invoice_ref", normalized.invoiceRef)
                        .put("p_note", normalized.note)
                        .toString()
                )
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (rejected: SupabaseHttpException) {
            // The real gateway throws for every non-2xx status. A 4xx is a definite
            // rejection; only a server error leaves the outcome unknown.
            if (rejected.statusCode >= 500) throw OwnPurchaseOutcomeUnknownException(rejected)
            throw rejected
        } catch (failure: IOException) {
            // A timeout/disconnect can happen after the database transaction commits.
            throw OwnPurchaseOutcomeUnknownException(failure)
        }
        if (response.statusCode !in 200..299) {
            if (response.statusCode >= 500) {
                throw OwnPurchaseOutcomeUnknownException(
                    SupabaseHttpException(response.statusCode)
                )
            }
            throw SupabaseHttpException(response.statusCode)
        }
        val purchaseId = response.body.trim().trim('"')
        if (purchaseId.isBlank() || purchaseId == "null") {
            // The RPC may have committed even when its response cannot be interpreted.
            throw OwnPurchaseOutcomeUnknownException()
        }
        return purchaseId
    }

    override suspend fun fetchHistory(limit: Int): List<OwnPurchaseRecord> {
        require(limit in 1..100) { "Purchase history limit must be between 1 and 100." }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = INVENTORY_SUMMARY_RPC,
                body = "{}"
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val payload = JSONObject(response.body)
        val rows = payload.optJSONArray("purchases") ?: JSONArray()
        return buildList {
            for (index in 0 until minOf(rows.length(), limit)) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("id").trim()
                val productId = row.optString("product_id").trim()
                if (id.isBlank() || productId.isBlank()) continue
                add(
                    OwnPurchaseRecord(
                        id = id,
                        productId = productId,
                        productTitle = row.optString("product_title").trim().ifBlank { "নামহীন পণ্য" },
                        quantity = row.optInt("quantity", 0),
                        unitCost = decimal(row, "unit_cost"),
                        totalCost = decimal(row, "total_cost"),
                        vendorName = row.optString("vendor_name").trim(),
                        invoiceRef = row.optString("invoice_ref").trim(),
                        note = row.optString("note").trim(),
                        createdAt = row.optString("created_at")
                    )
                )
            }
        }
    }

    private fun decimal(row: JSONObject, key: String) =
        if (row.isNull(key)) java.math.BigDecimal.ZERO
        else java.math.BigDecimal(row.get(key).toString())

    private companion object {
        const val PURCHASE_RPC = "/rest/v1/rpc/admin_record_own_product_purchase"
        const val INVENTORY_SUMMARY_RPC = "/rest/v1/rpc/admin_get_own_inventory_summary"
    }
}
