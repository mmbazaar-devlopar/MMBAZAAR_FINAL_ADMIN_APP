package com.mmbazaar.admin.feature.ownbusiness.reports.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsExportAudit
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsExportRepository
import org.json.JSONObject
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
        return OwnReportsExportAudit(exportId, root.optString("created_at"))
    }

    private companion object {
        const val REPORT_TYPE = "own_operational_summary"
        const val EXPORT_AUDIT_RPC = "/rest/v1/rpc/admin_create_own_reports_export_audit"
    }
}
