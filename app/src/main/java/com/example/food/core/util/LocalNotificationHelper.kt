package com.example.food.core.util

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.food.MainActivity
import com.example.food.core.util.permissions.PermissionManager
import com.example.food.data.model.Notification
import com.example.food.data.model.NotificationType
import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import com.example.food.data.repository.NotificationRepository
import com.example.food.ui.navigation.Screen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * LocalNotificationHelper — Shows local system notifications for order status changes
 * and persists them to the customer's own Firestore notification list.
 */
object LocalNotificationHelper {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun showOrderStatusNotification(
        context: Context,
        userId: String,
        order: Order
    ) {
        val (title, message, notificationType) = statusContent(order)
        val notificationId = "order_${order.orderId}_${order.status.name}"
        val trackingRoute = Screen.OrderTracking.createRoute(order.orderId)

        showNotification(
            context = context,
            userId = userId,
            notificationId = notificationId,
            title = title,
            message = message,
            type = notificationType,
            relatedOrderId = order.orderId,
            route = trackingRoute
        )
    }

    fun showOrderNotification(context: Context, userId: String, title: String, message: String) {
        showNotification(
            context = context,
            userId = userId,
            notificationId = "order_${System.currentTimeMillis()}",
            title = title,
            message = message,
            type = NotificationType.ORDER_STATUS_UPDATE,
            relatedOrderId = null,
            route = Screen.Notifications.route
        )
    }

    private fun showNotification(
        context: Context,
        userId: String,
        notificationId: String,
        title: String,
        message: String,
        type: NotificationType,
        relatedOrderId: String?,
        route: String
    ) {
        scope.launch {
            try {
                when (val result = NotificationRepository().saveNotification(
                    Notification(
                        id = notificationId,
                        userId = userId,
                        title = title,
                        message = message,
                        type = type,
                        relatedOrderId = relatedOrderId,
                        route = route
                    )
                )) {
                    is Resource.Success -> Unit
                    is Resource.Error -> android.util.Log.w(
                        "LocalNotificationHelper",
                        result.message ?: "Could not save order notification."
                    )
                    is Resource.Loading -> Unit
                }
            } catch (exception: Exception) {
                android.util.Log.w(
                    "LocalNotificationHelper",
                    "Could not save order notification.",
                    exception
                )
            }
        }

        if (!PermissionManager.hasNotificationPermission(context)) {
            return
        }

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("notification_type", "ORDER")
            putExtra("notification_id", notificationId)
            putExtra("notification_route", route)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationBuilder = NotificationCompat.Builder(
            context,
            NotificationChannelManager.CHANNEL_ORDERS_ID
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(notificationId.hashCode(), notificationBuilder)
    }

    private fun statusContent(order: Order): Triple<String, String, NotificationType> {
        val shortId = order.orderId.takeLast(6).uppercase()
        val shopName = order.businessName.ifBlank { "the vendor" }
        return when (order.status) {
            OrderStatus.ACCEPTED -> Triple(
                "Order Accepted",
                "Order #$shortId was accepted by $shopName.",
                NotificationType.ORDER_ACCEPTED
            )
            OrderStatus.PREPARING -> Triple(
                "Preparing Your Meal",
                "Order #$shortId is now being prepared.",
                NotificationType.MEAL_PREPARING
            )
            OrderStatus.READY -> Triple(
                "Order Ready",
                "Order #$shortId is ready for pickup or delivery.",
                NotificationType.ORDER_READY
            )
            OrderStatus.PICKED_UP -> Triple(
                "Out for Delivery",
                "Order #$shortId has been picked up and is on the way.",
                NotificationType.DELIVERY_ON_THE_WAY
            )
            OrderStatus.DELIVERED -> Triple(
                "Order Delivered",
                "Order #$shortId has been delivered. Enjoy your meal!",
                NotificationType.ORDER_DELIVERED
            )
            OrderStatus.COMPLETED -> Triple(
                "Order Completed",
                "Order #$shortId is completed. Thank you for ordering!",
                NotificationType.ORDER_DELIVERED
            )
            OrderStatus.REJECTED -> Triple(
                "Order Rejected",
                "Order #$shortId was rejected by $shopName.",
                NotificationType.ORDER_CANCELLED
            )
            OrderStatus.CANCELLED -> Triple(
                "Order Cancelled",
                "Order #$shortId has been cancelled.",
                NotificationType.ORDER_CANCELLED
            )
            OrderStatus.PLACED -> Triple(
                "Order Placed",
                "Order #$shortId has been placed.",
                NotificationType.ORDER_STATUS_UPDATE
            )
        }
    }
}
