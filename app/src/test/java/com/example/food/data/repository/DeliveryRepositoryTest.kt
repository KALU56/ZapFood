package com.example.food.data.repository

import com.example.food.data.model.DeliveryStatus
import org.junit.Assert.*
import org.junit.Test

class DeliveryRepositoryTest {

    @Test
    fun testDeliveryStatusTransitionGuardsForPickupAndDelivery() {
        // Picked up only from ACCEPTED
        assertTrue(DeliveryStatus.ACCEPTED.canTransitionTo(DeliveryStatus.PICKED_UP))
        assertFalse(DeliveryStatus.OPEN.canTransitionTo(DeliveryStatus.PICKED_UP))
        assertFalse(DeliveryStatus.DELIVERED.canTransitionTo(DeliveryStatus.PICKED_UP))
        assertFalse(DeliveryStatus.CANCELLED.canTransitionTo(DeliveryStatus.PICKED_UP))

        // Delivered only from PICKED_UP (or NEARBY)
        assertTrue(DeliveryStatus.PICKED_UP.canTransitionTo(DeliveryStatus.DELIVERED))
        assertTrue(DeliveryStatus.NEARBY.canTransitionTo(DeliveryStatus.DELIVERED))
        assertFalse(DeliveryStatus.ACCEPTED.canTransitionTo(DeliveryStatus.DELIVERED))
        assertFalse(DeliveryStatus.OPEN.canTransitionTo(DeliveryStatus.DELIVERED))
    }

    @Test
    fun testDeliveryExceptionMessages() {
        val ex1 = DeliveryException.RequestNotFound
        assertEquals("Delivery request not found.", ex1.message)

        val ex2 = DeliveryException.AlreadyTaken
        assertEquals("This request was already taken by another driver.", ex2.message)

        val ex3 = DeliveryException.DriverBusy
        assertEquals("Driver already has an active delivery.", ex3.message)

        val ex4 = DeliveryException.DriverNotReady
        assertEquals("Driver is not online or ready.", ex4.message)

        val ex5 = DeliveryException.Expired
        assertEquals("This delivery offer has expired.", ex5.message)
    }
}
