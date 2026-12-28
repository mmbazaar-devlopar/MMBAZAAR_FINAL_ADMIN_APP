package com.mmbazaar.admin.feature.ownbusiness.purchases.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchasePolicy
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRepository
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRequest
import org.json.JSONObject

/** Purchases-only writer for the verified Own purchase ledger RPC. */
class SupabaseOwnPurchaseRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnPurchaseRepository {
    override suspend fun recordPurchase(request: OwnPurchaseRequest): String {
        val normalized = OwnPurchasePolicy.normalize(request)
        val response = gateway.executeAuthenticated(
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
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode)
        }
        return response.body.trim().trim('"').also { require(it.isNotBlank() && it != "null") }
    }

    private companion object {
        const val PURCHASE_RPC = "/rest/v1/rpc/admin_record_own_product_purchase"
    }
}
