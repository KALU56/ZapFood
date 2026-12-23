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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
    val order = state.activeDelivery
    val contact = state.customerContact
    val vendor = state.activeVendor
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDeliverConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(order?.pickedUpAt) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(60_000)
        }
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
                        vendor?.businessName?.ifBlank { stringResource(R.string.delivery_vendor) }
                            ?: stringResource(R.string.delivery_vendor),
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
                            stringResource(R.string.mode_fee_chip, 20),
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
            }
        }
        val current = DeliveryScreenPolicy.delivererStep(order)
        val currentIndex = when (current) {
            DelivererStep.CLAIMED,
            DelivererStep.WAITING_FOR_VENDOR_HANDOVER -> 0
            DelivererStep.ON_THE_WAY -> 1
            DelivererStep.ARRIVED -> 2
            DelivererStep.DELIVERED -> 3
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
                Text(
                    stringResource(R.string.delivery_vendor),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(
                        R.string.delivery_vendor_address,
                        vendor?.businessAddress?.ifBlank { stringResource(R.string.delivery_not_provided) }
                            ?: stringResource(R.string.delivery_not_provided)
                    )
                )
                Text(
                    stringResource(
                        R.string.delivery_vendor_phone,
                        vendor?.phoneNumber?.ifBlank { stringResource(R.string.delivery_not_provided) }
                            ?: stringResource(R.string.delivery_not_provided)
                    )
                )
                vendor?.phoneNumber?.takeIf { it.isNotBlank() }?.let { phone ->
                        OutlinedButton(
                        onClick = { context.startActivity(dialIntent(phone)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.delivery_call_vendor))
                    }
                }
            }
        }

        SectionCard {
            Column(
                modifier = Modifier.padding(AppSpacing.medium),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
            ) {
                Text(
                    DropOffPoints.displayNameForKey(order.dropOffKey),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (contact == null) {
                    Text(
                        stringResource(
                            if (state.isContactLoading) R.string.delivery_contact_loading
                            else R.string.delivery_contact_unavailable
                        )
                    )
                } else {
                    Text(stringResource(R.string.delivery_customer_phone, contact.phone))
                    if (contact.room.isNotBlank()) {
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

        Text(
            stringResource(R.string.delivery_safety),
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.Bold
        )
        Text(stringResource(R.string.delivery_collect_fee), fontWeight = FontWeight.SemiBold)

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
