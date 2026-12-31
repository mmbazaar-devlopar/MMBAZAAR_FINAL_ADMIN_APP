package com.mmbazaar.admin.feature.ownbusiness.products.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream

/** Reads a bounded user-selected Own PIM asset without retaining its content URI. */
class OwnProductMediaContentReader(
    private val resolver: ContentResolver
) {
    data class MediaContent(
        val bytes: ByteArray,
        val fileName: String,
        val mimeType: String
    )

    fun read(uri: Uri): MediaContent {
        val mime = resolver.getType(uri)?.lowercase()?.substringBefore(";")
            ?: throw IllegalArgumentException("ফাইলের MIME type পাওয়া যায়নি।")
        require(mime in ALLOWED_MIME_TYPES) { "শুধু JPEG, PNG, WebP, MP4 ও PDF ফাইল সমর্থিত।" }
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }?.takeIf(String::isNotBlank) ?: "own-product-media"
        require(name.length <= 240) { "ফাইলের নাম ২৪০ অক্ষরের মধ্যে হতে হবে।" }
        val input = resolver.openInputStream(uri)
            ?: throw IllegalArgumentException("নির্বাচিত ফাইলটি খোলা যায়নি।")
        val bytes = input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_BYTES) { "Media file ২৫ MB-এর বেশি হতে পারবে না।" }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        require(bytes.isNotEmpty()) { "নির্বাচিত ফাইলটি খালি।" }
        return MediaContent(bytes, name, mime)
    }

    private companion object {
        const val MAX_BYTES = 25 * 1024 * 1024
        val ALLOWED_MIME_TYPES = setOf(
            "image/jpeg", "image/png", "image/webp", "video/mp4", "application/pdf"
        )
    }
}
