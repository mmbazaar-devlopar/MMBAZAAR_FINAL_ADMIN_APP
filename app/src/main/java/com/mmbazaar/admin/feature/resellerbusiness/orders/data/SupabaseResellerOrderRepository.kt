package com.mmbazaar.admin.feature.resellerbusiness.orders.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerOrder
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerOrderItem
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerCustomerCollection
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerCustomerCollectionEvidence
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerOrderFulfillmentEvidence
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.util.UUID
import java.security.MessageDigest
import java.nio.charset.StandardCharsets

class SupabaseResellerOrderRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) {
    suspend fun load(search: String, limit: Int, offset: Int): Page {
        require(limit in 1..100) { "Reseller order page size must be between 1 and 100." }
        require(offset >= 0) { "Reseller order page offset cannot be negative." }
        val args = JSONObject()
            .put("p_search", search.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_limit", limit)
            .put("p_offset", offset)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST", "/rest/v1/rpc/admin_get_reseller_orders", args.toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(
                response.statusCode,
                if (response.statusCode == 401 || response.statusCode == 403)
                    "রিসেলার অর্ডার দেখার অনুমতি নেই।"
                else "রিসেলার অর্ডার লোড হয়নি (HTTP ${response.statusCode})।"
            )
        }
        val root = JSONObject(response.body)
        val rows = root.getJSONArray("items")
        val orders = (0 until rows.length()).map { index ->
            mapOrder(rows.getJSONObject(index))
        }
        val totalCount = root.requiredInt("total_count")
        val responseLimit = root.requiredInt("limit")
        val responseOffset = root.requiredInt("offset")
        require(totalCount >= 0) { "Reseller order response contains an invalid total_count." }
        require(responseLimit in 1..100) { "Reseller order response contains an invalid limit." }
        require(responseOffset >= 0) { "Reseller order response contains an invalid offset." }
        require(responseLimit == limit && responseOffset == offset) {
            "Reseller order response pagination does not match the requested page."
        }
        require(orders.size <= responseLimit && responseOffset + orders.size <= totalCount) {
            "Reseller order response contains rows outside its declared page or total."
        }
        return Page(
            orders = orders,
            totalCount = totalCount,
            limit = responseLimit,
            offset = responseOffset
        )
    }

    /**
     * Loads the complete filtered operational result for reporting. Pagination is bounded
     * and every response must agree on the snapshot count; partial exports are rejected.
     */
    suspend fun loadAll(
        search: String,
        pageSize: Int = 100,
        maxOrders: Int = 10_000
    ): List<ResellerOrder> {
        require(pageSize in 1..100) { "Reseller report page size must be between 1 and 100." }
        require(maxOrders in 1..50_000) { "Reseller report row limit is outside the supported range." }

        val first = load(search, pageSize, 0)
        val expectedTotal = first.totalCount
        require(expectedTotal <= maxOrders) {
            "রিপোর্টে $expectedTotal টি অর্ডার আছে; নিরাপদ এক্সপোর্ট সীমা $maxOrders। ফিল্টার সংকুচিত করুন।"
        }
        require(first.limit == pageSize && first.offset == 0) {
            "Reseller report pagination did not honor its initial page request."
        }
        val result = first.orders.toMutableList()
        val seenOrderIds = mutableSetOf<String>()
        require(result.all { it.id.isNotBlank() && seenOrderIds.add(it.id) }) {
            "Reseller report contains a missing or duplicate order identifier."
        }
        require(result.size <= expectedTotal) {
            "Reseller report returned more rows than its declared total."
        }
        if (result.size == expectedTotal) return result
        require(result.isNotEmpty()) {
            "Reseller report returned an empty first page before reaching its declared total."
        }

        var nextOffset = first.offset + first.orders.size
        while (result.size < expectedTotal) {
            val page = load(search, pageSize, nextOffset)
            require(page.totalCount == expectedTotal) {
                "Reseller report total changed during pagination; export was cancelled."
            }
            require(page.limit == pageSize && page.offset == nextOffset) {
                "Reseller report pagination returned an unexpected page boundary."
            }
            require(page.orders.isNotEmpty()) {
                "Reseller report returned an empty page before reaching its declared total."
            }
            require(page.orders.all { it.id.isNotBlank() && seenOrderIds.add(it.id) }) {
                "Reseller report changed during pagination and returned a duplicate or missing order."
            }
            result += page.orders
            require(result.size <= expectedTotal) {
                "Reseller report returned more rows than its declared total."
            }
            val advancedOffset = page.offset + page.orders.size
            require(advancedOffset > nextOffset) {
                "Reseller report pagination did not advance."
            }
            nextOffset = advancedOffset
        }
        require(result.size == expectedTotal) {
            "Reseller report is incomplete; expected $expectedTotal rows but received " + result.size + "."
        }
        return result
    }

    suspend fun recordCollection(
        orderId: String,
        amount: BigDecimal,
        paymentMethod: String,
        reference: String,
        note: String,
        clientRequestId: String
    ) {
        val args = JSONObject()
            .put("p_order_id", orderId)
            .put("p_amount", amount.toPlainString())
            .put("p_payment_method", paymentMethod)
            .put("p_reference", reference)
            .put("p_note", note)
            .put("p_client_request_id", clientRequestId)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST", "/rest/v1/rpc/admin_record_reseller_customer_collection", args.toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(
                response.statusCode,
                if (response.statusCode == 401 || response.statusCode == 403)
                    "কাস্টমার কালেকশন রেকর্ড করার অনুমতি নেই।"
                else "কালেকশন রেকর্ড হয়নি (HTTP ${response.statusCode})।"
            )
        }
    }

    suspend fun reviewCollection(
        collectionEventId: String,
        decision: String,
        evidenceNote: String,
        clientRequestId: String
    ) {
        require(decision == "reconciled" || decision == "rejected")
        require(evidenceNote.trim().length in 3..2000)
        val args = JSONObject()
            .put("p_collection_event_id", collectionEventId)
            .put("p_decision", decision)
            .put("p_evidence_note", evidenceNote.trim())
            .put("p_client_request_id", clientRequestId)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST", "/rest/v1/rpc/admin_review_reseller_customer_collection", args.toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(
                response.statusCode,
                if (response.statusCode == 401 || response.statusCode == 403)
                    "কালেকশন যাচাই করার অনুমতি নেই।"
                else "কালেকশন যাচাই সংরক্ষণ হয়নি (HTTP ${response.statusCode})।"
            )
        }
    }


    suspend fun fetchCollectionEvidence(collectionEventId: String): List<ResellerCustomerCollectionEvidence> {
        require(runCatching { UUID.fromString(collectionEventId) }.isSuccess)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST",
                "/rest/v1/rpc/admin_get_reseller_collection_evidence",
                JSONObject().put("p_collection_event_id", collectionEventId).toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Reseller collection evidence could not be loaded.")
        }
        val rows = JSONObject(response.body).optJSONArray("evidence") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                if (row.optString("id").isBlank()) continue
                add(mapCollectionEvidence(row))
            }
        }
    }

    suspend fun uploadCollectionEvidence(
        collectionEventId: String,
        orderId: String,
        resellerId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        evidenceType: String,
        note: String
    ): ResellerCustomerCollectionEvidence {
        require(runCatching { UUID.fromString(collectionEventId) }.isSuccess)
        require(runCatching { UUID.fromString(orderId) }.isSuccess)
        require(runCatching { UUID.fromString(resellerId) }.isSuccess)
        require(fileName.isNotBlank() && fileName.length <= 240)
        require(mimeType.lowercase() in ALLOWED_EVIDENCE_MIME)
        require(bytes.isNotEmpty() && bytes.size <= MAX_EVIDENCE_BYTES)
        require(evidenceType in ALLOWED_COLLECTION_EVIDENCE_TYPES && note.length <= 2000)

        val safeName = fileName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_").trim('.', '_').take(80).ifBlank { "evidence" }
        val sha256 = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
        val cleanNote = note.trim()
        val requestMaterial = listOf(
            collectionEventId, orderId, resellerId, safeName, mimeType.lowercase(),
            sha256, evidenceType, cleanNote
        ).joinToString("|")
        val requestId = UUID.nameUUIDFromBytes(requestMaterial.toByteArray(StandardCharsets.UTF_8)).toString()
        val objectPath = "reseller-collections/$collectionEventId/${requestId}_${sha256}_$safeName"
        val encodedPath = objectPath.split('/').joinToString("/") {
            java.net.URLEncoder.encode(it, StandardCharsets.UTF_8.name()).replace("+", "%20")
        }
        val upload = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/storage/v1/object/reseller-collection-evidence/$encodedPath",
                headers = mapOf(
                    "Content-Type" to mimeType.lowercase(),
                    "Cache-Control" to "private, max-age=0",
                    "x-upsert" to "false"
                ),
                bodyBytes = bytes
            )
        )
        val existingObject = upload.statusCode == 409 ||
            (upload.statusCode == 400 && upload.body.contains("already exists", ignoreCase = true))
        if (upload.statusCode !in 200..299 && !existingObject) {
            throw SupabaseHttpException(upload.statusCode, "Reseller collection evidence upload failed.")
        }
        val verification = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/functions/v1/reseller-collection-evidence-verify",
                body = JSONObject()
                    .put("request_id", requestId)
                    .put("collection_event_id", collectionEventId)
                    .put("order_id", orderId)
                    .put("reseller_id", resellerId)
                    .put("storage_object_path", objectPath)
                    .put("file_name", safeName)
                    .put("mime_type", mimeType.lowercase())
                    .put("sha256", sha256)
                    .put("evidence_type", evidenceType)
                    .put("note", cleanNote)
                    .toString()
            )
        )
        if (verification.statusCode !in 200..299) {
            throw SupabaseHttpException(verification.statusCode, "Reseller collection evidence verification failed.")
        }
        val evidence = JSONObject(verification.body).optJSONObject("evidence")
            ?: throw IllegalStateException("Reseller collection evidence response is incomplete.")
        return mapCollectionEvidence(evidence)
    }

    suspend fun createCollectionEvidenceSignedUrl(objectPath: String): String {
        require(objectPath.startsWith("reseller-collections/") && !objectPath.contains(".."))
        val encodedPath = objectPath.split('/').joinToString("/") {
            java.net.URLEncoder.encode(it, StandardCharsets.UTF_8.name()).replace("+", "%20")
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST",
                "/storage/v1/object/sign/reseller-collection-evidence/$encodedPath",
                JSONObject().put("expiresIn", 120).toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Reseller collection evidence preview is unavailable.")
        }
        return JSONObject(response.body).optString("signedURL").trim()
            .also { require(it.isNotBlank()) }
    }


    suspend fun fetchFulfillmentEvidence(orderId: String): List<ResellerOrderFulfillmentEvidence> {
        require(runCatching { UUID.fromString(orderId) }.isSuccess)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST", "/rest/v1/rpc/admin_get_reseller_fulfillment_evidence",
                JSONObject().put("p_order_id", orderId).toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Reseller fulfillment evidence could not be loaded.")
        }
        val rows = JSONObject(response.body).optJSONArray("evidence") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                if (row.optString("id").isNotBlank()) add(mapFulfillmentEvidence(row))
            }
        }
    }

    suspend fun uploadFulfillmentEvidence(
        orderId: String, resellerId: String, fileName: String, mimeType: String,
        bytes: ByteArray, evidenceType: String, note: String
    ): ResellerOrderFulfillmentEvidence {
        require(runCatching { UUID.fromString(orderId) }.isSuccess)
        require(runCatching { UUID.fromString(resellerId) }.isSuccess)
        require(fileName.isNotBlank() && fileName.length <= 240)
        require(mimeType.lowercase() in ALLOWED_EVIDENCE_MIME)
        require(bytes.isNotEmpty() && bytes.size <= MAX_EVIDENCE_BYTES)
        require(evidenceType in ALLOWED_FULFILLMENT_EVIDENCE_TYPES && note.length <= 2000)
        val safeName = fileName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_").trim('.', '_').take(80).ifBlank { "evidence" }
        val sha256 = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
        val cleanNote = note.trim()
        val material = listOf(orderId, resellerId, safeName, mimeType.lowercase(), sha256, evidenceType, cleanNote)
            .joinToString("|")
        val requestId = UUID.nameUUIDFromBytes(material.toByteArray(StandardCharsets.UTF_8)).toString()
        val objectPath = "reseller-fulfillment/$orderId/${requestId}_${sha256}_$safeName"
        val encodedPath = objectPath.split('/').joinToString("/") {
            java.net.URLEncoder.encode(it, StandardCharsets.UTF_8.name()).replace("+", "%20")
        }
        val upload = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST", "/storage/v1/object/reseller-fulfillment-evidence/$encodedPath",
                headers = mapOf("Content-Type" to mimeType.lowercase(),
                    "Cache-Control" to "private, max-age=0", "x-upsert" to "false"),
                bodyBytes = bytes
            )
        )
        val existing = upload.statusCode == 409 ||
            (upload.statusCode == 400 && upload.body.contains("already exists", ignoreCase = true))
        if (upload.statusCode !in 200..299 && !existing) {
            throw SupabaseHttpException(upload.statusCode, "Reseller fulfillment evidence upload failed.")
        }
        val verification = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST", "/functions/v1/reseller-fulfillment-evidence-verify",
                body = JSONObject().put("request_id", requestId).put("order_id", orderId)
                    .put("reseller_id", resellerId).put("storage_object_path", objectPath)
                    .put("file_name", safeName).put("mime_type", mimeType.lowercase())
                    .put("sha256", sha256).put("evidence_type", evidenceType).put("note", cleanNote).toString()
            )
        )
        if (verification.statusCode !in 200..299) {
            throw SupabaseHttpException(verification.statusCode, "Reseller fulfillment evidence verification failed.")
        }
        val evidence = JSONObject(verification.body).optJSONObject("evidence")
            ?: throw IllegalStateException("Reseller fulfillment evidence response is incomplete.")
        return mapFulfillmentEvidence(evidence)
    }

    suspend fun createFulfillmentEvidenceSignedUrl(objectPath: String): String {
        require(objectPath.startsWith("reseller-fulfillment/") && !objectPath.contains(".."))
        val encodedPath = objectPath.split('/').joinToString("/") {
            java.net.URLEncoder.encode(it, StandardCharsets.UTF_8.name()).replace("+", "%20")
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST", "/storage/v1/object/sign/reseller-fulfillment-evidence/$encodedPath",
                JSONObject().put("expiresIn", 120).toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Reseller fulfillment evidence preview is unavailable.")
        }
        return JSONObject(response.body).optString("signedURL").trim().also { require(it.isNotBlank()) }
    }

    private fun mapFulfillmentEvidence(row: JSONObject) = ResellerOrderFulfillmentEvidence(
        evidenceId = row.optString("id").trim(),
        orderId = row.optString("order_id").trim(),
        resellerId = row.optString("reseller_id").trim(),
        evidenceType = row.optString("evidence_type").trim(),
        fileName = row.optString("file_name").trim(),
        mimeType = row.optString("mime_type").trim(),
        byteSize = row.optLong("byte_size", 0L).coerceAtLeast(0L),
        sha256 = row.optString("sha256").trim(),
        storageObjectPath = row.optString("storage_object_path").trim(),
        note = row.optString("note").trim(),
        verifiedAt = row.optString("verified_at").trim(),
        uploadedBy = row.optString("uploaded_by").trim(),
        createdAt = row.optString("created_at").trim()
    )

    private fun mapCollectionEvidence(row: JSONObject) = ResellerCustomerCollectionEvidence(
        evidenceId = row.optString("id").trim(),
        collectionEventId = row.optString("collection_event_id").trim(),
        orderId = row.optString("order_id").trim(),
        resellerId = row.optString("reseller_id").trim(),
        evidenceType = row.optString("evidence_type").trim(),
        fileName = row.optString("file_name").trim(),
        mimeType = row.optString("mime_type").trim(),
        byteSize = row.optLong("byte_size", 0L).coerceAtLeast(0L),
        sha256 = row.optString("sha256").trim(),
        storageObjectPath = row.optString("storage_object_path").trim(),
        note = row.optString("note").trim(),
        verifiedAt = row.optString("verified_at").trim(),
        uploadedBy = row.optString("uploaded_by").trim(),
        createdAt = row.optString("created_at").trim()
    )

    private companion object {
        const val MAX_EVIDENCE_BYTES = 10 * 1024 * 1024
        val ALLOWED_EVIDENCE_MIME = setOf(
            "application/pdf", "image/jpeg", "image/png", "image/webp", "text/csv", "text/plain"
        )
        val ALLOWED_FULFILLMENT_EVIDENCE_TYPES = setOf(
            "packing_proof", "dispatch_proof", "courier_receipt", "delivery_proof",
            "failed_delivery_proof", "return_proof", "other"
        )
        val ALLOWED_COLLECTION_EVIDENCE_TYPES = setOf(
            "payment_receipt", "bank_statement", "mobile_wallet_receipt", "cash_receipt", "other"
        )
    }

    private fun mapOrder(json: JSONObject): ResellerOrder {
        val collectionRows = json.getJSONArray("collections")
        val collections = (0 until collectionRows.length()).map { index ->
            val item = collectionRows.getJSONObject(index)
            val amount = item.decimal("amount")
            require(amount > BigDecimal.ZERO) {
                "Reseller collection response contains an invalid amount."
            }
            ResellerCustomerCollection(
                id = item.optString("id"),
                amount = amount,
                paymentMethod = item.optString("payment_method"),
                reference = item.optString("reference"),
                note = item.optString("note"),
                receivedAt = item.optString("received_at"),
                verificationStatus = item.optString("verification_status", "pending_verification"),
                reviewedAt = item.optString("reviewed_at"),
                reviewedBy = item.optString("reviewed_by"),
                verificationNote = item.optString("verification_note")
            )
        }
        val itemRows = json.getJSONArray("items")
        val items = (0 until itemRows.length()).map { index ->
            val item = itemRows.getJSONObject(index)
            val quantity = item.requiredInt("quantity")
            require(quantity in 1..1000) {
                "Reseller order item response contains an invalid quantity."
            }
            ResellerOrderItem(
                id = item.optString("id"),
                catalogueProductId = item.optString("catalogue_product_id"),
                sourceSector = item.optString("source_sector"),
                sourceProductId = item.optString("source_product_id"),
                sourceSupplierId = item.optString("source_supplier_id").takeIf(String::isNotBlank),
                productTitle = item.optString("product_title"),
                quantity = quantity,
                sourceBasePriceSnapshot = item.decimal("source_base_price_snapshot"),
                resellerMarkupPercentSnapshot = item.decimal("reseller_markup_percent_snapshot"),
                customerPriceSnapshot = item.decimal("customer_price_snapshot"),
                deliveryChargeSnapshot = item.decimal("delivery_charge_snapshot"),
                productSubtotalSnapshot = item.decimal("product_subtotal_snapshot")
            )
        }
        require(items.isNotEmpty()) { "Reseller order response contains no item snapshots." }
        return ResellerOrder(
            id = json.optString("id"),
            resellerId = json.optString("reseller_id"),
            resellerName = json.optString("reseller_name"),
            resellerPhone = json.optString("reseller_phone"),
            submittedVia = json.optString("submitted_via"),
            customerName = json.optString("customer_name"),
            customerPhone = json.optString("customer_phone"),
            deliveryAddress = json.optString("delivery_address"),
            customerNote = json.optString("customer_note"),
            productSubtotal = json.decimal("product_subtotal"),
            deliveryChargeScopeSnapshot = json.optString("delivery_charge_scope_snapshot"),
            status = json.optString("status"),
            submittedAt = json.optString("submitted_at"),
            customerCollectedTotal = json.decimal("customer_collected_total"),
            customerReconciledTotal = json.opt("customer_reconciled_total")?.let {
                json.decimal("customer_reconciled_total")
            } ?: BigDecimal.ZERO,
            collections = collections,
            items = items
        )
    }

    /** Never turn a malformed financial snapshot into a plausible-looking zero. */
    private fun JSONObject.decimal(field: String): BigDecimal {
        val raw = opt(field)
        require(raw is Number) {
            "Reseller order response is missing or has an invalid $field."
        }
        val value = try {
            BigDecimal(raw.toString())
        } catch (failure: NumberFormatException) {
            throw IllegalArgumentException(
                "Reseller order response contains an invalid $field.",
                failure
            )
        }
        require(value >= BigDecimal.ZERO) {
            "Reseller order response contains a negative $field."
        }
        return value
    }

    private fun JSONObject.requiredInt(field: String): Int {
        val raw = opt(field)
        require(raw is Number) {
            "Reseller order response is missing or has an invalid $field."
        }
        return try {
            BigDecimal(raw.toString()).intValueExact()
        } catch (failure: ArithmeticException) {
            throw IllegalArgumentException(
                "Reseller order response contains an invalid $field.",
                failure
            )
        } catch (failure: NumberFormatException) {
            throw IllegalArgumentException(
                "Reseller order response contains an invalid $field.",
                failure
            )
        }
    }

    data class Page(
        val orders: List<ResellerOrder>,
        val totalCount: Int,
        val limit: Int,
        val offset: Int
    )
}
