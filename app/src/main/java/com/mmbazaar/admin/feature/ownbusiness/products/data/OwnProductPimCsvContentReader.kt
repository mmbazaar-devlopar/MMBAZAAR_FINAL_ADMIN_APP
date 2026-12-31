package com.mmbazaar.admin.feature.ownbusiness.products.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream

class OwnProductPimCsvContentReader(
    private val resolver: ContentResolver
) {
    fun read(uri: Uri): ByteArray {
        val mime = resolver.getType(uri)?.lowercase()?.substringBefore(";")
        require(mime == null || mime in setOf("text/csv", "text/plain", "application/vnd.ms-excel")) {
            "CSV বা text/csv ফাইল নির্বাচন করুন।"
        }
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        require(name.isNullOrBlank() || name.endsWith(".csv", true)) { "ফাইলের extension .csv হতে হবে।" }
        val input = resolver.openInputStream(uri)
            ?: throw IllegalArgumentException("CSV file খোলা যায়নি।")
        return input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_BYTES) { "CSV file ৫ MB-এর বেশি হতে পারবে না।" }
                output.write(buffer, 0, count)
            }
            require(total > 0) { "CSV file খালি।" }
            output.toByteArray()
        }
    }

    private companion object {
        const val MAX_BYTES = 5 * 1024 * 1024
    }
}
