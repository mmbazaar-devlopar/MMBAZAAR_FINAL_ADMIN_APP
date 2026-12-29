package com.mmbazaar.admin.feature.ownbusiness.purchases.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseOutcomeUnknownException
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchasePolicy
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRepository
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRequest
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

    private companion object {
        const val PURCHASE_RPC = "/rest/v1/rpc/admin_record_own_product_purchase"
    }
}
