package com.example.food.data.model

object OrderStatusTransition {
    fun canReview(order: Order): Boolean =
        (order.status == OrderStatus.COMPLETED &&
            order.type in setOf(OrderType.TAKEAWAY, OrderType.ONSITE)) ||
            (order.status == OrderStatus.DELIVERED && order.type == OrderType.DELIVERY)

    fun isAllowed(
        from: OrderStatus,
        to: OrderStatus,
        actor: OrderActor,
        type: OrderType,
        paymentType: PaymentType,
        paymentStatus: PaymentStatus
    ): Boolean = when (actor) {
        OrderActor.CUSTOMER ->
            from == OrderStatus.PLACED && to == OrderStatus.CANCELLED
        OrderActor.VENDOR -> when (from) {
            OrderStatus.PLACED ->
                to == OrderStatus.ACCEPTED || to == OrderStatus.REJECTED
            OrderStatus.ACCEPTED -> to == OrderStatus.PREPARING
            OrderStatus.PREPARING -> to == OrderStatus.READY
            OrderStatus.READY -> to == OrderStatus.COMPLETED &&
                type in setOf(OrderType.TAKEAWAY, OrderType.ONSITE) &&
                (paymentType != PaymentType.TRANSFER || paymentStatus == PaymentStatus.PAID)
            else -> false
        }
        OrderActor.DELIVERER -> when (from) {
            OrderStatus.READY -> to == OrderStatus.PICKED_UP &&
                type == OrderType.DELIVERY &&
                (paymentType != PaymentType.TRANSFER || paymentStatus == PaymentStatus.PAID)
            OrderStatus.PICKED_UP -> to == OrderStatus.DELIVERED && type == OrderType.DELIVERY
            else -> false
        }
    }
}
