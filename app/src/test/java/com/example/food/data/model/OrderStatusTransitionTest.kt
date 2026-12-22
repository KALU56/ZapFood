package com.example.food.data.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderStatusTransitionTest {
    private fun allowed(
        from: OrderStatus,
        to: OrderStatus,
        actor: OrderActor,
        type: OrderType = OrderType.DELIVERY,
        paymentType: PaymentType = PaymentType.CASH,
        paymentStatus: PaymentStatus = PaymentStatus.NOT_REQUIRED
    ) = OrderStatusTransition.isAllowed(from, to, actor, type, paymentType, paymentStatus)

    @Test
    fun allSpecifiedTransitionsAreAllowed() {
        assertTrue(allowed(OrderStatus.PLACED, OrderStatus.ACCEPTED, OrderActor.VENDOR))
        assertTrue(allowed(OrderStatus.PLACED, OrderStatus.REJECTED, OrderActor.VENDOR))
        assertTrue(allowed(OrderStatus.PLACED, OrderStatus.CANCELLED, OrderActor.CUSTOMER))
        assertTrue(allowed(OrderStatus.ACCEPTED, OrderStatus.PREPARING, OrderActor.VENDOR))
        assertTrue(allowed(OrderStatus.PREPARING, OrderStatus.READY, OrderActor.VENDOR))
        assertTrue(
            allowed(
                OrderStatus.READY,
                OrderStatus.COMPLETED,
                OrderActor.VENDOR,
                type = OrderType.TAKEAWAY
            )
        )
        assertTrue(
            allowed(
                OrderStatus.READY,
                OrderStatus.COMPLETED,
                OrderActor.VENDOR,
                type = OrderType.ONSITE
            )
        )
        assertTrue(allowed(OrderStatus.READY, OrderStatus.PICKED_UP, OrderActor.VENDOR, paymentType = PaymentType.TRANSFER, paymentStatus = PaymentStatus.PAID))
        assertTrue(allowed(OrderStatus.PICKED_UP, OrderStatus.DELIVERED, OrderActor.DELIVERER))
    }

    @Test
    fun transferOrderCanBePreparedBeforePaymentButCannotBeHandedOver() {
        assertTrue(
            allowed(
                OrderStatus.PLACED,
                OrderStatus.ACCEPTED,
                OrderActor.VENDOR,
                paymentType = PaymentType.TRANSFER,
                paymentStatus = PaymentStatus.PENDING_CHECK
            )
        )
        assertTrue(
            allowed(
                OrderStatus.ACCEPTED,
                OrderStatus.PREPARING,
                OrderActor.VENDOR,
                paymentType = PaymentType.TRANSFER,
                paymentStatus = PaymentStatus.PENDING_CHECK
            )
        )
        assertTrue(
            allowed(
                OrderStatus.PREPARING,
                OrderStatus.READY,
                OrderActor.VENDOR,
                paymentType = PaymentType.TRANSFER,
                paymentStatus = PaymentStatus.PENDING_CHECK
            )
        )
        assertFalse(
            allowed(
                OrderStatus.READY,
                OrderStatus.COMPLETED,
                OrderActor.VENDOR,
                type = OrderType.TAKEAWAY,
                paymentType = PaymentType.TRANSFER,
                paymentStatus = PaymentStatus.PENDING_CHECK
            )
        )
        assertFalse(
            allowed(
                OrderStatus.READY,
                OrderStatus.PICKED_UP,
                OrderActor.VENDOR,
                paymentType = PaymentType.TRANSFER,
                paymentStatus = PaymentStatus.PENDING_CHECK
            )
        )
        assertTrue(
            allowed(
                OrderStatus.READY,
                OrderStatus.PICKED_UP,
                OrderActor.VENDOR,
                paymentType = PaymentType.TRANSFER,
                paymentStatus = PaymentStatus.PAID
            )
        )
    }

    @Test
    fun allOtherActorAndStatusCombinationsAreRejected() {
        val allowed = setOf(
            Triple(OrderStatus.PLACED, OrderStatus.ACCEPTED, OrderActor.VENDOR),
            Triple(OrderStatus.PLACED, OrderStatus.REJECTED, OrderActor.VENDOR),
            Triple(OrderStatus.PLACED, OrderStatus.CANCELLED, OrderActor.CUSTOMER),
            Triple(OrderStatus.ACCEPTED, OrderStatus.PREPARING, OrderActor.VENDOR),
            Triple(OrderStatus.PREPARING, OrderStatus.READY, OrderActor.VENDOR),
            Triple(OrderStatus.READY, OrderStatus.PICKED_UP, OrderActor.VENDOR),
            Triple(OrderStatus.PICKED_UP, OrderStatus.DELIVERED, OrderActor.DELIVERER)
        )
        OrderActor.values().forEach { actor ->
            OrderStatus.values().forEach { from ->
                OrderStatus.values().forEach { to ->
                    val pStatus = if (from == OrderStatus.READY && to == OrderStatus.PICKED_UP) PaymentStatus.PAID else PaymentStatus.NOT_REQUIRED
                    val pType = if (from == OrderStatus.READY && to == OrderStatus.PICKED_UP) PaymentType.TRANSFER else PaymentType.CASH
                    val shouldBeAllowed = Triple(from, to, actor) in allowed
                    assertTrue(
                        "$actor transition $from -> $to should be $shouldBeAllowed",
                        OrderStatusTransition.isAllowed(from, to, actor, OrderType.DELIVERY, pType, pStatus) == shouldBeAllowed
                    )
                }
            }
        }

        assertFalse(
            allowed(
                OrderStatus.READY,
                OrderStatus.COMPLETED,
                OrderActor.VENDOR,
                type = OrderType.DELIVERY
            )
        )
        assertFalse(
            allowed(
                OrderStatus.READY,
                OrderStatus.PICKED_UP,
                OrderActor.DELIVERER,
                type = OrderType.TAKEAWAY
            )
        )
    }
}

class DeliveryClaimPolicyTest {
    @Test
    fun onlyApprovedNonCustomersCanClaimUnclaimedDeliveryOrdersWhenReadyAndPaid() {
        val order = Order(
            customerId = "customer",
            type = OrderType.DELIVERY,
            status = OrderStatus.READY,
            paymentStatus = PaymentStatus.PAID
        )
        assertTrue(DeliveryClaimPolicy.canClaim(order, "student", "approved"))

        assertFalse(
            DeliveryClaimPolicy.canClaim(
                order.copy(status = OrderStatus.ACCEPTED, paymentStatus = PaymentStatus.PAID),
                "student",
                "approved"
            )
        )
        assertFalse(
            DeliveryClaimPolicy.canClaim(
                order.copy(status = OrderStatus.READY, paymentStatus = PaymentStatus.AWAITING_PAYMENT),
                "student",
                "approved"
            )
        )
        assertFalse(DeliveryClaimPolicy.canClaim(order, "student", "pending"))
        assertFalse(DeliveryClaimPolicy.canClaim(order, "customer", "approved"))
        assertFalse(DeliveryClaimPolicy.canClaim(order.copy(type = OrderType.TAKEAWAY), "student", "approved"))
        assertFalse(DeliveryClaimPolicy.canClaim(order.copy(status = OrderStatus.PLACED), "student", "approved"))
        assertFalse(
            DeliveryClaimPolicy.canClaim(
                order.copy(status = OrderStatus.PICKED_UP),
                "student",
                "approved"
            )
        )
        assertFalse(
            DeliveryClaimPolicy.canClaim(
                order.copy(delivererId = "anotherStudent"),
                "student",
                "approved"
            )
        )
    }
}

class ReviewEligibilityTest {
    @Test
    fun deliveredDeliveryAndCompletedPickupOrdersCanBeReviewed() {
        assertTrue(
            OrderStatusTransition.canReview(
                Order(type = OrderType.DELIVERY, status = OrderStatus.DELIVERED)
            )
        )
        assertTrue(
            OrderStatusTransition.canReview(
                Order(type = OrderType.TAKEAWAY, status = OrderStatus.COMPLETED)
            )
        )
        assertTrue(
            OrderStatusTransition.canReview(
                Order(type = OrderType.ONSITE, status = OrderStatus.COMPLETED)
            )
        )
    }

    @Test
    fun unfinishedOrdersAndMismatchedOrderTypesCannotBeReviewed() {
        assertFalse(
            OrderStatusTransition.canReview(
                Order(type = OrderType.DELIVERY, status = OrderStatus.COMPLETED)
            )
        )
        assertFalse(
            OrderStatusTransition.canReview(
                Order(type = OrderType.TAKEAWAY, status = OrderStatus.DELIVERED)
            )
        )
        assertFalse(
            OrderStatusTransition.canReview(
                Order(type = OrderType.ONSITE, status = OrderStatus.CANCELLED)
            )
        )
        assertFalse(
            OrderStatusTransition.canReview(
                Order(type = OrderType.DELIVERY, status = OrderStatus.PLACED)
            )
        )
    }
}
