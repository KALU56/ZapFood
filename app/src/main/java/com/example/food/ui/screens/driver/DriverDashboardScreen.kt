package com.example.food.ui.screens.driver

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.food.core.util.LocalNotificationHelper
import com.example.food.domain.manager.DelivererNotificationPolicy
import com.example.food.domain.manager.NewDeliverySnapshotDetector
import com.example.food.domain.manager.OrderNotificationPolicy
import com.example.food.domain.manager.NotificationViewerRole
import com.example.food.ui.screens.driver.active.ActiveDeliveryScreen
import com.example.food.ui.screens.driver.history.HistoryScreen
import com.example.food.ui.screens.driver.requests.DeliveryBoardScreen
import com.example.food.ui.viewmodel.DeliveryViewModel
import com.example.food.ui.viewmodel.UserViewModel
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import com.example.food.ui.components.ModeSwitchAction
import com.example.food.ui.components.AppBottomBar
import com.example.food.ui.components.BottomNavItem
import com.example.food.ui.components.ScreenHeader
import com.example.food.ui.components.OfflineStatusIcon
import androidx.compose.foundation.layout.navigationBarsPadding
import com.example.food.ui.navigation.Screen
import androidx.compose.animation.core.FastOutSlowInEasing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryDashboardScreen(
    userViewModel: UserViewModel = viewModel(),
    deliveryViewModel: DeliveryViewModel = viewModel(),
    initialTab: Int = 0,
    onLogout: () -> Unit = {},
    onTabSelected: (Int) -> Unit = {}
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
    LaunchedEffect(selectedTab) { onTabSelected(selectedTab) }
    BackHandler(enabled = selectedTab != 0) { selectedTab = 0 }

    LaunchedEffect(state.errorMessage, state.successMessage) {
        val message = state.errorMessage ?: state.successMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        deliveryViewModel.clearMessages()
    }

    val newDeliveryDetector = remember(user?.userId, preferences.isAvailable) {
        NewDeliverySnapshotDetector()
    }

    LaunchedEffect(user?.userId, user?.deliveryStatus, preferences.isLoaded, preferences.isAvailable) {
        if (user?.deliveryStatus == "approved" && preferences.isLoaded) {
            deliveryViewModel.startObserving(preferences.isAvailable)
        } else {
            deliveryViewModel.setAvailableWatching(false)
        }
    }
    LaunchedEffect(
        user?.userId,
        user?.deliveryGender,
        preferences.isLoaded,
        preferences.isAvailable,
        preferences.areaFilters,
        state.activeDeliveries,
        state.openDeliveries,
        state.isLoading
    ) {
        val deliverer = user
        if (
            deliverer?.deliveryStatus == "approved" &&
            preferences.isLoaded &&
            preferences.isAvailable &&
            state.activeDeliveries.isEmpty() &&
            !state.isLoading
        ) {
            val candidates = newDeliveryDetector.onSnapshot(state.openDeliveries)
            candidates.forEach { order ->
                val notification = OrderNotificationPolicy.notification(
                    previous = null,
                    current = order,
                    role = NotificationViewerRole.DELIVERER,
                    isNewOrder = true
                )
                if (
                    notification != null &&
                    DelivererNotificationPolicy.shouldNotify(
                        enabled = preferences.isAvailable,
                        order = order,
                        userId = deliverer.userId,
                        deliveryGender = deliverer.deliveryGender,
                        areaFilters = preferences.areaFilters,
                        alreadySeen = false
                    )
                ) {
                    LocalNotificationHelper.showOrderNotification(
                        context = context.applicationContext,
                        userId = deliverer.userId,
                        notification = notification.copy(
                            stateKey = "${deliverer.userId}:${notification.stateKey}"
                        ),
                        route = com.example.food.ui.navigation.Screen.DeliveryBoard.route,
                        isNewDelivery = true
                    )
                }
            }
        } else if (!preferences.isAvailable || user == null || state.activeDeliveries.isNotEmpty()) {
            newDeliveryDetector.reset()
        }
    }
    DisposableEffect(deliveryViewModel) {
        onDispose { deliveryViewModel.stopObserving() }
    }
    Scaffold(
        topBar = {
            if (selectedTab == 0) {
                val initials = user?.displayName
                    ?.trim()
                    ?.split(" ")
                    ?.mapNotNull { it.firstOrNull()?.toString() }
                    ?.take(2)
                    ?.joinToString("")
                    ?: ""
                ScreenHeader(
                    title = user?.displayName ?: stringResource(R.string.delivery_profile_fallback),
                    subtitle = stringResource(R.string.mode_delivery_banner),
                    initials = initials,
                    action = { ModeSwitchAction() }
                )
            } else {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(
                                if (selectedTab == 1) R.string.delivery_tabs_my_delivery
                                else R.string.delivery_tabs_history
                            ),
                            maxLines = 1
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { selectedTab = 0 }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    actions = {
                        OfflineStatusIcon()
                        ModeSwitchAction()
                    }
                )
            }
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { paddingVals ->
        Box(modifier = Modifier.padding(paddingVals)) {
            AnimatedContent(
                targetState = selectedTab,
                label = "delivery_tab_transition"
            ) { tab ->
                when (tab) {
                    1 -> ActiveDeliveryScreen(viewModel = deliveryViewModel)
                    2 -> HistoryScreen(viewModel = deliveryViewModel)
                    else -> {
                        DeliveryBoardScreen(
                            viewModel = deliveryViewModel,
                            onNavigateToActive = { selectedTab = 1 },
                            isAvailable = preferences.isAvailable,
                            delivererId = user?.userId.orEmpty(),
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
}
