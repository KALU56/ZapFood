package com.example.food.ui.screens.vendor

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.ui.viewmodel.OrderViewModel
import com.example.food.ui.viewmodel.UserViewModel
import com.example.food.core.util.Resource
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.screens.vendor.components.VendorPlatformFeeCard

@Composable
fun VendorDashboardScreen(
    userViewModel: UserViewModel,
    orderViewModel: OrderViewModel,
    vendorStateManager: com.example.food.ui.viewmodel.VendorStateManager,
    onNavigateToAddMeal: () -> Unit,
    onNavigateToFeedback: () -> Unit
) {
    val user by userViewModel.user.collectAsState()
    val ordersState by orderViewModel.vendorOrders.collectAsState()
    val vendor by vendorStateManager.vendor.collectAsState()
    
    val isStoreOpen = vendor?.isActive == true

    LaunchedEffect(user) {
        user?.let { orderViewModel.fetchVendorOrders(it.userId) }
    }

    // Payment gate: only show orders that have been paid or are cash orders
    val paidOrdersState = when (val state = ordersState) {
        is Resource.Success -> {
            val paidOrders = state.data?.filter { order ->
                order.paymentStatus == com.example.food.data.model.PaymentStatus.PAID ||
                order.paymentType == com.example.food.data.model.PaymentType.CASH
            } ?: emptyList()
            Resource.Success(paidOrders)
        }
        else -> state
    }

    Scaffold(
        containerColor = AppColors.Background,
        topBar = {
            Column(
                modifier = Modifier
                    .background(AppColors.BackgroundSecondary)
                    .statusBarsPadding()
            ) {
                TopNavBar(
                    title = vendor?.businessName ?: "Command Center",
                    actions = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = AppSpacing.mediumSmall)
                        ) {
                            Switch(
                                checked = isStoreOpen,
                                onCheckedChange = { vendorStateManager.toggleActiveStatus(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AppColors.Success,
                                    checkedTrackColor = AppColors.Success.copy(alpha = 0.5f),
                                    uncheckedThumbColor = AppColors.TextMuted,
                                    uncheckedTrackColor = AppColors.ElevatedSurface
                                )
                            )
                            Spacer(Modifier.width(AppSpacing.small))
                            Text(
                                text = if (isStoreOpen) "OPEN" else "CLOSED",
                                color = if (isStoreOpen) AppColors.Success else AppColors.Error,
                                fontSize = AppTextSizes.micro,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = AppSpacing.medium, vertical = AppSpacing.mediumLarge),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.large)
        ) {
            // Quick Actions
            item {
                Text(
                    text = "Quick Actions",
                    color = AppColors.TextPrimary,
                    fontSize = AppTextSizes.subheading,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp
                )
                Spacer(Modifier.height(AppSpacing.mediumSmall))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)
                ) {
                    QuickActionCard(
                        title = "Add Meal",
                        icon = Icons.Default.Add,
                        color = AppColors.Primary,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToAddMeal
                    )
                    QuickActionCard(
                        title = "Update Stock",
                        icon = Icons.Default.Inventory,
                        color = AppColors.Secondary,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToAddMeal
                    )
                }
                Spacer(Modifier.height(AppSpacing.mediumSmall))
                QuickActionCard(
                    title = "Reviews & Feedback",
                    icon = Icons.Default.Star,
                    color = AppColors.Warning,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onNavigateToFeedback
                )
            }

            vendor?.let { currentVendor ->
                item {
                    VendorPlatformFeeCard(
                        vendor = currentVendor,
                        orders = (ordersState as? Resource.Success)?.data.orEmpty()
                    )
                }
            }

            // Urgent Notifications / Pending
            item {
                UrgentOrdersList(paidOrdersState)
            }
        }
    }
}

@Composable
fun QuickActionCard(
    title: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(56.dp)
            .clickable { onClick() },
        color = AppColors.BackgroundSecondary,
        shape = AppShapes.medium,
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = AppSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(AppShapes.small)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(AppSpacing.small))
            Text(
                text = title,
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = AppTextSizes.small
            )
        }
    }
}

@Composable
fun UrgentOrdersList(ordersState: Resource<List<com.example.food.data.model.Order>>) {
    val orders = (ordersState as? Resource.Success)?.data?.filter { 
        it.status == com.example.food.data.model.OrderStatus.READY
    } ?: emptyList()

    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)) {
        Text(
            text = "Urgent Attention",
            color = AppColors.TextPrimary,
            fontSize = AppTextSizes.subheading,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.3.sp
        )
        
        if (orders.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AppColors.BackgroundSecondary,
                shape = AppShapes.medium,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.TextPrimary.copy(alpha = 0.05f))
            ) {
                Text(
                    text = "All caught up! No urgent orders.",
                    modifier = Modifier.padding(AppSpacing.large),
                    color = AppColors.TextMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    fontSize = AppTextSizes.small
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)) {
                orders.forEach { order ->
                    UrgentOrderCard(order)
                }
            }
        }
    }
}

@Composable
fun UrgentOrderCard(order: com.example.food.data.model.Order) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppColors.BackgroundSecondary,
        shape = AppShapes.large,
        border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.TextPrimary.copy(alpha = 0.06f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                val isDineIn = order.type == com.example.food.data.model.OrderType.ONSITE
                val iconTint = if (isDineIn) AppColors.Warning else AppColors.Secondary

                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(AppShapes.medium)
                        .background(iconTint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDineIn) Icons.Default.Restaurant else Icons.Default.ShoppingBag,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(AppSpacing.medium))
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = order.customerName.ifBlank { "Guest" },
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = AppTextSizes.body
                    )
                    Text(
                        text = if (isDineIn) {
                            order.tableNote.takeIf { it.isNotBlank() }?.let { "On-site: $it" } ?: "On-site order ready"
                        } else {
                            "Awaiting Pickup"
                        },
                        color = AppColors.TextMuted,
                        fontSize = AppTextSizes.small,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(AppColors.TextPrimary.copy(alpha = 0.05f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = AppColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
