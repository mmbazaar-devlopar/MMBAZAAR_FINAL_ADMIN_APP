package com.mmbazaar.admin.feature.ownbusiness.products.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/**
 * Converts a picked local image into a bounded, correctly oriented JPEG payload.
 *
 * This class does not request storage permissions or retain the URI. The host
 * supplies a URI from the Android document/photo picker and owns picker lifecycle.
 */
class OwnProductImageContentReader(
    private val contentResolver: ContentResolver
) {
    fun readJpeg(uri: Uri): ByteArray {
        val source = readBoundedSource(uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(source, 0, source.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            "নির্বাচিত ফাইলটি সমর্থিত ছবি নয়।"
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        var working = BitmapFactory.decodeByteArray(source, 0, source.size, options)
            ?: throw IllegalArgumentException("ছবিটি পড়া যায়নি।")

        try {
            working = applyExifOrientation(working, source)
            repeat(MAX_COMPRESSION_ATTEMPTS + 1) { attempt ->
                val quality = (INITIAL_QUALITY - attempt * QUALITY_STEP).coerceAtLeast(MIN_QUALITY)
                val output = ByteArrayOutputStream()
                check(working.compress(Bitmap.CompressFormat.JPEG, quality, output)) {
                    "ছবিটি JPEG হিসেবে তৈরি করা যায়নি।"
                }
                val bytes = output.toByteArray()
                if (bytes.size <= MAX_OUTPUT_BYTES) return bytes

                if (attempt == MAX_COMPRESSION_ATTEMPTS) {
                    throw IllegalArgumentException("ছবিটি ৫ MB-এর মধ্যে সংকুচিত করা যায়নি।")
                }
                if (quality == MIN_QUALITY || attempt == MAX_COMPRESSION_ATTEMPTS - 1) {
                    val nextWidth = (working.width * RESIZE_FACTOR).toInt().coerceAtLeast(1)
                    val nextHeight = (working.height * RESIZE_FACTOR).toInt().coerceAtLeast(1)
                    require(nextWidth < working.width && nextHeight < working.height) {
                        "ছবিটি ৫ MB-এর মধ্যে সংকুচিত করা যায়নি।"
                    }
                    val resized = Bitmap.createScaledBitmap(working, nextWidth, nextHeight, true)
                    if (resized !== working) working.recycle()
                    working = resized
                }
            }
            throw IllegalArgumentException("ছবিটি ৫ MB-এর মধ্যে সংকুচিত করা যায়নি।")
        } finally {
            if (!working.isRecycled) working.recycle()
        }
    }

    private fun readBoundedSource(uri: Uri): ByteArray {
        val input = contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("নির্বাচিত ছবিটি খোলা যায়নি।")
        input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(COPY_BUFFER_BYTES)
            var total = 0
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_SOURCE_BYTES) {
                    "নির্বাচিত ছবির ফাইল ২৫ MB-এর বেশি হতে পারবে না।"
                }
                output.write(buffer, 0, count)
            }
            require(total > 0) { "নির্বাচিত ছবির ফাইল খালি।" }
            return output.toByteArray()
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, source: ByteArray): Bitmap {
        val orientation = runCatching {
            ExifInterface(ByteArrayInputStream(source))
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            .also { if (it !== bitmap) bitmap.recycle() }
    }

    private fun calculateSampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (width / sample > MAX_DIMENSION || height / sample > MAX_DIMENSION) {
            sample *= 2
        }
        return sample
    }

    private companion object {
        const val MAX_SOURCE_BYTES = 25 * 1024 * 1024
        const val MAX_OUTPUT_BYTES = 5 * 1024 * 1024
        const val MAX_DIMENSION = 2048
        const val COPY_BUFFER_BYTES = 8 * 1024
        const val INITIAL_QUALITY = 88
        const val MIN_QUALITY = 56
        const val QUALITY_STEP = 8
        const val MAX_COMPRESSION_ATTEMPTS = 8
        const val RESIZE_FACTOR = 0.8
    }
}
