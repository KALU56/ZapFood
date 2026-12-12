package com.example.food.domain.manager

import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderStatusChangeDetectorTest {

    @Test
    fun `initial snapshot does not emit notifications`() {
        val detector = OrderStatusChangeDetector()
        val initial = listOf(
            Order(orderId = "o1", status = OrderStatus.PLACED),
            Order(orderId = "o2", status = OrderStatus.PREPARING)
        )

        val changed = detector.onOrdersSnapshot(initial)
        assertTrue(changed.isEmpty())
    }

    @Test
    fun `emits notification once per status change and skips duplicates`() {
        val detector = OrderStatusChangeDetector()
        detector.onOrdersSnapshot(
            listOf(Order(orderId = "o1", status = OrderStatus.PLACED))
        )

        val accepted = detector.onOrdersSnapshot(
            listOf(Order(orderId = "o1", status = OrderStatus.ACCEPTED))
        )
        assertEquals(listOf("o1"), accepted.map { it.orderId })

        val repeated = detector.onOrdersSnapshot(
            listOf(Order(orderId = "o1", status = OrderStatus.ACCEPTED))
        )
        assertTrue(repeated.isEmpty())

        val preparing = detector.onOrdersSnapshot(
            listOf(Order(orderId = "o1", status = OrderStatus.PREPARING))
        )
        assertEquals(listOf("o1"), preparing.map { it.orderId })
    }

    @Test
    fun `new placed order notifies only when its status later changes`() {
        val detector = OrderStatusChangeDetector()
        detector.onOrdersSnapshot(emptyList())

        val placed = detector.onOrdersSnapshot(
            listOf(Order(orderId = "o2", status = OrderStatus.PLACED))
        )
        assertTrue(placed.isEmpty())

        val ready = detector.onOrdersSnapshot(
            listOf(Order(orderId = "o2", status = OrderStatus.READY))
        )
        assertEquals(listOf("o2"), ready.map { it.orderId })

        detector.reset()
        assertTrue(detector.onOrdersSnapshot(listOf(Order(orderId = "o2", status = OrderStatus.READY))).isEmpty())
    }
}
