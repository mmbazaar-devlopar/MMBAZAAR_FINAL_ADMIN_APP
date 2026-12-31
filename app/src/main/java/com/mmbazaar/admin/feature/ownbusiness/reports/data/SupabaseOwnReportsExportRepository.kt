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

    override suspend fun createServerExport(
        requestId: String,
        fromDate: String,
        toDate: String,
        reason: String
    ): OwnReportsExportAudit {
        require(UUID.fromString(requestId).toString() == requestId.lowercase())
        require(fromDate.isNotBlank() && toDate.isNotBlank())
        require(reason.trim().length in 3..500)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = SERVER_EXPORT_RPC,
                body = JSONObject()
                    .put("p_request_id", requestId)
                    .put("p_from_date", fromDate)
                    .put("p_to_date", toDate)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Own Reports server export could not be generated.")
        }
        val root = JSONObject(response.body)
        val exportId = root.optString("export_id").trim()
        val hash = root.optString("content_sha256")
        val rowCount = root.optInt("csv_row_count")
        if (exportId.isBlank() || !hash.matches(Regex("^[0-9a-f]{64}$")) || rowCount !in 2..100) {
            throw IllegalStateException("Own Reports server export response is incomplete.")
        }
        return OwnReportsExportAudit(
            exportId = exportId,
            reportType = REPORT_TYPE,
            fromDate = fromDate,
            toDate = toDate,
            reason = reason.trim(),
            contentSha256 = hash,
            csvRowCount = rowCount,
            actorId = "",
            createdAt = root.optString("created_at")
        )
    }

    override suspend fun createSignedDownload(exportId: String): String {
        require(exportId.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = SIGNED_DOWNLOAD_FUNCTION,
                body = JSONObject().put("export_id", exportId).toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Own Reports signed download could not be prepared.")
        }
        val root = JSONObject(response.body)
        val url = root.optString("signed_url").trim()
        if (!url.startsWith("https://")) {
            throw IllegalStateException("Own Reports signed download URL is invalid.")
        }
        return url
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
        const val SERVER_EXPORT_RPC = "/rest/v1/rpc/admin_generate_own_reports_csv_export"
        const val EXPORT_HISTORY_RPC = "/rest/v1/rpc/admin_list_own_reports_export_events"
        const val SIGNED_DOWNLOAD_FUNCTION = "/functions/v1/own-reports-export-download"
    }
}
