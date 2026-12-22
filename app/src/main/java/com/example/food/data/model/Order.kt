package com.example.food.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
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
    val problemReported: Boolean? = false,
    val problemReason: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class DeliveryContact(
    val phone: String = "",
    val room: String = "",
    val note: String = ""
)

fun DocumentSnapshot.toSafeOrder(): Order {
    val rawPickedUp = get("pickedUpAt")
    val pickedUpAtTimestamp = when (rawPickedUp) {
        is Timestamp -> rawPickedUp
        is Long -> Timestamp(rawPickedUp / 1000, 0)
        is Number -> Timestamp(rawPickedUp.toLong() / 1000, 0)
        else -> null
    }

    val rawArrived = get("arrivedAt")
    val arrivedAtTimestamp = when (rawArrived) {
        is Timestamp -> rawArrived
        is Long -> Timestamp(rawArrived / 1000, 0)
        is Number -> Timestamp(rawArrived.toLong() / 1000, 0)
        else -> null
    }

    val rawDelivered = get("deliveredAt")
    val deliveredAtTimestamp = when (rawDelivered) {
        is Timestamp -> rawDelivered
        is Long -> Timestamp(rawDelivered / 1000, 0)
        is Number -> Timestamp(rawDelivered.toLong() / 1000, 0)
        else -> null
    }

    val itemsList = (get("items") as? List<*>)?.mapNotNull { itemMap ->
        (itemMap as? Map<*, *>)?.let { map ->
            OrderItem(
                mealId = map["mealId"] as? String ?: "",
                name = map["name"] as? String ?: "",
                price = (map["price"] as? Number)?.toDouble() ?: 0.0,
                quantity = (map["quantity"] as? Number)?.toInt() ?: 1,
                category = map["category"] as? String ?: "GENERAL",
                fastingFriendly = map["fastingFriendly"] as? Boolean ?: false
            )
        }
    } ?: emptyList()

    return Order(
        orderId = getString("orderId") ?: id,
        customerId = getString("customerId") ?: "",
        customerName = getString("customerName") ?: "",
        vendorId = getString("vendorId") ?: "",
        businessName = getString("businessName") ?: "",
        items = itemsList,
        foodTotal = getDouble("foodTotal") ?: 0.0,
        deliveryFee = getDouble("deliveryFee") ?: 0.0,
        total = getDouble("total") ?: 0.0,
        type = getString("type")?.let { runCatching { OrderType.valueOf(it) }.getOrNull() } ?: OrderType.TAKEAWAY,
        dropOffKey = getString("dropOffKey") ?: "",
        dropOffGroup = getString("dropOffGroup") ?: "",
        tableNote = getString("tableNote") ?: "",
        paymentType = getString("paymentType")?.let { runCatching { PaymentType.valueOf(it) }.getOrNull() } ?: PaymentType.CASH,
        paymentBank = getString("paymentBank"),
        paymentRef = getString("paymentRef"),
        paymentExtra = getString("paymentExtra"),
        paymentStatus = getString("paymentStatus")?.let { runCatching { PaymentStatus.valueOf(it) }.getOrNull() } ?: PaymentStatus.NOT_REQUIRED,
        status = getString("status")?.let { runCatching { OrderStatus.valueOf(it) }.getOrNull() } ?: OrderStatus.PLACED,
        delivererId = getString("delivererId") ?: "",
        delivererName = getString("delivererName") ?: "",
        delivererPhone = getString("delivererPhone") ?: "",
        pickedUpAt = pickedUpAtTimestamp,
        arrivedAt = arrivedAtTimestamp,
        deliveredAt = deliveredAtTimestamp,
        problemReported = getBoolean("problemReported") ?: false,
        problemReason = getString("problemReason"),
        createdAt = getLong("createdAt") ?: System.currentTimeMillis()
    )
}
