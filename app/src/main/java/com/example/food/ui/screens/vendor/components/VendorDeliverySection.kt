package com.example.food.ui.screens.vendor.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.data.api.DeliveryBackendApi
import com.example.food.data.model.*
import com.example.food.domain.manager.DeliveryManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendorDeliverySection(order: Order) {
    if (order.orderType != OrderType.DELIVERY) return
    val isReady = order.orderStatus == OrderStatus.READY || order.orderStatus == OrderStatus.ARRIVED

    val db = FirebaseFirestore.getInstance()
    val coroutineScope = rememberCoroutineScope()
    val deliveryManager = remember { DeliveryManager() }
    val deliveryBackendApi = remember { DeliveryBackendApi() }
    val context = LocalContext.current

    var deliveryRequest by remember { mutableStateOf<DeliveryRequest?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var hasVendorLocation by remember { mutableStateOf<Boolean?>(null) }
    var showChooseDriverSheet by remember { mutableStateOf(false) }
    var availableDrivers by remember { mutableStateOf<List<DriverPresence>>(emptyList()) }

    // Listen to delivery_requests/{orderId}
    LaunchedEffect(order.orderId) {
        db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
            .document(order.orderId)
            .addSnapshotListener { snapshot, _ ->
                deliveryRequest = snapshot?.toObject(DeliveryRequest::class.java)
            }
    }

    // Check vendor location
    LaunchedEffect(order.vendorId) {
        if (order.vendorId.isNotEmpty()) {
            try {
                val doc = db.collection("vendors").document(order.vendorId).get().await()
                val lat = doc.getDouble("latitude")
                val lon = doc.getDouble("longitude")
                hasVendorLocation = (lat != null && lon != null)
            } catch (e: Exception) {
                hasVendorLocation = false
            }
        }
    }

    if (!isReady && deliveryRequest == null) return

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        color = Color(0xFF222222),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Delivery Dispatch",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF16B24)
            )
            Spacer(modifier = Modifier.height(8.dp))

            val reqStatus = deliveryRequest?.status

            when {
                deliveryRequest == null || reqStatus == "CANCELLED" || reqStatus == "EXPIRED" -> {
                    val locationReady = hasVendorLocation == true
                    if (!locationReady && hasVendorLocation != null) {
                        Text(
                            text = "Set your restaurant location first",
                            fontSize = 12.sp,
                            color = Color.Red
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            coroutineScope.launch {
                                val res = deliveryManager.createRequest(order, order.vendorId)
                                if (res is com.example.food.core.util.Resource.Error) {
                                    errorMessage = res.message
                                }
                                isLoading = false
                            }
                        },
                        enabled = !isLoading && locationReady,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF009B4D)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                        } else {
                            Text("Request driver")
                        }
                    }
                }

                reqStatus == "OPEN" -> {
                    Text(text = "Status: Waiting for a driver", fontSize = 13.sp, color = Color.LightGray)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    val snap = db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE)
                                        .whereEqualTo("isOnline", true)
                                        .whereEqualTo("isAvailable", true)
                                        .get()
                                        .await()
                                    availableDrivers = snap.documents.mapNotNull { it.toObject(DriverPresence::class.java) }
                                    showChooseDriverSheet = true
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
                        ) {
                            Text("Choose driver")
                        }

                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    deliveryManager.cancelRequest(order.orderId)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel request")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            coroutineScope.launch {
                                val res = deliveryBackendApi.autoAssignDriver(order.orderId)
                                res.onFailure { err ->
                                    errorMessage = err.message ?: "Failed to start auto-assign"
                                }
                                isLoading = false
                            }
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF16B24)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Find a driver automatically")
                    }
                }

                reqStatus == "OFFERED" -> {
                    val expiresAt = deliveryRequest?.expiresAt?.toDate()?.time ?: 0L
                    val remainingSec = ((expiresAt - System.currentTimeMillis()) / 1000).coerceAtLeast(0)
                    val isExpired = remainingSec <= 0

                    LaunchedEffect(order.orderId, reqStatus, expiresAt) {
                        if (expiresAt > 0L) {
                            val remainingMs = expiresAt - System.currentTimeMillis()
                            if (remainingMs > 0L) {
                                kotlinx.coroutines.delay(remainingMs)
                            }
                            deliveryManager.notifyNoDriverAnswered(order.orderId, order.vendorId)
                        }
                    }

                    if (isExpired) {
                        Text(text = "Driver did not respond", fontSize = 13.sp, color = Color.Red)
                    } else {
                        Text(text = "Offered to driver (Expires in ${remainingSec}s)", fontSize = 13.sp, color = Color.Yellow)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    deliveryManager.openToAll(order.orderId)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
                        ) {
                            Text("Open to all")
                        }

                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    deliveryManager.cancelRequest(order.orderId)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }
                    }
                }

                reqStatus == "ACCEPTED" -> {
                    val driverName = order.deliveryAssignment?.driverName ?: "Assigned Driver"
                    val driverPhone = order.deliveryAssignment?.driverPhone

                    Text(text = "Accepted by $driverName", fontSize = 13.sp, color = Color(0xFF009B4D), fontWeight = FontWeight.Bold)

                    if (!driverPhone.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$driverPhone"))
                                context.startActivity(intent)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Call Driver")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                deliveryManager.cancelRequest(order.orderId)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancel request")
                    }
                }

                reqStatus == "PICKED_UP" -> {
                    Text(text = "Status: Picked up by driver", fontSize = 13.sp, color = Color(0xFF009B4D), fontWeight = FontWeight.Bold)
                }

                reqStatus == "DELIVERED" -> {
                    Text(text = "Status: Delivered", fontSize = 13.sp, color = Color(0xFF009B4D), fontWeight = FontWeight.Bold)
                }
            }

            errorMessage?.let { msg ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = msg, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showChooseDriverSheet) {
        ModalBottomSheet(onDismissRequest = { showChooseDriverSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(text = "Select Online Driver", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(12.dp))

                if (availableDrivers.isEmpty()) {
                    Text(text = "No drivers online", color = Color.Gray, modifier = Modifier.padding(vertical = 24.dp))
                } else {
                    LazyColumn(
                        modifier = Modifier.height(250.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(availableDrivers) { driver ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    showChooseDriverSheet = false
                                    coroutineScope.launch {
                                        deliveryManager.offerToDriver(order.orderId, driver.uid)
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = driver.name.ifEmpty { "Driver" }, fontWeight = FontWeight.Bold)
                                        Text(text = "Vehicle: ${driver.vehicleType}", fontSize = 12.sp, color = Color.Gray)
                                    }
                                    Button(onClick = {
                                        showChooseDriverSheet = false
                                        coroutineScope.launch {
                                            deliveryManager.offerToDriver(order.orderId, driver.uid)
                                        }
                                    }) {
                                        Text("Offer")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
