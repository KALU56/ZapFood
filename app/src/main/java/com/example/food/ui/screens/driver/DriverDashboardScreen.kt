package com.example.food.ui.screens.driver

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.automirrored.filled.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.data.model.DeliveryConstants
import com.example.food.data.model.Driver
import com.example.food.ui.screens.driver.active.ActiveDeliveryScreen
import com.example.food.ui.screens.driver.history.HistoryScreen
import com.example.food.ui.screens.driver.requests.RequestsScreen
import com.example.food.ui.viewmodel.DeliveryViewModel
import com.example.food.ui.viewmodel.UserViewModel
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverDashboardScreen(
    userViewModel: UserViewModel = viewModel(),
    deliveryViewModel: DeliveryViewModel = viewModel(),
    initialTab: Int = 0,
    onLogout: () -> Unit = {}
) {
    val user by userViewModel.user.collectAsState()
    val state by deliveryViewModel.uiState.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val db = FirebaseFirestore.getInstance()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0: Requests, 1: Active, 2: History

    LaunchedEffect(state.errorMessage, state.successMessage) {
        val message = state.errorMessage ?: state.successMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        deliveryViewModel.clearMessages()
    }

    LaunchedEffect(user) {
        val u = user ?: return@LaunchedEffect
        val driverRef = db.collection(DeliveryConstants.COLLECTION_DRIVERS).document(u.userId)
        val snapshot = driverRef.get().await()
        val driver = snapshot.toObject(Driver::class.java) ?: Driver(
            uid = u.userId,
            name = u.displayName ?: "Driver",
            phone = u.phoneNumber,
            verificationStatus = "PENDING",
            createdAt = Timestamp.now()
        )
        if (!snapshot.exists()) {
            driverRef.set(driver).await()
        }
        if (u.role != com.example.food.data.model.UserRole.DRIVER) {
            deliveryViewModel.reportError(
                "Your driver profile is approved, but driver access is not synced. Ask Admin to select Sync Access."
            )
        }
        deliveryViewModel.initDriver(driver)
    }

    val driver = state.driver
    val verificationStatus = driver?.verificationStatus?.uppercase() ?: "PENDING"
    val isApproved = verificationStatus == "APPROVED" || verificationStatus == "ACTIVE"

    if (!isApproved) {
        DriverVerificationStateScreen(
            status = verificationStatus,
            onLogout = onLogout
        )
        return
    }

    val currentOrderId = state.driverPresence?.currentOrderId
    val isOnline = state.driverPresence?.isOnline == true

    // Automatically switch to Active tab if currentOrderId != null
    LaunchedEffect(currentOrderId) {
        if (!currentOrderId.isNullOrEmpty()) {
            selectedTab = 1
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Driver Dashboard") },
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Text(text = if (isOnline) "Online" else "Offline", color = if (isOnline) Color(0xFF009B4D) else Color.Gray, fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Switch(
                            checked = isOnline,
                            onCheckedChange = { online ->
                                deliveryViewModel.setOnline(
                                    isOnline = online,
                                    hasDriverRole = user?.role == com.example.food.data.model.UserRole.DRIVER
                                )
                            },
                            enabled = !state.isUpdatingPresence,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF009B4D))
                        )
                    }

                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                val driver = state.driver
                                if (driver != null) {
                                    try {
                                        db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE)
                                            .document(driver.uid)
                                            .update(mapOf("isOnline" to false, "isAvailable" to false))
                                            .await()
                                    } catch (_: Exception) {}
                                }
                                onLogout()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Logout",
                            tint = Color.Gray
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = "Requests") },
                    label = { Text("Requests") },
                    selected = selectedTab == 0 && currentOrderId.isNullOrEmpty(),
                    onClick = { if (currentOrderId.isNullOrEmpty()) selectedTab = 0 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.DeliveryDining, contentDescription = "Active") },
                    label = { Text("Active") },
                    selected = selectedTab == 1 || !currentOrderId.isNullOrEmpty(),
                    onClick = { selectedTab = 1 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.History, contentDescription = "History") },
                    label = { Text("History") },
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 }
                )
            }
        }
    ) { paddingVals ->
        Box(modifier = Modifier.padding(paddingVals)) {
            when {
                !currentOrderId.isNullOrEmpty() || selectedTab == 1 -> {
                    ActiveDeliveryScreen(viewModel = deliveryViewModel)
                }
                selectedTab == 2 -> {
                    HistoryScreen(viewModel = deliveryViewModel)
                }
                else -> {
                    RequestsScreen(
                        viewModel = deliveryViewModel,
                        onNavigateToActive = { selectedTab = 1 }
                    )
                }
            }
        }
    }
}
