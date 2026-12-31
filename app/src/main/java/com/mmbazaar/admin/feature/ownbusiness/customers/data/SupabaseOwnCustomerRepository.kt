package com.mmbazaar.admin.feature.ownbusiness.customers.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.*
import org.json.JSONArray
import org.json.JSONObject

/** Own-only customer contact projection derived from all-Own order history. */
class SupabaseOwnCustomerRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnCustomerRepository {
    override suspend fun fetchCustomersPage(
        offset: Int,
        limit: Int,
        query: String
    ): List<OwnCustomerContact> {
        require(offset >= 0 && limit in 1..100) { "Invalid customer page request" }
        require(query.length <= 100) { "Customer search is too long" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_customer_contacts",
                body = JSONObject()
                    .put("p_offset", offset)
                    .put("p_limit", limit)
                    .put("p_query", query.trim())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        val rows = JSONArray(response.body)
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            OwnCustomerContact(
                customerKey = row.getString("customer_key"),
                customerName = row.optString("customer_name").trim(),
                phone = row.optString("phone").trim(),
                address = row.optString("address").trim(),
                orderCount = row.optLong("order_count", 0),
                lastOrderAt = row.optString("last_order_at")
            )
        }
    }

    override suspend fun fetchCustomerProfile(customerKey: String): OwnCustomerProfile {
        val row = JSONObject(rpc("/rest/v1/rpc/admin_get_own_customer_profile",
            JSONObject().put("p_customer_key", customerKey)))
        val addressRows = row.optJSONArray("addresses") ?: JSONArray()
        val addresses = buildList {
            for (i in 0 until addressRows.length()) {
                val item = addressRows.optJSONObject(i) ?: continue
                add(OwnCustomerAddress(
                    item.optString("id"), item.optString("label"), item.optString("recipient_name"),
                    item.optString("phone"), item.optString("address_line"), item.optString("area"),
                    item.optString("city"), item.optString("postal_code"),
                    item.optString("delivery_instruction"), item.optBoolean("is_default")
                ))
            }
        }
        val consentRows = row.optJSONArray("consents") ?: JSONArray()
        val consents = buildList {
            for (i in 0 until consentRows.length()) {
                val item = consentRows.optJSONObject(i) ?: continue
                add(OwnCustomerConsent(
                    item.optString("channel"), item.optBoolean("granted"),
                    item.optString("consent_source"), item.optString("evidence_reference"),
                    item.optString("created_at")
                ))
            }
        }
        val orderRows = row.optJSONArray("orders") ?: JSONArray()
        val orders = buildList {
            for (i in 0 until orderRows.length()) {
                val item = orderRows.optJSONObject(i) ?: continue
                add(OwnCustomerOrderHistory(
                    item.optString("order_id"), item.optString("status"),
                    item.optString("created_at"), item.optString("phone"), item.optString("address")
                ))
            }
        }
        return OwnCustomerProfile(
            customerKey, row.optString("display_name"), row.optString("email"),
            row.optString("preferred_language", "bn"), row.optString("notes"),
            row.optString("phone_verification_status", "unverified"),
            row.optString("email_verification_status", "unverified"), addresses, consents, orders
        )
    }

    override suspend fun saveCustomerProfile(
        customerKey: String, displayName: String, email: String, language: String, notes: String
    ) {
        rpc("/rest/v1/rpc/admin_save_own_customer_profile", JSONObject()
            .put("p_customer_key", customerKey).put("p_display_name", displayName.trim())
            .put("p_email", email.trim()).put("p_preferred_language", language)
            .put("p_notes", notes.trim()))
    }

    override suspend fun saveCustomerAddress(customerKey: String, address: OwnCustomerAddressDraft): String =
        scalar("/rest/v1/rpc/admin_save_own_customer_address", JSONObject()
            .put("p_address_id", address.id).put("p_customer_key", customerKey)
            .put("p_label", address.label.trim()).put("p_recipient_name", address.recipientName.trim())
            .put("p_phone", address.phone.trim()).put("p_address_line", address.addressLine.trim())
            .put("p_area", address.area.trim()).put("p_city", address.city.trim())
            .put("p_postal_code", address.postalCode.trim())
            .put("p_delivery_instruction", address.deliveryInstruction.trim())
            .put("p_is_default", address.isDefault))

    override suspend fun archiveCustomerAddress(addressId: String, reason: String) {
        rpc("/rest/v1/rpc/admin_archive_own_customer_address",
            JSONObject().put("p_address_id", addressId).put("p_reason", reason.trim()))
    }

    override suspend fun recordCustomerConsent(
        requestId: String, customerKey: String, channel: String, granted: Boolean,
        source: String, evidenceReference: String
    ): String = scalar("/rest/v1/rpc/admin_record_own_customer_consent", JSONObject()
        .put("p_request_id", requestId).put("p_customer_key", customerKey)
        .put("p_channel", channel).put("p_granted", granted)
        .put("p_source", source.trim()).put("p_evidence_reference", evidenceReference.trim()))

    override suspend fun fetchSupportTickets(
        status: String, query: String, offset: Int, limit: Int
    ): List<OwnSupportTicket> {
        val payload = JSONObject(rpc("/rest/v1/rpc/admin_get_own_support_tickets", JSONObject()
            .put("p_status", status).put("p_query", query.trim())
            .put("p_offset", offset).put("p_limit", limit)))
        val rows = payload.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until rows.length()) {
                rows.optJSONObject(i)?.let { add(mapTicket(it)) }
            }
        }
    }

    override suspend fun createSupportTicket(
        customerKey: String, category: String, priority: String, subject: String,
        description: String, orderId: String, slaTargetAt: String?
    ): String = scalar("/rest/v1/rpc/admin_create_own_support_ticket", JSONObject()
        .put("p_customer_key", customerKey).put("p_category", category.trim())
        .put("p_priority", priority).put("p_subject", subject.trim())
        .put("p_description", description.trim()).put("p_order_id", orderId.trim())
        .put("p_sla_target_at", slaTargetAt))

    override suspend fun updateSupportTicket(
        id: String, status: String, assignedTo: String?, slaTargetAt: String?, reason: String
    ) {
        rpc("/rest/v1/rpc/admin_update_own_support_ticket", JSONObject()
            .put("p_ticket_id", id).put("p_new_status", status)
            .put("p_assigned_to", assignedTo).put("p_sla_target_at", slaTargetAt)
            .put("p_reason", reason.trim()))
    }

    override suspend fun fetchSupportTicketDetail(id: String): OwnSupportTicketDetail {
        val row = JSONObject(rpc("/rest/v1/rpc/admin_get_own_support_ticket_detail",
            JSONObject().put("p_ticket_id", id)))
        val eventRows = row.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (i in 0 until eventRows.length()) {
                val event = eventRows.optJSONObject(i) ?: continue
                add(OwnSupportTicketEvent(
                    event.optString("id"), event.optString("event_type"),
                    event.optString("previous_status"), event.optString("new_status"),
                    event.optString("reason"), event.optString("created_at")
                ))
            }
        }
        return OwnSupportTicketDetail(mapTicket(row), events)
    }

    private fun mapTicket(row: JSONObject) = OwnSupportTicket(
        id = row.optString("id"), ticketNumber = row.optString("ticket_no"),
        customerKey = row.optString("customer_key"), orderId = row.optString("order_id"),
        category = row.optString("category"), priority = row.optString("priority"),
        subject = row.optString("subject"), description = row.optString("description"),
        status = row.optString("status"), assignedTo = row.optString("assigned_to").takeIf(String::isNotBlank),
        slaTargetAt = row.optString("sla_target_at").takeIf(String::isNotBlank),
        createdAt = row.optString("created_at")
    )

    private suspend fun scalar(path: String, body: JSONObject): String =
        rpc(path, body).trim().trim('"').also { require(it.isNotBlank() && it != "null") }

    private suspend fun rpc(path: String, body: JSONObject): String {
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = path, body = body.toString()
        ))
        if (response.statusCode !in 200..299) throw SupabaseHttpException(response.statusCode)
        return response.body
    }
}
