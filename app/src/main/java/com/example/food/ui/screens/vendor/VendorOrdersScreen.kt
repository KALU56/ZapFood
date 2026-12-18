package com.example.food.ui.screens.vendor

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val verifyEtStates by verifyEtPaymentViewModel.states.collectAsState()
    val verifyEtKeyState by verifyEtKeyViewModel.uiState.collectAsState()
    
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("New", "Preparing", "Ready", "Delivery", "Completed", "Cancelled")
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
                    OrderStatus.PICKED_UP, OrderStatus.DELIVERED -> 3
                    OrderStatus.COMPLETED -> 4
                    OrderStatus.CANCELLED -> 5
                    OrderStatus.REJECTED -> 5
                    else -> selectedTab
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color(0xFF0F0F0F),
        topBar = {
            Column(modifier = Modifier.background(Color(0xFF1A1A1A))) {
                com.example.food.ui.components.TopNavBar(
                    title = "Order Management",
                    onBackClick = onNavigateBack
                )
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = Color(0xFFF16B24),
                    edgePadding = 16.dp,
                    indicator = { tabPositions ->
                        TabRowDefaults.Indicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = Color(0xFFF16B24)
                        )
                    },
                    divider = {}
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        val filteredOrders = remember(ordersState, selectedTab) {
            val allOrders = (ordersState as? Resource.Success)?.data ?: emptyList()
            android.util.Log.d("VENDOR_ORDERS", "Total orders fetched: ${allOrders.size}")
            allOrders.forEach { order ->
                android.util.Log.d("VENDOR_ORDERS", "Order: ${order.orderId}, vendorId: ${order.vendorId}, status: ${order.status}, paymentStatus: ${order.paymentStatus}")
            }
            val orders = allOrders
            when (selectedTab) {
                0 -> orders.filter { it.status == OrderStatus.PLACED }
                1 -> orders.filter { it.status == OrderStatus.ACCEPTED || it.status == OrderStatus.PREPARING }
                2 -> orders.filter { it.status == OrderStatus.READY }
                3 -> orders.filter { it.status == OrderStatus.PICKED_UP || it.status == OrderStatus.DELIVERED }
                4 -> orders.filter { it.status == OrderStatus.COMPLETED }
                5 -> orders.filter { it.status == OrderStatus.CANCELLED || it.status == OrderStatus.REJECTED }
                else -> orders
            }
        }
        android.util.Log.d("VENDOR_ORDERS", "Filtered orders count: ${filteredOrders.size}")

        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (ordersState is Resource.Loading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = Color(0xFFF16B24))
            } else if (filteredOrders.isEmpty()) {
                Text(
                    text = "No orders in this category",
                    color = Color.Gray,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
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
    isHighlighted: Boolean = false,
    onMarkTransferPaid: (String) -> Unit = {},
    onRejectTransferPayment: (String) -> Unit = {},
    onOpenVerifyEt: (Order) -> Unit = {},
    verifyEtState: VerifyEtOrderState? = null,
    onCheckNow: () -> Unit = {}
) {
    val dateFormat = remember { SimpleDateFormat("HH:mm, dd MMM", Locale.getDefault()) }
    var showConfirmPaid by remember { mutableStateOf(false) }
    
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = if (isHighlighted) 2.dp else 1.dp,
            color = if (isHighlighted) Color(0xFFF16B24) else Color(0xFF2A2A2A)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "Order #${order.orderId.take(6).uppercase()}", fontWeight = FontWeight.Black, color = Color.White, fontSize = 16.sp)
                        Spacer(Modifier.width(8.dp))
                        OrderStatusBadge(order.status)
                    }
                    Text(text = order.customerName, fontSize = 12.sp, color = Color.Gray)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = dateFormat.format(Date(order.createdAt)), fontSize = 12.sp, color = Color.Gray)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (order.type == com.example.food.data.model.OrderType.DELIVERY) Icons.Default.LocalShipping else Icons.Default.ShoppingBag,
                            contentDescription = null,
                            tint = Color(0xFFF16B24),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = order.type.name,
                            fontSize = 10.sp,
                            color = Color(0xFFF16B24),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            order.tableNote.takeIf { it.isNotBlank() }?.let { note ->
                Text(
                    text = "On-site note: $note",
                    fontSize = 12.sp,
                    color = Color.LightGray
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            order.items.forEach { item ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "${item.quantity}x ${item.name}", fontSize = 14.sp, color = Color.LightGray)
                    Text(text = "ETB ${"%,.0f".format(item.price * item.quantity)}", fontSize = 14.sp, color = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (order.type == com.example.food.data.model.OrderType.DELIVERY) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF2A2A2A),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFFF16B24), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Delivery Area", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = com.example.food.core.DropOffPoints.displayNameForKey(order.dropOffKey),
                            fontSize = 13.sp,
                            color = Color.LightGray
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))
            Divider(color = Color(0xFF2A2A2A))
            Spacer(modifier = Modifier.height(16.dp))

            // Delivery Dispatch Section (Delivery 3)
            com.example.food.ui.screens.vendor.components.VendorDeliverySection(order = order)

            Spacer(modifier = Modifier.height(16.dp))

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
                        tint = Color.Gray,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${order.paymentType.name} • ${order.paymentStatus.name}",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (order.paymentType == PaymentType.TRANSFER &&
                order.paymentStatus == PaymentStatus.PENDING_CHECK
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF2A2A2A),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Transfer payment details", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Bank/wallet: ${order.paymentBank.orEmpty()}", color = Color.LightGray)
                        Text("Reference: ${order.paymentRef.orEmpty()}", color = Color.LightGray)
                        order.paymentExtra?.takeIf(String::isNotBlank)?.let {
                            Text("Sender details: $it", color = Color.LightGray)
                        }
                        Text(
                            "Amount due: ETB ${"%,.2f".format(order.total)}",
                            color = Color(0xFFF16B24),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (order.paymentType == PaymentType.TRANSFER) {
                when (order.paymentStatus) {
                    PaymentStatus.INITIATED, PaymentStatus.AWAITING_PAYMENT -> Text(
                        "Awaiting payment",
                        color = Color.Gray,
                        fontWeight = FontWeight.Bold
                    )
                    PaymentStatus.PAID -> Text(
                        if (verifyEtState == VerifyEtOrderState.PaidVerified) {
                            "Paid (verified)"
                        } else {
                            "Paid"
                        },
                        color = Color(0xFF4CAF50),
                        fontWeight = FontWeight.Bold
                    )
                    PaymentStatus.FAILED -> Text(
                        "Payment rejected",
                        color = Color(0xFFFF7043),
                        fontWeight = FontWeight.Bold
                    )
                    PaymentStatus.NOT_REQUIRED -> Unit
                    PaymentStatus.PENDING_CHECK -> when (verifyEtState) {
                        VerifyEtOrderState.Checking -> Text(
                            "Checking with verify.et...",
                            color = Color(0xFFF16B24),
                            fontWeight = FontWeight.Bold
                        )
                        VerifyEtOrderState.NeedsKey -> Text(
                            "Automatic check is off",
                            color = Color(0xFFFFC107)
                        )
                        VerifyEtOrderState.PaidVerified -> Text(
                            "Paid (verified)",
                            color = Color(0xFF4CAF50),
                            fontWeight = FontWeight.Bold
                        )
                        is VerifyEtOrderState.Failed -> Text(
                            "Not accepted: ${verifyEtState.failure.message}",
                            color = Color(0xFFFF7043)
                        )
                        is VerifyEtOrderState.ServiceError -> Text(
                            "Service error: ${verifyEtState.message}",
                            color = Color(0xFFFFC107)
                        )
                        null -> Unit
                    }
                }
                if (order.paymentStatus == PaymentStatus.PENDING_CHECK &&
                    order.status == OrderStatus.READY
                ) {
                    TextButton(
                        onClick = onCheckNow,
                        enabled = verifyEtState != VerifyEtOrderState.Checking
                    ) {
                        Text("Check now")
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Total Amount", fontSize = 10.sp, color = Color.Gray)
                        Text(
                            text = "ETB ${"%,.0f".format(order.total)}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFF16B24)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        when (order.status) {
                            OrderStatus.PLACED -> {
                                Button(
                                    onClick = { onUpdateStatus(OrderStatus.ACCEPTED) },
                                    enabled = TransferPayment.canVendorAccept(order),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF16B24)),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Accept", fontSize = 12.sp)
                                }
                            }
                            OrderStatus.ACCEPTED -> {
                                Button(
                                    onClick = { onUpdateStatus(OrderStatus.PREPARING) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF16B24)),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Start Prep", fontSize = 12.sp)
                                }
                            }
                            OrderStatus.PREPARING -> {
                                Button(
                                    onClick = { onUpdateStatus(OrderStatus.READY) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Mark Ready", fontSize = 12.sp)
                                }
                            }
                            OrderStatus.READY -> {
                                if (order.type != com.example.food.data.model.OrderType.DELIVERY) {
                                    Button(
                                        onClick = { onUpdateStatus(OrderStatus.COMPLETED) },
                                        enabled = TransferPayment.canHandOver(order),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            if (TransferPayment.canHandOver(order)) "Completed"
                                            else "Waiting for payment",
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                            else -> {}
                        }
                    }
                }

                if (order.paymentType == PaymentType.TRANSFER &&
                    order.paymentStatus == PaymentStatus.PENDING_CHECK &&
                    order.status == OrderStatus.READY
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showConfirmPaid = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C))
                        ) {
                            Text("Mark as paid (manual check)")
                        }
                        OutlinedButton(
                            onClick = { onRejectTransferPayment(order.orderId) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Reject payment")
                        }
                    }
                    OutlinedButton(
                        onClick = { onOpenVerifyEt(order) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Check on verify.et")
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
                }) { Text("Mark as paid") }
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = Color(0xFF2A2A2A),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Reference: ${order.paymentRef.orEmpty()}", color = Color.White, fontWeight = FontWeight.Bold)
                            TextButton(onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Reference", order.paymentRef.orEmpty()))
                            }) {
                                Text("Copy", fontSize = 12.sp)
                            }
                        }
                        Text("Expected Amount: ETB ${"%,.2f".format(order.total)}", color = Color.LightGray, fontSize = 12.sp)
                        Text("Bank: ${order.paymentBank.orEmpty()}", color = Color.LightGray, fontSize = 12.sp)
                        Text("You can also check the transfer in your own Telebirr or bank SMS or app.", color = Color(0xFFF16B24), fontSize = 11.sp)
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
        OrderStatus.PLACED -> Color(0xFFF16B24)
        OrderStatus.ACCEPTED, OrderStatus.PREPARING -> Color(0xFF2196F3)
        OrderStatus.READY, OrderStatus.COMPLETED -> Color(0xFF4CAF50)
        OrderStatus.PICKED_UP, OrderStatus.DELIVERED -> Color.Gray
        OrderStatus.CANCELLED, OrderStatus.REJECTED -> Color.Red
        else -> Color.Gray
    }
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(4.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = status.name,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
