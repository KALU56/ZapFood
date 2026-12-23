package com.example.food.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.ui.tooling.preview.Preview
import com.example.food.ui.theme.FoodTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.food.ui.navigation.Screen
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.History

// ── Customer Navigation Only ────────────────────────────────────────────────
// Vendor nav → VendorBottomNavBar.kt
// Admin nav  → AdminBottomNavBar.kt

sealed class BottomNavItem(
    val title: String,
    val icon: ImageVector,
    val inactiveIcon: ImageVector,
    val route: String
) {
    object Home : BottomNavItem("Home", Icons.Default.Home, Icons.Outlined.Home, Screen.Home.route)
    object Menu : BottomNavItem("Smart Picks", Icons.Default.Explore, Icons.Outlined.Explore, Screen.Menu.route)
    object Cart : BottomNavItem("Cart", Icons.Default.ShoppingCart, Icons.Outlined.ShoppingCart, Screen.Cart.route)
    object Profile : BottomNavItem("Profile", Icons.Default.Person, Icons.Outlined.Person, Screen.Profile.route)
    object DeliveryAvailable : BottomNavItem(
        "Available", Icons.AutoMirrored.Filled.ListAlt, Icons.AutoMirrored.Outlined.ListAlt,
        Screen.DeliveryBoard.route
    )
    object DeliveryActive : BottomNavItem(
        "My delivery", Icons.Default.DeliveryDining, Icons.Outlined.DeliveryDining,
        "delivery_active_tab"
    )
    object DeliveryHistory : BottomNavItem(
        "History", Icons.Default.History, Icons.Outlined.History, "delivery_history_tab"
    )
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
    val context = LocalContext.current
    val animationsEnabled = systemAnimationsEnabled(context)
    AnimatedContent(
        targetState = items,
        transitionSpec = {
            if (animationsEnabled) {
                fadeIn(androidx.compose.animation.core.tween(250)) togetherWith
                    fadeOut(androidx.compose.animation.core.tween(250))
            } else {
                EnterTransition.None togetherWith ExitTransition.None
            }
        },
        label = "mode_bottom_bar_items"
    ) { visibleItems ->
        NavigationBar(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            visibleItems.forEach { item ->
                val selected = currentRoute == item.route
                NavigationBarItem(
                    icon = {
                        Icon(
                            imageVector = if (selected) item.icon else item.inactiveIcon,
                            contentDescription = item.title,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    label = { Text(item.title, maxLines = 1) },
                    selected = selected,
                    onClick = { if (!selected) onNavigate(item.route) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    )
                )
            }
        }
    }
}

fun systemAnimationsEnabled(context: Context): Boolean =
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    ) > 0f

@Preview(showBackground = true)
@Composable
private fun CustomerBottomBarPreview() {
    FoodTheme(darkTheme = false) {
        AppBottomBar(
            items = listOf(BottomNavItem.Home, BottomNavItem.Menu, BottomNavItem.Cart, BottomNavItem.Profile),
            currentRoute = Screen.Home.route,
            onNavigate = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DeliveryBottomBarPreview() {
    FoodTheme(darkTheme = false) {
        AppBottomBar(
            items = listOf(
                BottomNavItem.DeliveryAvailable,
                BottomNavItem.DeliveryActive,
                BottomNavItem.DeliveryHistory
            ),
            currentRoute = Screen.DeliveryBoard.route,
            onNavigate = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DeliveryBottomBarDarkPreview() {
    FoodTheme(darkTheme = true) {
        AppBottomBar(
            items = listOf(
                BottomNavItem.DeliveryAvailable,
                BottomNavItem.DeliveryActive,
                BottomNavItem.DeliveryHistory
            ),
            currentRoute = Screen.DeliveryBoard.route,
            onNavigate = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CustomerBottomBarDarkPreview() {
    FoodTheme(darkTheme = true) {
        AppBottomBar(
            items = listOf(BottomNavItem.Home, BottomNavItem.Menu, BottomNavItem.Cart, BottomNavItem.Profile),
            currentRoute = Screen.Home.route,
            onNavigate = {}
        )
    }
}
