package com.mmbazaar.admin.feature.ownbusiness.reports.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsExportAudit
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsExportRepository
import org.json.JSONObject
import org.json.JSONArray
import java.util.UUID

class SupabaseOwnReportsExportRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnReportsExportRepository {

    override suspend fun recordExport(
        requestId: String,
        reportType: String,
        fromDate: String,
        toDate: String,
        reason: String,
        contentSha256: String,
        csvRowCount: Int
    ): OwnReportsExportAudit {
        require(UUID.fromString(requestId).toString() == requestId.lowercase())
        require(reportType == REPORT_TYPE)
        require(fromDate.isNotBlank() && toDate.isNotBlank())
        require(reason.trim().length in 3..500)
        require(contentSha256.matches(Regex("^[0-9a-f]{64}$")))
        require(csvRowCount in 2..100)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = EXPORT_AUDIT_RPC,
                body = JSONObject()
                    .put("p_request_id", requestId)
                    .put("p_report_type", reportType)
                    .put("p_from_date", fromDate)
                    .put("p_to_date", toDate)
                    .put("p_reason", reason.trim())
                    .put("p_content_sha256", contentSha256)
                    .put("p_csv_row_count", csvRowCount)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Own Reports export audit could not be recorded.")
        }
        val root = JSONObject(response.body)
        val exportId = root.optString("export_id").trim()
        if (exportId.isBlank()) throw IllegalStateException("Own Reports export audit response is incomplete.")
        return OwnReportsExportAudit(
            exportId = exportId,
            reportType = reportType,
            fromDate = fromDate,
            toDate = toDate,
            reason = reason.trim(),
            contentSha256 = contentSha256,
            csvRowCount = csvRowCount,
            actorId = "",
            createdAt = root.optString("created_at")
        )
    }

    override suspend fun fetchHistory(limit: Int): List<OwnReportsExportAudit> {
        require(limit in 1..100)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = EXPORT_HISTORY_RPC,
                body = JSONObject().put("p_limit", limit).toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Own Reports export history could not be loaded.")
        }
        val root = JSONObject(response.body)
        require(root.optString("scope") == "own") { "Own Reports export history scope mismatch." }
        val events = root.optJSONArray("events") ?: JSONArray()
        return buildList {
            for (index in 0 until events.length()) {
                val row = events.optJSONObject(index) ?: continue
                val id = row.optString("export_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnReportsExportAudit(
                        exportId = id,
                        reportType = row.optString("report_type"),
                        fromDate = row.optString("from_date"),
                        toDate = row.optString("to_date"),
                        reason = row.optString("reason"),
                        contentSha256 = row.optString("content_sha256"),
                        csvRowCount = row.optInt("csv_row_count"),
                        actorId = row.optString("actor_id"),
                        createdAt = row.optString("created_at")
                    )
                )
            }
        }
    }

    private companion object {
        const val REPORT_TYPE = "own_operational_summary"
        const val EXPORT_AUDIT_RPC = "/rest/v1/rpc/admin_create_own_reports_export_audit"
        const val EXPORT_HISTORY_RPC = "/rest/v1/rpc/admin_list_own_reports_export_events"
    }
}
