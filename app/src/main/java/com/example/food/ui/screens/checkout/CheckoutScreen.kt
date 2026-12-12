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
                        deliveryArea = uiState.deliveryInfo.city,
                        tableNote = uiState.dineInInfo.tableNumber,
                        paymentType = uiState.paymentType,
                        paymentBank = if (uiState.paymentType == PaymentType.TRANSFER) uiState.paymentBank else null,
                        paymentRef = if (uiState.paymentType == PaymentType.TRANSFER) {
                            com.example.food.core.util.TransferPayment.normalizeReference(uiState.paymentRef)
                        } else {
                            null
                        },
                        paymentExtra = uiState.paymentExtra.trim().takeIf {
                            uiState.paymentType == PaymentType.TRANSFER && it.isNotEmpty()
                        },
                        paymentStatus = if (uiState.paymentType == PaymentType.TRANSFER) {
                            PaymentStatus.PENDING_CHECK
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
                            place = uiState.deliveryInfo.address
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
                    paymentBank = uiState.paymentBank,
                    paymentRef = uiState.paymentRef,
                    paymentExtra = uiState.paymentExtra,
                    vendor = uiState.vendor,
                    amountDue = total,
                    onPaymentTypeSelected = checkoutViewModel::setPaymentMethod,
                    onPaymentBankSelected = checkoutViewModel::setPaymentBank,
                    onPaymentRefChanged = checkoutViewModel::setPaymentRef,
                    onPaymentExtraChanged = checkoutViewModel::setPaymentExtra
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
        Text("Delivery Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = details.address,
            onValueChange = { onUpdate(details.copy(address = it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Exact delivery place") },
            placeholder = { Text("Building, room, or pickup point") },
            shape = RoundedCornerShape(12.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = details.city,
            onValueChange = { onUpdate(details.copy(city = it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Delivery area") },
            placeholder = { Text("For example, AB block") },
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
    paymentBank: String,
    paymentRef: String,
    paymentExtra: String,
    vendor: Vendor?,
    amountDue: Double,
    onPaymentTypeSelected: (PaymentType) -> Unit,
    onPaymentBankSelected: (String) -> Unit,
    onPaymentRefChanged: (String) -> Unit,
    onPaymentExtraChanged: (String) -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Payment Method", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilterChip(
                selected = selectedPaymentType == PaymentType.CASH,
                onClick = { onPaymentTypeSelected(PaymentType.CASH) },
                label = { Text("Cash") }
            )
            FilterChip(
                selected = selectedPaymentType == PaymentType.TRANSFER,
                onClick = { onPaymentTypeSelected(PaymentType.TRANSFER) },
                label = { Text("Transfer") }
            )
        }
        if (selectedPaymentType == PaymentType.TRANSFER) {
            Spacer(modifier = Modifier.height(12.dp))
            val accountType = vendor?.payAccountType?.takeIf { it.isNotBlank() } ?: "Account"
            val accountNumber = vendor?.payAccountNumber?.takeIf { it.isNotBlank() }
            val accountName = vendor?.payAccountName?.takeIf { it.isNotBlank() }
            if (accountNumber != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Transfer to $accountType",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(text = accountNumber, style = MaterialTheme.typography.bodyMedium)
                        if (accountName != null) {
                            Text(
                                text = "Account name: $accountName",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
            Text(
                text = "Amount to pay: ETB ${"%,.2f".format(amountDue)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            PaymentBankSelector(
                selectedBank = paymentBank,
                onBankSelected = onPaymentBankSelected
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = paymentRef,
                onValueChange = onPaymentRefChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Transfer Reference Number") },
                placeholder = { Text("Enter your transaction reference") },
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = paymentExtra,
                onValueChange = onPaymentExtraChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Sender account last 5 digits or phone (only if your bank receipt shows it)") },
                shape = RoundedCornerShape(12.dp),
                singleLine = true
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
