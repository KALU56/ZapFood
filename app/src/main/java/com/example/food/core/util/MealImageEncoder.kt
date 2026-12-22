package com.example.food.core.util

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Resizes, JPEG-compresses, and base64-encodes meal photos for storage in Firestore.
 */
object MealImageEncoder {
    const val MAX_LONG_SIDE_PX = 480
    const val INITIAL_JPEG_QUALITY = 70
    const val MIN_JPEG_QUALITY = 30
    const val MAX_ENCODED_CHARACTERS = 150_000
    private const val MIN_LONG_SIDE_PX = 64

    fun encodeFromUri(contentResolver: ContentResolver, uri: Uri): String {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: error("Could not open selected image.")

        val sampleSize = calculateInSampleSize(
            width = bounds.outWidth,
            height = bounds.outHeight,
            targetLongSide = MAX_LONG_SIDE_PX
        )
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        val decoded = contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: error("Could not decode selected image.")

        return try {
            encodeBitmap(decoded)
        } finally {
            decoded.recycle()
        }
    }

    fun encodeBitmap(
        source: Bitmap,
        maxLongSide: Int = MAX_LONG_SIDE_PX,
        initialQuality: Int = INITIAL_JPEG_QUALITY,
        maxEncodedCharacters: Int = MAX_ENCODED_CHARACTERS
    ): String {
        var working = scaleDownToLongSide(source, maxLongSide)
        var ownsWorking = working !== source
        var quality = initialQuality.coerceIn(MIN_JPEG_QUALITY, 100)

        try {
            while (true) {
                val encoded = compressToBase64(working, quality)
                if (encoded.length <= maxEncodedCharacters) {
                    return encoded
                }

                if (quality > MIN_JPEG_QUALITY) {
                    quality = (quality - 10).coerceAtLeast(MIN_JPEG_QUALITY)
                    continue
                }

                val currentLongSide = max(working.width, working.height)
                if (currentLongSide <= MIN_LONG_SIDE_PX) {
                    error("Unable to compress meal image below $maxEncodedCharacters characters.")
                }

                val nextLongSide = (currentLongSide * 0.8f).roundToInt().coerceAtLeast(MIN_LONG_SIDE_PX)
                val resized = scaleDownToLongSide(working, nextLongSide)
                if (ownsWorking && resized !== working) {
                    working.recycle()
                }
                working = resized
                ownsWorking = working !== source
            }
        } finally {
            if (ownsWorking && !working.isRecycled) {
                working.recycle()
            }
        }
    }

    fun decodeBase64Bitmap(imageData: String?): Bitmap? {
        if (imageData.isNullOrBlank()) return null
        return try {
            val base64Part = imageData.substringAfter("base64,", imageData).trim()
            if (base64Part.isEmpty() ||
                base64Part.length % 4 != 0 ||
                !BASE64_PATTERN.matches(base64Part)
            ) {
                return null
            }
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun compressToBase64(bitmap: Bitmap, quality: Int): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
        val bytes = outputStream.toByteArray()
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun scaleDownToLongSide(bitmap: Bitmap, maxLongSide: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longSide = max(width, height)
        if (longSide <= maxLongSide || longSide <= 0) {
            return bitmap
        }
        val scale = maxLongSide.toFloat() / longSide.toFloat()
        val targetWidth = (width * scale).roundToInt().coerceAtLeast(1)
        val targetHeight = (height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, targetLongSide: Int): Int {
        var sampleSize = 1
        val longSide = max(width, height)
        while (longSide / (sampleSize * 2) >= targetLongSide) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private val BASE64_PATTERN = Regex("^[A-Za-z0-9+/]*={0,2}$")
}
