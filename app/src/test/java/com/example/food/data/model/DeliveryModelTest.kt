package com.example.food.data.model

import org.junit.Assert.*
import org.junit.Test

class DeliveryModelTest {

    @Test
    fun testDriverDefaultValues() {
        val driver = Driver()
        assertEquals("", driver.uid)
        assertEquals("", driver.name)
        assertEquals("", driver.phone)
        assertEquals("MOTORBIKE", driver.vehicleType)
        assertNull(driver.plateNumber)
        assertEquals("PENDING", driver.verificationStatus)
        assertEquals(0.0, driver.rating, 0.001)
        assertEquals(0, driver.totalDeliveries)
        assertNull(driver.createdAt)
        assertNull(driver.verifiedAt)
        assertNull(driver.verifiedBy)
        assertNull(driver.rejectionReason)
        assertNull(driver.suspendedReason)
    }

    @Test
    fun testDriverPresenceDefaultValues() {
        val presence = DriverPresence()
        assertEquals("", presence.uid)
        assertEquals("", presence.name)
        assertEquals("MOTORBIKE", presence.vehicleType)
        assertFalse(presence.isOnline)
        assertFalse(presence.isAvailable)
        assertNull(presence.currentOrderId)
        assertNull(presence.updatedAt)
    }

    @Test
    fun testDriverLocationDefaultValues() {
        val location = DriverLocation()
        assertEquals("", location.uid)
        assertNull(location.orderId)
        assertNull(location.location)
        assertNull(location.updatedAt)
    }

    @Test
    fun testDeliveryRequestDefaultValues() {
        val request = DeliveryRequest()
        assertEquals("", request.orderId)
        assertEquals("", request.vendorId)
        assertEquals("", request.vendorName)
        assertEquals("", request.pickupAddress)
        assertNull(request.pickupLocation)
        assertEquals("", request.dropoffArea)
        assertNull(request.dropoffLocation)
        assertEquals(0.0, request.deliveryFee, 0.001)
        assertEquals("OPEN", request.status)
        assertNull(request.offeredToDriverId)
        assertNull(request.driverId)
        assertNull(request.createdAt)
        assertNull(request.acceptedAt)
        assertNull(request.pickedUpAt)
        assertNull(request.deliveredAt)
        assertNull(request.expiresAt)
        assertTrue(request.declinedBy.isEmpty())
    }

    @Test
    fun testDeliveryContactDefaultValues() {
        val contact = DeliveryContact()
        assertEquals("", contact.phone)
        assertEquals("", contact.room)
        assertEquals("", contact.note)
    }

    @Test
    fun testDeliveryAssignmentDefaultValues() {
        val assignment = DeliveryAssignment()
        assertNull(assignment.driverId)
        assertNull(assignment.driverName)
        assertNull(assignment.driverPhone)
        assertNull(assignment.vehicleType)
        assertNull(assignment.status)
        assertNull(assignment.assignedAt)
        assertNull(assignment.pickedUpAt)
        assertNull(assignment.deliveredAt)
        assertNull(assignment.estimatedMinutes)
        assertNull(assignment.estimatedArrivalAt)
    }

    @Test
    fun testOrderDeliveryContactDefaults() {
        val contact = DeliveryContact()
        assertEquals("", contact.phone)
        assertEquals("", contact.room)
        assertEquals("", contact.note)
    }

    @Test
    fun testDeliveryStatusAllowedTransitions() {
        // OPEN transitions
        assertTrue(DeliveryStatus.OPEN.canTransitionTo(DeliveryStatus.OFFERED))
        assertTrue(DeliveryStatus.OPEN.canTransitionTo(DeliveryStatus.ACCEPTED))
        assertTrue(DeliveryStatus.OPEN.canTransitionTo(DeliveryStatus.CANCELLED))
        assertTrue(DeliveryStatus.OPEN.canTransitionTo(DeliveryStatus.OPEN))

        // OFFERED transitions
        assertTrue(DeliveryStatus.OFFERED.canTransitionTo(DeliveryStatus.ACCEPTED))
        assertTrue(DeliveryStatus.OFFERED.canTransitionTo(DeliveryStatus.OPEN))
        assertTrue(DeliveryStatus.OFFERED.canTransitionTo(DeliveryStatus.EXPIRED))
        assertTrue(DeliveryStatus.OFFERED.canTransitionTo(DeliveryStatus.CANCELLED))
        assertTrue(DeliveryStatus.OFFERED.canTransitionTo(DeliveryStatus.OFFERED))

        // EXPIRED transitions
        assertTrue(DeliveryStatus.EXPIRED.canTransitionTo(DeliveryStatus.OPEN))
        assertTrue(DeliveryStatus.EXPIRED.canTransitionTo(DeliveryStatus.EXPIRED))

        // ACCEPTED transitions
        assertTrue(DeliveryStatus.ACCEPTED.canTransitionTo(DeliveryStatus.PICKED_UP))
        assertTrue(DeliveryStatus.ACCEPTED.canTransitionTo(DeliveryStatus.CANCELLED))
        assertTrue(DeliveryStatus.ACCEPTED.canTransitionTo(DeliveryStatus.ACCEPTED))

        // PICKED_UP transitions
        assertTrue(DeliveryStatus.PICKED_UP.canTransitionTo(DeliveryStatus.DELIVERED))
        assertTrue(DeliveryStatus.PICKED_UP.canTransitionTo(DeliveryStatus.NEARBY))
        assertTrue(DeliveryStatus.PICKED_UP.canTransitionTo(DeliveryStatus.PICKED_UP))

        // NEARBY transitions
        assertTrue(DeliveryStatus.NEARBY.canTransitionTo(DeliveryStatus.DELIVERED))
        assertTrue(DeliveryStatus.NEARBY.canTransitionTo(DeliveryStatus.NEARBY))
    }

    @Test
    fun testDeliveryStatusForbiddenTransitions() {
        // OPEN forbidden transitions
        assertFalse(DeliveryStatus.OPEN.canTransitionTo(DeliveryStatus.DELIVERED))
        assertFalse(DeliveryStatus.OPEN.canTransitionTo(DeliveryStatus.PICKED_UP))
        assertFalse(DeliveryStatus.OPEN.canTransitionTo(DeliveryStatus.EXPIRED))

        // ACCEPTED forbidden transitions
        assertFalse(DeliveryStatus.ACCEPTED.canTransitionTo(DeliveryStatus.OPEN))
        assertFalse(DeliveryStatus.ACCEPTED.canTransitionTo(DeliveryStatus.DELIVERED))
        assertFalse(DeliveryStatus.ACCEPTED.canTransitionTo(DeliveryStatus.OFFERED))

        // DELIVERED forbidden transitions (nothing leaves DELIVERED)
        for (status in DeliveryStatus.values()) {
            if (status != DeliveryStatus.DELIVERED) {
                assertFalse(DeliveryStatus.DELIVERED.canTransitionTo(status))
            }
        }

        // CANCELLED forbidden transitions (nothing leaves CANCELLED)
        for (status in DeliveryStatus.values()) {
            if (status != DeliveryStatus.CANCELLED) {
                assertFalse(DeliveryStatus.CANCELLED.canTransitionTo(status))
            }
        }
    }

    @Test
    fun testUserRoleEnumAndWhenBranches() {
        val roles = UserRole.values()
        assertTrue(roles.contains(UserRole.CUSTOMER))
        assertTrue(roles.contains(UserRole.VENDOR))
        assertTrue(roles.contains(UserRole.ADMIN))

        fun getRoleTitle(role: UserRole): String = when (role) {
            UserRole.CUSTOMER -> "Customer"
            UserRole.VENDOR -> "Vendor"
            UserRole.ADMIN -> "Admin"
        }

        assertEquals("Customer", getRoleTitle(UserRole.CUSTOMER))
        assertEquals("Vendor", getRoleTitle(UserRole.VENDOR))
        assertEquals("Admin", getRoleTitle(UserRole.ADMIN))
    }
}
