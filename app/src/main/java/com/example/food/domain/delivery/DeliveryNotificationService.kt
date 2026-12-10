package com.example.food.domain.delivery

import com.example.food.data.model.Notification
import com.example.food.data.model.NotificationStatus
import com.example.food.data.model.NotificationType
import com.example.food.data.repository.NotificationRepository
import com.example.food.domain.repository.INotificationRepository

/**
 * DeliveryNotificationService — Manages persisting delivery notifications.
 */
class DeliveryNotificationService(
    private val notificationRepository: INotificationRepository = NotificationRepository()
) {

    /**
     * Constructs and saves a delivery notification document to Firestore.
     * Overwrites duplicate notifications using deterministic IDs.
     */
    suspend fun sendEventNotification(
        eventType: DeliveryEventType,
        orderId: String,
        targetUserId: String,
        driverName: String? = null,
        vendorName: String? = null,
        targetRole: DeliveryTargetRole? = null
    ) {
        if (targetUserId.isBlank() || orderId.isBlank()) return

        val payload = DeliveryNotificationBuilder.buildPayload(
            eventType = eventType,
            orderId = orderId,
            targetUserId = targetUserId,
            driverName = driverName,
            vendorName = vendorName,
            targetRole = targetRole
        )

        val notificationType = when (eventType) {
            DeliveryEventType.DRIVER_ACCEPTED, DeliveryEventType.DRIVER_ASSIGNED -> NotificationType.ORDER_ACCEPTED
            DeliveryEventType.PICKED_UP -> NotificationType.DELIVERY_ON_THE_WAY
            DeliveryEventType.DELIVERED -> NotificationType.ORDER_DELIVERED
            DeliveryEventType.REQUEST_CANCELLED -> NotificationType.ORDER_CANCELLED
            else -> NotificationType.ORDER_STATUS_UPDATE
        }

        val notification = Notification(
            id = payload.id,
            userId = payload.targetUserId,
            title = payload.title,
            message = payload.body,
            type = notificationType,
            status = NotificationStatus.UNREAD,
            createdAt = System.currentTimeMillis(),
            isRead = false,
            relatedOrderId = orderId,
            route = payload.route
        )

        try {
            notificationRepository.saveNotification(notification)
        } catch (_: Exception) {
            // Notification delivery should not break the primary delivery state transition
        }
    }
}
