package com.example.food.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.food.ui.navigation.Screen
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.History

// ── Customer Navigation Only ────────────────────────────────────────────────
// Vendor nav → VendorBottomNavBar.kt
// Admin nav  → AdminBottomNavBar.kt

sealed class BottomNavItem(val title: String, val icon: ImageVector, val route: String) {
    object Home   : BottomNavItem("Home",        Icons.Default.Home,         Screen.Home.route)
    object Menu   : BottomNavItem("Smart Picks", Icons.Default.Explore,      Screen.Menu.route)
    object Cart   : BottomNavItem("Cart",        Icons.Default.ShoppingCart, Screen.Cart.route)
    object Profile: BottomNavItem("Profile",     Icons.Default.Person,       Screen.Profile.route)
    object DeliveryAvailable : BottomNavItem("Available", Icons.AutoMirrored.Filled.ListAlt, Screen.DeliveryBoard.route)
    object DeliveryActive : BottomNavItem("My delivery", Icons.Default.DeliveryDining, "delivery_active_tab")
    object DeliveryHistory : BottomNavItem("History", Icons.Default.History, "delivery_history_tab")
}

@Composable
fun BottomNavBar(currentRoute: String?, onNavigate: (String) -> Unit) {
    val items = listOf(
        BottomNavItem.Home,
        BottomNavItem.Menu,
        BottomNavItem.Cart,
        BottomNavItem.Profile
    )
    AppBottomBar(
        items = items,
        currentRoute = currentRoute,
        onNavigate = onNavigate
    )
}

@Composable
fun AppBottomBar(
    items: List<BottomNavItem>,
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
        items.forEach { item ->
            NavigationBarItem(
                icon  = { Icon(imageVector = item.icon, contentDescription = item.title) },
                label = { Text(item.title) },
                selected = currentRoute == item.route,
                onClick  = { if (currentRoute != item.route) onNavigate(item.route) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor   = MaterialTheme.colorScheme.primary,
                    selectedTextColor   = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor      = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    }
}
