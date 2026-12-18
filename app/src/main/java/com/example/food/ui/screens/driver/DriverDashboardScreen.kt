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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.rememberCoroutineScope
import com.example.food.R
import com.example.food.data.datastore.DeliveryPreferences
import com.example.food.data.datastore.DeliveryPreferencesState
import com.example.food.ui.screens.driver.active.ActiveDeliveryScreen
import com.example.food.ui.screens.driver.history.HistoryScreen
import com.example.food.ui.screens.driver.requests.DeliveryBoardScreen
import com.example.food.ui.viewmodel.DeliveryViewModel
import com.example.food.ui.viewmodel.UserViewModel
import kotlinx.coroutines.launch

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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val deliveryPreferences = remember(context) { DeliveryPreferences(context.applicationContext) }
    val preferences by deliveryPreferences.state.collectAsState(
        initial = DeliveryPreferencesState()
    )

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
    LaunchedEffect(state.activeDelivery?.orderId, state.activeDelivery?.status) {
        if (state.activeDelivery != null &&
            state.activeDelivery?.status != com.example.food.data.model.OrderStatus.DELIVERED
        ) {
            selectedTab = 1
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.delivery_section_title)) },
                actions = {
                    IconButton(
                        onClick = onLogout
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = stringResource(R.string.delivery_logout),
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
                    icon = { Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null) },
                    label = { Text(stringResource(R.string.delivery_tabs_available)) },
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.DeliveryDining, contentDescription = null) },
                    label = { Text(stringResource(R.string.delivery_tabs_my_delivery)) },
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                    label = { Text(stringResource(R.string.delivery_tabs_history)) },
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 }
                )
            }
        }
    ) { paddingVals ->
        Box(modifier = Modifier.padding(paddingVals)) {
            when {
                selectedTab == 1 -> {
                    ActiveDeliveryScreen(viewModel = deliveryViewModel)
                }
                selectedTab == 2 -> {
                    HistoryScreen(viewModel = deliveryViewModel)
                }
                else -> {
                    DeliveryBoardScreen(
                        viewModel = deliveryViewModel,
                        onNavigateToActive = { selectedTab = 1 },
                        isAvailable = preferences.isAvailable,
                        areaFilters = preferences.areaFilters,
                        deliveryGender = user?.deliveryGender.orEmpty(),
                        onAvailableChange = { available ->
                            scope.launch {
                                try {
                                    deliveryPreferences.setAvailable(available)
                                } catch (_: Exception) {
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.delivery_preferences_error)
                                    )
                                }
                            }
                        },
                        onAreaFiltersChange = { filters ->
                            scope.launch {
                                try {
                                    deliveryPreferences.setAreaFilters(filters)
                                } catch (_: Exception) {
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.delivery_preferences_error)
                                    )
                                }
                            }
                        },
                        onRetry = deliveryViewModel::retryObserving
                    )
                }
            }
        }
    }
}
