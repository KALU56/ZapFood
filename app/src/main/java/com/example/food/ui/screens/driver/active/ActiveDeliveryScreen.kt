package com.example.food.ui.screens.driver.active

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.data.model.OrderStatus
import com.example.food.data.model.PaymentStatus
import com.example.food.data.model.PaymentType
import com.example.food.ui.viewmodel.DeliveryViewModel

@Composable
fun ActiveDeliveryScreen(viewModel: DeliveryViewModel) {
    val state by viewModel.uiState.collectAsState()
    val order = state.activeDelivery
    val contact = state.customerContact
    val context = LocalContext.current

    var showPickUpConfirm by remember { mutableStateOf(false) }
    var showDeliverConfirm by remember { mutableStateOf(false) }

    if (order == null) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("No active delivery.", fontSize = 16.sp, color = Color.Gray)
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Active delivery", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Status: ${order.status}", fontWeight = FontWeight.Bold, color = Color(0xFF009B4D))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Vendor: ${order.businessName.ifBlank { order.vendorId }}",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
                Text(
                    "Drop-off: ${com.example.food.core.DropOffPoints.displayNameForKey(order.dropOffKey)}",
                    fontSize = 14.sp
                )

                if (contact != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    if (contact.room.isNotBlank()) Text("Room: ${contact.room}", fontSize = 14.sp)
                    if (contact.note.isNotBlank()) Text("Note: ${contact.note}", fontSize = 14.sp)
                    Text("Customer phone: ${contact.phone}", fontSize = 14.sp)
                    Button(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone}")))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Call customer")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("Order Items", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(order.items) { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${item.quantity}x ${item.name}", fontSize = 14.sp)
                    Text("ETB ${"%.2f".format(item.price * item.quantity)}", fontSize = 14.sp)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (order.status == OrderStatus.READY) {
                if (order.paymentType == PaymentType.TRANSFER &&
                    order.paymentStatus != PaymentStatus.PAID
                ) {
                    Text(
                        "Payment has not been confirmed. Do not pick up this order.",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Button(
                        onClick = { showPickUpConfirm = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
                    ) {
                        Text("Picked Up")
                    }
                }
            }
            if (order.status == OrderStatus.PICKED_UP) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.markArrived(order.orderId) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF16B24))
                    ) {
                        Text("Arrived at drop-off")
                    }
                    Button(
                        onClick = { showDeliverConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF009B4D))
                    ) {
                        Text("Delivered")
                    }
                }
            }
        }

        if (order.status in listOf(OrderStatus.ACCEPTED, OrderStatus.PREPARING, OrderStatus.READY)) {
            OutlinedButton(
                onClick = { viewModel.release(order.orderId) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Release")
            }
        }

        state.errorMessage?.let { message ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(message, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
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
                    viewModel.markPickedUp(order.orderId)
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { showPickUpConfirm = false }) { Text("Cancel") }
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
                    viewModel.markDelivered(order.orderId)
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { showDeliverConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
