package com.example.food.core.util

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.food.MainActivity
import com.example.food.R
import com.example.food.core.util.permissions.PermissionManager
import com.example.food.domain.manager.LocalOrderNotification
import com.example.food.domain.manager.NotificationDeduplicator
import com.example.food.domain.manager.OrderNotificationKind

object LocalNotificationHelper {
    private const val PREFERENCES_NAME = "local_order_notifications"
    private const val NOTIFIED_KEYS = "notified_keys"
    private const val MAX_PERSISTED_KEYS = 200
    private val lock = Any()

    fun showOrderNotification(
        context: Context,
        userId: String,
        notification: LocalOrderNotification,
        route: String,
        isNewDelivery: Boolean = false
    ) {
        if (userId.isBlank() || !PermissionManager.hasNotificationPermission(context)) return
        if (!markIfNew(context, notification.deduplicationKey)) return

        val (title, message) = content(context, notification)
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notificationId = notification.deduplicationKey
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
        val channelId = if (isNewDelivery) {
            NotificationChannelManager.CHANNEL_DELIVERY_ID
        } else {
            NotificationChannelManager.CHANNEL_ORDERS_ID
        }
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
        notificationManager.notify(notificationId.hashCode(), builder.build())
    }

    private fun markIfNew(context: Context, key: String): Boolean = synchronized(lock) {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val deduplicator = NotificationDeduplicator(
            initialKeys = preferences.getStringSet(NOTIFIED_KEYS, emptySet()).orEmpty(),
            maximumKeys = MAX_PERSISTED_KEYS
        )
        if (!deduplicator.markIfNew(key)) {
            false
        } else {
            preferences.edit().putStringSet(NOTIFIED_KEYS, deduplicator.snapshot()).apply()
            true
        }
    }

    private fun content(
        context: Context,
        notification: LocalOrderNotification
    ): Pair<String, String> = when (notification.kind) {
        OrderNotificationKind.ORDER_ACCEPTED ->
            context.getString(R.string.local_notification_order_title) to
                context.getString(R.string.local_notification_accepted)
        OrderNotificationKind.ORDER_REJECTED ->
            context.getString(R.string.local_notification_order_title) to
                context.getString(R.string.local_notification_rejected)
        OrderNotificationKind.ORDER_PREPARING ->
            context.getString(R.string.local_notification_order_title) to
                context.getString(R.string.local_notification_preparing)
        OrderNotificationKind.ORDER_READY_PAY ->
            context.getString(R.string.local_notification_order_title) to
                context.getString(R.string.local_notification_ready_pay)
        OrderNotificationKind.ORDER_READY ->
            context.getString(R.string.local_notification_order_title) to
                context.getString(R.string.local_notification_ready)
        OrderNotificationKind.PAYMENT_CONFIRMED ->
            context.getString(R.string.local_notification_order_title) to
                context.getString(R.string.local_notification_payment_confirmed)
        OrderNotificationKind.PAYMENT_REJECTED ->
            context.getString(R.string.local_notification_order_title) to
                context.getString(R.string.local_notification_payment_rejected)
        OrderNotificationKind.ORDER_PICKED_UP ->
            context.getString(R.string.local_notification_order_title) to
                context.getString(R.string.local_notification_picked_up)
        OrderNotificationKind.DELIVERER_ARRIVED ->
            context.getString(R.string.local_notification_order_title) to
                context.getString(
                    R.string.local_notification_arrived,
                    notification.dropOffPoint
                )
        OrderNotificationKind.ORDER_DELIVERED ->
            context.getString(R.string.local_notification_order_title) to
                context.getString(R.string.local_notification_delivered)
        OrderNotificationKind.ORDER_CANCELLED ->
            context.getString(R.string.local_notification_order_title) to
                context.getString(R.string.local_notification_cancelled)
        OrderNotificationKind.NEW_ORDER ->
            context.getString(R.string.local_notification_vendor_title) to
                context.getString(R.string.local_notification_new_order)
        OrderNotificationKind.PAYMENT_REFERENCE_SUBMITTED ->
            context.getString(R.string.local_notification_vendor_title) to
                context.getString(R.string.local_notification_payment_reference)
        OrderNotificationKind.DELIVERER_CLAIMED ->
            context.getString(R.string.local_notification_vendor_title) to
                context.getString(R.string.local_notification_deliverer_claimed)
        OrderNotificationKind.NEW_DELIVERY ->
            context.getString(R.string.local_notification_delivery_title) to
                context.getString(
                    R.string.local_notification_new_delivery,
                    notification.vendorName,
                    notification.dropOffPoint
                )
    }
}
