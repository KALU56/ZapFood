package com.example.food.data.model

/**
 * OrderTimeline — A structured view of the order journey.
 * Wraps the history and provides high-level context for the UI.
 */
data class OrderTimeline(
    val orderId: String,
    val history: List<OrderStatusHistory> = emptyList(),
    val currentStatus: OrderStatus = OrderStatus.PLACED,
    val estimatedDeliveryTime: Long? = null,
    val orderType: OrderType = OrderType.DELIVERY,
    val dropOffKey: String = "",
    val dropOffGroup: String = "",
    val dineInNote: String = "",
    val paymentType: PaymentType = PaymentType.CASH,
    val paymentStatus: PaymentStatus = PaymentStatus.NOT_REQUIRED,
    val paymentBank: String? = null,
    val paymentRef: String? = null,
    val paymentExtra: String? = null,
    val total: Double = 0.0
)
