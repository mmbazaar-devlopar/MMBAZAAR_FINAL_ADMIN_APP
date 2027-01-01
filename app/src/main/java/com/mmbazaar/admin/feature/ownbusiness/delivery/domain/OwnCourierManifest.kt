package com.mmbazaar.admin.feature.ownbusiness.delivery.domain

data class OwnCourierManifestCandidate(
    val shipmentId: String,
    val orderId: String,
    val shipmentVersion: Long,
    val courierId: String,
    val courierCode: String,
    val courierName: String,
    val trackingReference: String,
    val deliveryDistrict: String,
    val deliveryArea: String,
    val deliveryPostalCode: String,
    val quotedDeliveryTotal: String,
    val currencyCode: String,
    val customerConsentChannel: String,
    val customerConsentedAt: String
)

data class OwnCourierManifestItem(
    val shipmentId: String,
    val orderId: String,
    val trackingReference: String,
    val shipmentVersion: Long,
    val destinationSnapshot: String,
    val customerDisclosureSnapshot: String,
    val packagesSnapshot: String = "[]"
)

data class OwnCourierManifestPackageReattempt(
    val reattemptId: String,
    val packageId: String,
    val shipmentId: String,
    val orderId: String,
    val packageNumber: Int,
    val reattemptNumber: Int,
    val trackingReference: String,
    val status: String,
    val packageContentsSnapshot: String,
    val destinationSnapshot: String
)

data class OwnCourierManifest(
    val id: String,
    val code: String,
    val courierId: String,
    val courierName: String,
    val courierCode: String,
    val routeCode: String,
    val pickupScheduledAt: String,
    val status: String,
    val notes: String,
    val version: Long,
    val pickupConfirmedAt: String,
    val pickupConfirmationReference: String,
    val items: List<OwnCourierManifestItem>,
    val packageReattempts: List<OwnCourierManifestPackageReattempt> = emptyList(),
    val historyTruncated: Boolean = false,
    val packageReattemptTotalCount: Int = packageReattempts.size
)

interface OwnCourierManifestRepository {
    suspend fun loadCandidates(): List<OwnCourierManifestCandidate>
    suspend fun loadManifests(): List<OwnCourierManifest>
    suspend fun createManifest(
        courierId: String, routeCode: String, pickupScheduledAt: String,
        notes: String, shipmentIds: List<String>, reason: String
    )
    suspend fun confirmPickup(manifestId: String, expectedVersion: Long, reference: String, reason: String)
}
