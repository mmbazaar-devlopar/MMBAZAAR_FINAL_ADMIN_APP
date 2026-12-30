package com.mmbazaar.admin.feature.resellerbusiness.settlement.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.resellerbusiness.settlement.domain.*
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

class SupabaseResellerSettlementRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) {
    suspend fun load(): ResellerSettlementOverview {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                "POST",
                "/rest/v1/rpc/admin_get_reseller_settlement_overview",
                "{}"
            )
        )
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(
                response.statusCode,
                if (response.statusCode == 401 || response.statusCode == 403)
                    "রিসেলার সেটেলমেন্ট দেখার Finance permission নেই।"
                else "রিসেলার সেটেলমেন্ট তথ্য লোড হয়নি (HTTP ${response.statusCode})।"
            )
        }
        val root = JSONObject(response.body)
        return ResellerSettlementOverview(
            resellers = root.array("resellers").objects().map { row ->
                ResellerSettlementReseller(
                    resellerId = row.requiredString("reseller_id"),
                    businessName = row.optString("business_name"),
                    phone = row.optString("contact_phone"),
                    unconfirmedMarginSnapshotTotal = row.decimal("unconfirmed_margin_snapshot_total"),
                    confirmedPayableTotal = row.decimal("confirmed_payable_total"),
                    allocatedToConfirmedPayables = row.decimal("allocated_to_confirmed_payables"),
                    outstandingConfirmedPayable = row.decimal("outstanding_confirmed_payable"),
                    overallocatedConfirmedPayable = row.decimal("overallocated_confirmed_payable"),
                    payoutRecordedTotal = row.decimal("payout_recorded_total"),
                    payoutUnallocatedTotal = row.decimal("payout_unallocated_total"),
                    payableRecordCount = row.int("payable_record_count"),
                    payoutRecordCount = row.int("payout_record_count")
                )
            },
            payables = root.array("payables").objects().map { row ->
                ResellerSettlementPayable(
                    id = row.requiredString("id"),
                    orderId = row.requiredString("order_id"),
                    resellerId = row.requiredString("reseller_id"),
                    marginSnapshotAmount = row.decimal("margin_snapshot_amount"),
                    payableConfirmed = row.optBoolean("payable_confirmed"),
                    payableConfirmedAt = row.optString("payable_confirmed_at"),
                    note = row.optString("note"),
                    createdAt = row.optString("created_at"),
                    allocatedAmount = row.decimal("allocated_amount"),
                    remainingAmount = row.decimal("remaining_amount")
                )
            },
            payouts = root.array("payouts").objects().map { row ->
                ResellerSettlementPayout(
                    id = row.requiredString("id"),
                    resellerId = row.requiredString("reseller_id"),
                    amount = row.decimal("amount"),
                    method = row.optString("method"),
                    transactionReference = row.optString("transaction_ref"),
                    paidAt = row.optString("paid_at"),
                    note = row.optString("note"),
                    allocatedAmount = row.decimal("allocated_amount"),
                    unallocatedAmount = row.decimal("unallocated_amount")
                )
            },
            payableRecordCount = root.int("payable_record_count"),
            payoutRecordCount = root.int("payout_record_count"),
            payablesTruncated = root.optBoolean("payables_truncated"),
            payoutsTruncated = root.optBoolean("payouts_truncated"),
            generatedAt = root.optString("generated_at")
        )
    }

    private fun JSONObject.array(key: String): JSONArray {
        val value = opt(key)
        require(value is JSONArray) { "Settlement response is missing $key." }
        return value
    }

    private fun JSONArray.objects(): List<JSONObject> =
        (0 until length()).map { getJSONObject(it) }

    private fun JSONObject.requiredString(key: String): String =
        optString(key).also { require(it.isNotBlank()) { "Settlement response is missing $key." } }

    private fun JSONObject.decimal(key: String): BigDecimal {
        val raw = opt(key)
        require(raw is Number) { "Settlement response contains an invalid $key." }
        return BigDecimal(raw.toString()).also {
            require(it >= BigDecimal.ZERO) { "Settlement response contains a negative $key." }
        }
    }

    private fun JSONObject.int(key: String): Int {
        val raw = opt(key)
        require(raw is Number) { "Settlement response contains an invalid $key." }
        return BigDecimal(raw.toString()).intValueExact().also {
            require(it >= 0) { "Settlement response contains a negative $key." }
        }
    }
}
