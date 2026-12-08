package com.example.food.data.model

enum class DeliveryStatus {
    IDLE,
    OPEN,
    OFFERED,
    ACCEPTED,
    PICKED_UP,
    NEARBY,
    DELIVERED,
    CANCELLED,
    EXPIRED;

    fun canTransitionTo(next: DeliveryStatus): Boolean {
        if (this == next) return true
        return when (this) {
            OPEN -> next == OFFERED || next == ACCEPTED || next == CANCELLED
            OFFERED -> next == ACCEPTED || next == OPEN || next == EXPIRED || next == CANCELLED
            EXPIRED -> next == OPEN
            ACCEPTED -> next == PICKED_UP || next == CANCELLED
            PICKED_UP -> next == DELIVERED || next == NEARBY
            NEARBY -> next == DELIVERED
            IDLE -> next == OPEN || next == ACCEPTED
            DELIVERED -> false
            CANCELLED -> false
        }
    }
}
