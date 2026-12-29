package com.mmbazaar.admin.feature.ownbusiness.finance.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCustomerCollection
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpense
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseCursor
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseRepository
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCollectionOutcomeUnknownException
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnDeliveryExpense
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnDeliveryExpenseOutcomeUnknownException
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.io.IOException

/**
 * Own Finance adapter. Expenses use the dedicated own_business schema through
 * Admin-only RPCs; customer collections use their dedicated Own Business ledger.
 */
class SupabaseOwnExpenseRepository(
    private val gateway: AuthenticatedSupabaseRestGateway,
    private val actor: () -> String?
) : OwnExpenseRepository {

    override suspend fun fetchExpensesPage(after: OwnExpenseCursor?, limit: Int): List<OwnExpense> {
        require(limit in 1..100) { "Invalid expense page size" }
        val request = JSONObject().put("p_limit", limit)
        if (after != null) {
            require(after.id.isNotBlank() && after.createdAt.isNotBlank()) { "Invalid expense cursor" }
            request.put("p_after_created_at", after.createdAt)
            request.put("p_after_id", after.id)
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_expenses",
                body = request.toString()
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            OwnExpense(
                id = row.get("id").toString(),
                title = row.optString("title").trim(),
                amount = BigDecimal(row.get("amount").toString()),
                by = row.optString("by"),
                createdAt = row.getString("created_at")
            )
        }
    }

    override suspend fun fetchCustomerCollections(offset: Int, limit: Int): List<OwnCustomerCollection> {
        require(offset >= 0 && limit in 1..100) { "Invalid collection page request" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_customer_collections",
                body = JSONObject().put("p_offset", offset).put("p_limit", limit).toString()
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            OwnCustomerCollection(
                row.getString("id"), row.getString("order_id"),
                BigDecimal(row.get("amount").toString()), row.optString("method"),
                row.optString("transaction_ref"), row.getString("received_at"), row.optString("note")
            )
        }
    }

    override suspend fun addExpense(title: String, amount: BigDecimal) {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty() && cleanTitle.length <= 240) {
            "খরচের বিবরণ লিখুন (সর্বোচ্চ ২৪০ অক্ষর)।"
        }
        require(amount > BigDecimal.ZERO && amount.scale() <= 2) {
            "খরচের পরিমাণ শূন্যের বেশি হতে হবে (সর্বোচ্চ ২ দশমিক)।"
        }
        requireNotNull(actor()?.takeIf { it.isNotBlank() }) {
            "অ্যাকাউন্ট পরিচয় পাওয়া যায়নি। আবার লগইন করুন।"
        }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_add_own_expense",
                body = JSONObject().put("p_title", cleanTitle)
                    .put("p_amount", amount.toPlainString()).toString()
            )
        )
        requireSuccess(response.statusCode)
    }

    override suspend fun recordCustomerCollection(
        requestId: String,
        orderId: String,
        amount: BigDecimal,
        method: String,
        transactionRef: String,
        note: String
    ) {
        require(runCatching { java.util.UUID.fromString(requestId) }.isSuccess) { "Invalid collection request ID" }
        val cleanOrderId = orderId.trim()
        val cleanMethod = method.trim()
        val cleanReference = transactionRef.trim()
        val cleanNote = note.trim()
        require(cleanOrderId.isNotBlank() && cleanOrderId.length <= 200) { "অর্ডার আইডি লিখুন।" }
        require(amount > BigDecimal.ZERO && amount.scale() <= 2) {
            "সংগ্রহের পরিমাণ শূন্যের বেশি হতে হবে (সর্বোচ্চ ২ দশমিক)।"
        }
        require(cleanMethod.isNotBlank() && cleanMethod.length <= 50) { "পেমেন্টের মাধ্যম লিখুন।" }
        require(cleanReference.length <= 200 && cleanNote.length <= 2000) {
            "রেফারেন্স বা নোট নির্ধারিত সীমার বেশি।"
        }
        try {
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "POST",
                    pathAndQuery = "/rest/v1/rpc/admin_record_own_customer_collection",
                    body = JSONObject()
                        .put("p_request_id", requestId)
                        .put("p_order_id", cleanOrderId)
                        .put("p_amount", amount.toPlainString())
                        .put("p_method", cleanMethod)
                        .put("p_transaction_ref", cleanReference)
                        .put("p_note", cleanNote)
                        .toString()
                )
            )
            if (response.statusCode !in 200..299) {
                if (response.statusCode >= 500) {
                    throw OwnCollectionOutcomeUnknownException(SupabaseHttpException(response.statusCode))
                }
                throw SupabaseHttpException(response.statusCode)
            }
            require(response.body.trim().trim('"').isNotBlank()) {
                "Collection was recorded without a receipt identifier."
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (unknown: OwnCollectionOutcomeUnknownException) {
            throw unknown
        } catch (failure: SupabaseHttpException) {
            throw failure
        } catch (failure: IOException) {
            throw OwnCollectionOutcomeUnknownException(failure)
        }
    }

    override suspend fun fetchDeliveryExpenses(offset: Int, limit: Int): List<OwnDeliveryExpense> {
        require(offset >= 0 && limit in 1..100) { "Invalid delivery expense page request" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_own_delivery_expenses",
                body = JSONObject().put("p_offset", offset).put("p_limit", limit).toString()
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            OwnDeliveryExpense(
                row.getString("id"), row.getString("order_id"),
                BigDecimal(row.get("amount").toString()), row.optString("provider"),
                row.optString("tracking_ref"), row.optString("note"), row.getString("incurred_at")
            )
        }
    }

    override suspend fun recordDeliveryExpense(
        orderId: String, amount: BigDecimal, provider: String, trackingRef: String, note: String
    ) {
        val cleanOrderId = orderId.trim()
        val cleanProvider = provider.trim()
        val cleanTracking = trackingRef.trim()
        val cleanNote = note.trim()
        require(cleanOrderId.isNotBlank() && cleanOrderId.length <= 200) { "Own order ID লিখুন।" }
        require(amount > BigDecimal.ZERO && amount.scale() <= 2) { "ডেলিভারি খরচ শূন্যের বেশি হতে হবে (সর্বোচ্চ ২ দশমিক)।" }
        require(cleanProvider.length <= 120 && cleanTracking.length <= 200 && cleanNote.length <= 2000) { "ডেলিভারি খরচের তথ্য নির্ধারিত সীমার বেশি।" }
        try {
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "POST",
                    pathAndQuery = "/rest/v1/rpc/admin_record_own_delivery_expense",
                    body = JSONObject().put("p_order_id", cleanOrderId)
                        .put("p_amount", amount.toPlainString())
                        .put("p_provider", cleanProvider)
                        .put("p_tracking_ref", cleanTracking)
                        .put("p_note", cleanNote).toString()
                )
            )
            if (response.statusCode !in 200..299) {
                if (response.statusCode >= 500) throw OwnDeliveryExpenseOutcomeUnknownException(SupabaseHttpException(response.statusCode))
                throw SupabaseHttpException(response.statusCode)
            }
            if (response.body.trim().trim('"').isBlank()) throw OwnDeliveryExpenseOutcomeUnknownException()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (unknown: OwnDeliveryExpenseOutcomeUnknownException) {
            throw unknown
        } catch (failure: SupabaseHttpException) {
            throw failure
        } catch (failure: IOException) {
            throw OwnDeliveryExpenseOutcomeUnknownException(failure)
        }
    }

    private fun requireSuccess(status: Int) {
        if (status !in 200..299) throw SupabaseHttpException(status)
    }
}
