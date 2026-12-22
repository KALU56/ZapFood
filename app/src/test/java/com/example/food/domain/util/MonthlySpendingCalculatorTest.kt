package com.example.food.domain.util

import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class MonthlySpendingCalculatorTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun epoch(year: Int, month: Int, day: Int, hour: Int = 12): Long {
        return Calendar.getInstance(utc).apply {
            clear()
            set(year, month - 1, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun makeOrder(
        id: String,
        vendorId: String,
        businessName: String,
        foodTotal: Double,
        deliveryFee: Double,
        status: OrderStatus,
        createdAt: Long
    ) = Order(
        orderId = id,
        vendorId = vendorId,
        businessName = businessName,
        foodTotal = foodTotal,
        deliveryFee = deliveryFee,
        total = foodTotal + deliveryFee,
        status = status,
        createdAt = createdAt
    )

    @Test
    fun `filters by month and counts only COMPLETED and DELIVERED orders`() {
        val orders = listOf(
            makeOrder("o1", "v1", "Kategna", 250.0, 30.0, OrderStatus.DELIVERED, epoch(2026, 12, 5)),
            makeOrder("o2", "v1", "Kategna", 150.0, 0.0, OrderStatus.COMPLETED, epoch(2026, 12, 20)),
            makeOrder("o3", "v2", "Tomoca", 90.0, 20.0, OrderStatus.CANCELLED, epoch(2026, 12, 10)),
            makeOrder("o4", "v2", "Tomoca", 110.0, 25.0, OrderStatus.REJECTED, epoch(2026, 12, 11)),
            makeOrder("o5", "v2", "Tomoca", 200.0, 25.0, OrderStatus.PLACED, epoch(2026, 12, 12)),
            makeOrder("o6", "v1", "Kategna", 300.0, 40.0, OrderStatus.DELIVERED, epoch(2026, 11, 30, 23)),
            makeOrder("o7", "v2", "Tomoca", 120.0, 15.0, OrderStatus.COMPLETED, epoch(2027, 1, 1, 0))
        )

        val statement = MonthlySpendingCalculator.calculate(orders, year = 2026, month = 12, timeZone = utc)

        assertEquals(2, statement.orderCount)
        assertEquals(400.0, statement.totalFoodSpent, 0.001)
        assertEquals(30.0, statement.totalDeliveryFees, 0.001)
        assertEquals(430.0, statement.grandTotal, 0.001)
        assertEquals(listOf("o2", "o1"), statement.orders.map { it.orderId })
    }

    @Test
    fun `aggregates vendor breakdown sorted by highest spend`() {
        val orders = listOf(
            makeOrder("o1", "v1", "Kategna", 100.0, 20.0, OrderStatus.DELIVERED, epoch(2026, 12, 1)),
            makeOrder("o2", "v2", "Tomoca", 300.0, 50.0, OrderStatus.COMPLETED, epoch(2026, 12, 2)),
            makeOrder("o3", "v1", "Kategna", 150.0, 0.0, OrderStatus.COMPLETED, epoch(2026, 12, 3))
        )

        val statement = MonthlySpendingCalculator.calculate(orders, year = 2026, month = 12, timeZone = utc)

        assertEquals(2, statement.vendorBreakdown.size)
        val first = statement.vendorBreakdown[0]
        assertEquals("v2", first.vendorId)
        assertEquals("Tomoca", first.vendorName)
        assertEquals(1, first.orderCount)
        assertEquals(350.0, first.totalSpent, 0.001)

        val second = statement.vendorBreakdown[1]
        assertEquals("v1", second.vendorId)
        assertEquals("Kategna", second.vendorName)
        assertEquals(2, second.orderCount)
        assertEquals(270.0, second.totalSpent, 0.001)
    }

    @Test
    fun `returns zero totals and empty lists when month has no matching orders`() {
        val orders = listOf(
            makeOrder("o1", "v1", "Kategna", 250.0, 30.0, OrderStatus.CANCELLED, epoch(2026, 12, 5))
        )

        val statement = MonthlySpendingCalculator.calculate(orders, year = 2026, month = 12, timeZone = utc)

        assertEquals(0, statement.orderCount)
        assertEquals(0.0, statement.totalFoodSpent, 0.001)
        assertEquals(0.0, statement.totalDeliveryFees, 0.001)
        assertTrue(statement.orders.isEmpty())
        assertTrue(statement.vendorBreakdown.isEmpty())

        val shareText = MonthlySpendingCalculator.formatShareText(statement, Locale.US, utc)
        assertTrue(shareText.contains("December 2026"))
        assertTrue(shareText.contains("No orders this month."))
    }

    @Test
    fun `formatShareText includes totals, vendors, and orders`() {
        val orders = listOf(
            makeOrder("o1", "v1", "Kategna", 250.0, 30.0, OrderStatus.DELIVERED, epoch(2026, 12, 5))
        )
        val statement = MonthlySpendingCalculator.calculate(orders, year = 2026, month = 12, timeZone = utc)

        val shareText = MonthlySpendingCalculator.formatShareText(statement, Locale.US, utc)

        assertTrue(shareText.contains("December 2026"))
        assertTrue(shareText.contains("Food Spent: ETB 250.00"))
        assertTrue(shareText.contains("Delivery Fees: ETB 30.00"))
        assertTrue(shareText.contains("Kategna"))
    }
}
