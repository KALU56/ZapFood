package com.example.food.domain.delivery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeliveryNotificationBuilderTest {

    @Test
    fun testDeterministicIdGeneration() {
        val id1 = DeliveryNotificationBuilder.buildDeterministicId(
            DeliveryEventType.DRIVER_ACCEPTED,
            "order-123",
            "vendor-456"
        )
        val id2 = DeliveryNotificationBuilder.buildDeterministicId(
            DeliveryEventType.DRIVER_ACCEPTED,
            " order-123 ",
            " vendor-456 "
        )
        val idDifferentUser = DeliveryNotificationBuilder.buildDeterministicId(
            DeliveryEventType.DELIVERED,
            "order-123",
            "customer-789"
        )
        val idDifferentEvent = DeliveryNotificationBuilder.buildDeterministicId(
            DeliveryEventType.DRIVER_ASSIGNED,
            "order-123",
            "customer-789"
        )

        assertEquals("DRIVER_ACCEPTED_order-123_vendor-456", id1)
        assertEquals(id1, id2)
        assertNotEquals(idDifferentUser, idDifferentEvent)
    }

    @Test
    fun testNewRequestAvailablePayload() {
        val payload = DeliveryNotificationBuilder.buildPayload(
            eventType = DeliveryEventType.NEW_REQUEST_AVAILABLE,
            orderId = "order-999",
            targetUserId = "driver-1"
        )

        assertEquals("NEW_REQUEST_AVAILABLE_order-999_driver-1", payload.id)
        assertEquals("driver-1", payload.targetUserId)
        assertEquals("New delivery request", payload.title)
        assertEquals("A new delivery request is available in your area.", payload.body)
        assertEquals("driver_requests", payload.route)
        assertEquals("delivery_notif_new_request_title", payload.titleKey)
        assertEquals("delivery_notif_new_request_body", payload.bodyKey)
        assertTrue(payload.args.isEmpty())
    }

    @Test
    fun testOfferedToDriverPayload() {
        val payload = DeliveryNotificationBuilder.buildPayload(
            eventType = DeliveryEventType.OFFERED_TO_DRIVER,
            orderId = "order-abc123456",
            targetUserId = "driver-2"
        )

        assertEquals("driver-2", payload.targetUserId)
        assertEquals("A restaurant offered you a delivery", payload.title)
        assertEquals("A delivery request for order #123456 was offered to you.", payload.body)
        assertEquals("driver_requests", payload.route)
        assertEquals("delivery_notif_offered_title", payload.titleKey)
        assertEquals("delivery_notif_offered_body", payload.bodyKey)
        assertEquals("123456", payload.args["orderShortId"])
    }

    @Test
    fun testDriverAcceptedPayload() {
        val payload = DeliveryNotificationBuilder.buildPayload(
            eventType = DeliveryEventType.DRIVER_ACCEPTED,
            orderId = "order-777888",
            targetUserId = "vendor-10",
            driverName = "Abebe Bikila"
        )

        assertEquals("vendor-10", payload.targetUserId)
        assertEquals("Driver Accepted", payload.title)
        assertEquals("Abebe Bikila accepted order #777888", payload.body)
        assertEquals("vendor_order_detail/order-777888", payload.route)
        assertEquals("delivery_notif_driver_accepted_title", payload.titleKey)
        assertEquals("delivery_notif_driver_accepted_body", payload.bodyKey)
        assertEquals("Abebe Bikila", payload.args["driverName"])
        assertEquals("777888", payload.args["orderShortId"])
    }

    @Test
    fun testDriverAssignedPayload() {
        val payload = DeliveryNotificationBuilder.buildPayload(
            eventType = DeliveryEventType.DRIVER_ASSIGNED,
            orderId = "order-555666",
            targetUserId = "customer-42"
        )

        assertEquals("customer-42", payload.targetUserId)
        assertEquals("Driver Assigned", payload.title)
        assertEquals("Your driver is on the way to the restaurant for order #555666", payload.body)
        assertEquals("order_tracking_screen/order-555666", payload.route)
        assertEquals("delivery_notif_driver_assigned_title", payload.titleKey)
        assertEquals("delivery_notif_driver_assigned_body", payload.bodyKey)
        assertEquals("555666", payload.args["orderShortId"])
    }

    @Test
    fun testPickedUpPayload() {
        val payload = DeliveryNotificationBuilder.buildPayload(
            eventType = DeliveryEventType.PICKED_UP,
            orderId = "order-111222",
            targetUserId = "customer-42"
        )

        assertEquals("customer-42", payload.targetUserId)
        assertEquals("Order Picked Up", payload.title)
        assertEquals("Your order #111222 is on the way", payload.body)
        assertEquals("order_tracking_screen/order-111222", payload.route)
        assertEquals("delivery_notif_picked_up_title", payload.titleKey)
        assertEquals("delivery_notif_picked_up_body", payload.bodyKey)
        assertEquals("111222", payload.args["orderShortId"])
    }

    @Test
    fun testDeliveredPayloadForCustomerAndVendor() {
        val customerPayload = DeliveryNotificationBuilder.buildPayload(
            eventType = DeliveryEventType.DELIVERED,
            orderId = "order-333444",
            targetUserId = "customer-42",
            targetRole = DeliveryTargetRole.CUSTOMER
        )
        assertEquals("customer-42", customerPayload.targetUserId)
        assertEquals("Order Delivered", customerPayload.title)
        assertEquals("Your order #333444 was delivered", customerPayload.body)
        assertEquals("order_tracking_screen/order-333444", customerPayload.route)
        assertEquals("delivery_notif_delivered_title", customerPayload.titleKey)
        assertEquals("delivery_notif_delivered_body", customerPayload.bodyKey)

        val vendorPayload = DeliveryNotificationBuilder.buildPayload(
            eventType = DeliveryEventType.DELIVERED,
            orderId = "order-333444",
            targetUserId = "vendor-10",
            targetRole = DeliveryTargetRole.VENDOR
        )
        assertEquals("vendor-10", vendorPayload.targetUserId)
        assertEquals("Order Delivered", vendorPayload.title)
        assertEquals("Your order #333444 was delivered", vendorPayload.body)
        assertEquals("vendor_order_detail/order-333444", vendorPayload.route)
    }

    @Test
    fun testRequestCancelledPayload() {
        val payload = DeliveryNotificationBuilder.buildPayload(
            eventType = DeliveryEventType.REQUEST_CANCELLED,
            orderId = "order-000111",
            targetUserId = "driver-5"
        )

        assertEquals("driver-5", payload.targetUserId)
        assertEquals("Delivery cancelled", payload.title)
        assertEquals("The delivery request for order #000111 was cancelled.", payload.body)
        assertEquals("driver_dashboard", payload.route)
        assertEquals("delivery_notif_cancelled_title", payload.titleKey)
        assertEquals("delivery_notif_cancelled_body", payload.bodyKey)
    }

    @Test
    fun testNoDriverAnsweredPayload() {
        val payload = DeliveryNotificationBuilder.buildPayload(
            eventType = DeliveryEventType.NO_DRIVER_ANSWERED,
            orderId = "order-888999",
            targetUserId = "vendor-2"
        )

        assertEquals("vendor-2", payload.targetUserId)
        assertEquals("No Driver Accepted", payload.title)
        assertEquals("No driver accepted order #888999 yet. Try again.", payload.body)
        assertEquals("vendor_order_detail/order-888999", payload.route)
        assertEquals("delivery_notif_no_driver_title", payload.titleKey)
        assertEquals("delivery_notif_no_driver_body", payload.bodyKey)
    }

    @Test
    fun testRoleGuardsPreventMismatchedNavigation() {
        assertTrue(DeliveryNotificationBuilder.canRoleOpenRoute("driver_requests", "DRIVER"))
        assertTrue(DeliveryNotificationBuilder.canRoleOpenRoute("driver_dashboard", "DRIVER"))
        assertFalse(DeliveryNotificationBuilder.canRoleOpenRoute("driver_requests", "CUSTOMER"))
        assertFalse(DeliveryNotificationBuilder.canRoleOpenRoute("driver_dashboard", "VENDOR"))

        assertTrue(DeliveryNotificationBuilder.canRoleOpenRoute("vendor_order_detail/ord-1", "VENDOR"))
        assertFalse(DeliveryNotificationBuilder.canRoleOpenRoute("vendor_order_detail/ord-1", "DRIVER"))
        assertFalse(DeliveryNotificationBuilder.canRoleOpenRoute("vendor_order_detail/ord-1", "CUSTOMER"))

        assertTrue(DeliveryNotificationBuilder.canRoleOpenRoute("order_tracking_screen/ord-1", "CUSTOMER"))
        assertFalse(DeliveryNotificationBuilder.canRoleOpenRoute("order_tracking_screen/ord-1", "VENDOR"))
        assertFalse(DeliveryNotificationBuilder.canRoleOpenRoute("order_tracking_screen/ord-1", "DRIVER"))

        assertFalse(DeliveryNotificationBuilder.canRoleOpenRoute("driver_dashboard", null))
        assertFalse(DeliveryNotificationBuilder.canRoleOpenRoute(null, "DRIVER"))
    }

    @Test
    fun testNoPiiInNotificationTexts() {
        val phone = "+251911223344"
        val address = "Bole Road, House 123, Addis Ababa"

        for (eventType in DeliveryEventType.values()) {
            val payload = DeliveryNotificationBuilder.buildPayload(
                eventType = eventType,
                orderId = "ord-123456",
                targetUserId = "user-1",
                driverName = "John Doe"
            )

            assertFalse("Title contains phone number: ${payload.title}", payload.title.contains(phone))
            assertFalse("Body contains phone number: ${payload.body}", payload.body.contains(phone))
            assertFalse("Title contains street address: ${payload.title}", payload.title.contains(address))
            assertFalse("Body contains street address: ${payload.body}", payload.body.contains(address))
            assertFalse("Args contain phone number", payload.args.values.any { it.contains(phone) })
            assertFalse("Args contain street address", payload.args.values.any { it.contains(address) })
        }
    }
}
