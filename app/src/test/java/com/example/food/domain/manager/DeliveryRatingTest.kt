package com.example.food.domain.manager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeliveryRatingTest {
    @Test
    fun `missing or invalid timestamps return null`() {
        assertNull(DeliveryRating.calculate(0L, 0L))
        assertNull(DeliveryRating.calculate(1000L, 500L))
        assertNull(DeliveryRating.calculate(0L, 1000L))
    }

    @Test
    fun `boundary tests for delivery rating`() {
        val base = 1000000L

        // 15 minutes or less -> 5 stars, not late
        val r15 = DeliveryRating.calculate(base, base + 15 * 60 * 1000L)
        assertEquals(5, r15?.stars)
        assertEquals(15L, r15?.minutes)
        assertEquals(false, r15?.isLate)

        // 16 minutes -> 4 stars
        val r16 = DeliveryRating.calculate(base, base + 16 * 60 * 1000L)
        assertEquals(4, r16?.stars)
        assertEquals(16L, r16?.minutes)
        assertEquals(false, r16?.isLate)

        // 20 minutes -> 4 stars
        val r20 = DeliveryRating.calculate(base, base + 20 * 60 * 1000L)
        assertEquals(4, r20?.stars)
        assertEquals(20L, r20?.minutes)
        assertEquals(false, r20?.isLate)

        // 21 minutes -> 3 stars
        val r21 = DeliveryRating.calculate(base, base + 21 * 60 * 1000L)
        assertEquals(3, r21?.stars)
        assertEquals(21L, r21?.minutes)
        assertEquals(false, r21?.isLate)

        // 25 minutes -> 3 stars
        val r25 = DeliveryRating.calculate(base, base + 25 * 60 * 1000L)
        assertEquals(3, r25?.stars)
        assertEquals(25L, r25?.minutes)
        assertEquals(false, r25?.isLate)

        // 26 minutes -> 2 stars
        val r26 = DeliveryRating.calculate(base, base + 26 * 60 * 1000L)
        assertEquals(2, r26?.stars)
        assertEquals(26L, r26?.minutes)
        assertEquals(false, r26?.isLate)

        // 30 minutes -> 2 stars
        val r30 = DeliveryRating.calculate(base, base + 30 * 60 * 1000L)
        assertEquals(2, r30?.stars)
        assertEquals(30L, r30?.minutes)
        assertEquals(false, r30?.isLate)

        // 31 minutes -> 1 star and late
        val r31 = DeliveryRating.calculate(base, base + 31 * 60 * 1000L)
        assertEquals(1, r31?.stars)
        assertEquals(31L, r31?.minutes)
        assertEquals(true, r31?.isLate)
    }
}
