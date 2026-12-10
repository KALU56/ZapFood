package com.example.food.domain.delivery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EtaCalculatorTest {

    @Test
    fun testHaversineKnownDistance() {
        // 1 degree latitude difference is roughly 111 km
        val distance = EtaCalculator.haversineKm(0.0, 0.0, 1.0, 0.0)
        assertEquals(111.19, distance, 1.0)
    }

    @Test
    fun testHaversineZeroDistance() {
        val distance = EtaCalculator.haversineKm(9.0222, 38.7468, 9.0222, 38.7468)
        assertEquals(0.0, distance, 1e-6)
    }

    @Test
    fun testEstimateBeforePickupWithPrepAndCoordinates() {
        // ~3 km distance (0.027 degrees latitude diff)
        val lat1 = 9.0000
        val lon1 = 38.7000
        val lat2 = 9.0270
        val lon2 = 38.7000

        val range = EtaCalculator.estimateBeforePickup(
            prepMin = 15,
            pickupLat = lat1,
            pickupLon = lon1,
            dropoffLat = lat2,
            dropoffLon = lon2
        )

        assertNotNull(range)
        // 3 km travel = ceil(3 * 1.3 / 20 * 60) = 12 min
        // total = 15 + 5 + 12 = 32 min -> rounded up to next 5 is 35
        assertEquals(35, range!!.minMinutes)
        assertEquals(45, range.maxMinutes)
    }

    @Test
    fun testEstimateBeforePickupMissingPrepUsesDefault() {
        val lat1 = 9.0000
        val lon1 = 38.7000
        val lat2 = 9.0270
        val lon2 = 38.7000

        val rangeWithNullPrep = EtaCalculator.estimateBeforePickup(
            prepMin = null,
            pickupLat = lat1,
            pickupLon = lon1,
            dropoffLat = lat2,
            dropoffLon = lon2
        )

        val rangeWithDefaultPrep = EtaCalculator.estimateBeforePickup(
            prepMin = EtaCalculator.DEFAULT_PREP_MIN,
            pickupLat = lat1,
            pickupLon = lon1,
            dropoffLat = lat2,
            dropoffLon = lon2
        )

        assertNotNull(rangeWithNullPrep)
        assertEquals(rangeWithDefaultPrep, rangeWithNullPrep)
    }

    @Test
    fun testEstimateBeforePickupMissingCoordinatesReturnsNull() {
        val range1 = EtaCalculator.estimateBeforePickup(15, null, 38.7000, 9.0270, 38.7000)
        val range2 = EtaCalculator.estimateBeforePickup(15, 9.0000, null, 9.0270, 38.7000)
        val range3 = EtaCalculator.estimateBeforePickup(15, 9.0000, 38.7000, null, 38.7000)
        val range4 = EtaCalculator.estimateBeforePickup(15, 9.0000, 38.7000, 9.0270, null)

        assertNull(range1)
        assertNull(range2)
        assertNull(range3)
        assertNull(range4)
    }

    @Test
    fun testEstimateBeforePickupRoundingUpToNextFive() {
        // Same location (0 km travel) -> prep(15) + buffer(5) + travel(0) = 20 min -> rounded to 20
        val rangeExact20 = EtaCalculator.estimateBeforePickup(15, 9.0, 38.7, 9.0, 38.7)
        assertNotNull(rangeExact20)
        assertEquals(20, rangeExact20!!.minMinutes)
        assertEquals(30, rangeExact20.maxMinutes)

        // Prep 16 + buffer 5 + travel 0 = 21 min -> rounded up to 25
        val rangeRounded25 = EtaCalculator.estimateBeforePickup(16, 9.0, 38.7, 9.0, 38.7)
        assertNotNull(rangeRounded25)
        assertEquals(25, rangeRounded25!!.minMinutes)
        assertEquals(35, rangeRounded25.maxMinutes)
    }

    @Test
    fun testEstimateRemainingDriverAtDropoff() {
        // Driver at dropoff location
        val range = EtaCalculator.estimateRemaining(
            driverLat = 9.0222,
            driverLon = 38.7468,
            dropoffLat = 9.0222,
            dropoffLon = 38.7468
        )

        assertNotNull(range)
        // Minimum range is 5 to 15 min, never negative or 0
        assertTrue(range!!.minMinutes >= 5)
        assertEquals(5, range.minMinutes)
        assertEquals(15, range.maxMinutes)
    }

    @Test
    fun testEstimateRemainingMissingCoordinatesReturnsNull() {
        val range = EtaCalculator.estimateRemaining(null, 38.7468, 9.0222, 38.7468)
        assertNull(range)
    }

    @Test
    fun testFormatterOutput() {
        val range = EtaCalculator.EtaRange(25, 35)
        assertEquals("Estimated delivery: 25 to 35 min", EtaCalculator.format(range))
        assertEquals("25 to 35 min", EtaCalculator.formatShort(range))
    }
}
