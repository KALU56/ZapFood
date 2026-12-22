package com.example.food.ui.navigation

sealed class Screen(val route: String) {
    // Auth Flow
    object Onboarding : Screen("onboarding_screen")
    object Splash : Screen("splash_screen")
    object Welcome : Screen("welcome_screen")
    object Login : Screen("login_screen")
    object SignUp : Screen("signup_screen")
    object ForgotPassword : Screen("forgot_password_screen")

    // Vendor Merchant OS Flow
    object VendorDashboard      : Screen("vendor_dashboard")
    object VendorOrders         : Screen("vendor_orders")
    object VendorMenu           : Screen("vendor_menu")
    object VendorStore          : Screen("vendor_store")

    // Main App Flow
    object Home : Screen("home_screen")
    object Menu : Screen("menu_screen")
    object Cart : Screen("cart_screen")
    object Checkout : Screen("checkout_screen")
    object OrderSuccess : Screen("order_success_screen/{orderId}") {
        fun createRoute(orderId: String) = "order_success_screen/$orderId"
    }
    object Profile : Screen("profile_screen")
    object ProfileEdit : Screen("profile_edit_screen")
    object DeliveryApplication : Screen("delivery_application_screen")
    object DeliveryBoard : Screen("delivery_board_screen")
    object Search : Screen("search_screen")
    object Notifications : Screen("notifications_screen")
    object Addresses : Screen("addresses_screen")
    object AddressAdd : Screen("address_add_screen")
    object AddressEdit : Screen("address_edit_screen/{addressId}") {
        fun createRoute(addressId: String) = "address_edit_screen/$addressId"
    }
    object OrderHistory : Screen("order_history_screen")
    object MonthlySpending : Screen("monthly_spending_screen")
    object OrderTracking : Screen("order_tracking_screen/{orderId}") {
        fun createRoute(orderId: String) = "order_tracking_screen/$orderId"
    }
    
    // Details
    object ProductDetails : Screen("product_details_screen/{productId}") {
        fun createRoute(productId: String) = "product_details_screen/$productId"
    }
    object AdminWebsite : Screen("admin_website_message")

    // Customer reviews
    object Feedback : Screen("feedback_screen/{orderId}") {
        fun createRoute(orderId: String?) = if (orderId != null) "feedback_screen/$orderId" else "feedback_screen/none"
    }

    // Settings
    object Settings : Screen("settings_screen")
    object NotificationSettings : Screen("notification_settings_screen")
    object VendorRegistration : Screen("vendor_registration_screen")
    object VendorDiscovery : Screen("vendor_discovery_screen")
    object VendorStorefront : Screen("vendor_storefront_screen/{vendorId}") {
        fun createRoute(vendorId: String) = "vendor_storefront_screen/$vendorId"
    }
    object VendorFeedback : Screen("vendor_feedback_screen/{vendorId}") {
        fun createRoute(vendorId: String) = "vendor_feedback_screen/$vendorId"
    }
    object VendorOrderDetail : Screen("vendor_order_detail/{orderId}") {
        fun createRoute(orderId: String) = "vendor_order_detail/$orderId"
    }
}
