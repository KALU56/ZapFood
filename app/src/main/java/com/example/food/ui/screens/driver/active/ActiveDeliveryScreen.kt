package com.example.food.ui.screens.driver.active

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.ui.viewmodel.DeliveryViewModel

@Composable
fun ActiveDeliveryScreen(
    viewModel: DeliveryViewModel
) {
    val state by viewModel.uiState.collectAsState()
    val request = state.activeRequest
    val order = state.order
    val contact = state.customerContact
    val context = LocalContext.current

    var showPickUpConfirm by remember { mutableStateOf(false) }
    var showDeliverConfirm by remember { mutableStateOf(false) }

    if (request == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "No active delivery.", fontSize = 16.sp, color = Color.Gray)
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Active Delivery",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Status: ${request.status}", fontWeight = FontWeight.Bold, color = Color(0xFF009B4D))
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Vendor: ${request.vendorName}", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(text = "Pickup Address: ${request.pickupAddress}", fontSize = 14.sp)

                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        val lat = request.pickupLocation?.latitude ?: 0.0
                        val lon = request.pickupLocation?.longitude ?: 0.0
                        val gmmIntentUri = Uri.parse("geo:$lat,$lon?q=${Uri.encode(request.pickupAddress)}")
                        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                        context.startActivity(mapIntent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Navigate to Pickup")
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "Drop-off Area: ${request.dropoffArea}", fontSize = 14.sp)

                if (contact != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Customer: ${contact.customerName}", fontSize = 14.sp)
                    Button(
                        onClick = {
                            val phoneIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.customerPhone}"))
                            context.startActivity(phoneIntent)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Call Customer")
                    }

                    if (contact.cashToCollect != null && contact.cashToCollect > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Collect cash: ETB ${"%.2f".format(contact.cashToCollect)}",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(text = "Order Items", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(order?.items ?: emptyList()) { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "${item.quantity}x ${item.name}", fontSize = 14.sp)
                    Text(text = "ETB ${"%.2f".format(item.price * item.quantity)}", fontSize = 14.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (request.status == "ACCEPTED") {
                Button(
                    onClick = { showPickUpConfirm = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
                ) {
                    Text(text = "Picked Up")
                }
            }

            if (request.status == "PICKED_UP") {
                Button(
                    onClick = { showDeliverConfirm = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF009B4D))
                ) {
                    Text(text = "Delivered")
                }
            }
        }

        state.errorMessage?.let { msg ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = msg, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
        }
    }

    if (showPickUpConfirm) {
        AlertDialog(
            onDismissRequest = { showPickUpConfirm = false },
            title = { Text("Confirm Pickup") },
            text = { Text("Are you sure you have picked up the order from the vendor?") },
            confirmButton = {
                TextButton(onClick = {
                    showPickUpConfirm = false
                    viewModel.markPickedUp(request.orderId)
                }) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPickUpConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeliverConfirm) {
        AlertDialog(
            onDismissRequest = { showDeliverConfirm = false },
            title = { Text("Confirm Delivery") },
            text = { Text("Are you sure you have delivered the order to the customer?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeliverConfirm = false
                    viewModel.markDelivered(request.orderId)
                }) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeliverConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
