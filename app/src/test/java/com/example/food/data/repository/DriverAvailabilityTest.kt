package com.example.food.data.repository

import com.example.food.data.model.isDriverAvailable
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DriverAvailabilityTest {

    @Test
    fun onlineDriverWithoutAnActiveOrderIsAvailable() {
        assertTrue(isDriverAvailable(isOnline = true, currentOrderId = null))
        assertTrue(isDriverAvailable(isOnline = true, currentOrderId = ""))
    }

    @Test
    fun activeOrderOrOfflineStatusPreventsAvailability() {
        assertFalse(isDriverAvailable(isOnline = true, currentOrderId = "order-1"))
        assertFalse(isDriverAvailable(isOnline = false, currentOrderId = null))
    }
}
