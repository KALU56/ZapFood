package com.example.food.data.location

import android.location.Location
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LocationThrottleTest {

    @Test
    fun testBadAccuracyDropped() {
        val loc = Location("test").apply {
            latitude = 9.0
            longitude = 38.7
            accuracy = 150f // > 100m
        }
        val shouldSkip = LocationSharingService.shouldThrottleOrSkip(loc, null, 0L)
        assertTrue(shouldSkip)
    }

    @Test
    fun testThrottledByTime() {
        val now = System.currentTimeMillis()
        val loc1 = Location("test").apply {
            latitude = 9.0
            longitude = 38.7
            accuracy = 10f
        }
        val loc2 = Location("test").apply {
            latitude = 9.001
            longitude = 38.701
            accuracy = 10f
        }
        // First write (lastTime = 0) -> should not throttle by time (now - 0 >= 10s)
        assertFalse(LocationSharingService.shouldThrottleOrSkip(loc1, null, 0L, 10_000L, 20f))

        // Second write immediately (lastTime = now) -> should throttle by time (< 10s)
        assertTrue(LocationSharingService.shouldThrottleOrSkip(loc2, loc1, now, 10_000L, 20f))
    }

    @Test
    fun testThrottledByDisplacement() {
        val now = System.currentTimeMillis()
        val loc1 = Location("test").apply {
            latitude = 9.0000
            longitude = 38.7000
            accuracy = 10f
        }
        val loc2 = Location("test").apply {
            latitude = 9.00001
            longitude = 38.70001
            accuracy = 10f
        }

        val oldTime = now - 15_000L // 15 seconds ago (> 10s time threshold)

        assertTrue(LocationSharingService.shouldThrottleOrSkip(loc2, loc1, oldTime, 10_000L, 20f))
    }
}
