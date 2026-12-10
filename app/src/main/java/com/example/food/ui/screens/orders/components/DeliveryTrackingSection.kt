package com.example.food.ui.screens.orders.components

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
import com.example.food.domain.delivery.EtaCalculator
import com.example.food.ui.viewmodel.DeliveryTrackingViewModel
import java.text.SimpleDateFormat
import java.util.*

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

    if (order == null || order.orderType != OrderType.DELIVERY) return

    val context = LocalContext.current
    val assignment = order.deliveryAssignment
    val status = order.orderStatus

    val isCancelled = status == OrderStatus.CANCELLED
    val isDelivered = status == OrderStatus.DELIVERED
    val isOnTheWay = status == OrderStatus.ON_THE_WAY
    val isReady = status == OrderStatus.READY
    val isPreparing = status == OrderStatus.PREPARING || isReady || isOnTheWay || isDelivered
    val isAccepted = status == OrderStatus.ACCEPTED || isPreparing
    val isPlaced = true

    val lookingForDriver = isReady && assignment?.driverId == null
    val driverAssigned = assignment?.driverId != null && !lookingForDriver

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Text(
            text = "Delivery Tracking",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (isCancelled) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF2A1A1A),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.Red)
            ) {
                Text(
                    text = "Order Cancelled",
                    color = Color.Red,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(16.dp),
                    fontSize = 16.sp
                )
            }
            return
        }

        // Estimated Arrival
        val liveDriverLoc = state.driverLocation?.location
        val dropoffLat = order.deliveryInfo?.latitude
        val dropoffLon = order.deliveryInfo?.longitude

        val arrivalText: String? = when {
            isOnTheWay -> {
                val liveRange = EtaCalculator.estimateRemaining(
                    driverLat = liveDriverLoc?.latitude,
                    driverLon = liveDriverLoc?.longitude,
                    dropoffLat = dropoffLat,
                    dropoffLon = dropoffLon
                )
                liveRange?.let { EtaCalculator.format(it) }
                    ?: assignment?.estimatedMinutes?.let { mins ->
                        EtaCalculator.format(EtaCalculator.EtaRange(mins, mins + 10))
                    }
            }
            assignment?.estimatedMinutes != null -> {
                val mins = assignment.estimatedMinutes
                EtaCalculator.format(EtaCalculator.EtaRange(mins, mins + 10))
            }
            assignment?.estimatedArrivalAt != null -> {
                val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(assignment.estimatedArrivalAt.toDate())
                "Estimated arrival: at $timeStr"
            }
            else -> null
        }

        if (!arrivalText.isNullOrEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF1A1A1A),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = Color(0xFFF16B24))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(text = arrivalText, fontSize = 14.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Driver Info Card
        if (driverAssigned && assignment != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF1A1A1A),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Assigned Driver", fontSize = 12.sp, color = Color.Gray)
                        Text(text = assignment.driverName ?: "Driver", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(text = "Vehicle: ${assignment.vehicleType ?: "MOTORBIKE"}", fontSize = 12.sp, color = Color.LightGray)
                    }

                    if (!assignment.driverPhone.isNullOrEmpty()) {
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${assignment.driverPhone}"))
                                context.startActivity(intent)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF009B4D)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Call", fontSize = 12.sp)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Live Location / Map Fallback State (While ON_THE_WAY)
        if (isOnTheWay) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF1A1A1A),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, tint = Color(0xFF2196F3))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Live Driver Location", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    val loc = state.driverLocation
                    val isStale = state.isLocationStale

                    when {
                        loc == null -> {
                            Text(text = "Waiting for driver location...", fontSize = 13.sp, color = Color.Gray)
                        }
                        isStale -> {
                            Text(text = "Location unavailable (Last updated > 2 mins ago)", fontSize = 13.sp, color = Color.Gray)
                        }
                        else -> {
                            Text(text = "Driver coordinates: ${loc.location?.latitude}, ${loc.location?.longitude}", fontSize = 13.sp, color = Color(0xFF009B4D))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Progress Steps List
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF1A1A1A),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                DeliveryStepRow("Order Placed", isPlaced, isAccepted)
                DeliveryStepRow("Accepted", isAccepted, isPreparing)
                DeliveryStepRow("Preparing", isPreparing, isReady)
                DeliveryStepRow("Looking for a driver", lookingForDriver, driverAssigned)
                DeliveryStepRow("Driver assigned", driverAssigned, isOnTheWay)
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
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isDone -> Color(0xFF009B4D)
                        isCurrent -> Color(0xFFF16B24)
                        else -> Color(0xFF333333)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isDone) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            } else if (isCurrent) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color.White))
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
            color = if (isDone || isCurrent) Color.White else Color.Gray
        )
    }
}
