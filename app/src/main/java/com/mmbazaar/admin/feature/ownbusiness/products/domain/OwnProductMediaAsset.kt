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
