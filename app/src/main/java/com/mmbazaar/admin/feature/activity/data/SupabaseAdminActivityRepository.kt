package com.mmbazaar.admin.feature.activity.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.activity.domain.ActivityLogEntry
import com.mmbazaar.admin.feature.activity.domain.ActivityLogPage
import com.mmbazaar.admin.feature.activity.domain.AdminActivityRepository
import com.mmbazaar.admin.feature.activity.domain.OutOfStockAlert
import org.json.JSONArray
import com.mmbazaar.admin.integration.admin.OperationalAlertSnapshotProviderV1

/** Read-only activity history and explicit zero-stock alerts. No push or audit mutation. */
class SupabaseAdminActivityRepository(
    private val gateway: AuthenticatedSupabaseRestGateway,
    private val operationalAlerts: OperationalAlertSnapshotProviderV1
) : AdminActivityRepository {

    override suspend fun fetchActivityPage(offset: Int, limit: Int): ActivityLogPage {
        require(offset >= 0 && limit in 1..MAX_PAGE_SIZE)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "GET",
                pathAndQuery = ACTIVITY_PATH,
                headers = mapOf(
                    "Range-Unit" to "items",
                    "Range" to "$offset-${offset + limit - 1}"
                )
            )
        )
        requireSuccess(response.statusCode, "Activity log")
        val page = JSONArray(response.body)
        val rows = buildList {
            for (index in 0 until page.length()) {
                val row = page.getJSONObject(index)
                add(
                    ActivityLogEntry(
                        id = row.optString("id"),
                        action = row.optString("action"),
                        actor = row.optString("by"),
                        timestamp = row.optString("at"),
                        sector = row.optString("sector")
                    )
                )
            }
        }
        return ActivityLogPage(rows, page.length() == limit)
    }

    override suspend fun fetchOutOfStockAlerts(): List<OutOfStockAlert> {
        return operationalAlerts.fetchSnapshot().map { snapshot ->
            OutOfStockAlert(
                sector = snapshot.sector,
                productId = snapshot.productId,
                title = snapshot.title,
                stock = snapshot.stock,
                supplierName = snapshot.supplierName
            )
        }
    }

    private fun requireSuccess(status: Int, label: String) {
        if (status !in 200..299) {
            throw SupabaseHttpException(
                status,
                if (status == 401 || status == 403) "Activity/alert দেখার অনুমতি নেই।"
                else "$label লোড করা যায়নি (HTTP $status)।"
            )
        }
    }

    private companion object {
        const val MAX_PAGE_SIZE = 100
        const val ACTIVITY_PATH = "/rest/v1/activity_logs?select=id,action,by,at,sector&order=at.desc"
    }
}
