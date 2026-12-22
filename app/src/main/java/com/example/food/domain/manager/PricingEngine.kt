package com.example.food.domain.manager

import com.example.food.data.model.OrderType

object PricingEngine {
    const val VAT_RATE = 0.0
    const val DELIVERY_FEE = 20.0

    fun calculateSubtotal(items: List<Pair<Double, Int>>): Double {
        return items.sumOf { it.first * it.second }
    }

    fun calculateDeliveryFee(orderType: OrderType): Double {
        return if (orderType == OrderType.DELIVERY) DELIVERY_FEE else 0.0
    }

    fun calculateTax(subtotal: Double): Double {
        return subtotal * VAT_RATE
    }

    fun calculateTotal(subtotal: Double, deliveryFee: Double): Double {
        val calculatedTax = calculateTax(subtotal)
        return subtotal + deliveryFee + calculatedTax
    }
}
