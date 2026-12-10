package com.example.food.domain.delivery

import com.example.food.core.util.Resource
import com.example.food.data.model.Notification
import com.example.food.data.model.NotificationStatus
import com.example.food.data.model.SystemBroadcast
import com.example.food.domain.repository.INotificationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeliveryNotificationServiceTest {

    private class FakeNotificationRepository : INotificationRepository {
        val savedById = linkedMapOf<String, Notification>()

        override suspend fun saveNotification(notification: Notification): Resource<Unit> {
            savedById[notification.id] = notification
            return Resource.Success(Unit)
        }

        override fun getUserNotifications(userId: String, limit: Int, lastTimestamp: Long?): Flow<Resource<List<Notification>>> = emptyFlow()
        override fun getUnreadNotifications(userId: String): Flow<Resource<List<Notification>>> = emptyFlow()
        override fun getUnreadCount(userId: String): Flow<Resource<Int>> = emptyFlow()
        override suspend fun markAsRead(notificationId: String): Resource<Unit> = Resource.Success(Unit)
        override suspend fun markAllAsRead(userId: String): Resource<Unit> = Resource.Success(Unit)
        override suspend fun updateStatus(notificationId: String, status: NotificationStatus): Resource<Unit> = Resource.Success(Unit)
        override suspend fun deleteNotification(notificationId: String): Resource<Unit> = Resource.Success(Unit)
        override suspend fun clearAllNotifications(userId: String): Resource<Unit> = Resource.Success(Unit)
        override fun observeLatestBroadcast(): Flow<SystemBroadcast?> = emptyFlow()
    }

    @Test
    fun retryUsesDeterministicIdAndDoesNotDuplicate() = runBlocking {
        val fakeRepo = FakeNotificationRepository()
        val service = DeliveryNotificationService(fakeRepo)

        service.sendEventNotification(
            eventType = DeliveryEventType.OFFERED_TO_DRIVER,
            orderId = "order-100",
            targetUserId = "driver-1",
            targetRole = DeliveryTargetRole.DRIVER
        )
        service.sendEventNotification(
            eventType = DeliveryEventType.OFFERED_TO_DRIVER,
            orderId = "order-100",
            targetUserId = "driver-1",
            targetRole = DeliveryTargetRole.DRIVER
        )

        assertEquals(1, fakeRepo.savedById.size)
        val saved = fakeRepo.savedById["OFFERED_TO_DRIVER_order-100_driver-1"]
        assertEquals("driver-1", saved?.userId)
        assertEquals("driver_requests", saved?.route)
        assertEquals("order-100", saved?.relatedOrderId)
    }

    @Test
    fun blankRecipientOrOrderIdIsIgnoredSafely() = runBlocking {
        val fakeRepo = FakeNotificationRepository()
        val service = DeliveryNotificationService(fakeRepo)

        service.sendEventNotification(
            eventType = DeliveryEventType.PICKED_UP,
            orderId = "order-100",
            targetUserId = "",
            targetRole = DeliveryTargetRole.CUSTOMER
        )
        service.sendEventNotification(
            eventType = DeliveryEventType.PICKED_UP,
            orderId = "",
            targetUserId = "customer-1",
            targetRole = DeliveryTargetRole.CUSTOMER
        )

        assertTrue(fakeRepo.savedById.isEmpty())
    }

    @Test
    fun deliveredNotifiesCustomerAndVendorWithSeparateRoutes() = runBlocking {
        val fakeRepo = FakeNotificationRepository()
        val service = DeliveryNotificationService(fakeRepo)

        service.sendEventNotification(
            eventType = DeliveryEventType.DELIVERED,
            orderId = "order-77",
            targetUserId = "cust-1",
            targetRole = DeliveryTargetRole.CUSTOMER
        )
        service.sendEventNotification(
            eventType = DeliveryEventType.DELIVERED,
            orderId = "order-77",
            targetUserId = "vend-1",
            targetRole = DeliveryTargetRole.VENDOR
        )

        assertEquals(2, fakeRepo.savedById.size)
        assertEquals(
            "order_tracking_screen/order-77",
            fakeRepo.savedById["DELIVERED_order-77_cust-1"]?.route
        )
        assertEquals(
            "vendor_order_detail/order-77",
            fakeRepo.savedById["DELIVERED_order-77_vend-1"]?.route
        )
    }
}
