package com.mmbazaar.admin.feature.ownbusiness.products.domain

/** Public catalogue category projection used only by the Own Products editor. */
data class OwnProductCategory(
    val id: String,
    val name: String,
    val parentId: String? = null
)
