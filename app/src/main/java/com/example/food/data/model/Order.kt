package com.example.food.data.model

import com.google.firebase.Timestamp
import java.util.UUID

enum class OrderStatus {
    PLACED,
    ACCEPTED,
    PREPARING,
    READY,
    PICKED_UP,
    DELIVERED,
    COMPLETED,
    CANCELLED,
    REJECTED
}

enum class OrderType {
    TAKEAWAY,
    ONSITE,
    DELIVERY
}

enum class PaymentType {
    CASH,
    TRANSFER
}

enum class PaymentStatus {
    INITIATED,
    AWAITING_PAYMENT,
    NOT_REQUIRED,
    PENDING_CHECK,
    PAID,
    FAILED
}

enum class OrderActor {
    CUSTOMER,
    VENDOR,
    DELIVERER
}

data class OrderItem(
    val mealId: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val quantity: Int = 1,
    val category: String = "GENERAL",
    val fastingFriendly: Boolean = false
)

data class DeliveryDetails(
    val dropOffKey: String = "",
    val dropOffGroup: String = "",
    val room: String = "",
    val note: String = "",
    val contactPhone: String? = null
)

data class DineInDetails(
    val tableNumber: String = ""
)

data class Order(
    val orderId: String = UUID.randomUUID().toString(),
    val customerId: String = "",
    val customerName: String = "",
    val vendorId: String = "",
    val businessName: String = "",
    val items: List<OrderItem> = emptyList(),
    val foodTotal: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val total: Double = 0.0,
    val type: OrderType = OrderType.TAKEAWAY,
    val dropOffKey: String = "",
    val dropOffGroup: String = "",
    val tableNote: String = "",
    val paymentType: PaymentType = PaymentType.CASH,
    val paymentBank: String? = null,
    val paymentRef: String? = null,
    val paymentExtra: String? = null,
    val paymentStatus: PaymentStatus = PaymentStatus.NOT_REQUIRED,
    val status: OrderStatus = OrderStatus.PLACED,
    val delivererId: String = "",
    val delivererName: String = "",
    val delivererPhone: String = "",
    val pickedUpAt: Timestamp? = null,
    val arrivedAt: Timestamp? = null,
    val deliveredAt: Timestamp? = null,
    val problemReported: Boolean = false,
    val problemReason: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class DeliveryContact(
    val phone: String = "",
    val room: String = "",
    val note: String = ""
)
