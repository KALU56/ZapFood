package com.example.food.ui.components

import com.example.food.ui.theme.AppColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.food.ui.navigation.Screen
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier

// Vendor Merchant OS Navigation — Kitchen-focused, NO customer discovery tabs.
sealed class VendorNavItem(val title: String, val icon: ImageVector, val route: String) {
    object Dashboard : VendorNavItem("Dashboard", Icons.Default.Dashboard,     Screen.VendorDashboard.route)
    object Orders    : VendorNavItem("Orders",    Icons.AutoMirrored.Filled.ListAlt, Screen.VendorOrders.route)
    object Menu      : VendorNavItem("Menu",      Icons.Default.RestaurantMenu, Screen.VendorMenu.route)
    object Store     : VendorNavItem("Store",     Icons.Default.Store,          Screen.VendorStore.route)
}

@Composable
fun VendorBottomNavBar(
    currentRoute: String?,
    activeOrdersBadgeCount: Int = 0,
    onNavigate: (String) -> Unit
) {
    val items = listOf(
        VendorNavItem.Dashboard,
        VendorNavItem.Orders,
        VendorNavItem.Menu,
        VendorNavItem.Store
    )
    DynamicBottomNavigationBar(
        items = items.map { item ->
            val count = if (item == VendorNavItem.Orders) activeOrdersBadgeCount else 0
            DynamicBottomNavItem(
                title = item.title,
                selectedIcon = item.icon,
                inactiveIcon = item.icon,
                route = item.route,
                badgeCount = count
            )
        },
        currentRoute = currentRoute,
        onNavigate = onNavigate
    )
}
