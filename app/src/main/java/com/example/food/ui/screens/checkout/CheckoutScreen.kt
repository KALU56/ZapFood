package com.example.food.ui.screens.checkout

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.core.util.Resource
import com.example.food.data.model.*
import com.example.food.ui.components.OrderTypeSelector
import com.example.food.ui.components.PaymentBankSelector
import com.example.food.ui.viewmodel.*
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun CheckoutScreen(
    userViewModel: UserViewModel,
    orderViewModel: OrderViewModel,
    cartViewModel: CartViewModel,
    checkoutViewModel: CheckoutViewModel,
    onNavigateBack: () -> Unit,
    onOrderSuccess: (String) -> Unit
) {
    val context = LocalContext.current
    val user by userViewModel.user.collectAsState()
    val cartState by cartViewModel.cartState.collectAsState()
    val uiState by checkoutViewModel.uiState.collectAsState()
    val isPlacingOrder by checkoutViewModel.isPlacingOrder.collectAsState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val pricingSummary = remember(cartState.subtotal, uiState.orderType) {
        com.example.food.domain.manager.CheckoutPricingManager().getPricingSummary(
            subtotal = cartState.subtotal,
            orderType = uiState.orderType
        )
    }
    val deliveryFee = pricingSummary.deliveryFee
    val packagingFee = pricingSummary.packagingFee
    val subtotal = pricingSummary.subtotal
    val total = pricingSummary.total

    val cartVendorId = remember(cartState.meals) { cartState.meals.firstOrNull()?.first?.vendorId ?: "" }
    LaunchedEffect(cartVendorId) {
        if (cartVendorId.isNotEmpty()) {
            checkoutViewModel.loadVendor(cartVendorId)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Checkout", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            CheckoutBottomBar(
                totalAmount = total,
                isLoading = isPlacingOrder,
                onPlaceOrder = {
                    val currentUser = user ?: return@CheckoutBottomBar
                    checkoutViewModel.setPlacingOrder(true)

                    // Get vendorId from first meal
                    val vendorIdFromMeal = cartState.meals.firstOrNull()?.first?.vendorId ?: ""
                    android.util.Log.d("CHECKOUT", "VendorId from meal: $vendorIdFromMeal")
                    android.util.Log.d("CHECKOUT", "Cart meals count: ${cartState.meals.size}")

                    // Build the base order; CheckoutViewModel enriches type-specific info internally
                    val selectedPoint = com.example.food.core.DropOffPoints.list.find { it.key == uiState.deliveryInfo.dropOffKey }
                    if (uiState.orderType == OrderType.DELIVERY && selectedPoint == null) {
                        checkoutViewModel.setPlacingOrder(false)
                        scope.launch {
                            snackbarHostState.showSnackbar("Select a delivery drop-off point.")
                        }
                        return@CheckoutBottomBar
                    }

                    val baseOrder = Order(
                        customerId = currentUser.userId,
                        customerName = currentUser.displayName ?: "Guest",
                        vendorId = vendorIdFromMeal,
                        businessName = uiState.vendor?.businessName.orEmpty(),
                        items = cartState.meals.map { OrderItem(it.first.id, it.first.name, it.first.price, it.second) },
                        foodTotal = subtotal,
                        deliveryFee = deliveryFee,
                        total = total,
                        type = uiState.orderType,
                        dropOffKey = selectedPoint?.key.orEmpty(),
                        dropOffGroup = selectedPoint?.group?.name.orEmpty(),
                        tableNote = uiState.dineInInfo.tableNumber,
                        paymentType = uiState.paymentType,
                        paymentBank = null,
                        paymentRef = null,
                        paymentExtra = null,
                        paymentStatus = if (uiState.paymentType == PaymentType.TRANSFER) {
                            PaymentStatus.AWAITING_PAYMENT
                        } else {
                            PaymentStatus.NOT_REQUIRED
                        }
                    )

                    android.util.Log.d("CHECKOUT", "Order created with vendorId: ${baseOrder.vendorId}")

                    // Route through UnifiedOrderManager via CheckoutViewModel
                    val deliveryContact = if (uiState.orderType == OrderType.DELIVERY) {
                        DeliveryContact(
                            phone = uiState.deliveryInfo.contactPhone
                                ?.takeIf(String::isNotBlank)
                                ?: currentUser.phoneNumber,
                            room = uiState.deliveryInfo.room,
                            note = uiState.deliveryInfo.note
                        )
                    } else {
                        null
                    }

                    checkoutViewModel.placeOrder(baseOrder, deliveryContact) { resource ->
                        checkoutViewModel.setPlacingOrder(false)
                        if (resource is Resource.Success) {
                            val order = resource.data!!
                            cartViewModel.clearCart()
                            onOrderSuccess(order.orderId)
                        } else {
                            scope.launch { snackbarHostState.showSnackbar(resource.message ?: "Failed to place order") }
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            item { 
                OrderTypeSelector(
                    selectedType = uiState.orderType, 
                    onTypeSelected = checkoutViewModel::setOrderType,
                    enabled = true
                )
            }

            item {
                AnimatedContent(targetState = uiState.orderType, transitionSpec = { fadeIn() togetherWith fadeOut() }) { type ->
                    when (type) {
                        OrderType.DELIVERY -> DeliverySection(uiState.deliveryInfo) { checkoutViewModel.updateDeliveryInfo(it) }
                        OrderType.TAKEAWAY -> Text(
                            "Pick up your order from the vendor when it is ready.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OrderType.ONSITE -> DineInSection(uiState.dineInInfo)    { checkoutViewModel.updateDineInInfo(it) }
                    }
                }
            }

            item {
                PaymentMethodSection(
                    selectedPaymentType = uiState.paymentType,
                    orderType = uiState.orderType,
                    onPaymentTypeSelected = checkoutViewModel::setPaymentMethod
                )
            }

            item { OrderSummarySection(cartState, deliveryFee, packagingFee, total) }
            
            item { Spacer(modifier = Modifier.height(100.dp)) }
        }
    }
}

@Composable
fun OrderSummarySection(cartState: CartState, deliveryFee: Double, packagingFee: Double, total: Double) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Order Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                cartState.meals.forEach { pair ->
                    SummaryRow(pair.first.name, "x${pair.second}", "ETB ${pair.first.price * pair.second}")
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SummaryRow("Subtotal", "", "ETB ${cartState.subtotal}")
                if (deliveryFee > 0) SummaryRow("Delivery Fee", "", "ETB $deliveryFee")
                if (packagingFee > 0) SummaryRow("Packaging Fee", "", "ETB $packagingFee")
                Spacer(Modifier.height(8.dp))
                SummaryRow("Total", "", "ETB $total", isBold = true)
            }
        }
    }
}

@Composable
fun SummaryRow(label: String, qty: String, price: String, isBold: Boolean = false, isNegative: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Row {
            Text(label, fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal)
            if (qty.isNotEmpty()) Text(" $qty", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterVertically))
        }
        Text(price, fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium, color = if (isNegative) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun DeliverySection(
    details: DeliveryDetails,
    onUpdate: (DeliveryDetails) -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Where should we meet you?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        val grouped = com.example.food.core.DropOffPoints.list.groupBy { it.group }
        grouped.forEach { (group, points) ->
            val groupHeader = points.first().groupLabel
            val groupIcon = when (group) {
                com.example.food.core.DropOffGroup.MALE_DORM,
                com.example.food.core.DropOffGroup.FEMALE_DORM -> Icons.Default.Home
                com.example.food.core.DropOffGroup.GATE -> Icons.Default.LocationOn
                com.example.food.core.DropOffGroup.OTHER -> Icons.Default.Place
            }
            Row(
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(groupIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    groupHeader,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            points.forEach { point ->
                val selectPoint = {
                    val isDorm = point.group in listOf(
                        com.example.food.core.DropOffGroup.MALE_DORM,
                        com.example.food.core.DropOffGroup.FEMALE_DORM
                    )
                    onUpdate(
                        details.copy(
                            dropOffKey = point.key,
                            dropOffGroup = point.group.name,
                            room = if (isDorm) details.room else ""
                        )
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectPoint() }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = details.dropOffKey == point.key,
                        onClick = { selectPoint() }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(point.displayName, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (details.dropOffGroup in listOf("MALE_DORM", "FEMALE_DORM")) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = details.room,
                onValueChange = { if (it.length <= 10) onUpdate(details.copy(room = it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Room number (optional, max 10 chars)") },
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = details.note,
            onValueChange = { if (it.length <= 60) onUpdate(details.copy(note = it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Short note (optional, max 60 chars)") },
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = details.contactPhone ?: "",
            onValueChange = { onUpdate(details.copy(contactPhone = it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Contact Phone Number") },
            shape = RoundedCornerShape(12.dp),
            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) }
        )
    }
}

@Composable
fun DineInSection(details: DineInDetails, onUpdate: (DineInDetails) -> Unit) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("On-site", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = details.tableNumber,
            onValueChange = { onUpdate(details.copy(tableNumber = it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Table or seat") },
            placeholder = { Text("For example, Table 4 or Library seat 2") },
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )
    }
}

@Composable
fun PaymentMethodSection(
    selectedPaymentType: PaymentType,
    orderType: OrderType,
    onPaymentTypeSelected: (PaymentType) -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Payment Method", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (orderType != OrderType.DELIVERY) {
                FilterChip(
                    selected = selectedPaymentType == PaymentType.CASH,
                    onClick = { onPaymentTypeSelected(PaymentType.CASH) },
                    label = { Text("Cash") }
                )
            }
            FilterChip(
                selected = selectedPaymentType == PaymentType.TRANSFER,
                onClick = { onPaymentTypeSelected(PaymentType.TRANSFER) },
                label = { Text("Transfer") }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (selectedPaymentType == PaymentType.TRANSFER)
                "You will submit your transfer reference after your food is ready."
            else
                "You will pay with cash when your food is ready.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun CheckoutBottomBar(totalAmount: Double, isLoading: Boolean, onPlaceOrder: () -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth(), shadowElevation = 16.dp) {
        Row(modifier = Modifier.padding(16.dp).navigationBarsPadding(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Total Payable", style = MaterialTheme.typography.labelSmall)
                Text("ETB $totalAmount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            }
            Button(
                onClick = onPlaceOrder,
                enabled = !isLoading,
                modifier = Modifier.height(56.dp).width(160.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                else Text("Place Order", fontWeight = FontWeight.Bold)
            }
        }
    }
}
