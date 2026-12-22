package com.example.food.data.model

object DeliveryBoardPolicy {
    fun visibleOpenOrders(
        orders: List<Order>,
        userId: String,
        deliveryGender: String
    ): List<Order> =
        orders.filter { order ->
            order.customerId != userId &&
                order.type == OrderType.DELIVERY &&
                order.delivererId.isBlank() &&
                order.status == OrderStatus.READY &&
                order.paymentStatus == PaymentStatus.PAID &&
                (order.dropOffGroup != "FEMALE_DORM" || deliveryGender == "FEMALE")
        }
}
