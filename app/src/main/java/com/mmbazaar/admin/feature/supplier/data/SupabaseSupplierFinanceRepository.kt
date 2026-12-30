package com.mmbazaar.admin.feature.supplier.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.supplier.domain.SupplierDeliveryExpense
import com.mmbazaar.admin.feature.supplier.domain.SupplierEarnedProfit
import com.mmbazaar.admin.feature.supplier.domain.SupplierFinanceCandidate
import com.mmbazaar.admin.feature.supplier.domain.SupplierFinanceRepository
import com.mmbazaar.admin.feature.supplier.domain.SupplierFinanceSnapshot
import com.mmbazaar.admin.feature.supplier.domain.SupplierRemittance
import com.mmbazaar.admin.feature.supplier.domain.SupplierRemittanceAllocation
import com.mmbazaar.admin.feature.supplier.domain.SupplierRepository
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

/** Finance-RLS reads and guarded RPC writes for confirmed supplier accounting events. */
class SupabaseSupplierFinanceRepository(
    private val gateway: AuthenticatedSupabaseRestGateway,
    private val suppliersRepository: SupplierRepository
) : SupplierFinanceRepository {

    override suspend fun fetchSnapshot(): SupplierFinanceSnapshot {
        val suppliers = suppliersRepository.fetchSuppliers()
        val earnings = fetchTable(EARNED_PROFIT_PATH).map { row ->
            SupplierEarnedProfit(
                id = row.optString("id"),
                supplierId = row.optString("supplier_id"),
                orderId = row.optString("order_id"),
                itemIndex = row.optInt("order_item_index", -1),
                commissionBasis = row.optString("commission_basis"),
                commissionRate = decimalNullable(row, "commission_rate"),
                commissionAmount = decimalRequired(row, "commission_amount"),
                dueConfirmed = row.optBoolean("due_confirmed", false),
                confirmedAt = row.optString("due_confirmed_at"),
                createdAt = row.optString("created_at")
            )
        }
        val remittances = fetchTable(REMITTANCE_PATH).map { row ->
            SupplierRemittance(
                id = row.optString("id"), supplierId = row.optString("supplier_id"),
                amount = decimalRequired(row, "amount"), method = row.optString("method"),
                transactionRef = row.optString("transaction_ref"), note = row.optString("note"),
                receivedAt = row.optString("received_at")
            )
        }
        val allocations = fetchTable(ALLOCATION_PATH).map { row ->
            SupplierRemittanceAllocation(
                id = row.optString("id"), remittanceId = row.optString("remittance_id"),
                earnedProfitId = row.optString("earned_profit_id"),
                amount = decimalRequired(row, "amount"), allocatedAt = row.optString("allocated_at")
            )
        }
        val expenses = fetchTable(DELIVERY_EXPENSE_PATH).map { row ->
            SupplierDeliveryExpense(
                id = row.optString("id"), supplierId = row.optString("supplier_id"),
                orderId = row.optString("order_id"), amount = decimalRequired(row, "amount"),
                method = row.optString("payment_method"), transactionRef = row.optString("transaction_ref"),
                note = row.optString("note"), paidAt = row.optString("paid_at")
            )
        }
        val candidates = fetchCandidates(suppliers, earnings)
        return SupplierFinanceSnapshot(suppliers, candidates, earnings, remittances, allocations, expenses)
    }

    override suspend fun confirmEarnedProfit(candidate: SupplierFinanceCandidate, basis: String, rate: BigDecimal?, amount: BigDecimal) {
        require(basis.isNotBlank()) { "কমিশনের যাচাইকৃত ভিত্তি লিখুন।" }
        require(amount > BigDecimal.ZERO) { "কমিশনের পরিমাণ শূন্যের বেশি হতে হবে।" }
        if (rate != null) require(rate >= BigDecimal.ZERO) { "কমিশন রেট ঋণাত্মক হতে পারবে না।" }
        executeRpc(
            "admin_confirm_supplier_earned_profit",
            JSONObject()
                .put("p_supplier_id", candidate.supplierId)
                .put("p_order_id", candidate.orderId)
                .put("p_order_item_index", candidate.itemIndex)
                .put("p_commission_basis", basis.trim())
                .put("p_commission_rate", rate?.toPlainString() ?: JSONObject.NULL)
                .put("p_commission_amount", amount.toPlainString())
                .put("p_item_snapshot", JSONObject(candidate.itemSnapshotJson))
        )
    }

    override suspend fun recordRemittance(supplierId: String, amount: BigDecimal, method: String, transactionRef: String, note: String) {
        require(amount > BigDecimal.ZERO) { "রেমিট্যান্সের পরিমাণ শূন্যের বেশি হতে হবে।" }
        require(method in setOf("bkash", "nagad", "cash")) { "সমর্থিত পদ্ধতি: bKash, Nagad অথবা Cash।" }
        executeRpc(
            "admin_record_supplier_remittance",
            JSONObject()
                .put("p_supplier_id", supplierId)
                .put("p_amount", amount.toPlainString())
                .put("p_method", method)
                .put("p_transaction_ref", transactionRef.trim())
                .put("p_note", note.trim())
        )
    }

    override suspend fun allocateRemittance(remittanceId: String, earnedProfitId: String, amount: BigDecimal) {
        require(amount > BigDecimal.ZERO) { "বরাদ্দের পরিমাণ শূন্যের বেশি হতে হবে।" }
        executeRpc(
            "admin_allocate_supplier_remittance",
            JSONObject()
                .put("p_remittance_id", remittanceId)
                .put("p_earned_profit_id", earnedProfitId)
                .put("p_amount", amount.toPlainString())
        )
    }

    override suspend fun recordDeliveryExpense(
        supplierId: String,
        orderId: String,
        amount: BigDecimal,
        paymentMethod: String,
        transactionReference: String,
        note: String
    ) {
        require(supplierId.isNotBlank() && orderId.isNotBlank())
        require(amount > BigDecimal.ZERO && amount.scale() <= 2)
        require(paymentMethod.length <= 80 && transactionReference.length <= 200 && note.length <= 2000)
        val cleanMethod = paymentMethod.trim()
        val cleanReference = transactionReference.trim()
        val cleanNote = note.trim()
        val requestMaterial = listOf(
            supplierId, orderId, amount.toPlainString(), cleanMethod, cleanReference, cleanNote
        ).joinToString("|")
        val requestId = java.util.UUID.nameUUIDFromBytes(
            requestMaterial.toByteArray(Charsets.UTF_8)
        ).toString()
        executeRpc(
            "admin_record_supplier_delivery_expense_v2",
            JSONObject()
                .put("p_request_id", requestId)
                .put("p_supplier_id", supplierId)
                .put("p_order_id", orderId)
                .put("p_amount", amount.toPlainString())
                .put("p_payment_method", cleanMethod)
                .put("p_transaction_ref", cleanReference)
                .put("p_note", cleanNote)
        )
    }

    private suspend fun fetchCandidates(
        suppliers: List<com.mmbazaar.admin.feature.supplier.domain.SupplierProfile>,
        earnings: List<SupplierEarnedProfit>
    ): List<SupplierFinanceCandidate> {
        val configured = suppliers.filter { it.businessRulesStatus.trim().lowercase() == "configured" }.associateBy { it.id }
        if (configured.isEmpty()) return emptyList()
        val alreadyRecorded = earnings.map { "${it.supplierId}|${it.orderId}|${it.itemIndex}" }.toSet()
        val result = mutableListOf<SupplierFinanceCandidate>()
        fetchOrders().forEach { order ->
            if (order.optString("status").trim().lowercase() !in setOf("delivered", "completed")) return@forEach
            val orderId = order.optString("id").trim()
            if (orderId.isBlank()) return@forEach
            val items = order.optJSONArray("items") ?: JSONArray()
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                // The guarded RPC requires the order-time supplierId snapshot; no current-product fallback.
                val supplierId = item.optString("supplierId")
                val supplier = configured[supplierId] ?: continue
                val quantity = item.optInt("qty", 0)
                if (quantity <= 0) continue
                if ("$supplierId|$orderId|$index" in alreadyRecorded) continue
                result += SupplierFinanceCandidate(
                    supplierId, supplier.name, orderId, index,
                    item.optString("title").ifBlank { "নামহীন পণ্য" },
                    quantity,
                    order.optString("created_at"), item.toString()
                )
            }
        }
        return result.sortedByDescending { it.orderCreatedAt }
    }

    private suspend fun fetchOrders(): List<JSONObject> {
        val rows = mutableListOf<JSONObject>()
        var offset = 0
        while (true) {
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "GET", pathAndQuery = ORDERS_RPC,
                    headers = mapOf("Range-Unit" to "items", "Range" to "$offset-${offset + PAGE_SIZE - 1}")
                )
            )
            requireSuccess(response.statusCode, "Delivered orders")
            val page = JSONArray(response.body)
            for (index in 0 until page.length()) rows += page.getJSONObject(index)
            if (page.length() < PAGE_SIZE) break
            offset += PAGE_SIZE
        }
        return rows
    }

    private suspend fun fetchTable(path: String): List<JSONObject> {
        val rows = mutableListOf<JSONObject>()
        var offset = 0
        while (true) {
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "GET", pathAndQuery = path,
                    headers = mapOf("Range-Unit" to "items", "Range" to "$offset-${offset + PAGE_SIZE - 1}")
                )
            )
            requireSuccess(response.statusCode, path.substringBefore('?'))
            val page = JSONArray(response.body)
            for (index in 0 until page.length()) rows += page.getJSONObject(index)
            if (page.length() < PAGE_SIZE) break
            offset += PAGE_SIZE
        }
        return rows
    }

    private suspend fun executeRpc(name: String, body: JSONObject) {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(method = "POST", pathAndQuery = "/rest/v1/rpc/$name", body = body.toString())
        )
        requireSuccess(response.statusCode, name)
    }

    private fun requireSuccess(status: Int, operation: String) {
        if (status !in 200..299) {
            val message = when (status) {
                401, 403 -> "Finance permission নেই।"
                409 -> "এই financial record আগে থেকেই আছে বা conflict হয়েছে।"
                else -> "$operation সম্পন্ন হয়নি (HTTP $status)।"
            }
            throw SupabaseHttpException(status, message)
        }
    }

    private fun decimalRequired(row: JSONObject, key: String): BigDecimal {
        val raw = row.opt(key)
        require(raw != null && raw != JSONObject.NULL) { "Financial response is missing $key." }
        return raw.toString().toBigDecimalOrNull()
            ?: throw IllegalArgumentException("Financial response contains an invalid $key.")
    }

    private fun decimalNullable(row: JSONObject, key: String): BigDecimal? {
        val raw = row.opt(key)
        if (raw == null || raw == JSONObject.NULL) return null
        return raw.toString().toBigDecimalOrNull()
            ?: throw IllegalArgumentException("Financial response contains an invalid $key.")
    }

    private companion object {
        const val PAGE_SIZE = 500
        const val ORDERS_RPC = "/rest/v1/rpc/admin_get_orders?select=*"
        const val EARNED_PROFIT_PATH = "/rest/v1/supplier_earned_profit?select=id,supplier_id,order_id,order_item_index,commission_basis,commission_rate,commission_amount,due_confirmed,due_confirmed_at,created_at&order=created_at.desc"
        const val REMITTANCE_PATH = "/rest/v1/supplier_remittances?select=id,supplier_id,amount,method,transaction_ref,note,received_at&order=received_at.desc"
        const val ALLOCATION_PATH = "/rest/v1/supplier_remittance_allocations?select=id,remittance_id,earned_profit_id,amount,allocated_at&order=allocated_at.desc"
        const val DELIVERY_EXPENSE_PATH = "/rest/v1/supplier_delivery_expenses?select=id,supplier_id,order_id,amount,payment_method,transaction_ref,note,paid_at&order=paid_at.desc"
    }
}
