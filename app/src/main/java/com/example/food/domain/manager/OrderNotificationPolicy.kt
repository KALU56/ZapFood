package com.example.food.domain.manager

import com.example.food.core.DropOffPoints
import com.example.food.data.model.DeliveryAreaFilterPolicy
import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import com.example.food.data.model.OrderType
import com.example.food.data.model.PaymentStatus
import com.example.food.data.model.PaymentType

enum class NotificationViewerRole {
    CUSTOMER, VENDOR, DELIVERER
}

enum class OrderNotificationKind {
    ORDER_ACCEPTED,
    ORDER_REJECTED,
    ORDER_PREPARING,
    ORDER_READY_PAY,
    ORDER_READY,
    PAYMENT_CONFIRMED,
    PAYMENT_REJECTED,
    ORDER_PICKED_UP,
    DELIVERER_ARRIVED,
    ORDER_DELIVERED,
    ORDER_CANCELLED,
    NEW_ORDER,
    PAYMENT_REFERENCE_SUBMITTED,
    DELIVERER_CLAIMED,
    NEW_DELIVERY
}

data class LocalOrderNotification(
    val orderId: String,
    val kind: OrderNotificationKind,
    val dropOffPoint: String = "",
    val vendorName: String = "",
    val stateKey: String
) {
    val deduplicationKey: String
        get() = "$orderId:$stateKey:${kind.name}"
}

object OrderNotificationPolicy {
    fun notification(
        previous: Order?,
        current: Order,
        role: NotificationViewerRole,
        isNewOrder: Boolean = false
    ): LocalOrderNotification? = when (role) {
        NotificationViewerRole.CUSTOMER -> customerNotification(previous, current)
        NotificationViewerRole.VENDOR -> vendorNotification(previous, current, isNewOrder)
        NotificationViewerRole.DELIVERER ->
            delivererNotification(previous, current, isNewOrder)
    }

    private fun customerNotification(
        previous: Order?,
        current: Order
    ): LocalOrderNotification? {
        if (previous == null) return null

        val kind = when {
            previous.paymentStatus != current.paymentStatus &&
                current.paymentStatus == PaymentStatus.PAID ->
                OrderNotificationKind.PAYMENT_CONFIRMED
            previous.paymentStatus != current.paymentStatus &&
                current.paymentStatus == PaymentStatus.FAILED ->
                OrderNotificationKind.PAYMENT_REJECTED
            previous.arrivedAt == null && current.arrivedAt != null ->
                OrderNotificationKind.DELIVERER_ARRIVED
            previous.status != current.status -> when (current.status) {
                OrderStatus.ACCEPTED -> OrderNotificationKind.ORDER_ACCEPTED
                OrderStatus.REJECTED -> OrderNotificationKind.ORDER_REJECTED
                OrderStatus.PREPARING -> OrderNotificationKind.ORDER_PREPARING
                OrderStatus.READY -> if (
                    current.paymentType == PaymentType.TRANSFER &&
                    current.paymentStatus != PaymentStatus.PAID
                ) {
                    OrderNotificationKind.ORDER_READY_PAY
                } else {
                    OrderNotificationKind.ORDER_READY
                }
                OrderStatus.PICKED_UP -> OrderNotificationKind.ORDER_PICKED_UP
                OrderStatus.DELIVERED -> OrderNotificationKind.ORDER_DELIVERED
                OrderStatus.CANCELLED -> OrderNotificationKind.ORDER_CANCELLED
                else -> null
            }
            else -> null
        } ?: return null

        return current.notification(
            kind = kind,
            dropOffPoint = if (kind == OrderNotificationKind.DELIVERER_ARRIVED) {
                DropOffPoints.displayNameForKey(current.dropOffKey)
            } else {
                ""
            }
        )
    }

    private fun vendorNotification(
        previous: Order?,
        current: Order,
        isNewOrder: Boolean
    ): LocalOrderNotification? {
        val kind = when {
            previous == null && isNewOrder && current.status == OrderStatus.PLACED ->
                OrderNotificationKind.NEW_ORDER
            previous == null -> null
            previous.paymentStatus != PaymentStatus.PENDING_CHECK &&
                current.paymentStatus == PaymentStatus.PENDING_CHECK &&
                previous.paymentRef != current.paymentRef ->
                OrderNotificationKind.PAYMENT_REFERENCE_SUBMITTED
            previous.delivererId.isBlank() && current.delivererId.isNotBlank() ->
                OrderNotificationKind.DELIVERER_CLAIMED
            else -> null
        } ?: return null

        return current.notification(kind)
    }

    private fun delivererNotification(
        previous: Order?,
        current: Order,
        isNewOrder: Boolean
    ): LocalOrderNotification? {
        val wasClaimable = previous?.let(::isClaimableDelivery) == true
        if (wasClaimable || !isClaimableDelivery(current) || (previous == null && !isNewOrder)) {
            return null
        }
        return current.notification(
            kind = OrderNotificationKind.NEW_DELIVERY,
            dropOffPoint = DropOffPoints.displayNameForKey(current.dropOffKey)
        )
    }

    private fun isClaimableDelivery(order: Order): Boolean =
        order.type == OrderType.DELIVERY &&
            order.status == OrderStatus.READY &&
            order.paymentStatus == PaymentStatus.PAID &&
            order.delivererId.isBlank()

    private fun Order.notification(
        kind: OrderNotificationKind,
        dropOffPoint: String = ""
    ) = LocalOrderNotification(
        orderId = orderId,
        kind = kind,
        dropOffPoint = dropOffPoint,
        vendorName = businessName.ifBlank { "the vendor" },
        stateKey = "${status.name}:${paymentStatus.name}:${arrivedAt?.seconds ?: 0L}"
    )
}

class NotificationDeduplicator(
    initialKeys: Collection<String> = emptyList(),
    private val maximumKeys: Int = 200
) {
    private val keys = LinkedHashSet(initialKeys)

    fun markIfNew(key: String): Boolean {
        if (!keys.add(key)) return false
        while (keys.size > maximumKeys) {
            keys.remove(keys.first())
        }
        return true
    }

    fun snapshot(): Set<String> = keys.toSet()
}

object DelivererNotificationPolicy {
    fun shouldNotify(
        enabled: Boolean,
        order: Order,
        userId: String,
        deliveryGender: String,
        areaFilters: Set<String>,
        alreadySeen: Boolean
    ): Boolean = enabled &&
        !alreadySeen &&
        order.type == OrderType.DELIVERY &&
        order.status == OrderStatus.READY &&
        order.paymentStatus == PaymentStatus.PAID &&
        order.delivererId.isBlank() &&
        order.customerId != userId &&
        (order.dropOffGroup != "FEMALE_DORM" || deliveryGender == "FEMALE") &&
        DeliveryAreaFilterPolicy.matches(order, areaFilters)
}

class NewDeliverySnapshotDetector {
    private var initialized = false
    private val knownOrderIds = mutableSetOf<String>()

    fun onSnapshot(orders: List<Order>): List<Order> {
        val currentIds = orders.mapTo(mutableSetOf()) { it.orderId }
        if (!initialized) {
            initialized = true
            knownOrderIds.clear()
            knownOrderIds.addAll(currentIds)
            return emptyList()
        }

        val newlyVisible = orders.filter { it.orderId !in knownOrderIds }
        knownOrderIds.clear()
        knownOrderIds.addAll(currentIds)
        return newlyVisible
    }

    fun reset() {
        initialized = false
        knownOrderIds.clear()
    }
}
