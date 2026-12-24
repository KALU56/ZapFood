package com.example.food.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.zIndex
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
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import com.example.food.ui.theme.AppResponsive
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.example.food.ui.navigation.Screen
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.History

// Customer mode and customer delivery mode share the dynamic bottom bar.
// Vendor navigation uses the same bar implementation in VendorBottomNavBar.kt.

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
    cartBadgeCount: Int = 0,
    deliveryAvailableBadgeCount: Int = 0,
    deliveryActiveBadgeCount: Int = 0,
    onNavigate: (String) -> Unit
) {
    DynamicBottomNavigationBar(
        items = items.map { item ->
            val count = when (item) {
                BottomNavItem.Cart -> cartBadgeCount
                BottomNavItem.DeliveryAvailable -> deliveryAvailableBadgeCount
                BottomNavItem.DeliveryActive -> deliveryActiveBadgeCount
                else -> 0
            }
            DynamicBottomNavItem(
                title = item.title,
                selectedIcon = item.icon,
                inactiveIcon = item.inactiveIcon,
                route = item.route,
                badgeCount = count
            )
        },
        currentRoute = currentRoute,
        onNavigate = onNavigate
    )
}

data class DynamicBottomNavItem(
    val title: String,
    val selectedIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val route: String,
    val badgeCount: Int = 0
)

@Composable
fun DynamicBottomNavigationBar(
    items: List<DynamicBottomNavItem>,
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    if (items.isEmpty()) return

    val context = LocalContext.current
    val animationsEnabled = systemAnimationsEnabled(context)
    val selectedIndex = items.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val selectedFractionTarget = (selectedIndex.toFloat() + 0.5f) / items.size.toFloat()
    val selectedFraction by animateFloatAsState(
        targetValue = selectedFractionTarget,
        animationSpec = if (animationsEnabled) {
            tween(durationMillis = 520, easing = FastOutSlowInEasing)
        } else {
            tween(durationMillis = 0)
        },
        label = "bottom_nav_position"
    )
    val colorScheme = MaterialTheme.colorScheme
    val responsive = AppResponsive.dimensions()
    val barTop = 24.dp
    val barHeight = responsive.bottomBarHeight - barTop
    val indicatorSize = responsive.activeIconSize

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(responsive.bottomBarHeight)
        ) {
        val barWidth = maxWidth
        val indicatorCenterX = barWidth * selectedFraction
        val indicatorOffsetX = indicatorCenterX - indicatorSize / 2

        Canvas(modifier = Modifier.fillMaxWidth().height(responsive.bottomBarHeight)) {
            val top = barTop.toPx()
            val bottom = barHeight.toPx() + barTop.toPx()
            val center = size.width * selectedFraction
            val notchRadius = indicatorSize.toPx() * 0.62f
            val notchDepth = 18.dp.toPx()
            val edgeControl = 8.dp.toPx()

            val path = Path().apply {
                moveTo(0f, top)
                lineTo(center - notchRadius - edgeControl, top)
                cubicTo(
                    center - notchRadius, top,
                    center - notchRadius * 0.72f, top + notchDepth,
                    center - notchRadius * 0.38f, top + notchDepth
                )
                cubicTo(
                    center - notchRadius * 0.12f, top + notchDepth,
                    center - notchRadius * 0.12f, top,
                    center, top
                )
                cubicTo(
                    center + notchRadius * 0.12f, top,
                    center + notchRadius * 0.12f, top + notchDepth,
                    center + notchRadius * 0.38f, top + notchDepth
                )
                cubicTo(
                    center + notchRadius * 0.72f, top + notchDepth,
                    center + notchRadius, top,
                    center + notchRadius + edgeControl, top
                )
                lineTo(size.width, top)
                lineTo(size.width, bottom)
                lineTo(0f, bottom)
                close()
            }
            drawPath(path = path, color = colorScheme.surface)
            drawLine(
                color = colorScheme.outlineVariant.copy(alpha = 0.55f),
                start = androidx.compose.ui.geometry.Offset(0f, top),
                end = androidx.compose.ui.geometry.Offset(center - notchRadius - edgeControl, top),
                strokeWidth = 1.dp.toPx()
            )
        }

        Box(
            modifier = Modifier
                .offset(
                    x = indicatorOffsetX,
                    y = 0.dp
                )
                .size(indicatorSize)
                .zIndex(1f)
                .clickable(
                    interactionSource = MutableInteractionSource(),
                    indication = null,
                    role = Role.Button
                ) {},
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            androidx.compose.foundation.Canvas(modifier = Modifier.size(indicatorSize)) {
                drawCircle(
                    color = colorScheme.primary,
                    radius = size.minDimension / 2
                )
                drawCircle(
                    color = colorScheme.onPrimary.copy(alpha = 0.08f),
                    radius = size.minDimension / 2,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            BadgedBox(
                badge = {
                    if (items[selectedIndex].badgeCount > 0) {
                        Badge(
                            containerColor = colorScheme.error,
                            contentColor = colorScheme.onError
                        ) {
                            Text(
                                if (items[selectedIndex].badgeCount > 99) "99+"
                                else items[selectedIndex].badgeCount.toString(),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            ) {
                Icon(
                    imageVector = items[selectedIndex].selectedIcon,
                    contentDescription = items[selectedIndex].title,
                    tint = colorScheme.onPrimary,
                    modifier = Modifier.size(responsive.icon)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(responsive.bottomBarHeight)
                .padding(top = barTop),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = MutableInteractionSource(),
                            indication = null,
                            role = Role.Tab
                        ) {
                            if (!selected) onNavigate(item.route)
                        },
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top
                ) {
                    Spacer(
                        modifier = Modifier.height(
                            if (selected) indicatorSize - barTop + 8.dp
                            else barTop - 6.dp
                        )
                    )
                    if (!selected) {
                        BadgedBox(
                            badge = {
                                if (item.badgeCount > 0) {
                                    Badge(
                                        containerColor = colorScheme.error,
                                        contentColor = colorScheme.onError
                                    ) {
                                        Text(
                                            if (item.badgeCount > 99) "99+"
                                            else item.badgeCount.toString(),
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = item.inactiveIcon,
                                contentDescription = item.title,
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(responsive.icon)
                            )
                        }
                        Text(
                            text = item.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    } else {
                        Text(
                            text = item.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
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
