package com.mmbazaar.admin.feature.ownbusiness.reports.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsExportAudit
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsExportDeliveryAudit
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsExportCleanupAudit
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsCleanupWorkerHealth
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsCleanupAlertAudit
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsCleanupAlertAcknowledgementAudit
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsCleanupAlertTriage
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsCleanupRunAudit
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsExportRepository
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsHistoryCursor
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsHistoryPage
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

    override suspend fun fetchHistory(limit: Int): List<OwnReportsExportAudit> = fetchHistoryPage(limit, null).items

    override suspend fun fetchHistoryPage(limit: Int, before: OwnReportsHistoryCursor?): OwnReportsHistoryPage<OwnReportsExportAudit> {
        require(limit in 1..100)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = EXPORT_HISTORY_PAGE_RPC,
                body = JSONObject().put("p_limit", limit).put("p_before_created_at", before?.createdAt ?: JSONObject.NULL).put("p_before_id", before?.id ?: JSONObject.NULL).toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Own Reports export history could not be loaded.")
        }
        val root = JSONObject(response.body)
        require(root.optString("scope") == "own") { "Own Reports export history scope mismatch." }
        val events = root.optJSONArray("events") ?: JSONArray()
        val items = buildList {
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
        return OwnReportsHistoryPage(items, root.optJSONObject("next_cursor")?.let { OwnReportsHistoryCursor(it.optString("created_at"), it.optString("id")) })
    }

    override suspend fun fetchDeliveryHistory(exportId: String, limit: Int): List<OwnReportsExportDeliveryAudit> = fetchDeliveryHistoryPage(exportId, limit, null).items

    override suspend fun fetchDeliveryHistoryPage(exportId: String, limit: Int, before: OwnReportsHistoryCursor?): OwnReportsHistoryPage<OwnReportsExportDeliveryAudit> {
        require(exportId.isNotBlank() && limit in 1..100)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = DELIVERY_HISTORY_PAGE_RPC,
                body = JSONObject().put("p_export_id", exportId).put("p_limit", limit).put("p_before_created_at", before?.createdAt ?: JSONObject.NULL).put("p_before_id", before?.id ?: JSONObject.NULL).toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Own Reports delivery history could not be loaded.")
        }
        val root = JSONObject(response.body)
        require(root.optString("scope") == "own" && root.optString("export_id") == exportId) {
            "Own Reports delivery history scope mismatch."
        }
        val rows = root.optJSONArray("deliveries") ?: JSONArray()
        val items = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val deliveryId = row.optString("delivery_id").trim()
                if (deliveryId.isBlank()) continue
                add(
                    OwnReportsExportDeliveryAudit(
                        deliveryId = deliveryId,
                        exportId = row.optString("export_id"),
                        objectPath = row.optString("object_path"),
                        contentSha256 = row.optString("content_sha256"),
                        actorId = row.optString("actor_id"),
                        createdAt = row.optString("created_at"),
                        expiresAt = row.optString("expires_at"),
                        source = row.optString("delivery_source"),
                        status = row.optString("delivery_status")
                    )
                )
            }
        }
        return OwnReportsHistoryPage(items, root.optJSONObject("next_cursor")?.let { OwnReportsHistoryCursor(it.optString("created_at"), it.optString("id")) })
    }

    override suspend fun fetchCleanupHistory(limit: Int): List<OwnReportsExportCleanupAudit> = fetchCleanupHistoryPage(limit, null).items

    override suspend fun fetchCleanupHistoryPage(limit: Int, before: OwnReportsHistoryCursor?): OwnReportsHistoryPage<OwnReportsExportCleanupAudit> {
        require(limit in 1..100)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = CLEANUP_HISTORY_PAGE_RPC,
                body = JSONObject().put("p_limit", limit).put("p_before_created_at", before?.createdAt ?: JSONObject.NULL).put("p_before_id", before?.id ?: JSONObject.NULL).toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Own Reports cleanup history could not be loaded.")
        }
        val root = JSONObject(response.body)
        require(root.optString("scope") == "own") { "Own Reports cleanup history scope mismatch." }
        val rows = root.optJSONArray("events") ?: JSONArray()
        val items = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("cleanup_id").trim()
                if (id.isBlank()) continue
                add(
                    OwnReportsExportCleanupAudit(
                        cleanupId = id,
                        exportId = row.optString("export_id"),
                        objectPath = row.optString("object_path"),
                        contentSha256 = row.optString("content_sha256"),
                        latestDeliveryExpiry = row.optString("latest_delivery_expiry"),
                        cleanupReason = row.optString("cleanup_reason"),
                        outcome = row.optString("outcome"),
                        cleanedAt = row.optString("cleaned_at")
                    )
                )
            }
        }
        return OwnReportsHistoryPage(items, root.optJSONObject("next_cursor")?.let { OwnReportsHistoryCursor(it.optString("created_at"), it.optString("id")) })
    }

    override suspend fun acknowledgeCleanupAlert(
        alertId: String,
        requestId: String,
        reason: String
    ): OwnReportsCleanupAlertAcknowledgementAudit {
        require(alertId.isNotBlank() && UUID.fromString(requestId).toString() == requestId.lowercase())
        require(reason.trim().length in 3..500)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = ACKNOWLEDGE_CLEANUP_ALERT_RPC,
                body = JSONObject()
                    .put("p_alert_id", alertId)
                    .put("p_request_id", requestId)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Own Reports cleanup alert acknowledgement failed.")
        }
        val root = JSONObject(response.body)
        val id = root.optString("acknowledgement_id").trim()
        if (id.isBlank()) throw IllegalStateException("Cleanup alert acknowledgement response is incomplete.")
        return OwnReportsCleanupAlertAcknowledgementAudit(
            acknowledgementId = id,
            alertId = alertId,
            actorId = "",
            reason = reason.trim(),
            createdAt = root.optString("created_at")
        )
    }

    override suspend fun fetchCleanupWorkerHealth(): OwnReportsCleanupWorkerHealth {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = CLEANUP_WORKER_HEALTH_RPC,
                body = JSONObject().toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Own Reports cleanup worker health could not be loaded.")
        }
        val root = JSONObject(response.body)
        require(root.optString("scope") == "own") { "Own Reports cleanup health scope mismatch." }
        fun nullable(name: String): String? = if (root.isNull(name)) null else root.optString(name)
        return OwnReportsCleanupWorkerHealth(
            healthStatus = root.optString("health_status", "unknown"),
            schedule = nullable("schedule"),
            scheduleActive = root.optBoolean("schedule_active"),
            lastRunId = nullable("last_run_id"),
            lastRunStatus = nullable("last_run_status"),
            lastRunStartedAt = nullable("last_run_started_at"),
            lastRunCompletedAt = nullable("last_run_completed_at"),
            lastDeletedCount = root.optInt("last_deleted_count"),
            lastOrphanedCount = root.optInt("last_orphaned_count"),
            lastPendingExpiredObjectCount = root.optInt("last_pending_expired_object_count"),
            lastErrorCode = nullable("last_error_code"),
            lastErrorMessage = nullable("last_error_message"),
            lastSuccessAt = nullable("last_success_at"),
            lastFailureAt = nullable("last_failure_at"),
            currentPendingExpiredObjectCount = root.optInt("current_pending_expired_object_count")
        )
    }

    override suspend fun fetchCleanupAlertTriage(): OwnReportsCleanupAlertTriage {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = CLEANUP_ALERT_TRIAGE_RPC,
                body = JSONObject().toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Own Reports cleanup alert triage could not be loaded.")
        }
        val root = JSONObject(response.body)
        require(root.optString("scope") == "own") { "Own Reports alert triage scope mismatch." }
        val byType = root.optJSONObject("unacknowledged_by_type") ?: JSONObject()
        val counts = buildMap {
            val keys = byType.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                put(key, byType.optInt(key))
            }
        }
        val latest = root.optJSONObject("latest_unacknowledged_alert")
        return OwnReportsCleanupAlertTriage(
            totalAlerts = root.optInt("total_alerts"),
            unacknowledgedAlerts = root.optInt("unacknowledged_alerts"),
            acknowledgedAlerts = root.optInt("acknowledged_alerts"),
            criticalUnacknowledged = root.optInt("critical_unacknowledged"),
            warningUnacknowledged = root.optInt("warning_unacknowledged"),
            unacknowledgedByType = counts,
            latestUnacknowledgedAlertId = latest?.optString("alert_id")?.takeIf { it.isNotBlank() },
            latestUnacknowledgedRunId = latest?.optString("run_id")?.takeIf { it.isNotBlank() && it != "null" }
        )
    }

    override suspend fun fetchCleanupRun(runId: String): OwnReportsCleanupRunAudit {
        require(runId.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = CLEANUP_RUN_RPC,
                body = JSONObject().put("p_run_id", runId).toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Own Reports cleanup run details could not be loaded.")
        }
        val root = JSONObject(response.body)
        require(root.optString("scope") == "own" && root.optString("run_id") == runId) {
            "Own Reports cleanup run scope mismatch."
        }
        fun nullable(name: String): String? = if (root.isNull(name)) null else root.optString(name)
        return OwnReportsCleanupRunAudit(
            runId = root.optString("run_id"),
            status = root.optString("status"),
            runSource = root.optString("run_source"),
            startedAt = root.optString("started_at"),
            completedAt = root.optString("completed_at"),
            deletedCount = root.optInt("deleted_count"),
            orphanedCount = root.optInt("orphaned_count"),
            pendingExpiredObjectCount = root.optInt("pending_expired_object_count"),
            errorCode = nullable("error_code"),
            errorMessage = nullable("error_message"),
            actorId = nullable("actor_id")
        )
    }

    override suspend fun fetchCleanupAlerts(
        limit: Int, acknowledgementFilter: String, severityFilter: String,
        fromDate: String?, toDate: String?, runStatusFilter: String
    ): List<OwnReportsCleanupAlertAudit> =
        fetchCleanupAlertsPage(limit, acknowledgementFilter, severityFilter, fromDate, toDate, runStatusFilter, null).items

    override suspend fun fetchCleanupAlertsPage(
        limit: Int, acknowledgementFilter: String, severityFilter: String,
        fromDate: String?, toDate: String?, runStatusFilter: String,
        before: OwnReportsHistoryCursor?
    ): OwnReportsHistoryPage<OwnReportsCleanupAlertAudit> {
        require(limit in 1..100)
        require(acknowledgementFilter in setOf("all", "open", "acknowledged"))
        require(severityFilter in setOf("all", "critical", "warning"))
        require(runStatusFilter in setOf("all", "completed", "failed"))
        require((fromDate == null) == (toDate == null))
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = CLEANUP_ALERTS_PAGE_RPC,
                body = JSONObject().put("p_limit", limit)
                    .put("p_ack_filter", acknowledgementFilter)
                    .put("p_severity_filter", severityFilter)
                    .put("p_from_date", fromDate ?: JSONObject.NULL)
                    .put("p_to_date", toDate ?: JSONObject.NULL)
                    .put("p_run_status", runStatusFilter)
                    .put("p_before_created_at", before?.createdAt ?: JSONObject.NULL)
                    .put("p_before_id", before?.id ?: JSONObject.NULL).toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Own Reports cleanup alerts could not be loaded.")
        }
        val root = JSONObject(response.body)
        require(root.optString("scope") == "own") { "Own Reports cleanup alert scope mismatch." }
        require(root.optString("ack_filter") == acknowledgementFilter &&
            root.optString("severity_filter") == severityFilter &&
            root.optString("run_status_filter") == runStatusFilter) {
            "Own Reports cleanup alert filter scope mismatch."
        }
        val rows = root.optJSONArray("alerts") ?: JSONArray()
        val items = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("alert_id").trim()
                if (id.isBlank()) continue
                val details = row.optJSONObject("details")?.toString().orEmpty()
                val latest = row.optJSONObject("latest_acknowledgement")
                val latestAcknowledgement = latest?.let {
                    OwnReportsCleanupAlertAcknowledgementAudit(
                        acknowledgementId = it.optString("acknowledgement_id"),
                        alertId = id,
                        actorId = it.optString("actor_id"),
                        reason = it.optString("reason"),
                        createdAt = it.optString("created_at")
                    )
                }
                add(
                    OwnReportsCleanupAlertAudit(
                        alertId = id,
                        alertType = row.optString("alert_type"),
                        severity = row.optString("severity"),
                        runId = if (row.isNull("run_id")) null else row.optString("run_id"),
                        runStatus = if (row.isNull("run_status")) null else row.optString("run_status"),
                        details = details,
                        createdAt = row.optString("created_at"),
                        acknowledgementCount = row.optInt("acknowledgement_count"),
                        latestAcknowledgement = latestAcknowledgement
                    )
                )
            }
        }
        val nextCursor = root.optJSONObject("next_cursor")?.let {
            OwnReportsHistoryCursor(it.optString("created_at"), it.optString("id"))
        }
        return OwnReportsHistoryPage(items, nextCursor)
    }

    private companion object {
        const val REPORT_TYPE = "own_operational_summary"
        const val SERVER_EXPORT_RPC = "/rest/v1/rpc/admin_generate_own_reports_csv_export"
        const val EXPORT_HISTORY_PAGE_RPC = "/rest/v1/rpc/admin_list_own_reports_export_events_page"
        const val DELIVERY_HISTORY_PAGE_RPC = "/rest/v1/rpc/admin_list_own_reports_export_deliveries_page"
        const val CLEANUP_HISTORY_PAGE_RPC = "/rest/v1/rpc/admin_list_own_reports_export_cleanup_events_page"
        const val CLEANUP_WORKER_HEALTH_RPC = "/rest/v1/rpc/admin_get_own_reports_cleanup_worker_health"
        const val CLEANUP_ALERTS_PAGE_RPC = "/rest/v1/rpc/admin_list_own_reports_cleanup_alert_events_filtered_v3_page"
        const val CLEANUP_ALERT_TRIAGE_RPC = "/rest/v1/rpc/admin_get_own_reports_cleanup_alert_triage"
        const val CLEANUP_RUN_RPC = "/rest/v1/rpc/admin_get_own_reports_cleanup_run"
        const val ACKNOWLEDGE_CLEANUP_ALERT_RPC = "/rest/v1/rpc/admin_acknowledge_own_reports_cleanup_alert"
        const val SIGNED_DOWNLOAD_FUNCTION = "/functions/v1/own-reports-export-download"
    }
}
