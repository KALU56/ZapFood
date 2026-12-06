package com.example.food.ui.screens.orders

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.core.util.Resource
import com.example.food.data.model.OrderStatus
import com.example.food.data.model.OrderTimeline
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.viewmodel.OrderTrackingViewModel
import com.example.food.ui.components.QRCodeDisplay
import java.text.SimpleDateFormat
import java.util.*
import com.example.food.localization.t

@Composable
fun OrderTrackingScreen(
    orderId: String,
    onNavigateBack: () -> Unit,
    onShowQRCode: (String) -> Unit,
    onNavigateToTableScan: () -> Unit,
    viewModel: OrderTrackingViewModel = viewModel(),
    userViewModel: com.example.food.ui.viewmodel.UserViewModel = viewModel()
) {
    val timelineResource by viewModel.timelineState.collectAsState()
    val user by userViewModel.user.collectAsState()

    LaunchedEffect(orderId) {
        viewModel.observeOrder(orderId)
    }

    // LEVEL 2 TEST — Real local notification trigger
    val context = androidx.compose.ui.platform.LocalContext.current
    
    // Translate notification strings outside LaunchedEffect
    val notifAcceptedTitle = t("tracking.notification.accepted")
    val notifAcceptedMsg = t("tracking.notification.accepted_msg")
    val notifPreparingTitle = t("tracking.notification.preparing")
    val notifPreparingMsg = t("tracking.notification.preparing_msg")
    
    LaunchedEffect(timelineResource) {
        val resource = timelineResource
        if (resource is Resource.Success) {
            val timeline = resource.data
            if (timeline != null) {
                when (timeline.currentStatus) {
                    com.example.food.data.model.OrderStatus.ACCEPTED -> {
                        user?.userId?.let { uid ->
                            com.example.food.core.util.LocalNotificationHelper.showOrderNotification(
                                context,
                                uid,
                                notifAcceptedTitle,
                                notifAcceptedMsg
                            )
                        }
                    }
                    com.example.food.data.model.OrderStatus.PREPARING -> {
                        user?.userId?.let { uid ->
                            com.example.food.core.util.LocalNotificationHelper.showOrderNotification(
                                context,
                                uid,
                                notifPreparingTitle,
                                notifPreparingMsg
                            )
                        }
                    }
                    else -> {}
                }
            }
        }
    }

    Scaffold(
        containerColor = Color(0xFF0F0F0F),
        topBar = {
            TopNavBar(title = t("tracking.title"), onBackClick = onNavigateBack)
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (val resource = timelineResource) {
                is Resource.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFFF16B24))
                    }
                }
                is Resource.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = resource.message ?: t("tracking.error"), color = Color.Red)
                    }
                }
                is Resource.Success -> {
                    val timeline = resource.data
                    if (timeline != null) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Contextual Notification Permission Request
                            var showNotifyTooltip by remember { mutableStateOf(true) }
                            val hasNotifyPermission = com.example.food.core.util.permissions.PermissionManager.hasNotificationPermission(context)
                            
                            if (showNotifyTooltip && !hasNotifyPermission) {
                                com.example.food.ui.components.onboarding.ContextualTooltip(
                                    text = t("tracking.notify_permission"),
                                    isVisible = true,
                                    onDismiss = { showNotifyTooltip = false },
                                    modifier = Modifier.padding(16.dp)
                                )
                                
                                // Automatically trigger permission dialog when they see the tooltip
                                SideEffect {
                                    val activity = context as? android.app.Activity
                                    if (activity != null) {
                                        com.example.food.core.util.permissions.PermissionManager.requestNotificationPermission(activity, 1002)
                                    }
                                }
                            }
                            
                            OrderTrackingContent(
                                timeline = timeline, 
                                onRefresh = { viewModel.observeOrder(orderId) },
                                onShowQRCode = { onShowQRCode(orderId) },
                                onNavigateToTableScan = onNavigateToTableScan,
                                onCheckIn = { tableNum -> viewModel.checkIn(orderId, tableNum) },
                                onSettleBill = { viewModel.settleBill(orderId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrderTrackingContent(
    timeline: OrderTimeline, 
    onRefresh: () -> Unit,
    onShowQRCode: () -> Unit,
    onNavigateToTableScan: () -> Unit,
    onCheckIn: (String) -> Unit,
    onSettleBill: () -> Unit
) {
    val statuses = if (timeline.orderType == com.example.food.data.model.OrderType.DINE_IN) {
        listOf(OrderStatus.BOOKED, OrderStatus.ARRIVED, OrderStatus.DELIVERED)
    } else {
        OrderStatus.values().filter { 
            it != OrderStatus.CANCELLED && (timeline.orderType == com.example.food.data.model.OrderType.DELIVERY || it != OrderStatus.ON_THE_WAY)
        }
    }
    val currentStatusIndex = statuses.indexOf(timeline.currentStatus)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        // Header Card
        TrackingHeaderCard(timeline)

        Spacer(modifier = Modifier.height(32.dp))

        // Animated Progress Bar (Horizontal)
        HorizontalProgressIndicator(currentStatusIndex, statuses.size)

        Spacer(modifier = Modifier.height(32.dp))

        // Vertical Timeline
        Text(
            text = t("tracking.order_journey"),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Arrive & Eat Specific UI
        if (timeline.orderType == com.example.food.data.model.OrderType.DINE_IN) {
            when (timeline.currentStatus) {
                OrderStatus.BOOKED -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1A1A1A)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(t("tracking.dine_in.arrived_question"), color = Color.White, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = onNavigateToTableScan,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF16B24))
                            ) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(t("tracking.dine_in.scan_table"))
                            }
                        }
                    }
                }
                OrderStatus.ARRIVED -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1A1A1A)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(t("tracking.dine_in.enjoy_meal"), color = Color.White, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = onSettleBill,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF16B24))
                            ) {
                                Text(t("tracking.dine_in.settle_bill"))
                            }
                        }
                    }
                }
                else -> {}
            }
        }

        // Show QR Code for Takeaway if generated and not delivered
        if (timeline.orderType == com.example.food.data.model.OrderType.TAKEAWAY && 
            timeline.pickupQRCode.isNotBlank() && 
            timeline.currentStatus != OrderStatus.DELIVERED) {
            
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF1A1A1A)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = t("tracking.takeaway.paid"), tint = Color(0xFF4CAF50), modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(t("tracking.takeaway.paid"), color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Default.Refresh, contentDescription = t("tracking.takeaway.refresh"), tint = Color.Gray)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = t("tracking.takeaway.present_code"),
                        color = Color.LightGray,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            QRCodeDisplay(
                                payload = timeline.pickupQRCode,
                                size = 160.dp
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Button(
                                onClick = onShowQRCode,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF16B24)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(t("tracking.takeaway.view_qr"))
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        text = t("tracking.takeaway.token", "token" to timeline.pickupToken),
                        color = Color(0xFFF16B24),
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        letterSpacing = 2.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            itemsIndexed(statuses) { index, status ->
                TimelineItem(
                    status = status,
                    isCompleted = index < currentStatusIndex,
                    isCurrent = index == currentStatusIndex,
                    isLast = index == statuses.size - 1,
                    history = timeline.history.find { it.status == status }
                )
            }
        }
    }
}

@Composable
fun TrackingHeaderCard(timeline: OrderTimeline) {
    val headerTitle = when (timeline.orderType) {
        com.example.food.data.model.OrderType.DELIVERY -> t("tracking.estimated_delivery")
        com.example.food.data.model.OrderType.TAKEAWAY -> t("tracking.estimated_pickup")
        com.example.food.data.model.OrderType.DINE_IN -> t("tracking.estimated_service")
        else -> t("tracking.estimated_time")
    }
    
    val headerIcon = when (timeline.orderType) {
        com.example.food.data.model.OrderType.DELIVERY -> Icons.Default.DirectionsBike
        com.example.food.data.model.OrderType.TAKEAWAY -> Icons.Default.ShoppingBag
        com.example.food.data.model.OrderType.DINE_IN -> Icons.Default.Restaurant
        else -> Icons.Default.Timer
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(text = headerTitle, fontSize = 12.sp, color = Color.Gray)
                Text(
                    text = if (timeline.currentStatus == OrderStatus.DELIVERED) t("tracking.arrived") else t("tracking.time_range"),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
            
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF16B24).copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = headerIcon,
                    contentDescription = null,
                    tint = Color(0xFFF16B24),
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
fun HorizontalProgressIndicator(currentIndex: Int, totalSteps: Int) {
    val progress = (currentIndex.toFloat() / (totalSteps - 1)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "progress"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF2A2A2A))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFF16B24), Color(0xFFFF9800))
                        )
                    )
            )
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = t("tracking.order_placed"), fontSize = 10.sp, color = Color.Gray)
            Text(text = t("tracking.enjoy"), fontSize = 10.sp, color = Color.Gray)
        }
    }
}

@Composable
fun TimelineItem(
    status: OrderStatus,
    isCompleted: Boolean,
    isCurrent: Boolean,
    isLast: Boolean,
    history: com.example.food.data.model.OrderStatusHistory?
) {
    val color = when {
        isCompleted -> Color(0xFFF16B24)
        isCurrent -> Color(0xFFF16B24)
        else -> Color(0xFF2A2A2A)
    }

    val icon = when (status) {
        OrderStatus.PENDING, OrderStatus.BOOKED -> Icons.Default.Receipt
        OrderStatus.ACCEPTED -> Icons.Default.CheckCircle
        OrderStatus.PREPARING -> Icons.Default.Restaurant
        OrderStatus.READY -> Icons.Default.Fastfood
        OrderStatus.ARRIVED -> Icons.Default.TableBar
        OrderStatus.ON_THE_WAY -> Icons.Default.DirectionsBike
        OrderStatus.DELIVERED -> Icons.Default.Celebration
        else -> Icons.Default.Help
    }

    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        // Timeline Connector
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (isCurrent) Color.White else color)
                    .padding(if (isCurrent) 4.dp else 0.dp)
                    .background(color, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isCurrent || isCompleted) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isCurrent) color else Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(if (isCompleted) Color(0xFFF16B24) else Color(0xFF2A2A2A))
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Content
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Text(
                text = formatStatusName(status),
                fontSize = 16.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                color = if (isCurrent || isCompleted) Color.White else Color.Gray
            )
            
            if (history != null) {
                val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(history.timestamp))
                Text(text = time, fontSize = 12.sp, color = Color.Gray)
            } else if (isCurrent) {
                Text(text = t("tracking.in_progress"), fontSize = 12.sp, color = Color(0xFFF16B24))
            }
        }
    }
}

@Composable
private fun formatStatusName(status: OrderStatus): String {
    return when (status) {
        OrderStatus.INITIATED -> t("orders.status.initiated")
        OrderStatus.PAYMENT_PENDING -> t("orders.status.payment_pending")
        OrderStatus.PAYMENT_PROCESSING -> t("orders.status.payment_processing")
        OrderStatus.PAID -> t("orders.status.paid")
        OrderStatus.SENT_TO_VENDOR -> t("orders.status.sent_to_vendor")
        OrderStatus.PENDING -> t("orders.status.pending")
        OrderStatus.ACCEPTED -> t("orders.status.accepted")
        OrderStatus.PREPARING -> t("orders.status.preparing")
        OrderStatus.READY -> t("orders.status.ready")
        OrderStatus.ON_THE_WAY -> t("orders.status.on_the_way")
        OrderStatus.DELIVERED -> t("orders.status.delivered")
        OrderStatus.COMPLETED -> t("orders.status.completed")
        OrderStatus.CANCELLED -> t("orders.status.cancelled")
        OrderStatus.BOOKED -> t("orders.status.booked")
        OrderStatus.ARRIVED -> t("orders.status.arrived")
    }
}
