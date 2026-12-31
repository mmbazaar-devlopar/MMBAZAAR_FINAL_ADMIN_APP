package com.mmbazaar.admin.feature.supplier.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.supplier.domain.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.UUID

/** Supplier-only support cases and private attachment storage. */
class SupabaseSupplierSupportRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : SupplierSupportRepository {

    override suspend fun fetchTickets(
        supplierId: String, status: String, query: String, offset: Int, limit: Int
    ): SupplierSupportTicketPage {
        require(SAFE_ID.matches(supplierId) && offset >= 0 && limit in 1..100 && query.length <= 100)
        val response = rpc("admin_get_supplier_support_tickets", JSONObject()
            .put("p_supplier_id", supplierId).put("p_status", status)
            .put("p_query", query.trim()).put("p_offset", offset).put("p_limit", limit))
        val root = JSONObject(response)
        val items = root.optJSONArray("items") ?: JSONArray()
        return SupplierSupportTicketPage(
            rows = buildList {
                for (index in 0 until items.length()) items.optJSONObject(index)?.let { add(it.toTicket()) }
            },
            hasMore = root.optBoolean("has_more")
        )
    }

    override suspend fun createTicket(
        supplierId: String, category: String, priority: String, subject: String,
        description: String, orderId: String, slaTargetAt: String?
    ): String = scalar("admin_create_supplier_support_ticket", JSONObject()
        .put("p_supplier_id", supplierId).put("p_category", category.trim())
        .put("p_priority", priority).put("p_subject", subject.trim())
        .put("p_description", description.trim()).put("p_order_id", orderId.trim())
        .put("p_sla_target_at", slaTargetAt))

    override suspend fun updateTicket(
        ticketId: String, status: String, assignedTo: String?,
        slaTargetAt: String?, reason: String
    ) {
        requireUuid(ticketId)
        if (!assignedTo.isNullOrBlank()) requireUuid(assignedTo)
        rpc("admin_update_supplier_support_ticket", JSONObject()
            .put("p_ticket_id", ticketId).put("p_new_status", status)
            .put("p_assigned_to", assignedTo ?: JSONObject.NULL)
            .put("p_sla_target_at", slaTargetAt ?: JSONObject.NULL)
            .put("p_reason", reason.trim()))
    }

    override suspend fun fetchTicketDetail(ticketId: String): SupplierSupportTicketDetail {
        requireUuid(ticketId)
        val root = JSONObject(rpc("admin_get_supplier_support_ticket_detail",
            JSONObject().put("p_ticket_id", ticketId)))
        val ticket = requireNotNull(root.optJSONObject("ticket")) { "Supplier support ticket response is incomplete." }
        val eventRows = root.optJSONArray("events") ?: JSONArray()
        val messageRows = root.optJSONArray("messages") ?: JSONArray()
        val attachmentRows = root.optJSONArray("attachments") ?: JSONArray()
        return SupplierSupportTicketDetail(
            ticket = ticket.toTicket(),
            events = buildList {
                for (index in 0 until eventRows.length()) eventRows.optJSONObject(index)?.let { row ->
                    add(SupplierSupportTicketEvent(
                        row.optString("id"), row.optString("event_type"),
                        row.optString("previous_status"), row.optString("new_status"),
                        row.optString("assigned_to").takeIf(String::isNotBlank),
                        row.optString("reason"), row.optString("created_at")
                    ))
                }
            },
            messages = buildList {
                for (index in 0 until messageRows.length()) messageRows.optJSONObject(index)?.let { row ->
                    add(SupplierSupportMessage(
                        row.optString("id"), row.optString("body"),
                        row.optString("created_by"), row.optString("created_at")
                    ))
                }
            },
            attachments = buildList {
                for (index in 0 until attachmentRows.length()) attachmentRows.optJSONObject(index)?.let { row ->
                    add(SupplierSupportAttachment(
                        row.optString("id"), row.optString("ticket_id"), row.optString("supplier_id"),
                        row.optString("file_name"), row.optString("mime_type"), row.optLong("byte_size"),
                        row.optString("storage_object_path"), row.optString("note"),
                        row.optString("uploaded_by"), row.optString("created_at")
                    ))
                }
            },
            slaState = root.optString("sla_state", "not_configured")
        )
    }

    override suspend fun addInternalNote(ticketId: String, body: String): String {
        requireUuid(ticketId)
        require(body.trim().isNotEmpty() && body.length <= 5000)
        return scalar("admin_add_supplier_support_note", JSONObject()
            .put("p_ticket_id", ticketId).put("p_body", body.trim()))
    }

    override suspend fun escalateTicket(ticketId: String, reason: String) {
        requireUuid(ticketId)
        require(reason.trim().length >= 4)
        rpc("admin_escalate_supplier_support_ticket", JSONObject()
            .put("p_ticket_id", ticketId).put("p_reason", reason.trim()))
    }

    override suspend fun uploadAttachment(
        ticketId: String, supplierId: String, fileName: String,
        mimeType: String, bytes: ByteArray, note: String
    ): SupplierSupportAttachment {
        requireUuid(ticketId)
        require(SAFE_ID.matches(supplierId))
        require(fileName.isNotBlank() && fileName.length <= 240)
        require(mimeType.lowercase() in ALLOWED_MIME)
        require(bytes.isNotEmpty() && bytes.size <= MAX_ATTACHMENT_BYTES)
        require(note.length <= 1000)
        val safeName = fileName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_").trim('.', '_').take(80).ifBlank { "attachment" }
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
        val requestId = UUID.nameUUIDFromBytes(
            "$ticketId|$supplierId|$safeName|$mimeType|$digest".toByteArray(StandardCharsets.UTF_8)
        ).toString()
        val objectPath = "supplier-support/$supplierId/$ticketId/${requestId}_$safeName"
        val encodedPath = objectPath.split('/').joinToString("/") {
            URLEncoder.encode(it, StandardCharsets.UTF_8.name()).replace("+", "%20")
        }
        val upload = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST",
            pathAndQuery = "/storage/v1/object/supplier-support-private/$encodedPath",
            headers = mapOf("Content-Type" to mimeType.lowercase(), "Cache-Control" to "private, max-age=0", "x-upsert" to "false"),
            bodyBytes = bytes
        ))
        val alreadyExists = upload.statusCode == 409 ||
            (upload.statusCode == 400 && upload.body.contains("already exists", true))
        if (upload.statusCode !in 200..299 && !alreadyExists) throw SupabaseHttpException(upload.statusCode)

        val attachmentId = scalar("admin_register_supplier_support_attachment", JSONObject()
            .put("p_ticket_id", ticketId).put("p_supplier_id", supplierId)
            .put("p_file_name", safeName).put("p_mime_type", mimeType.lowercase())
            .put("p_byte_size", bytes.size).put("p_storage_object_path", objectPath)
            .put("p_note", note.trim()))
        return fetchTicketDetail(ticketId).attachments.firstOrNull { it.id == attachmentId }
            ?: throw IllegalStateException("Supplier support attachment registration did not return a record.")
    }

    override suspend fun createAttachmentSignedUrl(objectPath: String): String {
        require(objectPath.startsWith("supplier-support/") && !objectPath.contains(".."))
        val encodedPath = objectPath.split('/').joinToString("/") {
            URLEncoder.encode(it, StandardCharsets.UTF_8.name()).replace("+", "%20")
        }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST",
            pathAndQuery = "/storage/v1/object/sign/supplier-support-private/$encodedPath",
            body = JSONObject().put("expiresIn", 120).toString()
        ))
        requireSuccess(response.statusCode)
        return JSONObject(response.body).optString("signedURL").also { require(it.isNotBlank()) }
    }

    private fun JSONObject.toTicket() = SupplierSupportTicket(
        id = optString("id"), ticketNumber = optString("ticket_number"),
        supplierId = optString("supplier_id"), orderId = optString("order_id"),
        category = optString("category"), priority = optString("priority"),
        subject = optString("subject"), description = optString("description"),
        status = optString("status"), assignedTo = optString("assigned_to").takeIf(String::isNotBlank),
        slaTargetAt = optString("sla_target_at").takeIf(String::isNotBlank),
        createdAt = optString("created_at"), updatedAt = optString("updated_at")
    )

    private suspend fun scalar(name: String, body: JSONObject): String =
        rpc(name, body).trim().trim('"').also { require(it.isNotBlank() && it != "null") }

    private suspend fun rpc(name: String, body: JSONObject): String {
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = "/rest/v1/rpc/$name", body = body.toString()
        ))
        requireSuccess(response.statusCode)
        return response.body
    }

    private fun requireSuccess(status: Int) {
        if (status !in 200..299) throw SupabaseHttpException(status)
    }

    private fun requireUuid(value: String) {
        require(runCatching { UUID.fromString(value) }.isSuccess) { "Invalid support record ID." }
    }

    private companion object {
        val SAFE_ID = Regex("^[A-Za-z0-9_-]{1,128}$")
        val ALLOWED_MIME = setOf("application/pdf", "image/jpeg", "image/png", "image/webp", "text/plain")
        const val MAX_ATTACHMENT_BYTES = 10 * 1024 * 1024
    }
}
