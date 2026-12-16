package com.example.food.data.model

object DeliveryClaimPolicy {
    fun canClaim(order: Order, userId: String, deliveryStatus: String): Boolean =
        deliveryStatus == "approved" &&
            order.type == OrderType.DELIVERY &&
            order.status == OrderStatus.READY &&
            order.paymentStatus == PaymentStatus.PAID &&
            order.delivererId.isBlank() &&
            order.customerId != userId
}
