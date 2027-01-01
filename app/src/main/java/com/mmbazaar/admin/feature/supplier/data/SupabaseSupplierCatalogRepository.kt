package com.mmbazaar.admin.feature.supplier.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.supplier.domain.SupplierCatalogProduct
import com.mmbazaar.admin.feature.supplier.domain.SupplierCatalogImportRow
import com.mmbazaar.admin.feature.supplier.domain.SupplierCatalogImportBatch
import com.mmbazaar.admin.feature.supplier.domain.SupplierCatalogImportRowResult
import com.mmbazaar.admin.feature.supplier.domain.SupplierCatalogImportBatchDetail
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

/** Supplier catalogue adapter backed by authenticated, guarded Admin RPCs. */
class SupabaseSupplierCatalogRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) {
    suspend fun fetchProducts(): List<SupplierCatalogProduct> {
        val all = mutableListOf<SupplierCatalogProduct>()
        var offset = 0
        while (true) {
            val page = fetchProductsPage(offset, PAGE_SIZE)
            all += page
            if (page.size < PAGE_SIZE) break
            offset += page.size
        }
        return all
    }

    /** Bounded supplier catalogue page for the mobile workspace. */
    suspend fun fetchProductsPage(offset: Int, limit: Int = PAGE_SIZE): List<SupplierCatalogProduct> {
        require(offset >= 0) { "Catalogue page offset cannot be negative." }
        require(limit in 1..100) { "Catalogue page size must be between 1 and 100." }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_supplier_products",
                body = JSONObject().put("p_offset", offset).put("p_limit", limit).toString(),
                headers = mapOf("Content-Type" to "application/json")
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "সাপ্লায়ার পণ্যের তালিকা লোড করা যায়নি (HTTP ${response.statusCode})")
        }
        val rows = JSONArray(response.body)
        return buildList(rows.length()) {
            for (index in 0 until rows.length()) add(rows.getJSONObject(index).toDomain())
        }
    }

    suspend fun createImportBatch(
        supplierId: String,
        sourceFileName: String,
        rows: List<SupplierCatalogImportRow>
    ): String {
        require(supplierId.isNotBlank() && rows.isNotEmpty() && rows.size <= 500)
        require(sourceFileName.length <= 240)
        val payload = JSONArray().apply {
            rows.forEach { row ->
                put(JSONObject()
                    .put("supplier_product_id", row.supplierProductId)
                    .put("title", row.title)
                    .put("brand", row.brand)
                    .put("category", row.category)
                    .put("purchase_price", row.purchasePrice)
                    .put("selling_price", row.sellingPrice ?: JSONObject.NULL)
                    .put("stock", row.stock)
                    .put("image_url", row.imageUrl)
                    .put("description", row.description)
                    .put("sizes", JSONArray(row.sizes))
                    .put("colors", JSONArray(row.colors))
                    .put("source_row_number", row.rowNumber))
            }
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_create_supplier_catalog_import_batch",
                body = JSONObject()
                    .put("p_request_id", java.util.UUID.randomUUID().toString())
                    .put("p_supplier_id", supplierId)
                    .put("p_source_file_name", sourceFileName.take(240))
                    .put("p_rows", payload)
                    .toString()
            )
        )
        requireSuccess(response.statusCode, "Supplier catalogue import staging")
        return response.body.trim().trim('"').also { require(it.isNotBlank() && it != "null") }
    }

    suspend fun fetchImportBatches(supplierId: String): List<SupplierCatalogImportBatch> {
        require(supplierId.isNotBlank())
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_supplier_catalog_import_batches",
                body = JSONObject().put("p_supplier_id", supplierId).toString()
            )
        )
        requireSuccess(response.statusCode, "Supplier catalogue import batches")
        val rows = JSONArray(response.body)
        return buildList {
            for (index in 0 until rows.length()) rows.optJSONObject(index)?.let { add(it.toImportBatch()) }
        }
    }

    suspend fun fetchImportBatch(batchId: String): SupplierCatalogImportBatchDetail {
        require(runCatching { java.util.UUID.fromString(batchId) }.isSuccess)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_supplier_catalog_import_batch",
                body = JSONObject().put("p_batch_id", batchId).toString()
            )
        )
        requireSuccess(response.statusCode, "Supplier catalogue import detail")
        val root = JSONObject(response.body)
        val batch = requireNotNull(root.optJSONObject("batch")) { "Import batch response is incomplete." }
        val rows = root.optJSONArray("rows") ?: JSONArray()
        return SupplierCatalogImportBatchDetail(
            batch = batch.toImportBatch(),
            rows = buildList {
                for (index in 0 until rows.length()) rows.optJSONObject(index)?.let { row ->
                    val errors = row.optJSONArray("validation_errors") ?: JSONArray()
                    add(SupplierCatalogImportRowResult(
                        id = row.optString("id"),
                        rowNumber = row.optInt("row_number"),
                        supplierProductId = row.optString("supplier_product_id"),
                        title = row.optString("title"),
                        status = row.optString("status"),
                        existingProductId = row.optString("existing_product_id").takeIf(String::isNotBlank),
                        importedProductId = row.optString("imported_product_id").takeIf(String::isNotBlank),
                        validationErrors = buildList {
                            for (errorIndex in 0 until errors.length()) {
                                errors.optString(errorIndex).takeIf(String::isNotBlank)?.let(::add)
                            }
                        }
                    ))
                }
            }
        )
    }

    suspend fun reviewImportBatch(batchId: String, decision: String, reason: String): JSONObject {
        require(runCatching { java.util.UUID.fromString(batchId) }.isSuccess)
        require(decision in setOf("approved", "rejected") && reason.trim().length >= 8)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_review_supplier_catalog_import_batch",
                body = JSONObject().put("p_batch_id", batchId)
                    .put("p_decision", decision).put("p_reason", reason.trim()).toString()
            )
        )
        requireSuccess(response.statusCode, "Supplier catalogue import review")
        return JSONObject(response.body)
    }

    private fun requireSuccess(statusCode: Int, operation: String) {
        if (statusCode !in 200..299) {
            throw SupabaseHttpException(statusCode, "$operation failed (HTTP $statusCode)")
        }
    }

    private fun JSONObject.toImportBatch() = SupplierCatalogImportBatch(
        id = optString("id"),
        supplierId = optString("supplier_id"),
        sourceFileName = optString("source_file_name"),
        status = optString("status"),
        rowCount = optInt("row_count").coerceAtLeast(0),
        readyCount = optInt("ready_count").coerceAtLeast(0),
        invalidCount = optInt("invalid_count").coerceAtLeast(0),
        importedCount = optInt("imported_count").coerceAtLeast(0),
        duplicateCount = optInt("duplicate_count").coerceAtLeast(0),
        createdBy = optString("created_by"),
        reviewedBy = optString("reviewed_by"),
        reviewReason = optString("review_reason"),
        reviewedAt = optString("reviewed_at").takeIf(String::isNotBlank),
        createdAt = optString("created_at")
    )

    suspend fun setProductActive(productId: String, active: Boolean) {
        require(productId.isNotBlank()) { "Supplier product ID is required." }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_set_supplier_product_active",
                body = JSONObject()
                    .put("p_product_id", productId)
                    .put("p_is_active", active)
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "সাপ্লায়ার পণ্যের catalogue status সংরক্ষণ করা যায়নি (HTTP ${response.statusCode})")
        }
    }

    suspend fun updateDeliveryCharge(productId: String, amount: BigDecimal) {
        require(productId.isNotBlank()) { "Supplier product ID is required." }
        require(amount >= BigDecimal.ZERO && amount.scale() <= 2) {
            "Delivery charge must be non-negative with at most two decimal places."
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_set_supplier_product_delivery_charge",
                body = JSONObject()
                    .put("p_product_id", productId)
                    .put("p_delivery_charge", amount.toPlainString())
                    .toString()
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "সাপ্লায়ার পণ্যের delivery charge সংরক্ষণ করা যায়নি (HTTP ${response.statusCode})")
        }
    }

    suspend fun configureResellhat(apiKey: String): String = invokeResellhat(
        JSONObject().put("action", "configure").put("api_key", apiKey.trim()).toString()
    )

    suspend fun syncResellhat(): String = invokeResellhat(JSONObject().put("action", "sync").toString())

    private suspend fun invokeResellhat(body: String): String {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/functions/v1/resellhat-sync",
                body = body,
                headers = mapOf("Content-Type" to "application/json")
            )
        )
        if (response.statusCode !in 200..299) {
            val message = runCatching { JSONObject(response.body).optString("error") }.getOrNull()
            throw SupabaseHttpException(
                response.statusCode,
                message?.takeIf(String::isNotBlank) ?: "ResellHat API operation failed (HTTP ${response.statusCode})"
            )
        }
        val json = JSONObject(response.body)
        return json.optString("message").ifBlank { "ResellHat অপারেশন সম্পন্ন হয়েছে" }
    }

    private fun JSONObject.toDomain() = SupplierCatalogProduct(
        id = optString("id"),
        supplierId = optString("supplier_id"),
        supplierProductId = optString("supplier_product_id"),
        title = optString("title"),
        brand = optString("brand"),
        category = optString("supplier_category_raw"),
        purchasePrice = optDouble("purchase_price", 0.0),
        sellingPrice = optDouble("price", 0.0),
        deliveryCharge = optDouble("supplier_delivery_charge", 0.0),
        stock = optInt("stock", 0).coerceAtLeast(0),
        imageUrl = optString("image_url"),
        active = optBoolean("is_active", false),
        sizes = stringArray(optJSONArray("sizes")),
        colors = stringArray(optJSONArray("colors"))
    )

    private fun stringArray(array: JSONArray?): List<String> =
        if (array == null) emptyList() else buildList {
            for (i in 0 until array.length()) array.optString(i).takeIf(String::isNotBlank)?.let(::add)
        }
    private companion object {
        const val PAGE_SIZE = 50
    }

}
