package com.mmbazaar.admin.feature.ownbusiness.products.domain

/** Public storage variants returned by the JWT-verified product image Edge Function. */
data class OwnProductImageUploadResult(
    val webpUrl: String,
    val avifUrl: String,
    val originalUrl: String,
    val webpPath: String,
    val avifPath: String,
    val originalPath: String
)
