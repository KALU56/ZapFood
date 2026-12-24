package com.example.food.data.model

object ActiveDeliveryLimit {
    fun hasActiveDelivery(orders: List<Order>, delivererId: String): Boolean =
        delivererId.isNotBlank() && orders.any { order ->
            order.type == OrderType.DELIVERY &&
                order.delivererId == delivererId &&
                order.status in setOf(OrderStatus.READY, OrderStatus.PICKED_UP)
        }

    fun canClaim(orders: List<Order>, delivererId: String): Boolean =
        !hasActiveDelivery(orders, delivererId)
}
