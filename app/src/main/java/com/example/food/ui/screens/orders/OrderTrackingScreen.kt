package com.example.food.ui.screens.orders

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.R
import com.example.food.core.DropOffPoints
import com.example.food.core.util.Resource
import com.example.food.core.util.TransferPayment
import com.example.food.data.model.CustomerDeliveryResultState
import com.example.food.data.model.CustomerOrderAction
import com.example.food.data.model.CustomerOrderPolicy
import com.example.food.data.model.CustomerTrackerStep
import com.example.food.data.model.DeliveryContact
import com.example.food.data.model.OrderStatus
import com.example.food.data.model.OrderTimeline
import com.example.food.data.model.OrderType
import com.example.food.data.model.DeliveryArrivalCardPolicy
import com.example.food.data.model.DeliveryArrivalCardState
import com.example.food.data.model.Vendor
import com.example.food.domain.manager.DeliveryRating
import com.example.food.ui.components.PaymentBankSelector
import com.example.food.ui.components.CardDetailsToggle
import com.example.food.ui.components.ExpandableCardDetails
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.viewmodel.OrderTrackingViewModel
import com.example.food.ui.viewmodel.UserViewModel
import kotlinx.coroutines.launch

@Composable
fun OrderTrackingScreen(
    orderId: String,
    onNavigateBack: () -> Unit,
    viewModel: OrderTrackingViewModel = viewModel(),
    userViewModel: UserViewModel = viewModel()
) {
    val timelineResource by viewModel.timelineState.collectAsState()
    val contactResource by viewModel.deliveryContactState.collectAsState()
    val vendorResource by viewModel.vendorState.collectAsState()
    val isReportingProblem by viewModel.isReportingProblem.collectAsState()
    val isSubmittingPayment by viewModel.isSubmittingPayment.collectAsState()
    val user by userViewModel.user.collectAsState()
    val snackbarHostState = androidx.compose.material3.SnackbarHostState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    androidx.compose.runtime.LaunchedEffect(orderId) {
        viewModel.observeOrder(orderId)
    }

    Scaffold(
        topBar = {
            TopNavBar(
                title = stringResource(R.string.customer_track_order_title),
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbarHostState) }
    ) { padding ->
        when (val resource = timelineResource) {
            is Resource.Loading -> CustomerTrackingLoading(Modifier.padding(padding))
            is Resource.Error -> CustomerTrackingError(
                modifier = Modifier.padding(padding),
                onRetry = { viewModel.retryObserveOrder(orderId) }
            )
            is Resource.Success -> {
                val timeline = resource.data
                if (timeline == null) {
                    CustomerTrackingError(
                        modifier = Modifier.padding(padding),
                        onRetry = { viewModel.retryObserveOrder(orderId) }
                    )
                } else {
                    OrderTrackingContent(
                        timeline = timeline,
                        contact = (contactResource as? Resource.Success)?.data,
                        contactLoading = contactResource is Resource.Loading,
                        contactError = contactResource is Resource.Error,
                        vendor = (vendorResource as? Resource.Success)?.data,
                        isOrderCustomer = timeline.customerId == user?.userId,
                        paymentSubmitting = isSubmittingPayment,
                        problemSubmitting = isReportingProblem,
                        modifier = Modifier.padding(padding),
                        onResubmitPayment = { bank, reference, extra ->
                            viewModel.resubmitTransferPayment(
                                orderId,
                                bank,
                                reference,
                                extra
                            ) { result ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (result is Resource.Success) {
                                            context.getString(R.string.customer_payment_submitted)
                                        } else {
                                            context.getString(R.string.customer_payment_submit_error)
                                        }
                                    )
                                }
                            }
                        },
                        onReportProblem = { reason ->
                            viewModel.reportProblem(orderId, reason) { result ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (result is Resource.Success) {
                                            context.getString(R.string.customer_problem_report_success)
                                        } else {
                                            context.getString(R.string.customer_problem_report_error)
                                        }
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun OrderTrackingContent(
    timeline: OrderTimeline,
    contact: DeliveryContact? = null,
    contactLoading: Boolean = false,
    contactError: Boolean = false,
    vendor: Vendor? = null,
    isOrderCustomer: Boolean = true,
    paymentSubmitting: Boolean = false,
    problemSubmitting: Boolean = false,
    modifier: Modifier = Modifier,
    onResubmitPayment: (String, String, String) -> Unit = { _, _, _ -> },
    onReportProblem: (String?) -> Unit = {}
) {
    var showProblemDialog by remember(timeline.orderId) { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = AppSpacing.medium, vertical = AppSpacing.mediumSmall),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)
    ) {
        TrackingHeaderCard(timeline)
        if (timeline.orderType == OrderType.DELIVERY) {
            DeliveryArrivalCard(
                timeline = timeline,
                isOrderCustomer = isOrderCustomer,
                isSubmittingProblem = problemSubmitting,
                onReportProblem = { showProblemDialog = true }
            )
        }
        Text(
            text = stringResource(R.string.customer_order_status, statusLabel(timeline.currentStatus)),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(nextStepExplanation(timeline), style = MaterialTheme.typography.bodyMedium)

        if (timeline.currentStatus == OrderStatus.CANCELLED ||
            timeline.currentStatus == OrderStatus.REJECTED
        ) {
            FinalOrderState(timeline.currentStatus)
        } else {
            CustomerStepTracker(timeline)
        }

        if (timeline.orderType == OrderType.DELIVERY) {
            DropOffAndDelivererCard(
                timeline = timeline,
                contact = contact,
                contactLoading = contactLoading,
                contactError = contactError,
                isOrderCustomer = isOrderCustomer
            )
        }

        if (timeline.paymentType == com.example.food.data.model.PaymentType.TRANSFER) {
            TransferPaymentCard(
                timeline = timeline,
                vendor = vendor,
                submitting = paymentSubmitting,
                onResubmitPayment = onResubmitPayment
            )
        }

    }

    if (showProblemDialog) {
        ProblemReportDialog(
            isSubmitting = problemSubmitting,
            onDismiss = { if (!problemSubmitting) showProblemDialog = false },
            onConfirm = { reason ->
                onReportProblem(reason)
                showProblemDialog = false
            }
        )
    }
}

@Composable
private fun CustomerStepTracker(timeline: OrderTimeline) {
    val steps = CustomerOrderPolicy.trackerSteps(timeline.orderType)
    val current = CustomerOrderPolicy.currentStep(
        timeline.orderType,
        timeline.currentStatus,
        timeline.arrivedAt != null
    )
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(AppSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xSmall)
        ) {
            steps.forEachIndexed { index, step ->
                val activeIndex = steps.indexOf(current)
                CustomerStepRow(
                    step = step,
                    isCompleted = index < activeIndex,
                    isCurrent = current == step,
                    isLast = index == steps.lastIndex
                )
            }
        }
    }
}

@Composable
private fun CustomerStepRow(
    step: CustomerTrackerStep,
    isCompleted: Boolean,
    isCurrent: Boolean,
    isLast: Boolean
) {
    val label = when (step) {
        CustomerTrackerStep.PLACED -> R.string.customer_step_placed
        CustomerTrackerStep.ACCEPTED -> R.string.customer_step_accepted
        CustomerTrackerStep.PREPARING -> R.string.customer_step_preparing
        CustomerTrackerStep.READY -> R.string.customer_step_ready
        CustomerTrackerStep.PICKED_UP -> R.string.customer_step_picked_up
        CustomerTrackerStep.ARRIVED -> R.string.customer_step_arrived
        CustomerTrackerStep.DELIVERED -> R.string.customer_step_delivered
        CustomerTrackerStep.COMPLETED -> R.string.customer_step_completed
    }
    val color = when {
        isCurrent -> MaterialTheme.colorScheme.primary
        isCompleted -> AppColors.Success
        else -> MaterialTheme.colorScheme.outline
    }
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(24.dp).clip(CircleShape),
            color = color
        ) {
            Icon(
                imageVector = if (isCompleted) Icons.Default.CheckCircle else iconForStep(step),
                contentDescription = null,
                modifier = Modifier.padding(AppSpacing.xSmall),
                tint = when {
                    isCompleted -> AppColors.OnSuccess
                    isCurrent -> MaterialTheme.colorScheme.onPrimary
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
        Text(
            text = stringResource(label),
            modifier = Modifier.padding(start = AppSpacing.mediumSmall),
            color = if (isCurrent) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
        )
        if (isCurrent) {
            Text(
                stringResource(R.string.customer_current_step),
                modifier = Modifier.padding(start = AppSpacing.small),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
    if (!isLast) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.padding(start = 11.dp)
                .width(2.dp)
                .height(12.dp)
                .background(if (isCompleted) AppColors.Success else MaterialTheme.colorScheme.outline)
        )
    }
}

@Composable
private fun DropOffAndDelivererCard(
    timeline: OrderTimeline,
    contact: DeliveryContact?,
    contactLoading: Boolean,
    contactError: Boolean,
    isOrderCustomer: Boolean
) {
    val context = LocalContext.current
    var showDetails by rememberSaveable(timeline.orderId) { mutableStateOf(false) }
    val hasDetails = (isOrderCustomer &&
        (contact?.room?.isNotBlank() == true || contact?.note?.isNotBlank() == true)) ||
        timeline.delivererId.isNotBlank()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(AppSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.customer_drop_off_point),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (hasDetails) {
                    CardDetailsToggle(
                        expanded = showDetails,
                        onToggle = { showDetails = !showDetails }
                    )
                }
            }
            Text(DropOffPoints.displayNameForKey(timeline.dropOffKey))
            when {
                !isOrderCustomer -> Unit
                contactLoading -> CircularProgressIndicator(modifier = Modifier.size(20.dp))
                contactError -> Text(
                    stringResource(R.string.customer_private_contact_error),
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (timeline.delivererId.isBlank()) {
                Text(
                    stringResource(R.string.customer_looking_for_deliverer),
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    stringResource(
                        R.string.customer_deliverer_name,
                        timeline.delivererName.ifBlank { stringResource(R.string.customer_deliverer) }
                    ),
                    fontWeight = FontWeight.Bold
                )
            }
            ExpandableCardDetails(expanded = showDetails && hasDetails) {
                if (isOrderCustomer && !contactError) {
                    contact?.room?.takeIf(String::isNotBlank)?.let {
                        Text(stringResource(R.string.customer_room, it))
                    }
                    contact?.note?.takeIf(String::isNotBlank)?.let {
                        Text(stringResource(R.string.customer_drop_off_note, it))
                    }
                }
                if (timeline.delivererId.isNotBlank()) {
                    if (timeline.delivererPhone.isNotBlank()) {
                        Text(timeline.delivererPhone)
                        Button(
                            onClick = {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_DIAL,
                                        Uri.parse("tel:${timeline.delivererPhone}")
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        ) {
                            androidx.compose.material3.Icon(Icons.Default.Phone, contentDescription = null)
                            Text(
                                stringResource(R.string.customer_call_deliverer),
                                modifier = Modifier.padding(start = AppSpacing.small)
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.customer_pay_deliverer_fee),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TransferPaymentCard(
    timeline: OrderTimeline,
    vendor: Vendor?,
    submitting: Boolean,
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
    var validationError by remember(timeline.orderId) { mutableStateOf<String?>(null) }
    val action = CustomerOrderPolicy.nextExplanation(
        timeline.orderType,
        timeline.currentStatus,
        timeline.paymentStatus,
        timeline.delivererId.isNotBlank()
    )
    val isPaymentAction = action == CustomerOrderAction.PAY_NOW ||
        action == CustomerOrderAction.RETRY_PAYMENT
    val cardColor = if (isPaymentAction) AppColors.Success.copy(alpha = 0.16f)
    else MaterialTheme.colorScheme.surfaceVariant

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Column(
            modifier = Modifier.padding(AppSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            when (action) {
                CustomerOrderAction.PAY_NOW -> Text(
                    stringResource(R.string.customer_pay_now),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                CustomerOrderAction.RETRY_PAYMENT -> Text(
                    stringResource(R.string.customer_payment_rejected),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                CustomerOrderAction.WAITING_FOR_PAYMENT_CHECK -> Text(
                    stringResource(R.string.customer_waiting_payment_check),
                    fontWeight = FontWeight.Bold
                )
                else -> Text(
                    stringResource(R.string.customer_transfer_payment_info),
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                stringResource(R.string.customer_food_payment_amount, timeline.foodTotal),
                fontWeight = FontWeight.SemiBold
            )
            if (vendor != null && vendor.payAccountNumber.isNotBlank()) {
                Text(
                    stringResource(
                        R.string.customer_vendor_receiving_account,
                        vendor.payAccountType.ifBlank { stringResource(R.string.customer_vendor) },
                        vendor.payAccountNumber,
                        vendor.payAccountName.ifBlank { vendor.businessName }
                    )
                )
            } else if (isPaymentAction) {
                Text(
                    stringResource(R.string.customer_vendor_account_unavailable),
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (isPaymentAction) {
                PaymentBankSelector(
                    selectedBank = bank,
                    onBankSelected = { bank = it }
                )
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it; validationError = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.customer_payment_reference)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = extra,
                    onValueChange = { extra = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.customer_payment_extra)) },
                    singleLine = true
                )
                validationError?.let {
                    Text(
                        stringResource(R.string.customer_invalid_payment_reference),
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Button(
                    onClick = {
                        validationError = TransferPayment.validate(bank, reference)
                        if (validationError == null) {
                            onResubmitPayment(bank, reference, extra)
                        }
                    },
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) {
                    if (submitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Text(
                            stringResource(R.string.customer_sending_payment),
                            modifier = Modifier.padding(start = AppSpacing.small)
                        )
                    } else {
                        Text(
                            stringResource(
                                if (action == CustomerOrderAction.RETRY_PAYMENT) {
                                    R.string.customer_resubmit_payment
                                } else {
                                    R.string.customer_send_payment_reference
                                }
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeliveryArrivalCard(
    timeline: OrderTimeline,
    isOrderCustomer: Boolean,
    isSubmittingProblem: Boolean,
    onReportProblem: () -> Unit
) {
    val pickedUpAt = timeline.pickedUpAt?.toDate()?.time
    val arrivedAt = timeline.arrivedAt?.toDate()?.time
    val cardState = DeliveryArrivalCardPolicy.state(
        timeline.currentStatus,
        arrivedAtPresent = arrivedAt != null
    )
    if (cardState == DeliveryArrivalCardState.BEFORE_PICKUP) return

    val arrived = cardState == DeliveryArrivalCardState.ARRIVED
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (arrived) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(AppSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            when (cardState) {
                DeliveryArrivalCardState.ON_THE_WAY -> {
                    Text(
                        stringResource(R.string.customer_arrival_on_way),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    pickedUpAt?.let { pickupMillis ->
                        Text(
                            stringResource(
                                R.string.customer_arrival_pickup_time,
                                android.text.format.DateFormat.getTimeFormat(LocalContext.current)
                                    .format(java.util.Date(pickupMillis))
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                DeliveryArrivalCardState.ARRIVED -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            stringResource(
                                R.string.customer_arrival_message,
                                DropOffPoints.displayNameForKey(timeline.dropOffKey)
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    timeline.delivererName.trim().split(Regex("\\s+")).firstOrNull()
                        ?.takeIf(String::isNotBlank)?.let { firstName ->
                            Text(
                                stringResource(R.string.customer_arrival_deliverer, firstName),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    Text(
                        stringResource(
                            R.string.customer_arrival_summary,
                            timeline.businessName.ifBlank {
                                stringResource(R.string.customer_vendor)
                            },
                            timeline.items.sumOf { it.quantity },
                            timeline.foodTotal
                        ),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        stringResource(R.string.customer_wait_at_dropoff),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    if (isOrderCustomer) {
                        if (timeline.problemReported) {
                            Text(
                                stringResource(R.string.customer_problem_reported),
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Button(
                                onClick = onReportProblem,
                                enabled = !isSubmittingProblem,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                if (isSubmittingProblem) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Text(stringResource(R.string.customer_report_problem))
                                }
                            }
                        }
                    }
                }
                DeliveryArrivalCardState.DELIVERED -> {
                    val rating = if (pickedUpAt != null && arrivedAt != null) {
                        DeliveryRating.calculate(pickedUpAt, arrivedAt)
                    } else {
                        null
                    }
                    Text(
                        rating?.let { stringResource(R.string.customer_delivered_in, it.minutes) }
                            ?: stringResource(R.string.customer_delivered),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    rating?.let { deliveryRating ->
                        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.xxSmall)) {
                            repeat(5) { index ->
                                androidx.compose.material3.Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = if (index < deliveryRating.stars) AppColors.Warning
                                    else MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }
                DeliveryArrivalCardState.BEFORE_PICKUP -> Unit
            }
        }
    }
}

@Composable
private fun ProblemReportDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.customer_report_problem)) },
        text = {
            OutlinedTextField(
                value = reason,
                onValueChange = { if (it.length <= 100) reason = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.customer_problem_reason_optional)) },
                supportingText = {
                    Text(stringResource(R.string.customer_character_count, reason.length))
                },
                minLines = 2,
                maxLines = 4
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(reason.trim().ifBlank { null }) },
                enabled = !isSubmitting
            ) {
                if (isSubmitting) CircularProgressIndicator(modifier = Modifier.size(20.dp))
                else Text(stringResource(R.string.customer_confirm_report))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text(stringResource(R.string.delivery_cancel))
            }
        }
    )
}

@Composable
private fun FinalOrderState(status: OrderStatus) {
    val isRejected = status == OrderStatus.REJECTED
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isRejected) AppColors.Error.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
        shape = AppShapes.small
    ) {
        Text(
            stringResource(
                if (isRejected) R.string.customer_order_rejected
                else R.string.customer_order_cancelled
            ),
            modifier = Modifier.padding(AppSpacing.medium),
            color = if (isRejected) AppColors.Error else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CustomerTrackingLoading(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
        Text(
            stringResource(R.string.customer_tracking_loading),
            modifier = Modifier.padding(top = AppSpacing.mediumSmall)
        )
    }
}

@Composable
private fun CustomerTrackingError(modifier: Modifier = Modifier, onRetry: () -> Unit) {
    Column(
        modifier = modifier.fillMaxSize().padding(AppSpacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            stringResource(R.string.customer_tracking_error),
            color = MaterialTheme.colorScheme.error
        )
        TextButton(
            onClick = onRetry,
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text(stringResource(R.string.customer_try_again))
        }
    }
}

@Composable
private fun TrackingHeaderCard(timeline: OrderTimeline) {
    val header = when (timeline.orderType) {
        OrderType.DELIVERY -> R.string.customer_delivery_order
        OrderType.TAKEAWAY -> R.string.customer_takeaway_order
        OrderType.ONSITE -> R.string.customer_onsite_order
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(AppSpacing.medium),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(stringResource(header), style = MaterialTheme.typography.labelLarge)
                Text(
                    stringResource(R.string.customer_order_number, timeline.orderId.takeLast(8)),
                    fontWeight = FontWeight.Bold
                )
            }
            androidx.compose.material3.Icon(iconForOrderType(timeline.orderType), contentDescription = null)
        }
    }
}

@Composable
private fun FinalOrderStatusLabel(status: OrderStatus): String =
    when (status) {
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

@Composable
private fun statusLabel(status: OrderStatus): String = FinalOrderStatusLabel(status)

@Composable
private fun nextStepExplanation(timeline: OrderTimeline): String {
    if (
        timeline.currentStatus == OrderStatus.PICKED_UP &&
        timeline.arrivedAt != null
    ) {
        return stringResource(R.string.customer_next_deliverer_arrived)
    }
    val action = CustomerOrderPolicy.nextExplanation(
        timeline.orderType,
        timeline.currentStatus,
        timeline.paymentStatus,
        timeline.delivererId.isNotBlank()
    )
    val resId = when (action) {
        CustomerOrderAction.PAY_NOW -> R.string.customer_next_pay
        CustomerOrderAction.WAITING_FOR_PAYMENT_CHECK -> R.string.customer_next_payment_check
        CustomerOrderAction.RETRY_PAYMENT -> R.string.customer_next_retry_payment
        CustomerOrderAction.LOOKING_FOR_DELIVERER -> R.string.customer_next_find_deliverer
        CustomerOrderAction.CALL_DELIVERER -> R.string.customer_next_deliverer_claimed
        CustomerOrderAction.NONE -> when (timeline.currentStatus) {
            OrderStatus.PLACED -> R.string.customer_next_placed
            OrderStatus.ACCEPTED -> R.string.customer_next_accepted
            OrderStatus.PREPARING -> R.string.customer_next_preparing
            OrderStatus.READY -> R.string.customer_next_ready
            OrderStatus.PICKED_UP -> R.string.customer_next_picked_up
            OrderStatus.DELIVERED, OrderStatus.COMPLETED -> R.string.customer_next_finished
            OrderStatus.CANCELLED, OrderStatus.REJECTED -> R.string.customer_next_final
        }
    }
    return stringResource(resId)
}

private fun iconForStep(step: CustomerTrackerStep): ImageVector = when (step) {
    CustomerTrackerStep.PLACED -> Icons.Default.Receipt
    CustomerTrackerStep.ACCEPTED -> Icons.Default.CheckCircle
    CustomerTrackerStep.PREPARING -> Icons.Default.Restaurant
    CustomerTrackerStep.READY -> Icons.Default.Fastfood
    CustomerTrackerStep.PICKED_UP, CustomerTrackerStep.ARRIVED -> Icons.Default.DirectionsBike
    CustomerTrackerStep.DELIVERED -> Icons.Default.Celebration
    CustomerTrackerStep.COMPLETED -> Icons.Default.ShoppingBag
}

private fun iconForOrderType(type: OrderType): ImageVector = when (type) {
    OrderType.DELIVERY -> Icons.Default.DirectionsBike
    OrderType.TAKEAWAY -> Icons.Default.ShoppingBag
    OrderType.ONSITE -> Icons.Default.Restaurant
}
