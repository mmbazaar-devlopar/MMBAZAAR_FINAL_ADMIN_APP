package com.mmbazaar.admin.feature.ownbusiness.products.data

import android.util.Base64

/** Isolated encoder seam keeps request construction deterministic in JVM tests. */
fun interface OwnProductImageEncoder {
    fun encode(bytes: ByteArray): String
}

class AndroidBase64OwnProductImageEncoder : OwnProductImageEncoder {
    override fun encode(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.NO_WRAP)
}
