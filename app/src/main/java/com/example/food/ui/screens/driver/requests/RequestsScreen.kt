package com.example.food.ui.screens.driver.requests

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.data.model.DeliveryRequest
import com.example.food.ui.viewmodel.DeliveryUiState
import com.example.food.ui.viewmodel.DeliveryViewModel

@Composable
fun RequestsScreen(
    viewModel: DeliveryViewModel,
    onNavigateToActive: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val isOnline = state.driverPresence?.isOnline == true
    val currentOrderId = state.driverPresence?.currentOrderId

    LaunchedEffect(currentOrderId) {
        if (!currentOrderId.isNullOrEmpty()) {
            onNavigateToActive()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Delivery Requests",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            // Online status indicator
            Badge(
                containerColor = if (isOnline) Color(0xFF009B4D) else Color.Gray
            ) {
                Text(
                    text = if (isOnline) "ONLINE" else "OFFLINE",
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!isOnline) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Go online to receive requests",
                    fontSize = 18.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Medium
                )
            }
        } else if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (state.openRequests.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No open delivery requests right now.",
                    fontSize = 16.sp,
                    color = Color.Gray
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.openRequests) { request ->
                    RequestCard(
                        request = request,
                        isAccepting = state.isAccepting,
                        onAccept = { viewModel.acceptRequest(request.orderId) },
                        onDecline = {
                            if (request.status == "OFFERED") {
                                viewModel.declineRequest(request.orderId)
                            } else {
                                viewModel.skipRequest(request.orderId)
                            }
                        }
                    )
                }
            }
        }

        state.errorMessage?.let { msg ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = msg, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
        }
        state.successMessage?.let { msg ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = msg, color = Color(0xFF009B4D), fontSize = 14.sp)
        }
    }
}

@Composable
fun RequestCard(
    request: DeliveryRequest,
    isAccepting: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = request.vendorName.ifEmpty { "Restaurant" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "ETB ${"%.2f".format(request.deliveryFee)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color(0xFF009B4D)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Pickup: ${request.pickupAddress}",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Drop-off Area: ${request.dropoffArea}",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (request.status == "OFFERED" && request.expiresAt != null) {
                Spacer(modifier = Modifier.height(4.dp))
                val remainingSec = ((request.expiresAt.toDate().time - System.currentTimeMillis()) / 1000).coerceAtLeast(0)
                Text(
                    text = "Offer expires in ${remainingSec}s",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDecline,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = if (request.status == "OFFERED") "Decline" else "Skip")
                }

                Button(
                    onClick = onAccept,
                    enabled = !isAccepting,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF009B4D))
                ) {
                    Text(text = "Accept", color = Color.White)
                }
            }
        }
    }
}
