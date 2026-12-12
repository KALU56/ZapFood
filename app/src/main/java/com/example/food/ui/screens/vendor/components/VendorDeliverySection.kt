package com.example.food.ui.screens.vendor.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.core.util.Resource
import com.example.food.data.model.DeliveryConstants
import com.example.food.data.model.DeliveryRequest
import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import com.example.food.data.model.OrderType
import com.example.food.domain.manager.DeliveryManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@Composable
fun VendorDeliverySection(order: Order) {
    if (order.orderType != OrderType.DELIVERY) return
    val isReady = order.orderStatus == OrderStatus.READY || order.orderStatus == OrderStatus.ARRIVED
    val db = FirebaseFirestore.getInstance()
    val scope = rememberCoroutineScope()
    val manager = remember { DeliveryManager() }
    val context = LocalContext.current

    var request by remember { mutableStateOf<DeliveryRequest?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(order.orderId) {
        val listener = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
            .document(order.orderId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    errorMessage = error.localizedMessage ?: "Couldn't load the delivery request."
                } else {
                    request = snapshot?.toObject(DeliveryRequest::class.java)
                }
            }
        onDispose { listener.remove() }
    }

    if (!isReady && request == null) return

    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        color = Color(0xFF222222),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Student Delivery",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF16B24)
            )
            Spacer(modifier = Modifier.height(8.dp))

            when (request?.status) {
                null, "CANCELLED" -> {
                    Button(
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            scope.launch {
                                when (val result = manager.createRequest(order, order.vendorId)) {
                                    is Resource.Success -> Unit
                                    is Resource.Error -> errorMessage = result.message ?: "Couldn't create delivery request."
                                    is Resource.Loading -> Unit
                                }
                                isLoading = false
                            }
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF009B4D)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                        } else {
                            Text("Request student delivery")
                        }
                    }
                }

                "OPEN" -> {
                    Text("Waiting for a student to accept.", fontSize = 13.sp, color = Color.LightGray)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val result = manager.cancelRequest(order.orderId)
                                if (result is Resource.Error) {
                                    errorMessage = result.message ?: "Couldn't cancel delivery request."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancel request")
                    }
                }

                "ACCEPTED" -> {
                    val driverPhone = order.deliveryAssignment?.driverPhone
                    Text(
                        text = "Accepted by ${order.deliveryAssignment?.driverName ?: "a student"}",
                        fontSize = 13.sp,
                        color = Color(0xFF009B4D),
                        fontWeight = FontWeight.Bold
                    )
                    if (!driverPhone.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$driverPhone")))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Call student")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val result = manager.cancelRequest(order.orderId)
                                if (result is Resource.Error) {
                                    errorMessage = result.message ?: "Couldn't cancel delivery request."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancel request")
                    }
                }

                "PICKED_UP" -> Text("Status: Picked up", fontSize = 13.sp, color = Color(0xFF009B4D))
                "DELIVERED" -> Text("Status: Delivered", fontSize = 13.sp, color = Color(0xFF009B4D))
                else -> Text("Status: ${request?.status}", fontSize = 13.sp, color = Color.LightGray)
            }

            errorMessage?.let { message ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = message, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
