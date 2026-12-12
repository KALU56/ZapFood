package com.example.food.domain.manager

import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus

/**
 * Tracks a customer's orders across Firestore snapshots and returns only orders
 * whose status changed after initial load, deduplicating repeated emissions.
 */
class OrderStatusChangeDetector {
    private var initialized = false
    private val lastKnownStatuses = mutableMapOf<String, OrderStatus>()
    private val notifiedTransitions = mutableSetOf<String>()

    fun onOrdersSnapshot(orders: List<Order>): List<Order> {
        if (!initialized) {
            initialized = true
            orders.forEach { order ->
                lastKnownStatuses[order.orderId] = order.status
            }
            return emptyList()
        }

        val changed = mutableListOf<Order>()
        orders.forEach { order ->
            val previousStatus = lastKnownStatuses[order.orderId]
            lastKnownStatuses[order.orderId] = order.status
            if (previousStatus != null && previousStatus != order.status) {
                val key = "${order.orderId}:${order.status.name}"
                if (notifiedTransitions.add(key)) {
                    changed += order
                }
            }
        }
        return changed
    }

    fun reset() {
        initialized = false
        lastKnownStatuses.clear()
        notifiedTransitions.clear()
    }
}
