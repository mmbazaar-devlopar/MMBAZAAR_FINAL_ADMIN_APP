package com.mmbazaar.admin.feature.resellerbusiness.dashboard.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.resellerbusiness.dashboard.domain.ResellerDashboard
import org.json.JSONObject

class SupabaseResellerDashboardRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) {
    suspend fun load(): ResellerDashboard {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST", "/rest/v1/rpc/admin_get_reseller_dashboard", "{}"
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(
                response.statusCode,
                if (response.statusCode == 401 || response.statusCode == 403)
                    "রিসেলার ড্যাশবোর্ড দেখার অনুমতি নেই।"
                else "রিসেলার ড্যাশবোর্ড লোড হয়নি (HTTP ${response.statusCode})।"
            )
        }
        val json = JSONObject(response.body)
        return ResellerDashboard(
            totalResellers = json.optInt("total_resellers"),
            activeResellers = json.optInt("active_resellers"),
            pendingResellers = json.optInt("pending_resellers"),
            publishedProducts = json.optInt("published_products"),
            eligibleAssignments = json.optInt("eligible_assignments"),
            submittedOrders = json.optInt("submitted_orders"),
            pricingConfigured = json.optBoolean("pricing_configured"),
            deliveryConfigured = json.optBoolean("delivery_configured"),
            payoutConfigured = json.optBoolean("payout_configured")
        )
    }
}
