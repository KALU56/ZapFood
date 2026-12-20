package com.example.food.domain.util

import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class VendorSpendingSummary(
    val vendorId: String,
    val vendorName: String,
    val orderCount: Int,
    val foodSpent: Double,
    val deliveryFees: Double,
    val totalSpent: Double
)

data class MonthlyStatement(
    val year: Int,
    val month: Int,
    val totalFoodSpent: Double,
    val totalDeliveryFees: Double,
    val orderCount: Int,
    val orders: List<Order>,
    val vendorBreakdown: List<VendorSpendingSummary>
) {
    val grandTotal: Double get() = totalFoodSpent + totalDeliveryFees
}

object MonthlySpendingCalculator {
    private val countedStatuses = setOf(OrderStatus.COMPLETED, OrderStatus.DELIVERED)

    fun calculate(orders: List<Order>, year: Int, month: Int, timeZone: TimeZone = TimeZone.getDefault()): MonthlyStatement {
        val cal = Calendar.getInstance(timeZone)
        val filtered = orders.filter {
            it.status in countedStatuses && run {
                cal.timeInMillis = it.createdAt
                cal.get(Calendar.YEAR) == year && (cal.get(Calendar.MONTH) + 1) == month
            }
        }.sortedByDescending { it.createdAt }

        val breakdown = filtered.groupBy { it.vendorId.ifBlank { it.businessName } }.map { (key, list) ->
            val food = list.sumOf { it.foodTotal }
            val delivery = list.sumOf { it.deliveryFee }
            VendorSpendingSummary(key, list.first().businessName.ifBlank { "Unknown Vendor" }, list.size, food, delivery, food + delivery)
        }.sortedByDescending { it.totalSpent }

        return MonthlyStatement(
            year, month,
            filtered.sumOf { it.foodTotal },
            filtered.sumOf { it.deliveryFee },
            filtered.size, filtered, breakdown
        )
    }

    fun formatMonthLabel(year: Int, month: Int, locale: Locale = Locale.getDefault(), timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone).apply { clear(); set(year, month - 1, 1) }
        return SimpleDateFormat("MMMM yyyy", locale).apply { this.timeZone = timeZone }.format(cal.time)
    }

    fun formatShareText(statement: MonthlyStatement, locale: Locale = Locale.getDefault(), timeZone: TimeZone = TimeZone.getDefault()): String {
        val label = formatMonthLabel(statement.year, statement.month, locale, timeZone)
        if (statement.orderCount == 0) return "ZapFood Monthly Statement - $label\nNo orders this month."

        val dateFmt = SimpleDateFormat("MMM d", locale).apply { this.timeZone = timeZone }
        val fmt = { v: Double -> String.format(locale, "%.2f", v) }
        return buildString {
            appendLine("ZapFood Monthly Statement - $label")
            appendLine("Orders: ${statement.orderCount}")
            appendLine("Food Spent: ETB ${fmt(statement.totalFoodSpent)}")
            appendLine("Delivery Fees: ETB ${fmt(statement.totalDeliveryFees)}")
            appendLine("Total: ETB ${fmt(statement.grandTotal)}")
            appendLine("\nBy vendor:")
            statement.vendorBreakdown.forEach { appendLine("- ${it.vendorName}: ${it.orderCount} order(s), ETB ${fmt(it.totalSpent)}") }
            appendLine("\nOrders:")
            statement.orders.forEach { appendLine("- ${dateFmt.format(Date(it.createdAt))} | ${it.businessName.ifBlank { "Vendor" }} | ETB ${fmt(it.foodTotal + it.deliveryFee)}") }
        }.trimEnd()
    }
}
