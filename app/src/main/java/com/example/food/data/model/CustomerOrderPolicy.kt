package com.example.food.data.model

import com.example.food.domain.manager.DeliveryRating

enum class CustomerTrackerStep {
    PLACED, ACCEPTED, PREPARING, READY, PICKED_UP, ARRIVED, DELIVERED, COMPLETED
}

enum class CustomerOrderAction {
    NONE, PAY_NOW, WAITING_FOR_PAYMENT_CHECK, RETRY_PAYMENT, LOOKING_FOR_DELIVERER, CALL_DELIVERER
}

enum class CustomerDeliveryResultState {
    NOT_DELIVERED, DELIVERED_WITH_RATING, DELIVERED_WITHOUT_RATING
}

object CustomerOrderPolicy {
    fun trackerSteps(type: OrderType): List<CustomerTrackerStep> =
        if (type == OrderType.DELIVERY) {
            listOf(
                CustomerTrackerStep.PLACED,
                CustomerTrackerStep.ACCEPTED,
                CustomerTrackerStep.PREPARING,
                CustomerTrackerStep.READY,
                CustomerTrackerStep.PICKED_UP,
                CustomerTrackerStep.ARRIVED,
                CustomerTrackerStep.DELIVERED
            )
        } else {
            listOf(
                CustomerTrackerStep.PLACED,
                CustomerTrackerStep.ACCEPTED,
                CustomerTrackerStep.PREPARING,
                CustomerTrackerStep.READY,
                CustomerTrackerStep.COMPLETED
            )
        }

    fun currentStep(
        type: OrderType,
        status: OrderStatus,
        arrivedAtPresent: Boolean
    ): CustomerTrackerStep? = when (status) {
        OrderStatus.PLACED -> CustomerTrackerStep.PLACED
        OrderStatus.ACCEPTED -> CustomerTrackerStep.ACCEPTED
        OrderStatus.PREPARING -> CustomerTrackerStep.PREPARING
        OrderStatus.READY -> CustomerTrackerStep.READY
        OrderStatus.PICKED_UP -> if (type == OrderType.DELIVERY && arrivedAtPresent) {
            CustomerTrackerStep.ARRIVED
        } else if (type == OrderType.DELIVERY) {
            CustomerTrackerStep.PICKED_UP
        } else {
            null
        }
        OrderStatus.DELIVERED -> CustomerTrackerStep.DELIVERED
        OrderStatus.COMPLETED -> if (type != OrderType.DELIVERY) {
            CustomerTrackerStep.COMPLETED
        } else {
            null
        }
        OrderStatus.CANCELLED, OrderStatus.REJECTED -> null
    }

    fun nextExplanation(
        type: OrderType,
        status: OrderStatus,
        paymentStatus: PaymentStatus,
        delivererClaimed: Boolean
    ): CustomerOrderAction = when {
        status != OrderStatus.CANCELLED &&
            status != OrderStatus.REJECTED &&
            paymentStatus in setOf(PaymentStatus.AWAITING_PAYMENT, PaymentStatus.INITIATED) ->
            CustomerOrderAction.PAY_NOW
        paymentStatus == PaymentStatus.PENDING_CHECK ->
            CustomerOrderAction.WAITING_FOR_PAYMENT_CHECK
        status != OrderStatus.CANCELLED &&
            status != OrderStatus.REJECTED &&
            paymentStatus == PaymentStatus.FAILED ->
            CustomerOrderAction.RETRY_PAYMENT
        type == OrderType.DELIVERY &&
            status == OrderStatus.READY &&
            paymentStatus == PaymentStatus.PAID ->
            if (delivererClaimed) CustomerOrderAction.CALL_DELIVERER
            else CustomerOrderAction.LOOKING_FOR_DELIVERER
        else -> CustomerOrderAction.NONE
    }

    fun deliveryResult(
        status: OrderStatus,
        pickedUpAtMillis: Long?,
        arrivedAtMillis: Long?
    ): CustomerDeliveryResultState {
        if (status != OrderStatus.DELIVERED) return CustomerDeliveryResultState.NOT_DELIVERED
        return if (
            pickedUpAtMillis != null &&
            arrivedAtMillis != null &&
            DeliveryRating.calculate(pickedUpAtMillis, arrivedAtMillis) != null
        ) {
            CustomerDeliveryResultState.DELIVERED_WITH_RATING
        } else {
            CustomerDeliveryResultState.DELIVERED_WITHOUT_RATING
        }
    }

    fun canCancel(status: OrderStatus): Boolean = status == OrderStatus.PLACED
}
