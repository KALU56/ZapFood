package com.example.food.core.util

import kotlin.math.max
import kotlin.math.roundToInt

object MealImageCompressionHelper {
    const val TARGET_LONG_SIDE = 480
    const val INITIAL_QUALITY = 70
    const val QUALITY_STEP = 10
    const val MIN_QUALITY = 30
    const val MAX_CHARACTERS = 150_000

    data class Result(val base64: String?, val tooLarge: Boolean)

    fun targetSize(width: Int, height: Int, maxLongSide: Int = TARGET_LONG_SIDE): Pair<Int, Int> {
        val longSide = max(width, height)
        if (width <= 0 || height <= 0 || longSide <= maxLongSide) return width.coerceAtLeast(0) to height.coerceAtLeast(0)
        val scale = maxLongSide.toFloat() / longSide.toFloat()
        return (width * scale).roundToInt().coerceAtLeast(1) to
            (height * scale).roundToInt().coerceAtLeast(1)
    }

    fun scaleFactor(width: Int, height: Int, maxLongSide: Int = TARGET_LONG_SIDE): Float {
        val longSide = max(width, height)
        if (width <= 0 || height <= 0 || longSide <= maxLongSide) return 1f
        return maxLongSide.toFloat() / longSide.toFloat()
    }

    fun calculateInSampleSize(width: Int, height: Int, targetLongSide: Int = TARGET_LONG_SIDE): Int {
        var sampleSize = 1
        val longSide = max(width, height)
        while (longSide / (sampleSize * 2) >= targetLongSide) sampleSize *= 2
        return sampleSize
    }

    fun compressLoop(
        initialQuality: Int = INITIAL_QUALITY,
        minimumQuality: Int = MIN_QUALITY,
        qualityStep: Int = QUALITY_STEP,
        maxCharacters: Int = MAX_CHARACTERS,
        encoder: (quality: Int) -> String
    ): Result {
        var quality = initialQuality.coerceIn(minimumQuality, 100)
        while (true) {
            val encoded = encoder(quality)
            if (encoded.length <= maxCharacters) return Result(encoded, false)
            if (quality <= minimumQuality) return Result(null, true)
            quality = (quality - qualityStep).coerceAtLeast(minimumQuality)
        }
    }
}
