package com.example.food.domain.manager

import com.example.food.data.model.OrderType

object PricingEngine {
    // VAT rate is strictly 0% per user instructions
    const val VAT_RATE = 0.0
    const val BASE_DELIVERY_FEE = 50.0
    const val BASE_DINE_IN_FEE = 0.0
    const val BASE_PACKAGING_FEE = 20.0

    fun calculateSubtotal(items: List<Pair<Double, Int>>): Double {
        return items.sumOf { it.first * it.second }
    }

    fun calculateDeliveryFee(orderType: OrderType): Double {
        return if (orderType == OrderType.DELIVERY) BASE_DELIVERY_FEE else 0.0
    }

    fun calculatePackagingFee(orderType: OrderType): Double {
        return if (orderType == OrderType.TAKEAWAY) BASE_PACKAGING_FEE else 0.0
    }

    fun calculateTax(subtotal: Double): Double {
        return subtotal * VAT_RATE
    }

    fun calculateTotal(subtotal: Double, deliveryFee: Double, packagingFee: Double): Double {
        val calculatedTax = calculateTax(subtotal)
        return subtotal + deliveryFee + packagingFee + calculatedTax
    }
}
