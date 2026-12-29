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
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** Finance-owned adapter. RLS is the authoritative Admin/Manager boundary. */
class SupabaseOwnExpenseRepository(private val gateway: AuthenticatedSupabaseRestGateway, private val actor: () -> String?) : OwnExpenseRepository {
    override suspend fun fetchExpensesPage(after: OwnExpenseCursor?, limit: Int): List<OwnExpense> {
        require(limit in 1..100) { "Invalid expense page size" }
        val cursorFilter = after?.let { cursor ->
            require(cursor.id.isNotBlank() && cursor.createdAt.isNotBlank()) { "Invalid expense cursor" }
            val expression = "(created_at.lt.${cursor.createdAt},and(created_at.eq.${cursor.createdAt},id.lt.${cursor.id}))"
            "&or=" + URLEncoder.encode(expression, StandardCharsets.UTF_8.name())
        }.orEmpty()
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "GET",
            pathAndQuery = "/rest/v1/expenses?select=id,title,amount,by,created_at&order=created_at.desc,id.desc$cursorFilter",
            headers = mapOf("Range-Unit" to "items", "Range" to "0-${limit - 1}")
        ))
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return (0 until rows.length()).map { i ->
            val row = rows.getJSONObject(i)
            OwnExpense(row.get("id").toString(), row.optString("title").trim(), BigDecimal(row.get("amount").toString()), row.optString("by"), row.getString("created_at"))
        }
    }

    override suspend fun fetchCustomerCollections(offset: Int, limit: Int): List<OwnCustomerCollection> {
        require(offset >= 0 && limit in 1..100) { "Invalid collection page request" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "GET",
            pathAndQuery = "/rest/v1/own_customer_collections?select=id,order_id,amount,method,transaction_ref,received_at,note&order=received_at.desc,id.desc",
            headers = mapOf("Range-Unit" to "items", "Range" to "$offset-${offset + limit - 1}")
        ))
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return (0 until rows.length()).map { i ->
            val row = rows.getJSONObject(i)
            OwnCustomerCollection(row.getString("id"), row.getString("order_id"), BigDecimal(row.get("amount").toString()), row.optString("method"), row.optString("transaction_ref"), row.getString("received_at"), row.optString("note"))
        }
    }

    override suspend fun addExpense(title: String, amount: BigDecimal) {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty() && cleanTitle.length <= 240) { "খরচের বিবরণ লিখুন (সর্বোচ্চ ২৪০ অক্ষর)।" }
        require(amount > BigDecimal.ZERO && amount.scale() <= 2) { "খরচের পরিমাণ শূন্যের বেশি হতে হবে (সর্বোচ্চ ২ দশমিক)।" }
        val actorId = requireNotNull(actor()?.takeIf { it.isNotBlank() }) { "অ্যাকাউন্ট পরিচয় পাওয়া যায়নি। আবার লগইন করুন।" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = "/rest/v1/expenses",
            body = JSONObject().put("title", cleanTitle).put("amount", amount.toPlainString()).put("by", actorId).put("created_by", actorId).toString(),
            headers = mapOf("Prefer" to "return=minimal")
        ))
        requireSuccess(response.statusCode)
    }

    private fun requireSuccess(status: Int) {
        if (status !in 200..299) throw SupabaseHttpException(status)
    }
}
