package com.example.food.domain.manager

import com.example.food.data.model.Order

/**
 * Tracks order snapshots and emits role-specific local notifications only after
 * the initial snapshot has established a baseline.
 */
class OrderStatusChangeDetector(
    private val role: NotificationViewerRole = NotificationViewerRole.CUSTOMER
) {
    private var initialized = false
    private val lastKnownOrders = mutableMapOf<String, Order>()

    fun onOrdersSnapshot(orders: List<Order>): List<LocalOrderNotification> {
        if (!initialized) {
            initialized = true
            orders.forEach { order ->
                lastKnownOrders[order.orderId] = order
            }
            return emptyList()
        }

        val notifications = orders.mapNotNull { order ->
            val previous = lastKnownOrders[order.orderId]
            lastKnownOrders[order.orderId] = order
            OrderNotificationPolicy.notification(
                previous = previous,
                current = order,
                role = role,
                isNewOrder = previous == null
            )
        }
        val currentIds = orders.mapTo(mutableSetOf()) { it.orderId }
        lastKnownOrders.keys.retainAll(currentIds)
        return notifications
    }

    fun reset() {
        initialized = false
        lastKnownOrders.clear()
    }
}
