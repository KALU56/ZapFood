package com.example.food.core.util

import android.graphics.Bitmap
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
class MealImageEncoderTest {

    @Test
    fun `encodeBitmap resizes long side to at most 480px and stays under 150KB`() {
        val bitmap = Bitmap.createBitmap(1200, 800, Bitmap.Config.ARGB_8888)
        val rng = Random(42)
        for (x in 0 until bitmap.width step 2) {
            for (y in 0 until bitmap.height step 2) {
                bitmap.setPixel(x, y, Color.rgb(rng.nextInt(256), rng.nextInt(256), rng.nextInt(256)))
            }
        }

        val encoded = MealImageEncoder.encodeBitmap(bitmap)
        assertTrue(encoded.isNotEmpty())
        assertTrue(encoded.length <= MealImageEncoder.MAX_ENCODED_CHARACTERS)
        assertTrue(encoded.length < 200_000)

        val decoded = MealImageEncoder.decodeBase64Bitmap(encoded)
        assertNotNull(decoded)
        assertTrue(decoded!!.width <= 480)
        assertTrue(decoded.height <= 480)
        assertEquals(480, maxOf(decoded.width, decoded.height))
    }

    @Test
    fun `decodeBase64Bitmap handles data uri prefix and blank strings`() {
        assertNull(MealImageEncoder.decodeBase64Bitmap(null))
        assertNull(MealImageEncoder.decodeBase64Bitmap(""))
        assertNull(MealImageEncoder.decodeBase64Bitmap("not-valid-base64"))
        assertNull(MealImageEncoder.decodeBase64Bitmap("AAAA="))

        val tiny = Bitmap.createBitmap(100, 50, Bitmap.Config.ARGB_8888)
        tiny.eraseColor(Color.RED)
        val encoded = MealImageEncoder.encodeBitmap(tiny)
        val decoded = MealImageEncoder.decodeBase64Bitmap("data:image/jpeg;base64,$encoded")
        assertNotNull(decoded)
        assertEquals(100, decoded!!.width)
        assertEquals(50, decoded.height)
    }

    @Test
    fun `encodeBitmap fails rather than returning an image over configured size`() {
        val bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.BLUE)

        try {
            MealImageEncoder.encodeBitmap(bitmap, maxEncodedCharacters = 1)
            throw AssertionError("Expected image encoding to fail for an impossible size limit.")
        } catch (expected: IllegalStateException) {
            assertTrue(expected.message.orEmpty().contains("Unable to compress meal image"))
        }
    }
}
