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
            paymentStatus = PaymentStatus.PAID,
            dropOffGroup = "MALE_DORM"
        )
        val femaleDormDelivery = openDelivery.copy(orderId = "femaleDorm", dropOffGroup = "FEMALE_DORM")
        val ownOrder = openDelivery.copy(orderId = "own", customerId = "signed-in")
        val takeaway = openDelivery.copy(orderId = "takeaway", type = OrderType.TAKEAWAY, status = OrderStatus.READY, paymentStatus = PaymentStatus.PAID)
        val claimed = openDelivery.copy(orderId = "claimed", delivererId = "another-deliverer")
        val notOpen = openDelivery.copy(orderId = "placed", status = OrderStatus.PLACED, paymentStatus = PaymentStatus.AWAITING_PAYMENT)

        assertEquals(
            listOf(openDelivery),
            DeliveryBoardPolicy.visibleOpenOrders(
                listOf(openDelivery, femaleDormDelivery, ownOrder, takeaway, claimed, notOpen),
                "signed-in",
                "MALE"
            )
        )
        assertEquals(
            listOf(openDelivery, femaleDormDelivery),
            DeliveryBoardPolicy.visibleOpenOrders(
                listOf(openDelivery, femaleDormDelivery),
                "signed-in",
                "FEMALE"
            )
        )
    }

    @Test
    fun femaleDormClaimsRequireFemaleDeliveryGender() {
        val femaleDormOrder = Order(
            customerId = "customer",
            type = OrderType.DELIVERY,
            status = OrderStatus.READY,
            paymentStatus = PaymentStatus.PAID,
            dropOffGroup = "FEMALE_DORM"
        )
        assertFalse(
            DeliveryClaimPolicy.canClaim(
                femaleDormOrder,
                "deliverer",
                "approved",
                "MALE"
            )
        )
        assertTrue(
            DeliveryClaimPolicy.canClaim(
                femaleDormOrder,
                "deliverer",
                "approved",
                "FEMALE"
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
