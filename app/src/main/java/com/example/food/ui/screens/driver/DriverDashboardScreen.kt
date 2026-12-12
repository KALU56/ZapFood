package com.example.food.ui.screens.driver

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.ui.screens.driver.active.ActiveDeliveryScreen
import com.example.food.ui.screens.driver.history.HistoryScreen
import com.example.food.ui.screens.driver.requests.DeliveryBoardScreen
import com.example.food.ui.viewmodel.DeliveryViewModel
import com.example.food.ui.viewmodel.UserViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryDashboardScreen(
    userViewModel: UserViewModel = viewModel(),
    deliveryViewModel: DeliveryViewModel = viewModel(),
    initialTab: Int = 0,
    onLogout: () -> Unit = {}
) {
    val user by userViewModel.user.collectAsState()
    val state by deliveryViewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    LaunchedEffect(state.errorMessage, state.successMessage) {
        val message = state.errorMessage ?: state.successMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        deliveryViewModel.clearMessages()
    }

    LaunchedEffect(user) {
        if (user?.deliveryStatus == "approved") {
            deliveryViewModel.startObserving()
        }
    }

    val currentOrderId = state.activeDelivery?.orderId

    // Automatically switch to Active tab if currentOrderId != null
    LaunchedEffect(currentOrderId) {
        if (!currentOrderId.isNullOrEmpty()) {
            selectedTab = 1
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Student Delivery") },
                actions = {
                    IconButton(
                        onClick = onLogout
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
                    icon = { Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = "Delivery board") },
                    label = { Text("Board") },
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
                    DeliveryBoardScreen(
                        viewModel = deliveryViewModel,
                        onNavigateToActive = { selectedTab = 1 }
                    )
                }
            }
        }
    }
}
