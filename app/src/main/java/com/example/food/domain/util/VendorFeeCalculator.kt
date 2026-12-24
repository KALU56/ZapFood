package com.example.food.domain.util

import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import kotlin.math.ceil
import kotlin.math.roundToLong

data class VendorBillingCycle(
    val cycleIndex: Int,
    val cycleStart: Long,
    val cycleEnd: Long,
    val daysRemaining: Int,
    val totalSales: Double,
    val feeRate: Double,
    val feeAmount: Double
)

object VendorFeeCalculator {
    const val CYCLE_DAYS = 30L
    const val CYCLE_MS = CYCLE_DAYS * 24L * 60L * 60L * 1000L
    private val countedStatuses = setOf(OrderStatus.COMPLETED, OrderStatus.DELIVERED)

    fun calculate(
        orders: List<Order>,
        approvedAt: Long?,
        createdAt: Long,
        feeRate: Double = 0.02,
        now: Long = System.currentTimeMillis()
    ): VendorBillingCycle {
        val anchor = when {
            approvedAt != null && approvedAt > 0L -> approvedAt
            createdAt > 0L -> createdAt
            else -> now
        }
        val elapsed = (now - anchor).coerceAtLeast(0L)
        val cycleIndex = (elapsed / CYCLE_MS).toInt()
        val cycleStart = anchor + cycleIndex * CYCLE_MS
        val cycleEnd = cycleStart + CYCLE_MS
        val daysRemaining = ceil((cycleEnd - now).coerceAtLeast(0L) / (24.0 * 60.0 * 60.0 * 1000.0)).toInt()

        val totalSales = orders
            .filter { it.status in countedStatuses && it.createdAt in cycleStart until cycleEnd }
            .sumOf { it.foodTotal }
        val feeAmount = (totalSales * feeRate * 100.0).roundToLong() / 100.0

        return VendorBillingCycle(cycleIndex, cycleStart, cycleEnd, daysRemaining, totalSales, feeRate, feeAmount)
    }
}
