package com.mmbazaar.admin.feature.resellerbusiness.orders.presentation

import android.content.Context
import android.util.Base64
import org.json.JSONObject

/**
 * Durable client idempotency journal for reseller collection and review RPCs.
 * The request key is committed before the network side effect and retained until
 * both the write and its follow-up refresh complete.
 */
interface ResellerOrderRequestJournal {
    fun readCollection(orderId: String): CollectionRequestRecord?
    fun writeCollection(record: CollectionRequestRecord)
    fun clearCollection(orderId: String)
    fun readReview(collectionEventId: String): ReviewRequestRecord?
    fun writeReview(record: ReviewRequestRecord)
    fun clearReview(collectionEventId: String)
}

data class CollectionRequestRecord(
    val orderId: String,
    val amount: String,
    val paymentMethod: String,
    val reference: String,
    val note: String,
    val requestId: String,
    val writeSucceededAwaitingRefresh: Boolean
)

data class ReviewRequestRecord(
    val collectionEventId: String,
    val decision: String,
    val evidenceNote: String,
    val requestId: String,
    val writeSucceededAwaitingRefresh: Boolean
)

class ResellerOrderRequestJournalStore(context: Context) : ResellerOrderRequestJournal {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    override fun readCollection(orderId: String): CollectionRequestRecord? =
        preferences.getString(collectionKey(orderId), null)?.let { raw ->
            runCatching {
                JSONObject(raw).let { json ->
                    CollectionRequestRecord(
                        orderId = json.getString("order_id"),
                        amount = json.getString("amount"),
                        paymentMethod = json.getString("payment_method"),
                        reference = json.getString("reference"),
                        note = json.getString("note"),
                        requestId = json.getString("request_id"),
                        writeSucceededAwaitingRefresh = json.getBoolean("write_succeeded")
                    )
                }
            }.getOrNull()?.takeIf { it.orderId == orderId && it.requestId.isNotBlank() }
        }

    override fun writeCollection(record: CollectionRequestRecord) {
        require(record.orderId.isNotBlank() && record.requestId.isNotBlank())
        val value = JSONObject()
            .put("order_id", record.orderId)
            .put("amount", record.amount)
            .put("payment_method", record.paymentMethod)
            .put("reference", record.reference)
            .put("note", record.note)
            .put("request_id", record.requestId)
            .put("write_succeeded", record.writeSucceededAwaitingRefresh)
        persist(collectionKey(record.orderId), value.toString())
    }

    override fun clearCollection(orderId: String) = remove(collectionKey(orderId))

    override fun readReview(collectionEventId: String): ReviewRequestRecord? =
        preferences.getString(reviewKey(collectionEventId), null)?.let { raw ->
            runCatching {
                JSONObject(raw).let { json ->
                    ReviewRequestRecord(
                        collectionEventId = json.getString("collection_event_id"),
                        decision = json.getString("decision"),
                        evidenceNote = json.getString("evidence_note"),
                        requestId = json.getString("request_id"),
                        writeSucceededAwaitingRefresh = json.getBoolean("write_succeeded")
                    )
                }
            }.getOrNull()?.takeIf {
                it.collectionEventId == collectionEventId && it.requestId.isNotBlank()
            }
        }

    override fun writeReview(record: ReviewRequestRecord) {
        require(record.collectionEventId.isNotBlank() && record.requestId.isNotBlank())
        require(record.decision == "reconciled" || record.decision == "rejected")
        val value = JSONObject()
            .put("collection_event_id", record.collectionEventId)
            .put("decision", record.decision)
            .put("evidence_note", record.evidenceNote)
            .put("request_id", record.requestId)
            .put("write_succeeded", record.writeSucceededAwaitingRefresh)
        persist(reviewKey(record.collectionEventId), value.toString())
    }

    override fun clearReview(collectionEventId: String) = remove(reviewKey(collectionEventId))

    private fun persist(key: String, value: String) {
        check(preferences.edit().putString(key, value).commit()) {
            "রিসেলার অপারেশনের retry reference সংরক্ষণ করা যায়নি।"
        }
    }

    private fun remove(key: String) {
        check(preferences.edit().remove(key).commit()) {
            "রিসেলার অপারেশনের retry reference পরিষ্কার করা যায়নি।"
        }
    }

    private fun collectionKey(orderId: String) = "collection_\u0024{encode(orderId)}"
    private fun reviewKey(collectionEventId: String) = "review_\u0024{encode(collectionEventId)}"

    private fun encode(value: String): String =
        Base64.encodeToString(value.toByteArray(Charsets.UTF_8), Base64.NO_WRAP or Base64.URL_SAFE)

    private companion object {
        const val PREFERENCES_NAME = "mmbazaar_reseller_order_retry_journal_v1"
    }
}
