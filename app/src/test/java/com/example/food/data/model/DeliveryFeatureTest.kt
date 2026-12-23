package com.example.food.data.model

import com.example.food.domain.manager.DeliveryEarningsCalculator
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.util.Date

class DeliveryFeatureTest {
    @Test
    fun appModeNotApprovedAlwaysCustomerAndHidden() {
        val decision = AppModePolicy.resolve(
            currentMode = AppMode.DELIVERY,
            savedMode = AppMode.DELIVERY,
            savedUserId = "student",
            currentUserId = "student",
            deliveryStatus = "pending",
            isActive = true,
            role = UserRole.CUSTOMER
        )
        assertEquals(AppMode.CUSTOMER, decision.mode)
        assertFalse(decision.showSwitch)
    }

    @Test
    fun appModeApprovedActiveRestoresSavedDelivery() {
        val decision = AppModePolicy.resolve(
            currentMode = AppMode.CUSTOMER,
            savedMode = AppMode.DELIVERY,
            savedUserId = "student",
            currentUserId = "student",
            deliveryStatus = "approved",
            isActive = true,
            role = UserRole.CUSTOMER
        )
        assertEquals(AppMode.DELIVERY, decision.mode)
        assertTrue(decision.showSwitch)
    }

    @Test
    fun appModeSavedDeliveryFallsBackWhenInactiveOrApprovalLost() {
        val decision = AppModePolicy.resolve(
            currentMode = AppMode.DELIVERY,
            savedMode = AppMode.DELIVERY,
            savedUserId = "student",
            currentUserId = "student",
            deliveryStatus = "approved",
            isActive = false,
            role = UserRole.CUSTOMER
        )
        assertEquals(AppMode.CUSTOMER, decision.mode)
        assertTrue(decision.leaveDeliveryWithMessage)
    }

    @Test
    fun appModeDifferentUserFallsBackToCustomer() {
        val decision = AppModePolicy.resolve(
            currentMode = AppMode.CUSTOMER,
            savedMode = AppMode.DELIVERY,
            savedUserId = "old-user",
            currentUserId = "new-user",
            deliveryStatus = "approved",
            isActive = true,
            role = UserRole.CUSTOMER
        )
        assertEquals(AppMode.CUSTOMER, decision.mode)
        assertTrue(decision.showSwitch)
    }

    @Test
    fun appModeApprovalRemovedWhileDeliveryRequiresExitMessage() {
        val decision = AppModePolicy.resolve(
            currentMode = AppMode.DELIVERY,
            savedMode = AppMode.DELIVERY,
            savedUserId = "student",
            currentUserId = "student",
            deliveryStatus = "none",
            isActive = true,
            role = UserRole.CUSTOMER
        )
        assertEquals(AppMode.CUSTOMER, decision.mode)
        assertTrue(decision.leaveDeliveryWithMessage)
    }

    @Test
    fun appModeActiveDeliveryBannerOnlyInCustomerMode() {
        assertTrue(AppModePolicy.activeDeliveryBannerFlag(AppMode.CUSTOMER, true))
        assertFalse(AppModePolicy.activeDeliveryBannerFlag(AppMode.DELIVERY, true))
        assertFalse(AppModePolicy.activeDeliveryBannerFlag(AppMode.CUSTOMER, false))
    }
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

    @Test
    fun deliveryPrimaryActionMatchesActorAndOrderState() {
        val readyClaimed = Order(
            type = OrderType.DELIVERY,
            status = OrderStatus.READY,
            paymentType = PaymentType.TRANSFER,
            paymentStatus = PaymentStatus.PAID,
            delivererId = "deliverer"
        )
        assertEquals(
            DeliveryAction.HAND_OVER,
            DeliveryScreenPolicy.primaryAction(readyClaimed, DeliveryActor.VENDOR)
        )
        assertEquals(
            DeliveryAction.CLAIM,
            DeliveryScreenPolicy.primaryAction(
                readyClaimed.copy(delivererId = ""),
                DeliveryActor.DELIVERER
            )
        )
        assertEquals(
            DeliveryAction.NONE,
            DeliveryScreenPolicy.primaryAction(readyClaimed, DeliveryActor.CUSTOMER)
        )
        assertEquals(
            DeliveryAction.ARRIVE,
            DeliveryScreenPolicy.primaryAction(
                readyClaimed.copy(status = OrderStatus.PICKED_UP),
                DeliveryActor.DELIVERER
            )
        )
        assertEquals(
            DeliveryAction.DELIVER,
            DeliveryScreenPolicy.primaryAction(
                readyClaimed.copy(
                    status = OrderStatus.PICKED_UP,
                    arrivedAt = Timestamp(Date(2_000L))
                ),
                DeliveryActor.DELIVERER
            )
        )
        assertEquals(
            DeliveryAction.CANCEL,
            DeliveryScreenPolicy.primaryAction(
                Order(status = OrderStatus.PLACED),
                DeliveryActor.CUSTOMER
            )
        )
    }

    @Test
    fun deliveryTimerUsesTheSpecifiedColorBands() {
        assertEquals(DeliveryTimerBand.GREEN, DeliveryScreenPolicy.timerBand(15 * 60_000L))
        assertEquals(DeliveryTimerBand.YELLOW, DeliveryScreenPolicy.timerBand(15 * 60_000L + 1))
        assertEquals(DeliveryTimerBand.YELLOW, DeliveryScreenPolicy.timerBand(30 * 60_000L))
        assertEquals(DeliveryTimerBand.RED, DeliveryScreenPolicy.timerBand(30 * 60_000L + 1))
    }

    @Test
    fun delivererStepTracksClaimHandoverArrivalAndDelivery() {
        val claimed = Order(type = OrderType.DELIVERY, status = OrderStatus.ACCEPTED)
        assertEquals(DelivererStep.CLAIMED, DeliveryScreenPolicy.delivererStep(claimed))
        assertEquals(
            DelivererStep.WAITING_FOR_VENDOR_HANDOVER,
            DeliveryScreenPolicy.delivererStep(claimed.copy(status = OrderStatus.READY))
        )
        assertEquals(
            DelivererStep.ON_THE_WAY,
            DeliveryScreenPolicy.delivererStep(claimed.copy(status = OrderStatus.PICKED_UP))
        )
        assertEquals(
            DelivererStep.ARRIVED,
            DeliveryScreenPolicy.delivererStep(
                claimed.copy(
                    status = OrderStatus.PICKED_UP,
                    arrivedAt = Timestamp(Date(2_000L))
                )
            )
        )
        assertEquals(
            DelivererStep.DELIVERED,
            DeliveryScreenPolicy.delivererStep(claimed.copy(status = OrderStatus.DELIVERED))
        )
    }

    @Test
    fun monthlyHistoryCalculatesRatingFeesAndMissingArrival() {
        val now = 1_739_606_400_000L
        val month = OrderStatus.DELIVERED
        val valid = Order(
            orderId = "rated",
            status = month,
            createdAt = now,
            pickedUpAt = Timestamp(Date(now - 10 * 60_000L)),
            arrivedAt = Timestamp(Date(now))
        )
        val missingArrival = Order(
            orderId = "missing-arrival",
            status = month,
            createdAt = now - 1_000L,
            pickedUpAt = Timestamp(Date(now - 20 * 60_000L))
        )
        val lateDelivery = Order(
            orderId = "late",
            status = month,
            createdAt = now - 2_000L,
            pickedUpAt = Timestamp(Date(now - 45 * 60_000L)),
            arrivedAt = Timestamp(Date(now))
        )
        val previousMonth = Order(
            orderId = "previous-month",
            status = month,
            createdAt = 1_736_928_000_000L,
            deliveredAt = Timestamp(Date(1_736_928_000_000L))
        )

        val stats = DeliveryHistoryCalculator.calculate(
            listOf(valid, missingArrival, lateDelivery, previousMonth),
            nowMillis = now,
            zoneId = ZoneId.of("UTC")
        )
        assertEquals(3, stats.deliveries)
        assertEquals(3.0, stats.averageStars!!, 0.0)
        assertEquals(1, stats.lateDeliveries)
        assertEquals(60.0, stats.totalFees, 0.0)
        assertNull(stats.entries.first { it.order.orderId == "missing-arrival" }.rating)
    }

    @Test
    fun areaFiltersRespectFemaleDormEligibilityAndSortOldestFirst() {
        val base = Order(
            customerId = "customer",
            type = OrderType.DELIVERY,
            status = OrderStatus.READY,
            paymentStatus = PaymentStatus.PAID
        )
        val maleDorm = base.copy(orderId = "male", dropOffKey = "male_block_1", dropOffGroup = "MALE_DORM", createdAt = 1)
        val femaleDorm = base.copy(orderId = "female", dropOffKey = "female_block_1", dropOffGroup = "FEMALE_DORM", createdAt = 2)
        val femaleOrders = DeliveryAreaFilterPolicy.filter(
            listOf(femaleDorm, maleDorm),
            userId = "deliverer",
            deliveryGender = "FEMALE"
        )
        assertEquals(listOf(maleDorm, femaleDorm), femaleOrders)

        val maleOrders = DeliveryAreaFilterPolicy.filter(
            listOf(femaleDorm, maleDorm),
            userId = "deliverer",
            deliveryGender = "MALE",
            areaFilters = setOf("group:MALE_DORM")
        )
        assertEquals(listOf(maleDorm), maleOrders)
    }
}
