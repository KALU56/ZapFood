package com.example.food.ui.components

import com.example.food.ui.theme.AppColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Store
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
    object Orders    : VendorNavItem("Orders",    Icons.Default.ListAlt,       Screen.VendorOrders.route)
    object Store     : VendorNavItem("Store",     Icons.Default.Store,          Screen.VendorStore.route)
}

@Composable
fun VendorBottomNavBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    val items = listOf(
        VendorNavItem.Dashboard,
        VendorNavItem.Orders,
        VendorNavItem.Store
    )
    val orange = AppColors.Primary
    NavigationBar(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp),
        containerColor = AppColors.BackgroundSecondary,
        tonalElevation = 0.dp
    ) {
        items.forEach { item ->
            NavigationBarItem(
                icon  = { Icon(imageVector = item.icon, contentDescription = item.title) },
                label = { Text(item.title) },
                selected = currentRoute == item.route,
                onClick = { if (currentRoute != item.route) onNavigate(item.route) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor   = orange,
                    selectedTextColor   = orange,
                    unselectedIconColor = AppColors.TextMuted,
                    unselectedTextColor = AppColors.TextMuted,
                    indicatorColor      = orange.copy(alpha = 0.15f)
                )
            )
        }
    }
}
