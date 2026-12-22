package com.example.food.data.model

import com.example.food.core.DropOffPoints
import com.example.food.domain.manager.DeliveryRating
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

enum class DeliveryActor {
    CUSTOMER, VENDOR, DELIVERER
}

enum class DeliveryAction {
    NONE, CANCEL, ACCEPT, START_PREPARING, MARK_READY, COMPLETE, HAND_OVER, CLAIM, ARRIVE, DELIVER
}

enum class DelivererStep {
    CLAIMED, WAITING_FOR_VENDOR_HANDOVER, ON_THE_WAY, ARRIVED, DELIVERED
}

enum class DeliveryTimerBand {
    GREEN, YELLOW, RED
}

object DeliveryScreenPolicy {
    fun primaryAction(order: Order, actor: DeliveryActor): DeliveryAction = when (actor) {
        DeliveryActor.CUSTOMER ->
            if (order.status == OrderStatus.PLACED) DeliveryAction.CANCEL else DeliveryAction.NONE
        DeliveryActor.VENDOR -> when (order.status) {
            OrderStatus.PLACED -> DeliveryAction.ACCEPT
            OrderStatus.ACCEPTED -> DeliveryAction.START_PREPARING
            OrderStatus.PREPARING -> DeliveryAction.MARK_READY
            OrderStatus.READY -> when {
                order.type == OrderType.DELIVERY &&
                    order.delivererId.isNotBlank() &&
                    order.paymentStatus == PaymentStatus.PAID -> DeliveryAction.HAND_OVER
                order.type != OrderType.DELIVERY &&
                    (order.paymentType != PaymentType.TRANSFER ||
                        order.paymentStatus == PaymentStatus.PAID) -> DeliveryAction.COMPLETE
                else -> DeliveryAction.NONE
            }
            else -> DeliveryAction.NONE
        }
        DeliveryActor.DELIVERER -> when {
            order.type != OrderType.DELIVERY -> DeliveryAction.NONE
            order.status == OrderStatus.READY &&
                order.paymentStatus == PaymentStatus.PAID &&
                order.delivererId.isBlank() -> DeliveryAction.CLAIM
            order.status == OrderStatus.PICKED_UP && order.arrivedAt == null -> DeliveryAction.ARRIVE
            order.status == OrderStatus.PICKED_UP && order.arrivedAt != null -> DeliveryAction.DELIVER
            else -> DeliveryAction.NONE
        }
    }

    fun delivererStep(order: Order): DelivererStep = when {
        order.status == OrderStatus.DELIVERED -> DelivererStep.DELIVERED
        order.status == OrderStatus.PICKED_UP && order.arrivedAt != null -> DelivererStep.ARRIVED
        order.status == OrderStatus.PICKED_UP -> DelivererStep.ON_THE_WAY
        order.status == OrderStatus.READY -> DelivererStep.WAITING_FOR_VENDOR_HANDOVER
        else -> DelivererStep.CLAIMED
    }

    fun timerBand(elapsedMillis: Long): DeliveryTimerBand = when {
        elapsedMillis <= 15 * 60_000L -> DeliveryTimerBand.GREEN
        elapsedMillis <= 30 * 60_000L -> DeliveryTimerBand.YELLOW
        else -> DeliveryTimerBand.RED
    }
}

data class DeliveryHistoryEntry(
    val order: Order,
    val rating: com.example.food.domain.manager.DeliveryRatingResult?
)

data class MonthlyDeliveryStats(
    val deliveries: Int,
    val averageStars: Double?,
    val lateDeliveries: Int,
    val totalFees: Double,
    val entries: List<DeliveryHistoryEntry>
)

object DeliveryHistoryCalculator {
    fun calculate(
        orders: List<Order>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): MonthlyDeliveryStats {
        val month = YearMonth.from(Instant.ofEpochMilli(nowMillis).atZone(zoneId))
        val entries = orders
            .asSequence()
            .filter { it.status == OrderStatus.DELIVERED }
            .filter { order ->
                val completionTime = order.deliveredAt?.toDate()?.time ?: order.createdAt
                YearMonth.from(Instant.ofEpochMilli(completionTime).atZone(zoneId)) == month
            }
            .map { order ->
                val rating = DeliveryRating.calculate(
                    order.pickedUpAt?.toDate()?.time ?: 0L,
                    order.arrivedAt?.toDate()?.time ?: 0L
                )
                DeliveryHistoryEntry(order, rating)
            }
            .sortedByDescending {
                it.order.deliveredAt?.toDate()?.time ?: it.order.createdAt
            }
            .toList()
        val rated = entries.mapNotNull { it.rating }
        return MonthlyDeliveryStats(
            deliveries = entries.size,
            averageStars = rated.takeIf { it.isNotEmpty() }?.map { it.stars }?.average(),
            lateDeliveries = rated.count { it.isLate },
            totalFees = entries.size * 20.0,
            entries = entries
        )
    }
}

object DeliveryAreaFilterPolicy {
    const val ALL = "all"

    fun matches(order: Order, filters: Set<String>): Boolean =
        filters.isEmpty() ||
            ALL in filters ||
            order.dropOffKey in filters ||
            "group:${order.dropOffGroup}" in filters

    fun toggle(filters: Set<String>, value: String): Set<String> =
        if (value == ALL) {
            setOf(ALL)
        } else {
            val selected = if (filters.isEmpty() || ALL in filters) emptySet() else filters
            (if (value in selected) selected - value else selected + value)
                .ifEmpty { setOf(ALL) }
        }

    fun filter(
        orders: List<Order>,
        userId: String,
        deliveryGender: String,
        areaFilters: Set<String> = setOf(ALL)
    ): List<Order> = DeliveryBoardPolicy.visibleOpenOrders(orders, userId, deliveryGender)
        .filter { matches(it, areaFilters) }
        .sortedBy { it.createdAt }

    fun allFilterKeys(): Set<String> =
        setOf(ALL) +
            DropOffPoints.list.map { "group:${it.group.name}" } +
            DropOffPoints.list.map { it.key }
}
