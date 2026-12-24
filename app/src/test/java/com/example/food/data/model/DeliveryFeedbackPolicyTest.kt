package com.example.food.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeliveryFeedbackPolicyTest {
    @Test
    fun activeDeliveryLimitCountsOnlyOwnUnfinishedDelivery() {
        val active = Order(
            orderId = "active",
            type = OrderType.DELIVERY,
            status = OrderStatus.READY,
            delivererId = "driver-1"
        )
        assertTrue(ActiveDeliveryLimit.canClaim(emptyList(), "driver-1"))
        assertFalse(ActiveDeliveryLimit.canClaim(listOf(active), "driver-1"))
        assertFalse(
            ActiveDeliveryLimit.canClaim(
                listOf(active.copy(status = OrderStatus.PICKED_UP)),
                "driver-1"
            )
        )
        assertTrue(
            ActiveDeliveryLimit.canClaim(
                listOf(
                    active.copy(status = OrderStatus.DELIVERED),
                    active.copy(orderId = "cancelled", status = OrderStatus.CANCELLED)
                ),
                "driver-1"
            )
        )
        assertTrue(
            ActiveDeliveryLimit.canClaim(
                listOf(active.copy(delivererId = "driver-2")),
                "driver-1"
            )
        )
    }

    @Test
    fun arrivalCardPolicyCoversBeforePickupOnWayArrivedAndDelivered() {
        assertEquals(
            DeliveryArrivalCardState.BEFORE_PICKUP,
            DeliveryArrivalCardPolicy.state(OrderStatus.READY, arrivedAtPresent = false)
        )
        assertEquals(
            DeliveryArrivalCardState.ON_THE_WAY,
            DeliveryArrivalCardPolicy.state(OrderStatus.PICKED_UP, arrivedAtPresent = false)
        )
        assertEquals(
            DeliveryArrivalCardState.ARRIVED,
            DeliveryArrivalCardPolicy.state(OrderStatus.PICKED_UP, arrivedAtPresent = true)
        )
        assertEquals(
            DeliveryArrivalCardState.DELIVERED,
            DeliveryArrivalCardPolicy.state(OrderStatus.DELIVERED, arrivedAtPresent = true)
        )
    }

    @Test
    fun feedbackPolicyShowsRateOnlyUntilReviewExists() {
        assertEquals(
            OrderFeedbackState.SHOW_RATE,
            OrderFeedbackPolicy.state(hasReview = false)
        )
        assertEquals(
            OrderFeedbackState.SHOW_RATED,
            OrderFeedbackPolicy.state(hasReview = true)
        )
    }

    @Test
    fun reviewButtonIsAllowedOnlyForCompletedPickupOrdersOrDeliveredDeliveryOrders() {
        assertTrue(
            OrderStatusTransition.canReview(
                Order(type = OrderType.TAKEAWAY, status = OrderStatus.COMPLETED)
            )
        )
        assertTrue(
            OrderStatusTransition.canReview(
                Order(type = OrderType.DELIVERY, status = OrderStatus.DELIVERED)
            )
        )
        assertFalse(
            OrderStatusTransition.canReview(
                Order(type = OrderType.DELIVERY, status = OrderStatus.PICKED_UP)
            )
        )
        assertFalse(
            OrderStatusTransition.canReview(
                Order(type = OrderType.TAKEAWAY, status = OrderStatus.READY)
            )
        )
    }
}
