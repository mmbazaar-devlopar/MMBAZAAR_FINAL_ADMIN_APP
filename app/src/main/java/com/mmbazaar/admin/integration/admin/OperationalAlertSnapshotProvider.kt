package com.mmbazaar.admin.integration.admin

import com.mmbazaar.admin.feature.activity.domain.OutOfStockAlert

/** Versioned read-only integration boundary for Admin operational alerts. */
interface OperationalAlertSnapshotProviderV1 {
    suspend fun fetchSnapshot(): List<OutOfStockAlert>
}
