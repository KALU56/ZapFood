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
import com.example.food.data.model.PaymentStatus
import com.example.food.data.model.PaymentType
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.components.PaymentBankSelector
import com.example.food.ui.viewmodel.OrderTrackingViewModel
import com.example.food.core.util.TransferPayment
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.launch

@Composable
fun OrderTrackingScreen(
    orderId: String,
    onNavigateBack: () -> Unit,
    viewModel: OrderTrackingViewModel = viewModel(),
    userViewModel: com.example.food.ui.viewmodel.UserViewModel = viewModel()
) {
    val timelineResource by viewModel.timelineState.collectAsState()
    val user by userViewModel.user.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(orderId) {
        viewModel.observeOrder(orderId)
    }

    val context = androidx.compose.ui.platform.LocalContext.current

    Scaffold(
        containerColor = Color(0xFF0F0F0F),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopNavBar(title = "Track Order", onBackClick = onNavigateBack)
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
                        Text(text = resource.message ?: "Failed to load tracking data", color = Color.Red)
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
                                    text = "Enable notifications to track your delivery in real-time!",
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
                                onResubmitPayment = { bank, reference, extra ->
                                    viewModel.resubmitTransferPayment(
                                        orderId,
                                        bank,
                                        reference,
                                        extra
                                    ) { result ->
                                        scope.launch {
                                            when (result) {
                                                is Resource.Success -> snackbarHostState.showSnackbar(
                                                    "Payment details sent to the vendor."
                                                )
                                                is Resource.Error -> snackbarHostState.showSnackbar(
                                                    result.message ?: "Could not resubmit payment details."
                                                )
                                                is Resource.Loading -> Unit
                                            }
                                        }
                                    }
                                }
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
    onResubmitPayment: (String, String, String) -> Unit = { _, _, _ -> }
) {
    val statuses = if (timeline.orderType == com.example.food.data.model.OrderType.DELIVERY) {
        listOf(
            OrderStatus.PLACED,
            OrderStatus.ACCEPTED,
            OrderStatus.PREPARING,
            OrderStatus.READY,
            OrderStatus.PICKED_UP,
            OrderStatus.DELIVERED
        )
    } else {
        listOf(
            OrderStatus.PLACED,
            OrderStatus.ACCEPTED,
            OrderStatus.PREPARING,
            OrderStatus.READY,
            OrderStatus.COMPLETED
        )
    }
    val currentStatusIndex = statuses.indexOf(timeline.currentStatus)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        // Header Card
        TrackingHeaderCard(timeline)

        if (timeline.orderType == com.example.food.data.model.OrderType.DELIVERY) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Drop-off: ${com.example.food.core.DropOffPoints.displayNameForKey(timeline.dropOffKey)}",
                color = Color.LightGray,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        if (timeline.paymentType == PaymentType.TRANSFER) {
            Spacer(modifier = Modifier.height(12.dp))
            TransferPaymentStatusCard(timeline, onResubmitPayment)
        }

        if (timeline.orderType == com.example.food.data.model.OrderType.ONSITE &&
            timeline.dineInNote.isNotBlank()
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "On-site note: ${timeline.dineInNote}",
                color = Color.LightGray,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Delivery Tracking Section (Delivery 4)
        com.example.food.ui.screens.orders.components.DeliveryTrackingSection(orderId = timeline.orderId)

        Spacer(modifier = Modifier.height(32.dp))

        // Animated Progress Bar (Horizontal)
        HorizontalProgressIndicator(currentStatusIndex, statuses.size)

        Spacer(modifier = Modifier.height(32.dp))

        // Vertical Timeline
        Text(
            text = "Order Journey",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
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
private fun TransferPaymentStatusCard(
    timeline: OrderTimeline,
    onResubmitPayment: (String, String, String) -> Unit
) {
    var bank by remember(timeline.orderId, timeline.paymentStatus) {
        mutableStateOf(timeline.paymentBank.orEmpty())
    }
    var reference by remember(timeline.orderId, timeline.paymentStatus) {
        mutableStateOf("")
    }
    var extra by remember(timeline.orderId, timeline.paymentStatus) {
        mutableStateOf("")
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val paymentMessage = when (timeline.paymentStatus) {
        PaymentStatus.INITIATED, PaymentStatus.AWAITING_PAYMENT ->
            if (timeline.currentStatus == OrderStatus.READY) "Your food is ready, pay now" else "Waiting for food to be ready"
        PaymentStatus.PENDING_CHECK -> "Waiting for payment check"
        PaymentStatus.PAID -> "Paid"
        PaymentStatus.FAILED -> "Payment rejected - send a correct reference"
        PaymentStatus.NOT_REQUIRED -> ""
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                paymentMessage,
                color = if (timeline.paymentStatus == PaymentStatus.FAILED) Color.Red else Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Amount: ETB ${"%,.2f".format(timeline.total)}",
                color = Color.LightGray
            )
            val showPaymentForm = timeline.currentStatus == OrderStatus.READY &&
                timeline.paymentStatus in listOf(PaymentStatus.AWAITING_PAYMENT, PaymentStatus.FAILED)

            if (showPaymentForm) {
                PaymentBankSelector(selectedBank = bank, onBankSelected = { bank = it })
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it; validationError = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Transaction reference") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = extra,
                    onValueChange = { extra = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text("Sender account last 5 digits or phone (optional)")
                    },
                    singleLine = true
                )
                validationError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = {
                        validationError = TransferPayment.validate(bank, reference)
                        if (validationError == null) {
                            onResubmitPayment(bank, reference, extra)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (timeline.paymentStatus == PaymentStatus.FAILED) "Send new payment reference" else "Send payment reference")
                }
            }
        }
    }
}

@Composable
fun TrackingHeaderCard(timeline: OrderTimeline) {
    val headerTitle = when (timeline.orderType) {
        com.example.food.data.model.OrderType.DELIVERY -> "Estimated Delivery"
        com.example.food.data.model.OrderType.TAKEAWAY -> "Estimated Pickup"
        com.example.food.data.model.OrderType.ONSITE -> "Estimated Service"
        else -> "Estimated Time"
    }
    
    val headerIcon = when (timeline.orderType) {
        com.example.food.data.model.OrderType.DELIVERY -> Icons.Default.DirectionsBike
        com.example.food.data.model.OrderType.TAKEAWAY -> Icons.Default.ShoppingBag
        com.example.food.data.model.OrderType.ONSITE -> Icons.Default.Restaurant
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
                    text = if (timeline.currentStatus == OrderStatus.DELIVERED) "Arrived!" else "25 - 35 mins",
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
            Text(text = "Order Placed", fontSize = 10.sp, color = Color.Gray)
            Text(text = "Enjoy!", fontSize = 10.sp, color = Color.Gray)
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
        OrderStatus.PLACED -> Icons.Default.Receipt
        OrderStatus.ACCEPTED -> Icons.Default.CheckCircle
        OrderStatus.PREPARING -> Icons.Default.Restaurant
        OrderStatus.READY -> Icons.Default.Fastfood
        OrderStatus.PICKED_UP -> Icons.Default.DirectionsBike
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
                Text(text = "In progress...", fontSize = 12.sp, color = Color(0xFFF16B24))
            }
        }
    }
}

private fun formatStatusName(status: OrderStatus): String {
    return status.name.replace("_", " ").lowercase()
        .replaceFirstChar { it.uppercase() }
}
