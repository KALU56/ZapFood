package com.example.food.ui.screens.vendor

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.example.food.R
import com.example.food.core.util.Resource
import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import com.example.food.data.model.PaymentStatus
import com.example.food.data.model.PaymentType
import com.example.food.ui.viewmodel.OrderViewModel
import com.example.food.ui.viewmodel.UserViewModel
import com.example.food.ui.viewmodel.VerifyEtKeyViewModel
import com.example.food.ui.viewmodel.VerifyEtOrderState
import com.example.food.ui.viewmodel.VerifyEtPaymentViewModel
import com.example.food.core.util.TransferPayment
import com.example.food.ui.components.CardDetailsToggle
import com.example.food.ui.components.ExpandableCardDetails
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun VendorOrdersScreen(
    userViewModel: UserViewModel,
    orderViewModel: OrderViewModel,
    highlightOrderId: String? = null,
    onNavigateBack: (() -> Unit)? = null,
    verifyEtPaymentViewModel: VerifyEtPaymentViewModel =
        androidx.lifecycle.viewmodel.compose.viewModel(),
    verifyEtKeyViewModel: VerifyEtKeyViewModel =
        androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val user by userViewModel.user.collectAsState()
    val ordersState by orderViewModel.vendorOrders.collectAsState()
    val pendingOrderWrites by orderViewModel.pendingOrderWrites.collectAsState()
    val verifyEtStates by verifyEtPaymentViewModel.states.collectAsState()
    val verifyEtKeyState by verifyEtKeyViewModel.uiState.collectAsState()
    
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf(
        R.string.vendor_section_new,
        R.string.vendor_section_preparing,
        R.string.vendor_section_ready,
        R.string.vendor_section_handed_done
    )
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var verifyOrder by remember { mutableStateOf<Order?>(null) }

    LaunchedEffect(user) {
        user?.let {
            android.util.Log.d("VENDOR_ORDERS", "Fetching orders for vendor: ${it.userId}")
            orderViewModel.fetchVendorOrders(it.userId)
            verifyEtKeyViewModel.observe(it.userId)
        }
    }

    LaunchedEffect(ordersState, verifyEtKeyState.hasKey) {
        val orders = (ordersState as? Resource.Success<List<Order>>)?.data.orEmpty()
        verifyEtPaymentViewModel.processPendingOrders(orders, verifyEtKeyState.hasKey)
    }

    LaunchedEffect(highlightOrderId, ordersState) {
        if (!highlightOrderId.isNullOrBlank() && ordersState is Resource.Success) {
            val targetOrder = (ordersState as Resource.Success<List<Order>>).data
                ?.firstOrNull { it.orderId == highlightOrderId }
            if (targetOrder != null) {
                selectedTab = when (targetOrder.status) {
                    OrderStatus.PLACED -> 0
                    OrderStatus.ACCEPTED, OrderStatus.PREPARING -> 1
                    OrderStatus.READY -> 2
                    OrderStatus.PICKED_UP, OrderStatus.DELIVERED,
                    OrderStatus.COMPLETED, OrderStatus.CANCELLED,
                    OrderStatus.REJECTED -> 3
                    else -> selectedTab
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = AppColors.Background,
        topBar = {
            Column(modifier = Modifier.background(AppColors.BackgroundSecondary)) {
                com.example.food.ui.components.TopNavBar(
                    title = "Order Management",
                    onBackClick = onNavigateBack
                )
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = AppColors.Primary,
                    edgePadding = 16.dp,
                    indicator = { tabPositions ->
                        TabRowDefaults.Indicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = AppColors.Primary
                        )
                    },
                    divider = {}
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        stringResource(title),
                                        fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                                    )
                                    Spacer(Modifier.width(AppSpacing.small))
                                    Badge {
                                        val allOrders = (ordersState as? Resource.Success<List<Order>>)
                                            ?.data.orEmpty()
                                        Text(
                                            allOrders.count { it.status.belongsToSection(index) }
                                                .toString()
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { padding ->
        val filteredOrders = remember(ordersState, selectedTab) {
            val allOrders = (ordersState as? Resource.Success<List<Order>>)?.data.orEmpty()
            allOrders.filter { it.status.belongsToSection(selectedTab) }
        }

        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (ordersState is Resource.Loading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = AppColors.Primary)
            } else if (ordersState is Resource.Error) {
                com.example.food.ui.components.EmptyState(
                    title = stringResource(R.string.no_connection_title),
                    message = stringResource(R.string.no_connection_description),
                    modifier = Modifier.align(Alignment.Center),
                    actionLabel = stringResource(R.string.network_retry),
                    onAction = { user?.userId?.let(orderViewModel::retryFetchVendorOrders) }
                )
            } else if (filteredOrders.isEmpty()) {
                Text(
                    text = stringResource(R.string.vendor_no_orders),
                    color = AppColors.TextMuted,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(AppSpacing.medium),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
                ) {
                    items(filteredOrders) { order ->
                        VendorProfessionalOrderCard(
                            order = order,
                            isHighlighted = !highlightOrderId.isNullOrBlank() && order.orderId == highlightOrderId,
                            onUpdateStatus = { nextStatus ->
                                user?.let { activeUser ->
                                    orderViewModel.updateStatus(activeUser, order.orderId, nextStatus) { result ->
                                        if (result is Resource.Error) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    result.message ?: "Could not update order status."
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            onHandOverDelivery = { orderId ->
                                orderViewModel.handOverDelivery(orderId) { result ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (result is Resource.Success) {
                                                "Delivery handed to deliverer."
                                            } else {
                                                (result as? Resource.Error)?.message
                                                    ?: "Could not hand over this delivery."
                                            }
                                        )
                                    }
                                }
                            },
                            isWriting = order.orderId in pendingOrderWrites,
                            onMarkTransferPaid = { orderId ->
                                orderViewModel.markTransferPaymentPaid(orderId) { result ->
                                    scope.launch {
                                        val message = if (result is Resource.Success) {
                                            "Payment marked as paid."
                                        } else {
                                            (result as? Resource.Error)?.message
                                                ?: "Could not mark payment as paid."
                                        }
                                        snackbarHostState.showSnackbar(message)
                                    }
                                }
                            },
                            onRejectTransferPayment = { orderId ->
                                orderViewModel.rejectTransferPayment(orderId) { result ->
                                    scope.launch {
                                        val message = if (result is Resource.Success) {
                                            "Payment rejected."
                                        } else {
                                            (result as? Resource.Error)?.message
                                                ?: "Could not reject payment."
                                        }
                                        snackbarHostState.showSnackbar(message)
                                    }
                                }
                            },
                            onOpenVerifyEt = { order ->
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                    as android.content.ClipboardManager
                                clipboard.setPrimaryClip(
                                    android.content.ClipData.newPlainText("Payment reference", order.paymentRef.orEmpty())
                                )
                                verifyOrder = order
                                scope.launch {
                                    snackbarHostState.showSnackbar("Reference copied to clipboard.")
                                }
                            },
                            verifyEtState = verifyEtStates[order.orderId],
                            onCheckNow = { verifyEtPaymentViewModel.checkNow(order) }
                        )
                    }
                }

                verifyOrder?.let { order ->
                    VerifyEtDialog(
                        order = order,
                        onDismiss = { verifyOrder = null }
                    )
                }
            }
        }
    }
}

@Composable
fun VendorProfessionalOrderCard(
    order: Order,
    onUpdateStatus: (OrderStatus) -> Unit,
    onHandOverDelivery: (String) -> Unit = {},
    isWriting: Boolean = false,
    isHighlighted: Boolean = false,
    onMarkTransferPaid: (String) -> Unit = {},
    onRejectTransferPayment: (String) -> Unit = {},
    onOpenVerifyEt: (Order) -> Unit = {},
    verifyEtState: VerifyEtOrderState? = null,
    onCheckNow: () -> Unit = {}
) {
    val dateFormat = remember { SimpleDateFormat("HH:mm, dd MMM", Locale.getDefault()) }
    var showConfirmPaid by remember { mutableStateOf(false) }
    var showOrderDetails by rememberSaveable(order.orderId) { mutableStateOf(false) }
    val hasOrderDetails = order.tableNote.isNotBlank() ||
        order.items.isNotEmpty() ||
        order.type == com.example.food.data.model.OrderType.DELIVERY ||
        (order.paymentType == PaymentType.TRANSFER &&
            order.paymentStatus == PaymentStatus.PENDING_CHECK)
    
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppColors.BackgroundSecondary,
        shape = AppShapes.medium,
        border = androidx.compose.foundation.BorderStroke(
            width = if (isHighlighted) 2.dp else 1.dp,
            color = if (isHighlighted) AppColors.Primary else AppColors.ElevatedSurface
        )
    ) {
        Column(modifier = Modifier.padding(AppSpacing.medium)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "Order #${order.orderId.take(6).uppercase()}", fontWeight = FontWeight.Black, color = AppColors.TextPrimary, fontSize = AppTextSizes.body)
                        Spacer(Modifier.width(AppSpacing.small))
                        OrderStatusBadge(order.status)
                    }
                    Text(text = order.customerName, fontSize = AppTextSizes.caption, color = AppColors.TextMuted)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = dateFormat.format(Date(order.createdAt)), fontSize = AppTextSizes.caption, color = AppColors.TextMuted)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (order.type == com.example.food.data.model.OrderType.DELIVERY) Icons.Default.LocalShipping else Icons.Default.ShoppingBag,
                            contentDescription = null,
                            tint = AppColors.Primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(AppSpacing.xSmall))
                        Text(
                            text = order.type.name,
                            fontSize = AppTextSizes.micro,
                            color = AppColors.Primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (hasOrderDetails) {
                    CardDetailsToggle(
                        expanded = showOrderDetails,
                        onToggle = { showOrderDetails = !showOrderDetails }
                    )
                }
            }
            ExpandableCardDetails(expanded = showOrderDetails && hasOrderDetails) {
                order.tableNote.takeIf { it.isNotBlank() }?.let { note ->
                    Text(
                        text = "On-site note: $note",
                        fontSize = AppTextSizes.caption,
                        color = AppColors.TextSecondary
                    )
                }
                order.items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = "${item.quantity}x ${item.name}", fontSize = AppTextSizes.small, color = AppColors.TextSecondary)
                        Text(text = "ETB ${"%,.0f".format(item.price * item.quantity)}", fontSize = AppTextSizes.small, color = AppColors.TextMuted)
                    }
                }
                if (order.type == com.example.food.data.model.OrderType.DELIVERY) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = AppColors.ElevatedSurface,
                        shape = AppShapes.small
                    ) {
                        Column(modifier = Modifier.padding(AppSpacing.mediumSmall)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(AppSpacing.small))
                                Text(text = "Delivery Area", fontSize = AppTextSizes.caption, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
                            }
                            Spacer(modifier = Modifier.height(AppSpacing.small))
                            Text(
                                text = com.example.food.core.DropOffPoints.displayNameForKey(order.dropOffKey),
                                fontSize = AppTextSizes.small,
                                color = AppColors.TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.medium))
            Divider(color = AppColors.ElevatedSurface)
            Spacer(modifier = Modifier.height(AppSpacing.medium))

            // Delivery Dispatch Section (Delivery 3)
            com.example.food.ui.screens.vendor.components.VendorDeliverySection(
                order = order,
                isWriting = isWriting,
                onHandOver = { onHandOverDelivery(order.orderId) }
            )

            Spacer(modifier = Modifier.height(AppSpacing.medium))

            // Payment Method Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (order.paymentType == com.example.food.data.model.PaymentType.CASH) Icons.Default.Money else Icons.Default.CreditCard,
                        contentDescription = null,
                        tint = AppColors.TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.small))
                    Text(
                        text = "${order.paymentType.name} • ${order.paymentStatus.name}",
                        fontSize = AppTextSizes.micro,
                        color = AppColors.TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.medium))

            if (order.paymentType == PaymentType.TRANSFER &&
                order.paymentStatus == PaymentStatus.PENDING_CHECK
            ) {
                ExpandableCardDetails(expanded = showOrderDetails && hasOrderDetails) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = AppColors.ElevatedSurface,
                        shape = AppShapes.small
                    ) {
                        Column(
                            modifier = Modifier.padding(AppSpacing.mediumSmall),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.xSmall)
                        ) {
                            Text("Transfer payment details", color = AppColors.TextPrimary, fontWeight = FontWeight.Bold)
                            Text("Bank/wallet: ${order.paymentBank.orEmpty()}", color = AppColors.TextSecondary)
                            Text("Reference: ${order.paymentRef.orEmpty()}", color = AppColors.TextSecondary)
                            order.paymentExtra?.takeIf(String::isNotBlank)?.let {
                                Text("Sender details: $it", color = AppColors.TextSecondary)
                            }
                            Text(
                                "Amount due: ETB ${"%,.2f".format(order.total)}",
                                color = AppColors.Primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (order.paymentType == PaymentType.TRANSFER) {
                when (order.paymentStatus) {
                    PaymentStatus.INITIATED, PaymentStatus.AWAITING_PAYMENT -> Text(
                        "Awaiting payment",
                        color = AppColors.TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                    PaymentStatus.PAID -> Text(
                        if (verifyEtState == VerifyEtOrderState.PaidVerified) {
                            "Paid (verified)"
                        } else {
                            "Paid"
                        },
                        color = AppColors.Success,
                        fontWeight = FontWeight.Bold
                    )
                    PaymentStatus.FAILED -> Text(
                        "Payment rejected",
                        color = AppColors.Primary,
                        fontWeight = FontWeight.Bold
                    )
                    PaymentStatus.NOT_REQUIRED -> Unit
                    PaymentStatus.PENDING_CHECK -> when (verifyEtState) {
                        VerifyEtOrderState.Checking -> Text(
                            "Checking with verify.et...",
                            color = AppColors.Primary,
                            fontWeight = FontWeight.Bold
                        )
                        VerifyEtOrderState.NeedsKey -> Text(
                            "Automatic check is off",
                            color = AppColors.Warning
                        )
                        VerifyEtOrderState.PaidVerified -> Text(
                            "Paid (verified)",
                            color = AppColors.Success,
                            fontWeight = FontWeight.Bold
                        )
                        is VerifyEtOrderState.Failed -> Text(
                            "Not accepted: ${verifyEtState.failure.message}",
                            color = AppColors.Primary
                        )
                        is VerifyEtOrderState.ServiceError -> Text(
                            "Service error: ${verifyEtState.message}",
                            color = AppColors.Warning
                        )
                        null -> Unit
                    }
                }
                if (order.paymentStatus == PaymentStatus.PENDING_CHECK &&
                    order.status in setOf(OrderStatus.PLACED, OrderStatus.ACCEPTED, OrderStatus.PREPARING, OrderStatus.READY)
                ) {
                    TextButton(
                        onClick = onCheckNow,
                        enabled = verifyEtState != VerifyEtOrderState.Checking
                    ) {
                        Text("Check now")
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Total Amount", fontSize = AppTextSizes.micro, color = AppColors.TextMuted)
                        Text(
                            text = "ETB ${"%,.0f".format(order.total)}",
                            fontSize = AppTextSizes.title,
                            fontWeight = FontWeight.Black,
                            color = AppColors.Primary
                        )
                    }

                    if (order.type != com.example.food.data.model.OrderType.DELIVERY ||
                        order.status != OrderStatus.READY
                    ) Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
                        when (order.status) {
                            OrderStatus.PLACED -> {
                                Button(
                                    onClick = { onUpdateStatus(OrderStatus.ACCEPTED) },
                                    enabled = TransferPayment.canVendorAccept(order) && !isWriting,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                    shape = AppShapes.small
                                ) {
                                    VendorPendingActionText(isWriting, "Accept")
                                }
                            }
                            OrderStatus.ACCEPTED -> {
                                Button(
                                    onClick = { onUpdateStatus(OrderStatus.PREPARING) },
                                    enabled = !isWriting,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                    shape = AppShapes.small
                                ) {
                                    VendorPendingActionText(isWriting, "Start Prep")
                                }
                            }
                            OrderStatus.PREPARING -> {
                                Button(
                                    onClick = { onUpdateStatus(OrderStatus.READY) },
                                    enabled = !isWriting,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AppColors.Success,
                                        contentColor = AppColors.OnSuccess
                                    ),
                                    shape = AppShapes.small
                                ) {
                                    VendorPendingActionText(isWriting, "Mark Ready")
                                }
                            }
                            OrderStatus.READY -> {
                                Button(
                                    onClick = { onUpdateStatus(OrderStatus.COMPLETED) },
                                    enabled = TransferPayment.canHandOver(order) && !isWriting,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AppColors.Success,
                                        contentColor = AppColors.OnSuccess
                                    ),
                                    shape = AppShapes.small
                                ) {
                                    VendorPendingActionText(
                                        isWriting,
                                        if (TransferPayment.canHandOver(order)) "Completed"
                                        else "Waiting for payment"
                                    )
                                }
                            }
                            else -> {}
                        }
                    }
                }

            }

            if (order.paymentType == PaymentType.TRANSFER &&
                order.paymentStatus == PaymentStatus.PENDING_CHECK &&
                order.status in setOf(OrderStatus.PLACED, OrderStatus.ACCEPTED, OrderStatus.PREPARING, OrderStatus.READY)
            ) {
                Spacer(modifier = Modifier.height(AppSpacing.mediumSmall))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = AppColors.Card,
                    shape = AppShapes.small,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.Border)
                ) {
                    Column(
                        modifier = Modifier.padding(AppSpacing.mediumSmall),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
                    ) {
                        Text("Payment review", color = AppColors.TextPrimary, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
                        ) {
                            Button(
                                onClick = { showConfirmPaid = true },
                                enabled = !isWriting,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AppColors.Success,
                                    contentColor = AppColors.OnSuccess
                                )
                            ) {
                                VendorPendingActionText(isWriting, "Mark as paid")
                            }
                            OutlinedButton(
                                onClick = { onRejectTransferPayment(order.orderId) },
                                enabled = !isWriting,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                VendorPendingActionText(isWriting, "Reject payment")
                            }
                        }
                        OutlinedButton(
                            onClick = { onOpenVerifyEt(order) },
                            enabled = verifyEtState != VerifyEtOrderState.Checking,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Check on verify.et")
                        }
                    }
                }
            }
        }
    }

    if (showConfirmPaid) {
        AlertDialog(
            onDismissRequest = { showConfirmPaid = false },
            title = { Text("Confirm Payment") },
            text = { Text("Only continue if the amount and receiver are correct.") },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmPaid = false
                    onMarkTransferPaid(order.orderId)
                }, enabled = !isWriting) { Text("Mark as paid") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmPaid = false }) { Text("Cancel") }
            }
        )
    }

}

@Composable
private fun VerifyEtDialog(order: Order, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("verify.et check") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
                Surface(
                    color = AppColors.ElevatedSurface,
                    shape = AppShapes.small
                ) {
                    Column(modifier = Modifier.padding(AppSpacing.small), verticalArrangement = Arrangement.spacedBy(AppSpacing.xSmall)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Reference: ${order.paymentRef.orEmpty()}", color = AppColors.TextPrimary, fontWeight = FontWeight.Bold)
                            TextButton(onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Reference", order.paymentRef.orEmpty()))
                            }) {
                                Text("Copy", fontSize = AppTextSizes.caption)
                            }
                        }
                        Text("Expected Amount: ETB ${"%,.2f".format(order.total)}", color = AppColors.TextSecondary, fontSize = AppTextSizes.caption)
                        Text("Bank: ${order.paymentBank.orEmpty()}", color = AppColors.TextSecondary, fontSize = AppTextSizes.caption)
                        Text("You can also check the transfer in your own Telebirr or bank SMS or app.", color = AppColors.Primary, fontSize = AppTextSizes.micro)
                    }
                }
                androidx.compose.ui.viewinterop.AndroidView(
                    modifier = Modifier.fillMaxWidth().height(360.dp),
                    factory = { ctx ->
                        android.webkit.WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            loadUrl(getVerifyEtUrl(order.paymentBank))
                        }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

private fun getVerifyEtUrl(bank: String?): String {
    val normalized = bank?.lowercase()?.trim().orEmpty()
    return when {
        normalized.contains("telebirr") -> "https://verify.et/verify/telebirr"
        normalized.contains("cbebirr") -> "https://verify.et/verify/cbebirr"
        normalized.contains("cbe") -> "https://verify.et/verify/cbe"
        normalized.contains("boa") -> "https://verify.et/verify/boa"
        normalized.contains("awash") -> "https://verify.et/verify/awash"
        normalized.contains("dashen") -> "https://verify.et/verify/dashen"
        normalized.contains("mpesa") -> "https://verify.et/verify/mpesa"
        else -> "https://verify.et/verify"
    }
}

@Composable
fun OrderStatusBadge(status: OrderStatus) {
    val color = when (status) {
        OrderStatus.PLACED -> AppColors.Primary
        OrderStatus.ACCEPTED, OrderStatus.PREPARING -> AppColors.Secondary
        OrderStatus.READY, OrderStatus.COMPLETED -> AppColors.Success
        OrderStatus.PICKED_UP, OrderStatus.DELIVERED -> AppColors.TextMuted
        OrderStatus.CANCELLED, OrderStatus.REJECTED -> AppColors.Error
        else -> AppColors.TextMuted
    }
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = AppShapes.small,
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = status.name,
            modifier = Modifier.padding(horizontal = AppSpacing.small, vertical = AppSpacing.xxSmall),
            fontSize = AppTextSizes.micro,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun VendorPendingActionText(isWriting: Boolean, label: String) {
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isWriting) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(AppSpacing.small))
            Text(stringResource(R.string.delivery_write_in_progress), fontSize = AppTextSizes.caption)
        } else {
            Text(label, fontSize = AppTextSizes.caption)
        }
    }
}

private fun OrderStatus.belongsToSection(section: Int): Boolean = when (section) {
    0 -> this == OrderStatus.PLACED
    1 -> this == OrderStatus.ACCEPTED || this == OrderStatus.PREPARING
    2 -> this == OrderStatus.READY
    3 -> this in setOf(
        OrderStatus.PICKED_UP,
        OrderStatus.DELIVERED,
        OrderStatus.COMPLETED,
        OrderStatus.CANCELLED,
        OrderStatus.REJECTED
    )
    else -> false
}
