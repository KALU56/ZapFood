package com.example.food.data.model

import com.example.food.domain.manager.DeliveryEarningsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeliveryFeatureTest {
    @Test
    fun applicationRequiresEveryField() {
        val valid = DeliveryApplicationForm(
            studentId = "DBU-123",
            nationalId = "ID-456",
            department = "Engineering",
            phoneNumber = "0911000000"
        )
        assertTrue(valid.isValid())
        assertFalse(valid.copy(studentId = " ").isValid())
        assertFalse(valid.copy(nationalId = "").isValid())
        assertFalse(valid.copy(department = " ").isValid())
        assertFalse(valid.copy(phoneNumber = "").isValid())
    }

    @Test
    fun boardExcludesOwnOrdersAndAnythingNotOpenForDelivery() {
        val openDelivery = Order(
            orderId = "open",
            customerId = "another-student",
            type = OrderType.DELIVERY,
            status = OrderStatus.READY,
            paymentStatus = PaymentStatus.PAID
        )
        val ownOrder = openDelivery.copy(orderId = "own", customerId = "signed-in")
        val takeaway = openDelivery.copy(orderId = "takeaway", type = OrderType.TAKEAWAY, status = OrderStatus.READY, paymentStatus = PaymentStatus.PAID)
        val claimed = openDelivery.copy(orderId = "claimed", delivererId = "another-deliverer")
        val notOpen = openDelivery.copy(orderId = "placed", status = OrderStatus.PLACED, paymentStatus = PaymentStatus.AWAITING_PAYMENT)

        assertEquals(
            listOf(openDelivery),
            DeliveryBoardPolicy.visibleOpenOrders(
                listOf(openDelivery, ownOrder, takeaway, claimed, notOpen),
                "signed-in"
            )
        )
    }

    @Test
    fun earningsAreFixedAtTwentyBirrPerCompletedDelivery() {
        assertEquals(0.0, DeliveryEarningsCalculator.calculate(0).totalEarned, 0.0)
        val earnings = DeliveryEarningsCalculator.calculate(4)
        assertEquals(4, earnings.completedCount)
        assertEquals(80.0, earnings.totalEarned, 0.0)
    }
}
