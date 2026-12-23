package com.example.food.core

import com.example.food.core.util.MealImageCompressionHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MealImageCompressionHelperTest {
    @Test fun smallImageKeepsOriginalSize() {
        assertEquals(400 to 300, MealImageCompressionHelper.targetSize(400, 300))
        assertEquals(1f, MealImageCompressionHelper.scaleFactor(400, 300), 0.001f)
    }

    @Test fun eightHundredPixelImageKeepsSize() {
        assertEquals(800 to 600, MealImageCompressionHelper.targetSize(800, 600, 800))
    }

    @Test fun fourThousandPixelImageScalesToTarget() {
        assertEquals(480 to 360, MealImageCompressionHelper.targetSize(4000, 3000))
    }

    @Test fun portraitImageScalesByLongSide() {
        assertEquals(240 to 480, MealImageCompressionHelper.targetSize(1200, 2400))
    }

    @Test fun landscapeImageScalesByLongSide() {
        assertEquals(480 to 240, MealImageCompressionHelper.targetSize(2400, 1200))
    }

    @Test fun correctScaleFactorAndTargetSize() {
        assertEquals(0.12f, MealImageCompressionHelper.scaleFactor(4000, 3000), 0.001f)
        assertEquals(480 to 360, MealImageCompressionHelper.targetSize(4000, 3000))
    }

    @Test fun qualityLoopStopsAtFirstResultBelowLimit() {
        val qualities = mutableListOf<Int>()
        val result = MealImageCompressionHelper.compressLoop(maxCharacters = 100) { quality ->
            qualities += quality
            if (quality <= 40) "x".repeat(80) else "x".repeat(200)
        }
        assertEquals(listOf(70, 60, 50, 40), qualities)
        assertFalse(result.tooLarge)
        assertTrue(result.base64!!.length <= 100)
    }

    @Test fun oversizedImageReturnsTooLargeAtMinimumQuality() {
        val qualities = mutableListOf<Int>()
        val result = MealImageCompressionHelper.compressLoop(
            initialQuality = 70,
            minimumQuality = 30,
            qualityStep = 10,
            maxCharacters = 100
        ) { quality ->
            qualities += quality
            "x".repeat(101)
        }
        assertEquals(listOf(70, 60, 50, 40, 30), qualities)
        assertTrue(result.tooLarge)
        assertNull(result.base64)
    }

    @Test fun inSampleSizeUsesTargetLongSide() {
        assertEquals(1, MealImageCompressionHelper.calculateInSampleSize(480, 360))
        assertEquals(8, MealImageCompressionHelper.calculateInSampleSize(4000, 3000))
    }
}
