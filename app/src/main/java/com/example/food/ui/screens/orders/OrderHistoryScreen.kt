package com.example.food.ui.screens.orders

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.example.food.R
import com.example.food.core.util.Resource
import com.example.food.data.model.Order
import com.example.food.data.model.CustomerOrderPolicy
import com.example.food.data.model.OrderStatus
import com.example.food.data.model.OrderStatusTransition
import com.example.food.data.model.OrderType
import com.example.food.data.model.PaymentStatus
import com.example.food.data.model.OrderFeedbackPolicy
import com.example.food.data.model.OrderFeedbackState
import com.example.food.data.model.Review
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.components.CardDetailsToggle
import com.example.food.ui.components.ExpandableCardDetails
import com.example.food.ui.viewmodel.OrderViewModel
import com.example.food.ui.viewmodel.UserViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OrderHistoryScreen(
    userViewModel: UserViewModel,
    orderViewModel: OrderViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToFeedback: (String) -> Unit,
    onNavigateToTracking: (String) -> Unit
) {
    val user by userViewModel.user.collectAsState()
    val ordersState by orderViewModel.userOrders.collectAsState()
    val orderReviews by orderViewModel.orderReviews.collectAsState()
    val pendingWrites by orderViewModel.pendingOrderWrites.collectAsState()
    val snackbarHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(user?.userId) {
        user?.userId?.let(orderViewModel::fetchUserOrders)
    }

    Scaffold(
        topBar = {
            TopNavBar(
                title = stringResource(R.string.customer_history_title),
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHost) }
    ) { padding ->
        when (val state = ordersState) {
            is Resource.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Text(
                            stringResource(R.string.customer_history_loading),
                            modifier = Modifier.padding(top = AppSpacing.mediumSmall)
                        )
                    }
                }
            }
            is Resource.Error -> {
                com.example.food.ui.components.EmptyState(
                    title = stringResource(R.string.no_connection_title),
                    message = stringResource(R.string.no_connection_description),
                    modifier = Modifier.fillMaxSize().padding(padding),
                    actionLabel = stringResource(R.string.customer_try_again),
                    onAction = { user?.userId?.let(orderViewModel::retryFetchUserOrders) }
                )
            }
            is Resource.Success -> {
                val orders = state.data.orEmpty()
                LaunchedEffect(orders.map { it.orderId to it.status }) {
                    orders.filter(OrderStatusTransition::canReview)
                        .forEach { orderViewModel.fetchOrderReview(it.orderId) }
                }
                if (orders.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(stringResource(R.string.customer_history_empty))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(AppSpacing.medium),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)
                    ) {
                        items(orders, key = { it.orderId }) { order ->
                            OrderHistoryCard(
                                order = order,
                                dateFormat = remember {
                                    SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                                },
                                isCancelling = order.orderId in pendingWrites,
                                onCancel = {
                                    val activeUser = user
                                    if (activeUser == null) {
                                        scope.launch {
                                            snackbarHost.showSnackbar(
                                                context.getString(R.string.customer_cancel_order_failed)
                                            )
                                        }
                                    } else {
                                        orderViewModel.cancelOrder(activeUser, order.orderId) { result ->
                                            scope.launch {
                                                snackbarHost.showSnackbar(
                                                    if (result is Resource.Success) {
                                                        context.getString(R.string.customer_order_cancel_success)
                                                    } else {
                                                        context.getString(R.string.customer_cancel_order_failed)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                },
                                onLeaveFeedback = { onNavigateToFeedback(order.orderId) },
                                onNavigateToTracking = onNavigateToTracking,
                                reviewState = orderReviews[order.orderId],
                                onRetryReview = {
                                    orderViewModel.fetchOrderReview(order.orderId, forceRefresh = true)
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
fun OrderHistoryCard(
    order: Order,
    dateFormat: SimpleDateFormat,
    isCancelling: Boolean,
    onCancel: () -> Unit,
    onLeaveFeedback: () -> Unit,
    onNavigateToTracking: (String) -> Unit,
    reviewState: Resource<Review?>? = null,
    onRetryReview: () -> Unit = {}
) {
    var detailsExpanded by rememberSaveable(order.orderId) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.surfaceVariant,
        shape = AppShapes.medium
    ) {
        Column(
            modifier = Modifier.padding(AppSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(
                        imageVector = orderTypeIcon(order.type),
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        stringResource(
                            R.string.customer_order_number,
                            order.orderId.take(8).uppercase()
                        ),
                        modifier = Modifier.padding(start = AppSpacing.small),
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                }
                StatusBadge(order.status)
                CardDetailsToggle(
                    expanded = detailsExpanded,
                    onToggle = { detailsExpanded = !detailsExpanded }
                )
            }
            Text(
                stringResource(
                    R.string.customer_order_vendor,
                    order.businessName.ifBlank { stringResource(R.string.customer_vendor) }
                ),
                fontWeight = FontWeight.SemiBold
            )
            Text(
                dateFormat.format(Date(order.createdAt)),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            ExpandableCardDetails(expanded = detailsExpanded) {
                if (order.type == OrderType.DELIVERY) {
                    Text(
                        stringResource(
                            R.string.customer_history_drop_off,
                            com.example.food.core.DropOffPoints.displayNameForKey(order.dropOffKey)
                        ),
                        color = colors.onSurfaceVariant
                    )
                }
                order.items.forEach { item ->
                    Text(
                        "${item.quantity}x ${item.name}",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            HorizontalDivider(color = colors.outline.copy(alpha = 0.3f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(stringResource(R.string.customer_order_total), style = MaterialTheme.typography.labelSmall)
                    Text(
                        "ETB ${"%,.2f".format(order.total)}",
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                }
                PaymentBadge(order.paymentStatus)
            }

            if (CustomerOrderPolicy.canCancel(order.status)) {
                OutlinedButton(
                    onClick = onCancel,
                    enabled = !isCancelling,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = AppShapes.small
                ) {
                    if (isCancelling) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            stringResource(R.string.customer_cancelling_order),
                            modifier = Modifier.padding(start = AppSpacing.small)
                        )
                    } else {
                        Text(stringResource(R.string.customer_cancel_order))
                    }
                }
            }

            if (order.status in setOf(
                    OrderStatus.PLACED,
                    OrderStatus.ACCEPTED,
                    OrderStatus.PREPARING,
                    OrderStatus.READY,
                    OrderStatus.PICKED_UP
                )
            ) {
                Button(
                    onClick = { onNavigateToTracking(order.orderId) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.customer_track_order))
                }
            }
            if (OrderStatusTransition.canReview(order)) {
                when (reviewState) {
                    is Resource.Success -> {
                        val review = reviewState.data
                        when (OrderFeedbackPolicy.state(review != null)) {
                            OrderFeedbackState.SHOW_RATE -> Button(
                                onClick = onLeaveFeedback,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text(stringResource(R.string.customer_leave_feedback))
                            }
                            OrderFeedbackState.SHOW_RATED -> Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(R.string.customer_you_rated_order),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier.padding(start = AppSpacing.small),
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xxSmall)
                                ) {
                                    repeat(5) { index ->
                                        androidx.compose.material3.Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = if (index < review!!.rating) colors.primary
                                            else colors.outline
                                        )
                                    }
                                }
                            }
                        }
                    }
                    is Resource.Error -> androidx.compose.material3.TextButton(
                        onClick = onRetryReview,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.customer_review_check_error))
                    }
                    else -> Box(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentBadge(status: PaymentStatus) {
    val color = when (status) {
        PaymentStatus.PAID -> AppColors.Success
        PaymentStatus.FAILED -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = AppShapes.small
    ) {
        Text(
            paymentStatusLabel(status),
            modifier = Modifier.padding(horizontal = AppSpacing.small, vertical = 5.dp),
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun StatusBadge(status: OrderStatus) {
    val color = when (status) {
        OrderStatus.PLACED -> AppColors.Primary
        OrderStatus.ACCEPTED, OrderStatus.PREPARING -> AppColors.Secondary
        OrderStatus.READY, OrderStatus.PICKED_UP -> AppColors.Success
        OrderStatus.DELIVERED, OrderStatus.COMPLETED -> AppColors.Success
        OrderStatus.CANCELLED, OrderStatus.REJECTED -> MaterialTheme.colorScheme.error
    }
    Surface(color = color.copy(alpha = 0.12f), shape = AppShapes.small) {
        Text(
            orderStatusLabel(status),
            modifier = Modifier.padding(horizontal = AppSpacing.small, vertical = 5.dp),
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun paymentStatusLabel(status: PaymentStatus): String = when (status) {
    PaymentStatus.INITIATED -> stringResource(R.string.payment_status_initiated)
    PaymentStatus.AWAITING_PAYMENT -> stringResource(R.string.payment_status_awaiting)
    PaymentStatus.NOT_REQUIRED -> stringResource(R.string.payment_status_not_required)
    PaymentStatus.PENDING_CHECK -> stringResource(R.string.payment_status_pending_check)
    PaymentStatus.PAID -> stringResource(R.string.payment_status_paid)
    PaymentStatus.FAILED -> stringResource(R.string.payment_status_failed)
}

@Composable
private fun orderStatusLabel(status: OrderStatus): String = when (status) {
    OrderStatus.PLACED -> stringResource(R.string.customer_status_placed)
    OrderStatus.ACCEPTED -> stringResource(R.string.customer_status_accepted)
    OrderStatus.PREPARING -> stringResource(R.string.customer_status_preparing)
    OrderStatus.READY -> stringResource(R.string.customer_status_ready)
    OrderStatus.PICKED_UP -> stringResource(R.string.customer_status_picked_up)
    OrderStatus.DELIVERED -> stringResource(R.string.customer_status_delivered)
    OrderStatus.COMPLETED -> stringResource(R.string.customer_status_completed)
    OrderStatus.CANCELLED -> stringResource(R.string.customer_status_cancelled)
    OrderStatus.REJECTED -> stringResource(R.string.customer_status_rejected)
}

private fun orderTypeIcon(type: OrderType): ImageVector = when (type) {
    OrderType.DELIVERY -> Icons.Default.DeliveryDining
    OrderType.TAKEAWAY -> Icons.Default.ShoppingBag
    OrderType.ONSITE -> Icons.Default.Restaurant
}
