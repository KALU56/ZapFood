package com.example.food.ui.screens.checkout

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.core.util.Resource
import com.example.food.R
import com.example.food.data.model.*
import com.example.food.ui.components.OrderTypeSelector
import com.example.food.ui.components.OfflineStatusIcon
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
    LaunchedEffect(uiState.error) {
        val error = uiState.error ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(R.string.customer_checkout_failed))
        checkoutViewModel.clearError()
    }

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
        checkoutViewModel.loadVendor(cartVendorId)
    }
    val vendorStatusKnown = cartVendorId.isNotEmpty() && uiState.vendorStatusLoadedFor == cartVendorId
    val checkoutVendorIsOpen = vendorStatusKnown && uiState.vendor?.isOpenForCustomers() == true
    LaunchedEffect(cartVendorId, uiState.vendorStatusLoadedFor, uiState.vendor) {
        if (vendorStatusKnown && !checkoutVendorIsOpen) {
            cartViewModel.removeMealsFromVendor(cartVendorId)
            snackbarHostState.showSnackbar("This vendor is closed; its items were removed from your cart.")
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
                },
                actions = { OfflineStatusIcon() }
            )
        },
        bottomBar = {
            CheckoutBottomBar(
                totalAmount = if (uiState.orderType == OrderType.DELIVERY) subtotal else total,
                enabled = cartState.meals.isNotEmpty() && checkoutVendorIsOpen,
                amountLabel = stringResource(
                    if (uiState.orderType == OrderType.DELIVERY) {
                        R.string.customer_checkout_food_payment_now
                    } else {
                        R.string.customer_checkout_total_payable
                    }
                ),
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
                    if (
                        uiState.orderType == OrderType.DELIVERY &&
                        uiState.deliveryInfo.contactPhone.orEmpty().isBlank() &&
                        currentUser.phoneNumber.isBlank()
                    ) {
                        checkoutViewModel.setPlacingOrder(false)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.customer_checkout_required_phone)
                            )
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
            if (cartState.meals.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(AppSpacing.xLarge),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            stringResource(R.string.customer_checkout_empty_cart),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (!vendorStatusKnown) {
                item {
                    Text(
                        "Checking vendor availability...",
                        modifier = Modifier.padding(AppSpacing.xLarge),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (!checkoutVendorIsOpen) {
                item {
                    Text(
                        "This vendor is closed. Its items are being removed from your cart.",
                        modifier = Modifier.padding(AppSpacing.xLarge),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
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
                        OrderType.DELIVERY -> DeliverySection(
                            details = uiState.deliveryInfo.copy(
                                contactPhone = uiState.deliveryInfo.contactPhone
                                    ?.takeIf(String::isNotBlank)
                                    ?: user?.phoneNumber.orEmpty()
                            ),
                            onUpdate = checkoutViewModel::updateDeliveryInfo
                        )
                        OrderType.TAKEAWAY -> Text(
                            "Pick up your order from the vendor when it is ready.",
                            modifier = Modifier.padding(AppSpacing.medium),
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

            item {
                OrderSummarySection(
                    cartState = cartState,
                    deliveryFee = deliveryFee,
                    packagingFee = packagingFee,
                    total = total,
                    orderType = uiState.orderType
                )
            }
            
            item { Spacer(modifier = Modifier.height(100.dp)) }
            }
        }
    }
}

@Composable
fun OrderSummarySection(
    cartState: CartState,
    deliveryFee: Double,
    packagingFee: Double,
    total: Double,
    orderType: OrderType = OrderType.TAKEAWAY
) {
    Column(modifier = Modifier.padding(AppSpacing.medium)) {
        Text("Order Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(AppSpacing.mediumSmall))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = AppShapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        ) {
            Column(modifier = Modifier.padding(AppSpacing.medium)) {
                cartState.meals.forEach { pair ->
                    SummaryRow(pair.first.name, "x${pair.second}", "ETB ${pair.first.price * pair.second}")
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = AppSpacing.small))
                if (orderType == OrderType.DELIVERY) {
                    SummaryRow(
                        stringResource(R.string.customer_checkout_food_paid_to_vendor, cartState.subtotal),
                        "",
                        ""
                    )
                    SummaryRow(
                        stringResource(R.string.customer_checkout_delivery_paid_to_deliverer, deliveryFee),
                        "",
                        ""
                    )
                } else {
                    SummaryRow("Subtotal", "", "ETB ${cartState.subtotal}")
                    if (deliveryFee > 0) SummaryRow("Delivery Fee", "", "ETB $deliveryFee")
                }
                if (packagingFee > 0) SummaryRow("Packaging Fee", "", "ETB $packagingFee")
                Spacer(Modifier.height(AppSpacing.small))
                SummaryRow("Total", "", "ETB $total", isBold = true)
            }
        }
    }
}

@Composable
fun SummaryRow(label: String, qty: String, price: String, isBold: Boolean = false, isNegative: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = AppSpacing.xSmall), horizontalArrangement = Arrangement.SpaceBetween) {
        Row {
            Text(label, fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal)
            if (qty.isNotEmpty()) Text(" $qty", color = AppColors.TextMuted, fontSize = AppTextSizes.caption, modifier = Modifier.align(Alignment.CenterVertically))
        }
        Text(price, fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium, color = if (isNegative) AppColors.Success else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun DeliverySection(
    details: DeliveryDetails,
    onUpdate: (DeliveryDetails) -> Unit
) {
    Column(modifier = Modifier.padding(AppSpacing.medium)) {
        Text(
            stringResource(R.string.customer_checkout_delivery_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(AppSpacing.small))

        val grouped = com.example.food.core.DropOffPoints.list.groupBy { it.group }
        grouped.forEach { (group, points) ->
            val groupHeader = points.first().groupLabel
            val groupColor = when (group) {
                com.example.food.core.DropOffGroup.FEMALE_DORM -> AppColors.Secondary
                com.example.food.core.DropOffGroup.MALE_DORM -> AppColors.Secondary
                com.example.food.core.DropOffGroup.GATE -> AppColors.Success
                com.example.food.core.DropOffGroup.OTHER -> MaterialTheme.colorScheme.primary
            }
            val groupIcon = when (group) {
                com.example.food.core.DropOffGroup.MALE_DORM,
                com.example.food.core.DropOffGroup.FEMALE_DORM -> Icons.Default.Home
                com.example.food.core.DropOffGroup.GATE -> Icons.Default.LocationOn
                com.example.food.core.DropOffGroup.OTHER -> Icons.Default.Place
            }
            Row(
                modifier = Modifier.padding(top = AppSpacing.small, bottom = AppSpacing.xSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(groupIcon, contentDescription = null, tint = groupColor)
                Spacer(modifier = Modifier.width(AppSpacing.small))
                Text(
                    groupHeader,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = groupColor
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
                        .heightIn(min = 48.dp)
                        .padding(vertical = AppSpacing.xSmall),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = details.dropOffKey == point.key,
                        onClick = { selectPoint() }
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.small))
                    Text(point.displayName, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (details.dropOffGroup in listOf("MALE_DORM", "FEMALE_DORM")) {
            Spacer(modifier = Modifier.height(AppSpacing.small))
            OutlinedTextField(
                value = details.room,
                onValueChange = { if (it.length <= 10) onUpdate(details.copy(room = it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.customer_checkout_room)) },
                shape = AppShapes.small,
                singleLine = true
            )
        }

        Spacer(modifier = Modifier.height(AppSpacing.small))
        OutlinedTextField(
            value = details.note,
            onValueChange = { if (it.length <= 60) onUpdate(details.copy(note = it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.customer_checkout_note)) },
            shape = AppShapes.small,
            singleLine = true
        )

        Spacer(modifier = Modifier.height(AppSpacing.mediumSmall))
        OutlinedTextField(
            value = details.contactPhone ?: "",
            onValueChange = { onUpdate(details.copy(contactPhone = it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.customer_checkout_phone)) },
            shape = AppShapes.small,
            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) }
        )
    }
}

@Composable
fun DineInSection(details: DineInDetails, onUpdate: (DineInDetails) -> Unit) {
    Column(modifier = Modifier.padding(AppSpacing.medium)) {
        Text("On-site", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(AppSpacing.small))
        OutlinedTextField(
            value = details.tableNumber,
            onValueChange = { onUpdate(details.copy(tableNumber = it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Table or seat") },
            placeholder = { Text("For example, Table 4 or Library seat 2") },
            shape = AppShapes.small,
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
    Column(modifier = Modifier.padding(AppSpacing.medium)) {
        Text("Payment Method", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(AppSpacing.small))
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)) {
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
        Spacer(modifier = Modifier.height(AppSpacing.small))
        Text(
            text = if (orderType == OrderType.DELIVERY) {
                stringResource(R.string.customer_checkout_delivery_transfer)
            } else if (selectedPaymentType == PaymentType.TRANSFER)
                "You will submit your transfer reference after your food is ready."
            else
                "You will pay with cash when your food is ready.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun CheckoutBottomBar(
    totalAmount: Double,
    isLoading: Boolean,
    enabled: Boolean,
    amountLabel: String,
    onPlaceOrder: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxWidth(), shadowElevation = 16.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.medium)
                .navigationBarsPadding(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(amountLabel, style = MaterialTheme.typography.labelSmall)
                Text("ETB $totalAmount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            }
            Button(
                onClick = onPlaceOrder,
                enabled = !isLoading && enabled,
                modifier = Modifier
                    .widthIn(min = 120.dp, max = 160.dp)
                    .heightIn(min = 56.dp),
                shape = AppShapes.medium
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = AppColors.TextPrimary)
                else Text("Place Order", fontWeight = FontWeight.Bold)
            }
        }
    }
}
