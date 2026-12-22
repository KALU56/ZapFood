package com.example.food.domain.manager

data class DeliveryEarnings(
    val completedCount: Int,
    val totalEarned: Double
)

object DeliveryEarningsCalculator {
    fun calculate(completedCount: Int): DeliveryEarnings {
        require(completedCount >= 0) { "Completed delivery count cannot be negative." }
        return DeliveryEarnings(
            completedCount = completedCount,
            totalEarned = completedCount * PricingEngine.DELIVERY_FEE
        )
    }
}
