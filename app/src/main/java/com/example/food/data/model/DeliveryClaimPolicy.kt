package com.example.food.data.model

object DeliveryClaimPolicy {
    fun canClaim(
        order: Order,
        userId: String,
        deliveryStatus: String,
        deliveryGender: String = "MALE"
    ): Boolean =
        deliveryStatus == "approved" &&
            (order.dropOffGroup != "FEMALE_DORM" || deliveryGender == "FEMALE") &&
            order.type == OrderType.DELIVERY &&
            order.status == OrderStatus.READY &&
            order.paymentStatus == PaymentStatus.PAID &&
            order.delivererId.isBlank() &&
            order.customerId != userId
}
