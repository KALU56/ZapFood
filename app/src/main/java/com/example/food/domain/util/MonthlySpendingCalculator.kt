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

    fun calculate(
        orders: List<Order>,
        year: Int,
        month: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): MonthlyStatement {
        val cal = Calendar.getInstance(timeZone)
        val filtered = orders.filter { order ->
            if (order.status !in countedStatuses) return@filter false
            cal.timeInMillis = order.createdAt
            cal.get(Calendar.YEAR) == year && (cal.get(Calendar.MONTH) + 1) == month
        }.sortedByDescending { it.createdAt }

        val breakdown = filtered
            .groupBy { it.vendorId.ifBlank { it.businessName } }
            .map { (key, list) ->
                val food = list.sumOf { it.foodTotal }
                val delivery = list.sumOf { it.deliveryFee }
                VendorSpendingSummary(
                    vendorId = key,
                    vendorName = list.first().businessName.ifBlank { "Unknown Vendor" },
                    orderCount = list.size,
                    foodSpent = food,
                    deliveryFees = delivery,
                    totalSpent = food + delivery
                )
            }
            .sortedByDescending { it.totalSpent }

        return MonthlyStatement(
            year = year,
            month = month,
            totalFoodSpent = filtered.sumOf { it.foodTotal },
            totalDeliveryFees = filtered.sumOf { it.deliveryFee },
            orderCount = filtered.size,
            orders = filtered,
            vendorBreakdown = breakdown
        )
    }

    fun formatMonthLabel(
        year: Int,
        month: Int,
        locale: Locale = Locale.getDefault(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val cal = Calendar.getInstance(timeZone).apply {
            clear()
            set(year, month - 1, 1)
        }
        return SimpleDateFormat("MMMM yyyy", locale).apply { this.timeZone = timeZone }.format(cal.time)
    }

    fun formatShareText(
        statement: MonthlyStatement,
        locale: Locale = Locale.getDefault(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val monthLabel = formatMonthLabel(statement.year, statement.month, locale, timeZone)
        val dateFmt = SimpleDateFormat("MMM d", locale).apply { this.timeZone = timeZone }
        val fmt = { amount: Double -> String.format(locale, "%.2f", amount) }

        return buildString {
            appendLine("ZapFood Monthly Statement - $monthLabel")
            if (statement.orderCount == 0) {
                appendLine("No orders this month.")
                return@buildString
            }
            appendLine("Orders: ${statement.orderCount}")
            appendLine("Food Spent: ETB ${fmt(statement.totalFoodSpent)}")
            appendLine("Delivery Fees: ETB ${fmt(statement.totalDeliveryFees)}")
            appendLine("Total: ETB ${fmt(statement.grandTotal)}")
            if (statement.vendorBreakdown.isNotEmpty()) {
                appendLine()
                appendLine("By vendor:")
                statement.vendorBreakdown.forEach { v ->
                    appendLine("- ${v.vendorName}: ${v.orderCount} order(s), ETB ${fmt(v.totalSpent)}")
                }
            }
            if (statement.orders.isNotEmpty()) {
                appendLine()
                appendLine("Orders:")
                statement.orders.forEach { o ->
                    val name = o.businessName.ifBlank { "Vendor" }
                    appendLine("- ${dateFmt.format(Date(o.createdAt))} | $name | ETB ${fmt(o.foodTotal + o.deliveryFee)}")
                }
            }
        }.trimEnd()
    }
}
