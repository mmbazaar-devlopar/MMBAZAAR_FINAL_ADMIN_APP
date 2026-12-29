package com.mmbazaar.admin.feature.ownbusiness.finance.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnCustomerCollection
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpense
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseCursor
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseRepository
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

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
                method = "GET",
                pathAndQuery = "/rest/v1/own_customer_collections?select=id,order_id,amount,method,transaction_ref,received_at,note&order=received_at.desc,id.desc",
                headers = mapOf("Range-Unit" to "items", "Range" to "$offset-${offset + limit - 1}")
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

    private fun requireSuccess(status: Int) {
        if (status !in 200..299) throw SupabaseHttpException(status)
    }
}
