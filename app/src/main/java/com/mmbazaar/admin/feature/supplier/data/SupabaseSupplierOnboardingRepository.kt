package com.mmbazaar.admin.feature.supplier.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.supplier.domain.*
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.UUID

/** Supplier onboarding adapter. It never accepts or returns raw bank/API credentials. */
class SupabaseSupplierOnboardingRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : SupplierOnboardingRepository {

    override suspend fun fetchOnboarding(supplierId: String): SupplierOnboardingSnapshot {
        require(SAFE_ID.matches(supplierId))
        val root = JSONObject(rpc("/rest/v1/rpc/admin_get_supplier_onboarding",
            JSONObject().put("p_supplier_id", supplierId)))
        val supplier = root.optJSONObject("supplier") ?: JSONObject()
        val business = root.optJSONObject("onboarding") ?: JSONObject()
        val areas = root.optJSONArray("service_areas") ?: JSONArray()
        val docs = root.optJSONArray("documents") ?: JSONArray()
        val agreements = root.optJSONArray("agreements") ?: JSONArray()
        val integrations = root.optJSONArray("integrations") ?: JSONArray()
        val events = root.optJSONArray("onboarding_events") ?: JSONArray()
        return SupplierOnboardingSnapshot(
            supplier = supplier.toSupplierProfile(),
            business = SupplierBusinessProfile(
                supplierId, business.optString("legal_name"), business.optString("business_registration_number"),
                business.optString("tax_identifier"), business.optString("contact_person"), business.optString("email"),
                business.optJSONArray("service_capabilities").toStringList(),
                business.optIntOrNull("delivery_lead_time_days"),
                business.optJSONObject("working_hours")?.toString() ?: "{}",
                business.optJSONArray("risk_flags").toStringList(),
                business.optString("verification_status", "applicant"),
                business.optString("next_review_at").takeIf(String::isNotBlank),
                business.optString("review_reason")
            ),
            serviceAreas = buildList {
                for (i in 0 until areas.length()) areas.optJSONObject(i)?.let { row ->
                    add(SupplierServiceArea(
                        row.optString("id"), row.optString("supplier_id"), row.optString("area_code"),
                        row.optString("area_name"), row.optString("coverage_type"),
                        row.optIntOrNull("delivery_lead_time_days"),
                        row.optJSONArray("capabilities").toStringList(), row.optString("status")
                    ))
                }
            },
            documents = buildList {
                for (i in 0 until docs.length()) docs.optJSONObject(i)?.let { row ->
                    add(row.toKycDocument())
                }
            },
            agreements = buildList {
                for (i in 0 until agreements.length()) agreements.optJSONObject(i)?.let { row ->
                    add(SupplierAgreement(
                        row.optString("id"), row.optString("supplier_id"), row.optString("agreement_code"),
                        row.optString("version"), row.optString("status"),
                        row.optJSONObject("terms_snapshot")?.toString() ?: "{}",
                        row.optString("document_reference"),
                        row.optString("effective_from").takeIf(String::isNotBlank),
                        row.optString("effective_to").takeIf(String::isNotBlank),
                        row.optString("accepted_at").takeIf(String::isNotBlank)
                    ))
                }
            },
            integrations = buildList {
                for (i in 0 until integrations.length()) integrations.optJSONObject(i)?.let { row ->
                    add(SupplierIntegrationConfig(
                        row.optString("id"), supplierId, row.optString("provider_key"),
                        row.optString("endpoint_url"), row.optString("auth_mode"),
                        row.optBoolean("sync_enabled"), row.optInt("sync_interval_minutes", 60),
                        row.optString("status"), row.optString("last_sync_at").takeIf(String::isNotBlank),
                        row.optString("last_error")
                    ))
                }
            },
            events = buildList {
                for (i in 0 until events.length()) events.optJSONObject(i)?.let { row ->
                    add("${row.optString("event_type")} • ${row.optString("previous_status")} → ${row.optString("new_status")} • ${row.optString("reason")} • ${row.optString("created_at")}")
                }
            }
        )
    }

    override suspend fun saveBusinessProfile(profile: SupplierBusinessProfile) {
        rpc("/rest/v1/rpc/admin_save_supplier_business_profile", JSONObject()
            .put("p_supplier_id", profile.supplierId).put("p_legal_name", profile.legalName.trim())
            .put("p_registration_number", profile.registrationNumber.trim()).put("p_tax_identifier", profile.taxIdentifier.trim())
            .put("p_contact_person", profile.contactPerson.trim()).put("p_email", profile.email.trim())
            .put("p_service_capabilities", JSONArray(profile.serviceCapabilities))
            .put("p_delivery_lead_time_days", profile.deliveryLeadTimeDays)
            .put("p_working_hours", JSONObject(profile.workingHoursJson))
            .put("p_risk_flags", JSONArray(profile.riskFlags)).put("p_next_review_at", profile.nextReviewAt))
    }

    override suspend fun saveServiceArea(area: SupplierServiceArea) {
        rpc("/rest/v1/rpc/admin_save_supplier_service_area", JSONObject()
            .put("p_area_id", area.id.takeIf(String::isNotBlank))
            .put("p_supplier_id", area.supplierId).put("p_area_code", area.areaCode.trim())
            .put("p_area_name", area.areaName.trim()).put("p_coverage_type", area.coverageType)
            .put("p_lead_time_days", area.leadTimeDays)
            .put("p_capabilities", JSONArray(area.capabilities)).put("p_status", area.status))
    }

    override suspend fun uploadKycDocument(
        supplierId: String, documentType: String, fileName: String, mimeType: String,
        bytes: ByteArray, expiryDate: String?
    ): SupplierKycDocument {
        require(SAFE_ID.matches(supplierId) && documentType.isNotBlank() && documentType.length <= 80)
        require(mimeType.lowercase() in ALLOWED_MIME && bytes.isNotEmpty() && bytes.size <= MAX_BYTES)
        val requestId = UUID.randomUUID().toString()
        val safeName = fileName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_").trim('.', '_').take(80).ifBlank { "document" }
        val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        val objectPath = "supplier-kyc/$supplierId/$requestId-$safeName"
        val encodedPath = objectPath.split('/').joinToString("/") {
            URLEncoder.encode(it, StandardCharsets.UTF_8.name()).replace("+", "%20")
        }
        val upload = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST",
            pathAndQuery = "/storage/v1/object/supplier-kyc-private/$encodedPath",
            headers = mapOf("Content-Type" to mimeType.lowercase(), "Cache-Control" to "private, max-age=0", "x-upsert" to "false"),
            bodyBytes = bytes
        ))
        val alreadyExists = upload.statusCode == 409 ||
            (upload.statusCode == 400 && upload.body.contains("already exists", true))
        if (upload.statusCode !in 200..299 && !alreadyExists) throw SupabaseHttpException(upload.statusCode)
        val id = scalar("/rest/v1/rpc/admin_register_supplier_kyc_document", JSONObject()
            .put("p_request_id", requestId).put("p_supplier_id", supplierId)
            .put("p_document_type", documentType.trim()).put("p_file_name", safeName)
            .put("p_mime_type", mimeType.lowercase()).put("p_byte_size", bytes.size)
            .put("p_sha256", hash).put("p_storage_object_path", objectPath).put("p_expiry_date", expiryDate))
        return fetchOnboarding(supplierId).documents.firstOrNull { it.id == id }
            ?: throw IllegalStateException("Supplier KYC document registration did not return a document.")
    }

    override suspend fun createKycDocumentSignedUrl(objectPath: String): String {
        require(objectPath.startsWith("supplier-kyc/") && !objectPath.contains(".."))
        val encodedPath = objectPath.split('/').joinToString("/") {
            URLEncoder.encode(it, StandardCharsets.UTF_8.name()).replace("+", "%20")
        }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = "/storage/v1/object/sign/supplier-kyc-private/$encodedPath",
            body = JSONObject().put("expiresIn", 120).toString()
        ))
        requireSuccess(response.statusCode)
        return JSONObject(response.body).optString("signedURL").also { require(it.isNotBlank()) }
    }

    override suspend fun reviewKycDocument(documentId: String, decision: String, reason: String) {
        rpc("/rest/v1/rpc/admin_review_supplier_kyc_document", JSONObject()
            .put("p_document_id", documentId).put("p_decision", decision).put("p_reason", reason.trim()))
    }

    override suspend fun createAgreement(
        supplierId: String, agreementCode: String, version: String, termsSnapshotJson: String,
        documentReference: String, effectiveFrom: String?, effectiveTo: String?
    ): String = scalar("/rest/v1/rpc/admin_create_supplier_agreement", JSONObject()
        .put("p_supplier_id", supplierId).put("p_agreement_code", agreementCode.trim())
        .put("p_version", version.trim()).put("p_terms_snapshot", JSONObject(termsSnapshotJson))
        .put("p_document_reference", documentReference.trim())
        .put("p_effective_from", effectiveFrom).put("p_effective_to", effectiveTo))

    override suspend fun acceptAgreement(agreementId: String, evidenceReason: String) {
        rpc("/rest/v1/rpc/admin_accept_supplier_agreement", JSONObject()
            .put("p_agreement_id", agreementId).put("p_reason", evidenceReason.trim()))
    }

    override suspend fun setLifecycleStatus(supplierId: String, status: String, reason: String, nextReviewAt: String?) {
        rpc("/rest/v1/rpc/admin_set_supplier_lifecycle_status", JSONObject()
            .put("p_supplier_id", supplierId).put("p_new_status", status)
            .put("p_reason", reason.trim()).put("p_next_review_at", nextReviewAt))
    }

    override suspend fun saveIntegration(
        supplierId: String, providerKey: String, endpointUrl: String, authMode: String,
        secretReference: String, syncEnabled: Boolean, intervalMinutes: Int
    ) {
        require(secretReference.isBlank() || secretReference.startsWith("vault://") || secretReference.startsWith("secret://")) {
            "Raw API credentials are not accepted. Use a secret vault reference."
        }
        rpc("/rest/v1/rpc/admin_save_supplier_integration", JSONObject()
            .put("p_supplier_id", supplierId).put("p_provider_key", providerKey)
            .put("p_endpoint_url", endpointUrl.trim()).put("p_auth_mode", authMode)
            .put("p_secret_reference", secretReference.trim()).put("p_sync_enabled", syncEnabled)
            .put("p_sync_interval_minutes", intervalMinutes))
    }

    override suspend fun fetchIntegrationSyncRuns(supplierId: String): List<SupplierIntegrationSyncRun> {
        require(SAFE_ID.matches(supplierId))
        val rows = JSONArray(rpc(
            "/rest/v1/rpc/admin_get_supplier_integration_sync_runs",
            JSONObject().put("p_supplier_id", supplierId)
        ))
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("id").trim()
                if (id.isBlank()) continue
                add(SupplierIntegrationSyncRun(
                    id = id,
                    supplierId = row.optString("supplier_id"),
                    providerKey = row.optString("provider_key"),
                    operation = row.optString("operation"),
                    status = row.optString("status"),
                    fetchedCount = row.optInt("fetched_count").coerceAtLeast(0),
                    importedCount = row.optInt("imported_count").coerceAtLeast(0),
                    skippedCount = row.optInt("skipped_count").coerceAtLeast(0),
                    errorCode = row.optString("error_code"),
                    errorMessage = row.optString("error_message"),
                    startedAt = row.optString("started_at"),
                    finishedAt = row.optString("finished_at").takeIf(String::isNotBlank)
                ))
            }
        }
    }

    override suspend fun fetchPaymentDestinations(supplierId: String): List<SupplierPaymentDestination> {
        val rows = JSONArray(rpc("/rest/v1/rpc/admin_get_supplier_payment_destinations",
            JSONObject().put("p_supplier_id", supplierId)))
        return buildList {
            for (i in 0 until rows.length()) rows.optJSONObject(i)?.let { row ->
                add(SupplierPaymentDestination(
                    row.optString("id"), row.optString("supplier_id"), row.optString("provider_key"),
                    row.optString("beneficiary_name"), row.optString("masked_identifier"),
                    row.optString("status"), row.optString("verified_at").takeIf(String::isNotBlank), row.optString("review_reason")
                ))
            }
        }
    }

    override suspend fun reviewPaymentDestination(id: String, decision: String, reason: String) {
        rpc("/rest/v1/rpc/admin_review_supplier_payment_destination", JSONObject()
            .put("p_destination_id", id).put("p_decision", decision).put("p_reason", reason.trim()))
    }

    override suspend fun savePaymentDestination(
        supplierId: String, providerKey: String, beneficiaryName: String,
        maskedIdentifier: String, secretReference: String
    ): String {
        require(secretReference.startsWith("vault://") || secretReference.startsWith("secret://")) {
            "Raw bank/mobile wallet details are not accepted. Use a secret vault reference."
        }
        return scalar("/rest/v1/rpc/admin_save_supplier_payment_destination", JSONObject()
            .put("p_supplier_id", supplierId).put("p_provider_key", providerKey)
            .put("p_beneficiary_name", beneficiaryName.trim())
            .put("p_masked_identifier", maskedIdentifier.trim())
            .put("p_secret_reference", secretReference.trim()))
    }

    private suspend fun scalar(path: String, body: JSONObject): String =
        rpc(path, body).trim().trim('"').also { require(it.isNotBlank() && it != "null") }

    private suspend fun rpc(path: String, body: JSONObject): String {
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = path, body = body.toString()
        ))
        requireSuccess(response.statusCode)
        return response.body
    }

    private fun requireSuccess(status: Int) {
        if (status !in 200..299) throw SupabaseHttpException(status)
    }

    private fun JSONObject.toSupplierProfile() = SupplierProfile(
        optString("id"), optString("name"), optString("phone"), optString("whatsapp"),
        optString("address"), optString("api_endpoint"), optString("integration_key", "manual"),
        optString("business_rules_status", "unconfigured"), optString("pricing_mode", "manual"),
        optDouble("profit_percent"), optString("delivery_cost_mode", "unconfigured"),
        optString("settlement_mode", "unconfigured"), optBoolean("automation_enabled")
    )

    private fun JSONObject.toKycDocument() = SupplierKycDocument(
        optString("id"), optString("supplier_id"), optString("document_type"), optString("file_name"),
        optString("mime_type"), optLong("byte_size"), optString("sha256"), optString("storage_object_path"),
        optString("status"), optString("expiry_date").takeIf(String::isNotBlank),
        optString("review_reason"), optString("uploaded_by"), optString("created_at")
    )

    private fun JSONArray?.toStringList(): List<String> = this?.let { array ->
        buildList { for (i in 0 until array.length()) array.optString(i).takeIf(String::isNotBlank)?.let(::add) }
    }.orEmpty()

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (isNull(key) || !has(key)) null else optInt(key)

    private companion object {
        val SAFE_ID = Regex("^[A-Za-z0-9_-]{1,128}$")
        val ALLOWED_MIME = setOf("application/pdf", "image/jpeg", "image/png", "image/webp")
        const val MAX_BYTES = 10 * 1024 * 1024
    }
}
