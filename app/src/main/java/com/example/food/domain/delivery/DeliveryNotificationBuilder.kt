package com.example.food.domain.delivery

/**
 * DeliveryEventType — Event types for delivery notifications.
 */
enum class DeliveryEventType {
    NEW_REQUEST_AVAILABLE,
    OFFERED_TO_DRIVER,
    REQUEST_CANCELLED,
    DRIVER_ACCEPTED,
    DRIVER_ASSIGNED,
    PICKED_UP,
    DELIVERED,
    NO_DRIVER_ANSWERED
}

/**
 * DeliveryTargetRole — Recipient role for delivery notification route selection.
 * Pure Kotlin (no Android imports).
 */
enum class DeliveryTargetRole {
    CUSTOMER,
    VENDOR,
    DRIVER
}

/**
 * Pure data payload representing a delivery notification.
 */
data class DeliveryNotificationPayload(
    val id: String,
    val targetUserId: String,
    val title: String,
    val body: String,
    val route: String,
    val relatedOrderId: String,
    val titleKey: String = "",
    val bodyKey: String = "",
    val args: Map<String, String> = emptyMap()
)

/**
 * DeliveryNotificationBuilder — Pure Kotlin builder (no Android imports).
 * Constructs deterministic IDs, localization keys/args, and notification payloads
 * for delivery lifecycle events without including sensitive PII (address or phone).
 */
object DeliveryNotificationBuilder {

    const val ROUTE_DRIVER_REQUESTS = "driver_requests"
    const val ROUTE_DRIVER_DASHBOARD = "driver_dashboard"
    const val ROUTE_VENDOR_ORDERS = "vendor_orders"
    const val ROUTE_VENDOR_ORDER_DETAIL_PREFIX = "vendor_order_detail/"
    const val ROUTE_ORDER_TRACKING_PREFIX = "order_tracking_screen/"

    /**
     * Builds a deterministic notification ID.
     * Overwrites duplicate notifications on retries instead of creating duplicates.
     */
    fun buildDeterministicId(eventType: DeliveryEventType, orderId: String, userId: String): String {
        val cleanOrderId = orderId.trim()
        val cleanUserId = userId.trim()
        return "${eventType.name}_${cleanOrderId}_$cleanUserId"
    }

    /**
     * Returns true if the given user role is permitted to open [route] from a notification tap.
     * Mismatched roles are safely ignored by navigation callers.
     */
    fun canRoleOpenRoute(route: String?, roleName: String?): Boolean {
        if (route.isNullOrBlank() || roleName.isNullOrBlank()) return false
        return when {
            route == ROUTE_DRIVER_REQUESTS || route == ROUTE_DRIVER_DASHBOARD ->
                roleName == DeliveryTargetRole.DRIVER.name
            route == ROUTE_VENDOR_ORDERS || route.startsWith(ROUTE_VENDOR_ORDER_DETAIL_PREFIX) ->
                roleName == DeliveryTargetRole.VENDOR.name
            route.startsWith(ROUTE_ORDER_TRACKING_PREFIX) ->
                roleName == DeliveryTargetRole.CUSTOMER.name
            route == "notifications_screen" -> true
            else -> true
        }
    }

    /**
     * Builds a [DeliveryNotificationPayload] for a specific delivery event.
     * Guarantees no sensitive PII (customer address or phone number) is present in the notification.
     */
    fun buildPayload(
        eventType: DeliveryEventType,
        orderId: String,
        targetUserId: String,
        driverName: String? = null,
        vendorName: String? = null,
        targetRole: DeliveryTargetRole? = null
    ): DeliveryNotificationPayload {
        val shortId = orderId.takeLast(6).uppercase()
        val id = buildDeterministicId(eventType, orderId, targetUserId)
        val cleanDriverName = driverName?.trim()?.takeIf { it.isNotEmpty() } ?: "Driver"

        val (titleKey, bodyKey, args) = when (eventType) {
            DeliveryEventType.NEW_REQUEST_AVAILABLE -> Triple(
                "delivery_notif_new_request_title",
                "delivery_notif_new_request_body",
                emptyMap<String, String>()
            )
            DeliveryEventType.OFFERED_TO_DRIVER -> Triple(
                "delivery_notif_offered_title",
                "delivery_notif_offered_body",
                mapOf("orderShortId" to shortId)
            )
            DeliveryEventType.REQUEST_CANCELLED -> Triple(
                "delivery_notif_cancelled_title",
                "delivery_notif_cancelled_body",
                mapOf("orderShortId" to shortId)
            )
            DeliveryEventType.DRIVER_ACCEPTED -> Triple(
                "delivery_notif_driver_accepted_title",
                "delivery_notif_driver_accepted_body",
                mapOf("driverName" to cleanDriverName, "orderShortId" to shortId)
            )
            DeliveryEventType.DRIVER_ASSIGNED -> Triple(
                "delivery_notif_driver_assigned_title",
                "delivery_notif_driver_assigned_body",
                mapOf("orderShortId" to shortId)
            )
            DeliveryEventType.PICKED_UP -> Triple(
                "delivery_notif_picked_up_title",
                "delivery_notif_picked_up_body",
                mapOf("orderShortId" to shortId)
            )
            DeliveryEventType.DELIVERED -> Triple(
                "delivery_notif_delivered_title",
                "delivery_notif_delivered_body",
                mapOf("orderShortId" to shortId)
            )
            DeliveryEventType.NO_DRIVER_ANSWERED -> Triple(
                "delivery_notif_no_driver_title",
                "delivery_notif_no_driver_body",
                mapOf("orderShortId" to shortId)
            )
        }

        val (title, body, route) = when (eventType) {
            DeliveryEventType.NEW_REQUEST_AVAILABLE -> Triple(
                "New delivery request",
                "A new delivery request is available in your area.",
                ROUTE_DRIVER_REQUESTS
            )
            DeliveryEventType.OFFERED_TO_DRIVER -> Triple(
                "A restaurant offered you a delivery",
                "A delivery request for order #$shortId was offered to you.",
                ROUTE_DRIVER_REQUESTS
            )
            DeliveryEventType.REQUEST_CANCELLED -> Triple(
                "Delivery cancelled",
                "The delivery request for order #$shortId was cancelled.",
                ROUTE_DRIVER_DASHBOARD
            )
            DeliveryEventType.DRIVER_ACCEPTED -> Triple(
                "Driver Accepted",
                "$cleanDriverName accepted order #$shortId",
                "$ROUTE_VENDOR_ORDER_DETAIL_PREFIX$orderId"
            )
            DeliveryEventType.DRIVER_ASSIGNED -> Triple(
                "Driver Assigned",
                "Your driver is on the way to the restaurant for order #$shortId",
                "$ROUTE_ORDER_TRACKING_PREFIX$orderId"
            )
            DeliveryEventType.PICKED_UP -> Triple(
                "Order Picked Up",
                "Your order #$shortId is on the way",
                "$ROUTE_ORDER_TRACKING_PREFIX$orderId"
            )
            DeliveryEventType.DELIVERED -> {
                val deliveredRoute = if (targetRole == DeliveryTargetRole.VENDOR) {
                    "$ROUTE_VENDOR_ORDER_DETAIL_PREFIX$orderId"
                } else {
                    "$ROUTE_ORDER_TRACKING_PREFIX$orderId"
                }
                Triple(
                    "Order Delivered",
                    "Your order #$shortId was delivered",
                    deliveredRoute
                )
            }
            DeliveryEventType.NO_DRIVER_ANSWERED -> Triple(
                "No Driver Accepted",
                "No driver accepted order #$shortId yet. Try again.",
                "$ROUTE_VENDOR_ORDER_DETAIL_PREFIX$orderId"
            )
        }

        return DeliveryNotificationPayload(
            id = id,
            targetUserId = targetUserId,
            title = title,
            body = body,
            route = route,
            relatedOrderId = orderId,
            titleKey = titleKey,
            bodyKey = bodyKey,
            args = args
        )
    }
}
