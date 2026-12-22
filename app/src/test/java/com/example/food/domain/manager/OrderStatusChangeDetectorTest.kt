package com.example.food.domain.manager

import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import com.example.food.data.model.OrderType
import com.example.food.data.model.PaymentStatus
import com.example.food.data.model.PaymentType
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderStatusChangeDetectorTest {
    @Test
    fun `customer receives each requested order and payment transition`() {
        val initial = order()
        val customerEvents = listOf(
            initial.copy(status = OrderStatus.ACCEPTED) to OrderNotificationKind.ORDER_ACCEPTED,
            initial.copy(status = OrderStatus.REJECTED) to OrderNotificationKind.ORDER_REJECTED,
            initial.copy(status = OrderStatus.PREPARING) to OrderNotificationKind.ORDER_PREPARING,
            initial.copy(
                status = OrderStatus.READY,
                paymentType = PaymentType.TRANSFER,
                paymentStatus = PaymentStatus.AWAITING_PAYMENT
            ) to OrderNotificationKind.ORDER_READY_PAY,
            initial.copy(status = OrderStatus.READY) to OrderNotificationKind.ORDER_READY,
            initial.copy(paymentStatus = PaymentStatus.PAID) to OrderNotificationKind.PAYMENT_CONFIRMED,
            initial.copy(paymentStatus = PaymentStatus.FAILED) to OrderNotificationKind.PAYMENT_REJECTED,
            initial.copy(status = OrderStatus.PICKED_UP) to OrderNotificationKind.ORDER_PICKED_UP,
            initial.copy(
                status = OrderStatus.PICKED_UP,
                dropOffKey = "female_block_1",
                arrivedAt = Timestamp(100, 0)
            ) to OrderNotificationKind.DELIVERER_ARRIVED,
            initial.copy(status = OrderStatus.DELIVERED) to OrderNotificationKind.ORDER_DELIVERED,
            initial.copy(status = OrderStatus.CANCELLED) to OrderNotificationKind.ORDER_CANCELLED
        )

        customerEvents.forEach { (updated, expectedKind) ->
            val notification = OrderNotificationPolicy.notification(
                previous = initial,
                current = updated,
                role = NotificationViewerRole.CUSTOMER
            )
            assertEquals(expectedKind, notification?.kind)
        }

        val arrival = OrderNotificationPolicy.notification(
            initial.copy(status = OrderStatus.PICKED_UP),
            initial.copy(
                status = OrderStatus.PICKED_UP,
                dropOffKey = "female_block_1",
                arrivedAt = Timestamp(100, 0)
            ),
            NotificationViewerRole.CUSTOMER
        )
        assertEquals("Female dorm, Block 1 gate", arrival?.dropOffPoint)
    }

    @Test
    fun `vendor receives new order payment reference and deliverer claim notifications`() {
        val placed = order()
        assertEquals(
            OrderNotificationKind.NEW_ORDER,
            OrderNotificationPolicy.notification(
                previous = null,
                current = placed,
                role = NotificationViewerRole.VENDOR,
                isNewOrder = true
            )?.kind
        )
        assertEquals(
            OrderNotificationKind.PAYMENT_REFERENCE_SUBMITTED,
            OrderNotificationPolicy.notification(
                placed.copy(status = OrderStatus.READY),
                placed.copy(
                    status = OrderStatus.READY,
                    paymentStatus = PaymentStatus.PENDING_CHECK,
                    paymentRef = "ref-1"
                ),
                NotificationViewerRole.VENDOR
            )?.kind
        )
        assertEquals(
            OrderNotificationKind.DELIVERER_CLAIMED,
            OrderNotificationPolicy.notification(
                placed.copy(status = OrderStatus.READY),
                placed.copy(
                    status = OrderStatus.READY,
                    delivererId = "deliverer-1"
                ),
                NotificationViewerRole.VENDOR
            )?.kind
        )
    }

    @Test
    fun `viewer notification policy emits only newly claimable delivery alerts`() {
        val ready = order(
            status = OrderStatus.READY,
            paymentStatus = PaymentStatus.PAID,
            type = OrderType.DELIVERY,
            dropOffKey = "male_block_1",
            dropOffGroup = "MALE_DORM"
        )
        val notice = OrderNotificationPolicy.notification(
            previous = null,
            current = ready,
            role = NotificationViewerRole.DELIVERER,
            isNewOrder = true
        )
        assertEquals(OrderNotificationKind.NEW_DELIVERY, notice?.kind)
        assertEquals("Male dorm, Block 1 gate", notice?.dropOffPoint)
        assertEquals(
            null,
            OrderNotificationPolicy.notification(
                previous = ready,
                current = ready,
                role = NotificationViewerRole.DELIVERER
            )
        )
        assertEquals(
            null,
            OrderNotificationPolicy.notification(
                previous = null,
                current = ready.copy(paymentStatus = PaymentStatus.FAILED),
                role = NotificationViewerRole.DELIVERER,
                isNewOrder = true
            )
        )
    }

    @Test
    fun `initial snapshots and unchanged states do not notify`() {
        val detector = OrderStatusChangeDetector(NotificationViewerRole.CUSTOMER)
        val placed = order()
        assertTrue(detector.onOrdersSnapshot(listOf(placed)).isEmpty())
        assertTrue(detector.onOrdersSnapshot(listOf(placed)).isEmpty())
        assertEquals(
            OrderNotificationKind.ORDER_ACCEPTED,
            detector.onOrdersSnapshot(listOf(placed.copy(status = OrderStatus.ACCEPTED)))
                .single().kind
        )
        assertTrue(
            OrderNotificationPolicy.notification(
                previous = null,
                current = placed,
                role = NotificationViewerRole.CUSTOMER,
                isNewOrder = true
            ) == null
        )
    }

    @Test
    fun `notification deduplicator persists keys and bounds its set`() {
        val deduplicator = NotificationDeduplicator(maximumKeys = 2)
        assertTrue(deduplicator.markIfNew("order:READY:PAID"))
        assertFalse(deduplicator.markIfNew("order:READY:PAID"))
        deduplicator.markIfNew("second")
        deduplicator.markIfNew("third")
        assertEquals(setOf("second", "third"), deduplicator.snapshot())
        assertFalse(
            NotificationDeduplicator(deduplicator.snapshot())
                .markIfNew("third")
        )
    }

    @Test
    fun `deliverer filter requires availability eligibility and matching area`() {
        val eligible = order(
            status = OrderStatus.READY,
            paymentStatus = PaymentStatus.PAID,
            type = OrderType.DELIVERY,
            dropOffKey = "female_block_1",
            dropOffGroup = "FEMALE_DORM"
        )
        val areaFilters = setOf("group:FEMALE_DORM")
        fun allows(
            enabled: Boolean = true,
            gender: String = "FEMALE",
            filters: Set<String> = areaFilters,
            userId: String = "deliverer-1",
            seen: Boolean = false,
            candidate: Order = eligible
        ) = DelivererNotificationPolicy.shouldNotify(
            enabled,
            candidate,
            userId,
            gender,
            filters,
            seen
        )

        assertTrue(allows())
        assertFalse(allows(enabled = false))
        assertFalse(allows(gender = "MALE"))
        assertFalse(allows(filters = setOf("male_block_1")))
        assertFalse(allows(userId = eligible.customerId))
        assertFalse(allows(seen = true))
        assertFalse(allows(candidate = eligible.copy(paymentStatus = PaymentStatus.FAILED)))
        assertFalse(allows(candidate = eligible.copy(delivererId = "claimed")))
    }

    @Test
    fun `new delivery detector ignores its baseline and emits only newly visible orders`() {
        val detector = NewDeliverySnapshotDetector()
        val existing = order(orderId = "existing")
        assertTrue(detector.onSnapshot(listOf(existing)).isEmpty())
        assertEquals(
            listOf("new"),
            detector.onSnapshot(listOf(existing, order(orderId = "new"))).map { it.orderId }
        )
        detector.reset()
        assertTrue(detector.onSnapshot(listOf(existing)).isEmpty())
    }

    private fun order(
        orderId: String = "order-1",
        status: OrderStatus = OrderStatus.PLACED,
        paymentStatus: PaymentStatus = PaymentStatus.NOT_REQUIRED,
        paymentType: PaymentType = PaymentType.CASH,
        type: OrderType = OrderType.TAKEAWAY,
        dropOffKey: String = "",
        dropOffGroup: String = "",
        delivererId: String = ""
    ) = Order(
        orderId = orderId,
        customerId = "customer-1",
        vendorId = "vendor-1",
        businessName = "Campus Cafe",
        status = status,
        paymentStatus = paymentStatus,
        paymentType = paymentType,
        type = type,
        dropOffKey = dropOffKey,
        dropOffGroup = dropOffGroup,
        delivererId = delivererId
    )
}
