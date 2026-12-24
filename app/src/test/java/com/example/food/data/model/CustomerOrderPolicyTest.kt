package com.example.food.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerOrderPolicyTest {
    @Test
    fun trackerStepsAndCurrentStepCoverDeliveryAndPickupOrderTypes() {
        assertEquals(
            listOf(
                CustomerTrackerStep.PLACED,
                CustomerTrackerStep.ACCEPTED,
                CustomerTrackerStep.PREPARING,
                CustomerTrackerStep.READY,
                CustomerTrackerStep.PICKED_UP,
                CustomerTrackerStep.ARRIVED,
                CustomerTrackerStep.DELIVERED
            ),
            CustomerOrderPolicy.trackerSteps(OrderType.DELIVERY)
        )
        assertEquals(
            listOf(
                CustomerTrackerStep.PLACED,
                CustomerTrackerStep.ACCEPTED,
                CustomerTrackerStep.PREPARING,
                CustomerTrackerStep.READY,
                CustomerTrackerStep.COMPLETED
            ),
            CustomerOrderPolicy.trackerSteps(OrderType.TAKEAWAY)
        )
        assertEquals(
            CustomerOrderPolicy.trackerSteps(OrderType.TAKEAWAY),
            CustomerOrderPolicy.trackerSteps(OrderType.ONSITE)
        )
        assertEquals(
            CustomerTrackerStep.PICKED_UP,
            CustomerOrderPolicy.currentStep(OrderType.DELIVERY, OrderStatus.PICKED_UP, false)
        )
        assertEquals(
            CustomerTrackerStep.ARRIVED,
            CustomerOrderPolicy.currentStep(OrderType.DELIVERY, OrderStatus.PICKED_UP, true)
        )
        assertEquals(
            CustomerTrackerStep.COMPLETED,
            CustomerOrderPolicy.currentStep(OrderType.TAKEAWAY, OrderStatus.COMPLETED, false)
        )
        listOf(
            OrderStatus.PLACED to CustomerTrackerStep.PLACED,
            OrderStatus.ACCEPTED to CustomerTrackerStep.ACCEPTED,
            OrderStatus.PREPARING to CustomerTrackerStep.PREPARING,
            OrderStatus.READY to CustomerTrackerStep.READY,
            OrderStatus.PICKED_UP to CustomerTrackerStep.PICKED_UP,
            OrderStatus.DELIVERED to CustomerTrackerStep.DELIVERED
        ).forEach { (status, step) ->
            assertEquals(step, CustomerOrderPolicy.currentStep(OrderType.DELIVERY, status, false))
        }
        listOf(
            OrderStatus.PLACED to CustomerTrackerStep.PLACED,
            OrderStatus.ACCEPTED to CustomerTrackerStep.ACCEPTED,
            OrderStatus.PREPARING to CustomerTrackerStep.PREPARING,
            OrderStatus.READY to CustomerTrackerStep.READY,
            OrderStatus.COMPLETED to CustomerTrackerStep.COMPLETED
        ).forEach { (status, step) ->
            assertEquals(step, CustomerOrderPolicy.currentStep(OrderType.ONSITE, status, false))
        }
        assertEquals(
            null,
            CustomerOrderPolicy.currentStep(OrderType.DELIVERY, OrderStatus.CANCELLED, false)
        )
        assertEquals(
            null,
            CustomerOrderPolicy.currentStep(OrderType.TAKEAWAY, OrderStatus.REJECTED, false)
        )
    }

    @Test
    fun customerActionsReflectPaymentAndDelivererState() {
        assertEquals(
            CustomerOrderAction.PAY_NOW,
            CustomerOrderPolicy.nextExplanation(
                OrderType.DELIVERY,
                OrderStatus.READY,
                PaymentStatus.AWAITING_PAYMENT,
                delivererClaimed = false
            )
        )
        assertEquals(
            CustomerOrderAction.WAITING_FOR_PAYMENT_CHECK,
            CustomerOrderPolicy.nextExplanation(
                OrderType.DELIVERY,
                OrderStatus.READY,
                PaymentStatus.PENDING_CHECK,
                delivererClaimed = false
            )
        )
        assertEquals(
            CustomerOrderAction.RETRY_PAYMENT,
            CustomerOrderPolicy.nextExplanation(
                OrderType.DELIVERY,
                OrderStatus.READY,
                PaymentStatus.FAILED,
                delivererClaimed = false
            )
        )
        assertEquals(
            CustomerOrderAction.LOOKING_FOR_DELIVERER,
            CustomerOrderPolicy.nextExplanation(
                OrderType.DELIVERY,
                OrderStatus.READY,
                PaymentStatus.PAID,
                delivererClaimed = false
            )
        )
        assertEquals(
            CustomerOrderAction.CALL_DELIVERER,
            CustomerOrderPolicy.nextExplanation(
                OrderType.DELIVERY,
                OrderStatus.READY,
                PaymentStatus.PAID,
                delivererClaimed = true
            )
        )
        assertEquals(
            CustomerOrderAction.PAY_NOW,
            CustomerOrderPolicy.nextExplanation(
                OrderType.DELIVERY,
                OrderStatus.PREPARING,
                PaymentStatus.AWAITING_PAYMENT,
                delivererClaimed = false
            )
        )
    }

    @Test
    fun deliveredResultRequiresAValidArrivalForRating() {
        assertEquals(
            CustomerDeliveryResultState.DELIVERED_WITH_RATING,
            CustomerOrderPolicy.deliveryResult(
                OrderStatus.DELIVERED,
                pickedUpAtMillis = 1_000L,
                arrivedAtMillis = 11 * 60_000L
            )
        )
        assertEquals(
            CustomerDeliveryResultState.DELIVERED_WITHOUT_RATING,
            CustomerOrderPolicy.deliveryResult(
                OrderStatus.DELIVERED,
                pickedUpAtMillis = 1_000L,
                arrivedAtMillis = null
            )
        )
        assertEquals(
            CustomerDeliveryResultState.NOT_DELIVERED,
            CustomerOrderPolicy.deliveryResult(
                OrderStatus.PICKED_UP,
                pickedUpAtMillis = 1_000L,
                arrivedAtMillis = 11 * 60_000L
            )
        )
    }

    @Test
    fun cancellationIsAvailableOnlyBeforeVendorAcceptance() {
        assertTrue(CustomerOrderPolicy.canCancel(OrderStatus.PLACED))
        assertFalse(CustomerOrderPolicy.canCancel(OrderStatus.ACCEPTED))
        assertFalse(CustomerOrderPolicy.canCancel(OrderStatus.READY))
        assertFalse(CustomerOrderPolicy.canCancel(OrderStatus.DELIVERED))
    }
}
