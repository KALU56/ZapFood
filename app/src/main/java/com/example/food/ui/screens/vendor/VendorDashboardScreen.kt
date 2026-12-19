package com.example.food.ui.screens.vendor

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
        containerColor = Color(0xFF0F0F0F),
        topBar = {
            Column(
                modifier = Modifier
                    .background(Color(0xFF1A1A1A))
                    .statusBarsPadding()
            ) {
                TopNavBar(
                    title = vendor?.businessName ?: "Command Center",
                    actions = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Switch(
                                checked = isStoreOpen,
                                onCheckedChange = { vendorStateManager.toggleActiveStatus(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF4CAF50),
                                    checkedTrackColor = Color(0xFF4CAF50).copy(alpha = 0.5f),
                                    uncheckedThumbColor = Color.Gray,
                                    uncheckedTrackColor = Color.DarkGray
                                )
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isStoreOpen) "OPEN" else "CLOSED",
                                color = if (isStoreOpen) Color(0xFF4CAF50) else Color.Red,
                                fontSize = 11.sp,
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Quick Actions
            item {
                Text(
                    text = "Quick Actions",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionCard(
                        title = "Add Meal",
                        icon = Icons.Default.Add,
                        color = Color(0xFFF16B24),
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToAddMeal
                    )
                    QuickActionCard(
                        title = "Update Stock",
                        icon = Icons.Default.Inventory,
                        color = Color(0xFF2196F3),
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToAddMeal
                    )
                }
                Spacer(Modifier.height(12.dp))
                QuickActionCard(
                    title = "Reviews & Feedback",
                    icon = Icons.Default.Star,
                    color = Color(0xFFFFB300),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onNavigateToFeedback
                )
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
        color = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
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
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun UrgentOrdersList(ordersState: Resource<List<com.example.food.data.model.Order>>) {
    val orders = (ordersState as? Resource.Success)?.data?.filter { 
        it.status == com.example.food.data.model.OrderStatus.READY
    } ?: emptyList()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Urgent Attention",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.3.sp
        )
        
        if (orders.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF1A1A1A),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
            ) {
                Text(
                    text = "All caught up! No urgent orders.",
                    modifier = Modifier.padding(28.dp),
                    color = Color.Gray,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    fontSize = 14.sp
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
        color = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                val isDineIn = order.type == com.example.food.data.model.OrderType.ONSITE
                val iconTint = if (isDineIn) Color.Yellow else Color(0xFF9C27B0)

                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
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
                Spacer(Modifier.width(16.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = order.customerName.ifBlank { "Guest" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = if (isDineIn) {
                            order.tableNote.takeIf { it.isNotBlank() }?.let { "On-site: $it" } ?: "On-site order ready"
                        } else {
                            "Awaiting Pickup"
                        },
                        color = Color.Gray,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.05f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
