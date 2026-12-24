package com.example.food.data.model

enum class DeliveryArrivalCardState {
    BEFORE_PICKUP,
    ON_THE_WAY,
    ARRIVED,
    DELIVERED
}

object DeliveryArrivalCardPolicy {
    fun state(status: OrderStatus, arrivedAtPresent: Boolean): DeliveryArrivalCardState =
        when {
            status == OrderStatus.DELIVERED -> DeliveryArrivalCardState.DELIVERED
            status == OrderStatus.PICKED_UP && arrivedAtPresent -> DeliveryArrivalCardState.ARRIVED
            status == OrderStatus.PICKED_UP -> DeliveryArrivalCardState.ON_THE_WAY
            else -> DeliveryArrivalCardState.BEFORE_PICKUP
        }
}
