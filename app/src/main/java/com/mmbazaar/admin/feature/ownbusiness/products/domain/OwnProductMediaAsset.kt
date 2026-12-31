package com.mmbazaar.admin.feature.ownbusiness.products.domain

data class OwnProductMediaAssetUploadResult(
    val assetId: String,
    val productId: String,
    val mediaId: String,
    val storageObjectPath: String,
    val fileName: String,
    val mimeType: String,
    val byteSize: Long,
    val sha256: String,
    val scanStatus: String
)

data class OwnProductMediaAsset(
    val id: String,
    val productId: String,
    val mediaId: String,
    val storageObjectPath: String,
    val fileName: String,
    val mimeType: String,
    val byteSize: Long,
    val sha256: String,
    val scanStatus: String,
    val uploadedAt: String
)

data class OwnProductMediaScanEvent(
    val assetId: String,
    val productId: String,
    val scannerJobId: String,
    val scannerProvider: String,
    val scannerVersion: String?,
    val sha256: String,
    val verdict: String,
    val detailCode: String?,
    val occurredAt: String
)

data class OwnProductMediaSignedAccess(
    val assetId: String,
    val signedUrl: String,
    val expiresInSeconds: Int,
    val mimeType: String,
    val fileName: String
)
