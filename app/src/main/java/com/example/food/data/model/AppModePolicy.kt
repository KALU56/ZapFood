package com.example.food.data.model

enum class AppMode {
    CUSTOMER,
    DELIVERY
}

data class AppModeDecision(
    val mode: AppMode,
    val showSwitch: Boolean,
    val leaveDeliveryWithMessage: Boolean = false,
    val showActiveDeliveryBanner: Boolean = false
)

object AppModePolicy {
    fun canSwitchToDelivery(
        deliveryStatus: String?,
        isActive: Boolean,
        role: UserRole
    ): Boolean =
        role == UserRole.CUSTOMER &&
            deliveryStatus == "approved" &&
            isActive

    fun resolve(
        currentMode: AppMode,
        savedMode: AppMode,
        savedUserId: String?,
        currentUserId: String?,
        deliveryStatus: String?,
        isActive: Boolean,
        role: UserRole,
        activeDeliveryExists: Boolean = false
    ): AppModeDecision {
        val canUseDelivery = canSwitchToDelivery(deliveryStatus, isActive, role)
        if (!canUseDelivery) {
            return AppModeDecision(
                mode = AppMode.CUSTOMER,
                showSwitch = false,
                leaveDeliveryWithMessage = currentMode == AppMode.DELIVERY,
                showActiveDeliveryBanner = false
            )
        }

        val sameUser = !savedUserId.isNullOrBlank() && savedUserId == currentUserId
        val resolved = if (sameUser && savedMode == AppMode.DELIVERY) {
            AppMode.DELIVERY
        } else {
            AppMode.CUSTOMER
        }

        return AppModeDecision(
            mode = resolved,
            showSwitch = true,
            showActiveDeliveryBanner =
                resolved == AppMode.CUSTOMER && activeDeliveryExists
        )
    }

    fun activeDeliveryBannerFlag(
        mode: AppMode,
        activeDeliveryExists: Boolean
    ): Boolean = mode == AppMode.CUSTOMER && activeDeliveryExists
}
