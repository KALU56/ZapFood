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
import com.example.food.ui.viewmodel.*
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun CheckoutScreen(
    userViewModel: UserViewModel,
    orderViewModel: OrderViewModel,
    cartViewModel: CartViewModel,
    rewardViewModel: RewardViewModel,
    checkoutViewModel: CheckoutViewModel,
    onNavigateBack: () -> Unit,
    onOrderSuccess: (String) -> Unit
) {
    val context = LocalContext.current
    val user by userViewModel.user.collectAsState()
    val cartState by cartViewModel.cartState.collectAsState()
    val uiState by checkoutViewModel.uiState.collectAsState()
    val isPlacingOrder by checkoutViewModel.isPlacingOrder.collectAsState()
    val pointsBalance by rewardViewModel.pointsBalance.collectAsState()

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val pricingSummary = remember(cartState.subtotal, uiState.orderType, checkoutViewModel.pointsToRedeem) {
        com.example.food.domain.manager.CheckoutPricingManager().getPricingSummary(
            subtotal = cartState.subtotal,
            orderType = uiState.orderType,
            pointsToRedeem = checkoutViewModel.pointsToRedeem
        )
    }
    val rewardDiscount = pricingSummary.discount
    val deliveryFee = pricingSummary.deliveryFee
    val packagingFee = pricingSummary.packagingFee
    val subtotal = pricingSummary.subtotal
    val total = pricingSummary.total

    LaunchedEffect(user) {
        user?.let { rewardViewModel.fetchBalance(it.userId) }
    }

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
                    val baseOrder = Order(
                        customerId = currentUser.userId,
                        customerName = currentUser.displayName ?: "Guest",
                        customerPhone = uiState.deliveryInfo?.contactPhone ?: currentUser.phoneNumber ?: "",
                        vendorId = vendorIdFromMeal,
                        businessName = "ZapFood Vendor",
                        items = cartState.meals.map { OrderItem(it.first.id, it.first.name, it.first.price, it.second) },
                        totalAmount = total,
                        deliveryFee = deliveryFee,
                        orderType = uiState.orderType,
                        // Unified info fields
                        deliveryInfo = if (uiState.orderType == OrderType.DELIVERY) uiState.deliveryInfo else null,
                        pickupInfo   = if (uiState.orderType == OrderType.TAKEAWAY) uiState.pickupInfo   else null,
                        dineInInfo   = if (uiState.orderType == OrderType.DINE_IN)  uiState.dineInInfo   else null,
                        paymentMethod = uiState.paymentMethod
                    )

                    android.util.Log.d("CHECKOUT", "Order created with vendorId: ${baseOrder.vendorId}")

                    // Route through UnifiedOrderManager via CheckoutViewModel
                    checkoutViewModel.placeOrder(baseOrder) { resource ->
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
                        OrderType.TAKEAWAY -> TakeawaySection(uiState.pickupInfo)   { checkoutViewModel.updatePickupInfo(it) }
                        OrderType.DINE_IN  -> DineInSection(uiState.dineInInfo)    { checkoutViewModel.updateDineInInfo(it) }
                    }
                }
            }

            item {
                if (pointsBalance > 0) {
                    RewardSection(pointsBalance, checkoutViewModel.pointsToRedeem) {
                        checkoutViewModel.pointsToRedeem = if (checkoutViewModel.pointsToRedeem > 0) 0 else pointsBalance
                    }
                }
            }

            item { PaymentMethodSection() }

            item { OrderSummarySection(cartState, deliveryFee, packagingFee, rewardDiscount, total) }
            
            item { Spacer(modifier = Modifier.height(100.dp)) }
        }
    }
}

@Composable
fun RewardSection(balance: Int, redeemed: Int, onToggle: () -> Unit) {
    Surface(
        modifier = Modifier.padding(16.dp).fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFD700))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Rewards", fontWeight = FontWeight.Bold)
                Text("You have $balance points available", fontSize = 12.sp)
            }
            TextButton(onClick = onToggle) {
                Text(if (redeemed > 0) "Remove" else "Redeem All", color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun OrderSummarySection(cartState: CartState, deliveryFee: Double, packagingFee: Double, discount: Double, total: Double) {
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
                if (discount > 0) SummaryRow("Discount", "", "- ETB $discount", isNegative = true)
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
        Text("Delivery Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = details.address,
            onValueChange = { onUpdate(details.copy(address = it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Delivery Address") },
            shape = RoundedCornerShape(12.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = details.instructions ?: "",
            onValueChange = { onUpdate(details.copy(instructions = it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Delivery Instructions") },
            shape = RoundedCornerShape(12.dp),
            maxLines = 3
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
fun TakeawaySection(details: TakeawayDetails, onUpdate: (TakeawayDetails) -> Unit) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Pickup Branch", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = details.pickupBranch,
            onValueChange = { onUpdate(details.copy(pickupBranch = it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Select Branch") },
            shape = RoundedCornerShape(12.dp)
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
fun PaymentMethodSection() {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Payment Method", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Text(
                text = "Cash",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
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
