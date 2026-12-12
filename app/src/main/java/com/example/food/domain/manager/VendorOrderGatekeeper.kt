package com.example.food.domain.manager

import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import com.google.firebase.firestore.Query

class VendorOrderGatekeeper {
    /**
     * Legacy query-based filter (kept for backwards compatibility/reference).
     */
    fun filterVendorOrdersQuery(query: Query): Query {
        return query.whereIn("status", listOf(
            OrderStatus.PLACED.name,
            OrderStatus.ACCEPTED.name,
            OrderStatus.PREPARING.name,
            OrderStatus.READY.name,
            OrderStatus.PICKED_UP.name,
            OrderStatus.DELIVERED.name,
            OrderStatus.COMPLETED.name,
            OrderStatus.CANCELLED.name,
            OrderStatus.REJECTED.name
        ))
    }

    /**
     * Robust in-memory filter that does not require any composite Firestore indexes.
     */
    fun filterVendorOrders(orders: List<Order>): List<Order> {
        val allowedStatuses = setOf(
            OrderStatus.PLACED,
            OrderStatus.ACCEPTED,
            OrderStatus.PREPARING,
            OrderStatus.READY,
            OrderStatus.PICKED_UP,
            OrderStatus.DELIVERED,
            OrderStatus.COMPLETED,
            OrderStatus.CANCELLED,
            OrderStatus.REJECTED
        )
        return orders.filter { it.status in allowedStatuses }
    }
}
