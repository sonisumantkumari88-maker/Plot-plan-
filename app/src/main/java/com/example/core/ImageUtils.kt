package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

object ImageUtils {
    /**
     * Reads a photo URI from the zero-permission Android Photo Picker, downscales it
     * cleanly, and compresses it to a JPEG Base64 string guaranteed to fit well inside
     * Firestore document size limits (and matching security rule bounds).
     */
    suspend fun encodeUriToBase64(
        context: Context,
        uri: Uri,
        maxDimension: Int = 720,
        maxBase64Length: Int = 400_000
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalArgumentException("Unable to read selected image."))

            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOptions)

            val originalMax = max(boundsOptions.outWidth, boundsOptions.outHeight)
            var sampleSize = 1
            while (originalMax / sampleSize > maxDimension * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions)
                ?: return@withContext Result.failure(IllegalArgumentException("Selected file is not a valid image."))

            val scale = if (max(decoded.width, decoded.height) > maxDimension) {
                maxDimension.toFloat() / max(decoded.width, decoded.height).toFloat()
            } else {
                1f
            }

            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }

            var quality = 82
            var encoded = ""
            val baos = ByteArrayOutputStream()
            while (quality >= 35) {
                baos.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                if (encoded.length <= maxBase64Length) {
                    break
                }
                quality -= 12
            }

            if (scaled != decoded) {
                scaled.recycle()
            }
            decoded.recycle()

            if (encoded.length > maxBase64Length) {
                Result.failure(IllegalArgumentException("Image is too large. Please pick a smaller screenshot."))
            } else {
                Result.success(encoded)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decodeBase64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val cleaned = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(cleaned, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}
