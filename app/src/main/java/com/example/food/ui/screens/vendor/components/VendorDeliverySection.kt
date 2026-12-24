package com.example.food.ui.screens.vendor.components

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppShapes
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.example.food.R
import com.example.food.ui.components.CardDetailsToggle
import com.example.food.ui.components.ExpandableCardDetails
import com.example.food.data.model.DeliveryAction
import com.example.food.data.model.DeliveryActor
import com.example.food.data.model.DeliveryScreenPolicy
import com.example.food.data.model.Order
import com.example.food.data.model.OrderType

@Composable
fun VendorDeliverySection(
    order: Order,
    isWriting: Boolean = false,
    onHandOver: () -> Unit = {}
) {
    if (order.type != OrderType.DELIVERY) return

    val context = LocalContext.current
    val canHandOver = DeliveryScreenPolicy.primaryAction(order, DeliveryActor.VENDOR) ==
        DeliveryAction.HAND_OVER
    var showHandoverDetails by rememberSaveable(order.orderId) { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = AppSpacing.small),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = AppShapes.small
    ) {
        Column(modifier = Modifier.padding(AppSpacing.mediumSmall)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.delivery_section_title),
                    fontSize = AppTextSizes.small,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                if (canHandOver || order.delivererPhone.isNotBlank()) {
                    CardDetailsToggle(
                        expanded = showHandoverDetails,
                        onToggle = { showHandoverDetails = !showHandoverDetails }
                    )
                }
            }
            Spacer(modifier = Modifier.height(AppSpacing.small))
            Text(
                text = if (order.delivererId.isBlank()) {
                    stringResource(R.string.delivery_waiting_deliverer)
                } else {
                    stringResource(
                        R.string.delivery_claimed_by,
                        order.delivererName.ifBlank { order.delivererId }
                    )
                },
                fontSize = AppTextSizes.small
            )
            if (order.delivererPhone.isNotBlank()) {
                ExpandableCardDetails(expanded = showHandoverDetails) {
                    Text(
                        stringResource(R.string.delivery_phone, order.delivererPhone),
                        fontSize = AppTextSizes.small
                    )
                    Button(
                        onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.delivererPhone}"))
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null)
                        Spacer(modifier = Modifier.width(AppSpacing.small))
                        Text(stringResource(R.string.call_deliverer))
                    }
                }
            }
            if (canHandOver) {
                Spacer(modifier = Modifier.height(AppSpacing.small))
                ExpandableCardDetails(expanded = showHandoverDetails && canHandOver) {
                    Text(
                        stringResource(R.string.vendor_handover_payment_note),
                        fontSize = AppTextSizes.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(AppSpacing.small))
                Button(
                    onClick = onHandOver,
                    enabled = !isWriting,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    if (isWriting) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(AppSpacing.small))
                    }
                    Text(
                        if (isWriting) stringResource(R.string.delivery_write_in_progress)
                        else stringResource(R.string.handed_to_deliverer)
                    )
                }
            }
        }
    }
}
