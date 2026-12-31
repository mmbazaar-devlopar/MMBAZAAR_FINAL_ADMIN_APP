package com.mmbazaar.admin.feature.ownbusiness.finance.data

import android.content.SharedPreferences
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementImportRetryStore
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.PendingOwnStatementImportRequest

/** Persists only the idempotency key and a non-reversible payload fingerprint, never statement rows or PII. */
class SharedPreferencesOwnStatementImportRetryStore(
    private val preferences: SharedPreferences
) : OwnStatementImportRetryStore {
    override fun loadPending(): PendingOwnStatementImportRequest? {
        val requestId = preferences.getString(KEY_REQUEST_ID, null) ?: return null
        val fingerprint = preferences.getString(KEY_PAYLOAD_FINGERPRINT, null) ?: return null
        return PendingOwnStatementImportRequest(requestId, fingerprint)
    }

    override fun savePending(request: PendingOwnStatementImportRequest) {
        preferences.edit()
            .putString(KEY_REQUEST_ID, request.requestId)
            .putString(KEY_PAYLOAD_FINGERPRINT, request.payloadFingerprint)
            .apply()
    }

    override fun clearPending() {
        preferences.edit()
            .remove(KEY_REQUEST_ID)
            .remove(KEY_PAYLOAD_FINGERPRINT)
            .apply()
    }

    private companion object {
        const val KEY_REQUEST_ID = "pending_request_id"
        const val KEY_PAYLOAD_FINGERPRINT = "pending_payload_fingerprint"
    }
}
