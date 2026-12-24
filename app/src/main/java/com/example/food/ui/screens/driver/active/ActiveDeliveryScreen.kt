package com.example.food.ui.screens.driver.active

import com.example.food.ui.theme.AppTextSizes
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppShapes
import androidx.compose.ui.unit.sp
import com.example.food.R
import com.example.food.core.DropOffPoints
import com.example.food.data.model.DelivererStep
import com.example.food.data.model.DeliveryScreenPolicy
import com.example.food.data.model.DeliveryTimerBand
import com.example.food.data.model.Order
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.IconButton
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.tooling.preview.Preview
import com.example.food.ui.components.EmptyState
import com.example.food.ui.components.SectionCard
import com.example.food.ui.components.StepTimeline
import com.example.food.ui.theme.semanticColors
import com.example.food.data.model.OrderStatus
import com.example.food.ui.viewmodel.DeliveryViewModel
import kotlinx.coroutines.delay

@Composable
fun ActiveDeliveryScreen(viewModel: DeliveryViewModel) {
    val state by viewModel.uiState.collectAsState()
    val activeOrders = state.activeDeliveries
    var selectedOrderId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedOrder = activeOrders.firstOrNull { it.orderId == selectedOrderId }
    val order = selectedOrder ?: if (selectedOrderId == null && activeOrders.size == 1) {
        activeOrders.single()
    } else {
        null
    }
    val contact = order?.let { state.customerContactsByOrder[it.orderId] }
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDeliverConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(activeOrders.map { it.orderId }) {
        if (selectedOrderId != null && activeOrders.none { it.orderId == selectedOrderId }) {
            selectedOrderId = null
        }
    }

    LaunchedEffect(order?.pickedUpAt) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(60_000)
        }
    }

    if (order == null && activeOrders.size > 1) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(AppSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)
        ) {
            items(activeOrders, key = { it.orderId }) { activeOrder ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable {
                        selectedOrderId = activeOrder.orderId
                    },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(AppSpacing.medium),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
                    ) {
                        Text(
                            activeOrder.businessName.ifBlank {
                                stringResource(R.string.delivery_vendor)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(DropOffPoints.displayNameForKey(activeOrder.dropOffKey))
                        Text(stringResource(R.string.delivery_open_detail))
                    }
                }
            }
        }
        return
    }

    if (order == null) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            if (state.isActiveLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            } else if (state.errorMessage != null) {
                EmptyState(
                    title = stringResource(R.string.no_connection_title),
                    message = stringResource(R.string.no_connection_description),
                    actionLabel = stringResource(R.string.delivery_reload),
                    onAction = viewModel::retryObserving
                )
            } else {
                EmptyState(
                    title = stringResource(R.string.delivery_no_active),
                    message = stringResource(R.string.mode_new_orders_help)
                )
            }
            state.errorMessage?.let {
                Text(
                    stringResource(R.string.delivery_action_failed),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(AppSpacing.mediumSmall)
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(AppSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)
    ) {
        if (selectedOrderId != null && activeOrders.size > 1) {
            TextButton(onClick = { selectedOrderId = null }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Text(
                    stringResource(R.string.delivery_back_to_my_deliveries),
                    modifier = Modifier.padding(start = AppSpacing.small)
                )
            }
        }
        SectionCard {
            Column(
                modifier = Modifier.padding(AppSpacing.medium),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        order.businessName.ifBlank { stringResource(R.string.delivery_vendor) },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            stringResource(R.string.delivery_fee_collect_customer),
                            modifier = Modifier.padding(horizontal = AppSpacing.small, vertical = AppSpacing.small),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Text(
                    DropOffPoints.displayNameForKey(order.dropOffKey),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    stringResource(
                        when (order.dropOffGroup) {
                            "MALE_DORM" -> R.string.delivery_group_male_dorm
                            "FEMALE_DORM" -> R.string.delivery_group_female_dorm
                            "GATE" -> R.string.delivery_group_gate
                            else -> R.string.delivery_group_other
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                order.items.forEach { item ->
                    Text(
                        stringResource(R.string.delivery_item_quantity, item.quantity, item.name),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
        val current = DeliveryScreenPolicy.delivererStep(order)
        val currentIndex = when (current) {
            DelivererStep.CLAIMED -> 0
            DelivererStep.WAITING_FOR_VENDOR_HANDOVER -> 1
            DelivererStep.ON_THE_WAY -> 2
            DelivererStep.ARRIVED -> 3
            DelivererStep.DELIVERED -> 4
        }
        StepTimeline(
            labels = listOf(
                stringResource(R.string.delivery_step_claimed),
                stringResource(R.string.delivery_step_waiting_handover),
                stringResource(R.string.delivery_step_arrived),
                stringResource(R.string.delivery_step_delivered)
            ),
            currentIndex = currentIndex,
            times = listOf(
                null,
                order.pickedUpAt?.toDate()?.let { android.text.format.DateFormat.getTimeFormat(context).format(it) },
                order.arrivedAt?.toDate()?.let { android.text.format.DateFormat.getTimeFormat(context).format(it) },
                order.deliveredAt?.toDate()?.let { android.text.format.DateFormat.getTimeFormat(context).format(it) }
            )
        )

        SectionCard {
            Column(
                modifier = Modifier.padding(AppSpacing.medium),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
            ) {
                if (contact == null) {
                    Text(
                        stringResource(
                            if (order.orderId !in state.customerContactsByOrder)
                                R.string.delivery_contact_loading
                            else R.string.delivery_contact_unavailable
                        )
                    )
                } else {
                    Text(
                        stringResource(R.string.delivery_customer_phone, contact.phone),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (
                        order.dropOffGroup in setOf("MALE_DORM", "FEMALE_DORM") &&
                        contact.room.isNotBlank()
                    ) {
                        Text(stringResource(R.string.delivery_room, contact.room))
                    }
                    if (contact.note.isNotBlank()) {
                        Text(stringResource(R.string.delivery_note, contact.note))
                    }
                    OutlinedButton(
                        onClick = { context.startActivity(dialIntent(contact.phone)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        enabled = contact.phone.isNotBlank()
                    ) {
                        Text(stringResource(R.string.delivery_call_customer))
                    }
                }
            }
        }

        if (order.status == OrderStatus.PICKED_UP) {
            val pickedUpAt = order.pickedUpAt?.toDate()?.time
            if (pickedUpAt != null) {
                val elapsed = (nowMillis - pickedUpAt).coerceAtLeast(0L)
                val band = DeliveryScreenPolicy.timerBand(elapsed)
                val timerColor = when (band) {
                    DeliveryTimerBand.GREEN -> MaterialTheme.semanticColors.success
                    DeliveryTimerBand.YELLOW -> MaterialTheme.semanticColors.warning
                    DeliveryTimerBand.RED -> MaterialTheme.colorScheme.error
                }
                Text(
                    stringResource(R.string.delivery_timer_minutes, elapsed / 60_000L),
                    color = timerColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = AppTextSizes.subheading
                )
                Text(stringResource(R.string.delivery_late_warning))
            }
        }

        when (DeliveryScreenPolicy.delivererStep(order)) {
            DelivererStep.CLAIMED,
            DelivererStep.WAITING_FOR_VENDOR_HANDOVER -> Button(
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.delivery_waiting_for_vendor_handover))
            }
            DelivererStep.ON_THE_WAY -> Button(
                onClick = { viewModel.markArrived(order.orderId) },
                enabled = !state.isUpdating,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = RoundedCornerShape(50)
            ) {
                WriteButtonContent(state.isUpdating, R.string.delivery_arrived_action)
            }
            DelivererStep.ARRIVED -> Button(
                onClick = { showDeliverConfirm = true },
                enabled = !state.isUpdating,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = RoundedCornerShape(50)
            ) {
                WriteButtonContent(state.isUpdating, R.string.delivery_delivered_action)
            }
            DelivererStep.DELIVERED -> Text(
                stringResource(R.string.delivery_step_delivered),
                color = MaterialTheme.semanticColors.success,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            stringResource(R.string.delivery_handover_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (order.status != OrderStatus.PICKED_UP && order.status != OrderStatus.DELIVERED) {
            OutlinedButton(
                onClick = { viewModel.release(order.orderId) },
                enabled = !state.isUpdating,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                WriteButtonContent(state.isUpdating, R.string.delivery_release)
            }
        }
        state.errorMessage?.let {
            Text(
                stringResource(R.string.delivery_action_failed),
                color = MaterialTheme.colorScheme.error
            )
        }
    }

    if (showDeliverConfirm) {
        AlertDialog(
            onDismissRequest = { showDeliverConfirm = false },
            title = { Text(stringResource(R.string.delivery_confirm_delivered_title)) },
            text = { Text(stringResource(R.string.delivery_confirm_delivered_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeliverConfirm = false
                        viewModel.markDelivered(order.orderId)
                    },
                    enabled = !state.isUpdating
                ) { Text(stringResource(R.string.delivery_delivered_action)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeliverConfirm = false },
                    enabled = !state.isUpdating
                ) { Text(stringResource(R.string.delivery_cancel)) }
            }
        )
    }
}

@Composable
private fun WriteButtonContent(working: Boolean, label: Int) {
    if (working) {
        CircularProgressIndicator(
            modifier = Modifier.padding(end = AppSpacing.small).height(18.dp),
            strokeWidth = 2.dp
        )
        Text(stringResource(R.string.delivery_write_in_progress))
    } else {
        Text(stringResource(label))
    }
}

private fun dialIntent(phone: String) =
    Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
