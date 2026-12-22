package com.example.food.domain.util

import com.example.food.core.DropOffPoints
import com.example.food.data.model.Order
import com.example.food.data.model.OrderType

/**
 * OrderTypeResolver
 *
 * Validates and resolves type-specific constraints for each order type.
 * Validates only the information required by each order type.
 */
object OrderTypeResolver {

    sealed class ValidationResult {
        object Valid : ValidationResult()
        data class Invalid(val reason: String) : ValidationResult()
    }

    /**
     * Validates that the required type-specific information is populated
     * for the given order's [OrderType].
     */
    fun validate(order: Order): ValidationResult {
        return when (order.type) {
            OrderType.DELIVERY -> {
                if (!DropOffPoints.isValid(order.dropOffKey, order.dropOffGroup)) {
                    ValidationResult.Invalid("Delivery order requires a valid drop-off point.")
                } else ValidationResult.Valid
            }
            OrderType.TAKEAWAY -> {
                ValidationResult.Valid
            }
            OrderType.ONSITE -> {
                if (order.tableNote.isBlank()) {
                    ValidationResult.Invalid("On-site orders require a table or seat note.")
                } else {
                    ValidationResult.Valid
                }
            }
        }
    }

    /**
     * Returns a human-readable label for a given [OrderType].
     */
    fun labelFor(type: OrderType): String = when (type) {
        OrderType.DELIVERY -> "Delivery"
        OrderType.TAKEAWAY -> "Takeaway"
        OrderType.ONSITE  -> "On-site"
    }

    /**
     * Returns true if the order requires a delivery fee to be applied.
     */
    fun requiresDeliveryFee(type: OrderType): Boolean = type == OrderType.DELIVERY

}
