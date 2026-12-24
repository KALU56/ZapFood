package com.example.food.domain.util

import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class VendorFeeCalculatorTest {
    private val dayMs = 24L * 60L * 60L * 1000L

    @Test
    fun `calculates 2 percent fee and 30 day countdown from approvedAt`() {
        val approvedAt = 1_000_000L
        val now = approvedAt + 10 * dayMs
        val orders = listOf(
            Order(orderId = "1", foodTotal = 30000.0, status = OrderStatus.DELIVERED, createdAt = approvedAt + 2 * dayMs),
            Order(orderId = "2", foodTotal = 20000.0, status = OrderStatus.COMPLETED, createdAt = approvedAt + 5 * dayMs),
            Order(orderId = "3", foodTotal = 5000.0, status = OrderStatus.CANCELLED, createdAt = approvedAt + 6 * dayMs),
            Order(orderId = "4", foodTotal = 10000.0, status = OrderStatus.DELIVERED, createdAt = approvedAt - dayMs)
        )

        val cycle = VendorFeeCalculator.calculate(orders, approvedAt, createdAt = 0L, feeRate = 0.02, now = now)

        assertEquals(0, cycle.cycleIndex)
        assertEquals(20, cycle.daysRemaining)
        assertEquals(50000.0, cycle.totalSales, 0.001)
        assertEquals(1000.0, cycle.feeAmount, 0.001)
    }

    @Test
    fun `rolls into next 30 day cycle after day 30`() {
        val approvedAt = 1_000_000L
        val now = approvedAt + 35 * dayMs
        val orders = listOf(
            Order(orderId = "1", foodTotal = 50000.0, status = OrderStatus.DELIVERED, createdAt = approvedAt + 10 * dayMs),
            Order(orderId = "2", foodTotal = 10000.0, status = OrderStatus.DELIVERED, createdAt = approvedAt + 32 * dayMs)
        )

        val cycle = VendorFeeCalculator.calculate(orders, approvedAt, createdAt = 0L, feeRate = 0.02, now = now)

        assertEquals(1, cycle.cycleIndex)
        assertEquals(25, cycle.daysRemaining)
        assertEquals(10000.0, cycle.totalSales, 0.001)
        assertEquals(200.0, cycle.feeAmount, 0.001)
    }
}
