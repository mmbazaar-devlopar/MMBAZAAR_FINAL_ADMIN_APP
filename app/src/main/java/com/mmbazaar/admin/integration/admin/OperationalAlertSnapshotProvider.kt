package com.mmbazaar.admin.integration.admin

data class OperationalAlertSnapshotV1(
    val sector: String,
    val productId: String,
    val title: String,
    val stock: Int,
    val supplierName: String = ""
)

/** Versioned read-only integration boundary for Admin operational alerts. */
interface OperationalAlertSnapshotProviderV1 {
    suspend fun fetchSnapshot(): List<OperationalAlertSnapshotV1>
}
