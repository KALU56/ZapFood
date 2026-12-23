package com.example.food.ui.screens.orders.components

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.data.model.*
import com.example.food.ui.viewmodel.DeliveryTrackingViewModel

@Composable
fun DeliveryTrackingSection(
    orderId: String,
    viewModel: DeliveryTrackingViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val order = state.order

    LaunchedEffect(orderId) {
        viewModel.observeDelivery(orderId)
    }

    if (order == null || order.type != OrderType.DELIVERY) return

    val context = LocalContext.current
    val status = order.status

    val isCancelled = status == OrderStatus.CANCELLED
    val isDelivered = status == OrderStatus.DELIVERED
    val isOnTheWay = status == OrderStatus.PICKED_UP
    val isReady = status == OrderStatus.READY
    val isPreparing = status == OrderStatus.PREPARING || isReady || isOnTheWay || isDelivered
    val isAccepted = status == OrderStatus.ACCEPTED || isPreparing
    val isPlaced = status != OrderStatus.PLACED

    val lookingForDeliverer = order.delivererId.isBlank() && status in listOf(
        OrderStatus.ACCEPTED,
        OrderStatus.PREPARING,
        OrderStatus.READY
    )
    val delivererAssigned = order.delivererId.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.mediumSmall)
    ) {
        Text(
            text = "Delivery Tracking",
            fontSize = AppTextSizes.subheading,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(AppSpacing.mediumSmall))

        if (isCancelled) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AppColors.Card,
                shape = AppShapes.small,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.Error)
            ) {
                Text(
                    text = "Order Cancelled",
                    color = AppColors.Error,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(AppSpacing.medium),
                    fontSize = AppTextSizes.body
                )
            }
            return
        }

        if (delivererAssigned) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AppColors.BackgroundSecondary,
                shape = AppShapes.small
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(AppSpacing.medium),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Assigned deliverer", fontSize = AppTextSizes.caption, color = AppColors.TextMuted)
                        Text(text = order.delivererName.ifBlank { "Student" }, fontSize = AppTextSizes.body, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
                        if (order.delivererPhone.isNotBlank()) {
                            Text(text = order.delivererPhone, fontSize = AppTextSizes.small, color = AppColors.TextSecondary)
                        }
                    }

                    if (order.delivererPhone.isNotBlank()) {
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.delivererPhone}"))
                                context.startActivity(intent)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppColors.Success,
                                contentColor = AppColors.OnSuccess
                            ),
                            shape = AppShapes.small
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(AppSpacing.xSmall))
                            Text("Call", fontSize = AppTextSizes.caption)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(AppSpacing.mediumSmall))
        }

        // Progress Steps List
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = AppColors.BackgroundSecondary,
            shape = AppShapes.small
        ) {
            Column(modifier = Modifier.padding(AppSpacing.medium)) {
                DeliveryStepRow("Order Placed", isPlaced, isAccepted)
                DeliveryStepRow("Accepted", isAccepted, isPreparing)
                DeliveryStepRow("Preparing", isPreparing, isReady)
                DeliveryStepRow("Looking for a deliverer", lookingForDeliverer, delivererAssigned)
                DeliveryStepRow("Deliverer assigned", delivererAssigned, isOnTheWay)
                DeliveryStepRow("On the way", isOnTheWay, isDelivered)
                DeliveryStepRow("Delivered", isDelivered, isDelivered, isLast = true)
            }
        }
    }
}

@Composable
fun DeliveryStepRow(title: String, isDone: Boolean, isCurrent: Boolean, isLast: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isDone -> AppColors.Success
                        isCurrent -> AppColors.Primary
                        else -> AppColors.Border
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isDone) {
                Icon(Icons.Default.Check, contentDescription = null, tint = AppColors.OnSuccess, modifier = Modifier.size(14.dp))
            } else if (isCurrent) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onPrimary))
            }
        }

        Spacer(modifier = Modifier.width(AppSpacing.mediumSmall))

        Text(
            text = title,
            fontSize = AppTextSizes.small,
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
            color = if (isDone || isCurrent) AppColors.TextPrimary else AppColors.TextMuted
        )
    }
}
