package com.example.food.ui.navigation

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppColors
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.food.ui.screens.*
import com.example.food.ui.screens.auth.LoginScreen
import com.example.food.ui.screens.auth.SignUpScreen
import com.example.food.ui.screens.auth.SplashScreen
import com.example.food.ui.screens.auth.WelcomeScreen
import com.example.food.ui.screens.auth.ForgotPasswordScreen
import com.example.food.ui.screens.cart.CartScreen
import com.example.food.ui.screens.details.ProductDetailsScreen
import com.example.food.ui.screens.home.HomeScreen
import com.example.food.ui.screens.menu.MenuScreen
import com.example.food.ui.screens.auth.AuthViewModel
import com.example.food.ui.screens.profile.ProfileScreen
import com.example.food.ui.screens.profile.ProfileEditScreen
import com.example.food.ui.screens.delivery.DeliveryApplicationScreen
import com.example.food.ui.screens.driver.DeliveryDashboardScreen
import com.example.food.ui.screens.search.SearchScreen
import com.example.food.ui.screens.notifications.NotificationScreen
import com.example.food.ui.screens.address.AddressScreen
import com.example.food.ui.screens.address.AddressFormScreen
import com.example.food.ui.screens.orders.OrderHistoryScreen
import com.example.food.ui.screens.orders.OrderTrackingScreen
import com.example.food.ui.viewmodel.UserViewModel
import com.example.food.ui.viewmodel.CartViewModel
import com.example.food.ui.viewmodel.SearchViewModel
import com.example.food.data.repository.RecentSearchRepository
import com.example.food.ui.screens.search.GlobalSearchScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.ui.screens.checkout.CheckoutScreen
import com.example.food.ui.screens.cart.OrderSuccessScreen
import com.example.food.ui.screens.vendor.VendorDashboardScreen
import com.example.food.ui.screens.vendor.VendorOrdersScreen
import com.example.food.ui.screens.vendor.VendorMenuManagementScreen
import com.example.food.ui.screens.vendor.VendorStoreScreen
import com.example.food.ui.screens.feedback.FeedbackScreen
import com.example.food.ui.screens.onboarding.OnboardingScreen
import com.example.food.ui.viewmodel.OnboardingViewModel
import com.example.food.data.datastore.OnboardingDataStore
import com.example.food.ui.screens.settings.SettingsScreen
import com.example.food.ui.screens.settings.NotificationSettingsScreen
import com.example.food.ui.viewmodel.SettingsViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.getInstance
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Scaffold
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.food.ui.components.BottomNavBar
import com.example.food.ui.screens.vendor.VendorDiscoveryScreen
import androidx.compose.runtime.LaunchedEffect
import com.example.food.MainActivity
import com.example.food.R
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.content.ContextCompat
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.res.stringResource
import com.example.food.data.datastore.AppModePreferenceState
import com.example.food.data.datastore.DeliveryPreferences
import com.example.food.data.model.AppMode
import com.example.food.data.model.AppModePolicy
import com.example.food.data.model.OrderStatus
import com.example.food.ui.components.LocalModeSwitchState
import com.example.food.ui.components.ModeSwitchState
import com.example.food.ui.viewmodel.DeliveryViewModel
import com.example.food.ui.components.AppBottomBar
import com.example.food.ui.components.BottomNavItem
import com.example.food.ui.components.systemAnimationsEnabled
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import com.example.food.core.connectivity.AppConnectivity
import com.example.food.core.connectivity.AppNetworkGuard
import com.example.food.core.connectivity.NetworkGuardEvent
import com.example.food.core.connectivity.NetworkGuardResult
import com.example.food.ui.components.LocalConnectivityOnline

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(
    navController: NavHostController,
    userViewModel: UserViewModel = viewModel(),
    mealViewModel: com.example.food.ui.viewmodel.MealViewModel = viewModel(),
    orderViewModel: com.example.food.ui.viewmodel.OrderViewModel = viewModel(),
    cartViewModel: CartViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
    addressViewModel: com.example.food.ui.viewmodel.AddressViewModel = viewModel(),
    settingsViewModel: SettingsViewModel = viewModel(),
    vendorStateManager: com.example.food.ui.viewmodel.VendorStateManager = viewModel()
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(navController) {
        navController.currentBackStackEntryFlow.collectLatest { entry ->
            entry.savedStateHandle.getStateFlow("feedback_submitted", false)
                .collectLatest { submitted ->
                    if (submitted) {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.customer_feedback_thanks)
                        )
                        entry.savedStateHandle["feedback_submitted"] = false
                    }
                }
        }
    }
    var isOnline by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        AppConnectivity.start(context.applicationContext)
        checkNotNull(AppConnectivity.isOnline) { "Connectivity observer did not start" }
            .collect { isOnline = it }
    }

    LaunchedEffect(Unit) {
        AppNetworkGuard.guard.events.collect { event ->
            val message = if (event.offline) {
                context.getString(R.string.network_action_offline)
            } else {
                context.getString(R.string.network_action_server_failed)
            }
            snackbarHostState.showSnackbar(
                message = message,
                actionLabel = if (event.retryLabel != null) context.getString(R.string.network_retry) else null,
                withDismissAction = true
            )
        }
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    
    val user by userViewModel.user.collectAsState()
    val userRole = user?.role ?: com.example.food.data.model.UserRole.CUSTOMER
    NotificationPermissionPrompt(user?.userId)

    val deliveryPreferences = remember(context) {
        DeliveryPreferences(context.applicationContext)
    }
    val deliveryViewModel: DeliveryViewModel = viewModel()
    val deliveryState by deliveryViewModel.uiState.collectAsState()
    val cartState by cartViewModel.cartState.collectAsState()
    val vendorOrdersRes by orderViewModel.vendorOrders.collectAsState()
    val userOrdersRes by orderViewModel.userOrders.collectAsState()
    val modePreference by deliveryPreferences.observeAppMode(user?.userId)
        .collectAsState(initial = AppModePreferenceState())
    var appMode by rememberSaveable { mutableStateOf(AppMode.CUSTOMER) }
    var selectedDeliveryTab by rememberSaveable { mutableIntStateOf(0) }
    val haptics = LocalHapticFeedback.current
    var showGuide by rememberSaveable { mutableStateOf(false) }
    var lastSignedInUserId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(
        user?.userId,
        user?.role,
        user?.deliveryStatus,
        user?.isActive,
        modePreference.isLoaded,
        modePreference.savedMode,
        appMode,
        deliveryState.activeDeliveries.map { it.orderId }
    ) {
        val loadedUser = user
        val activeExists = deliveryState.activeDeliveries.isNotEmpty()
        val decision = AppModePolicy.resolve(
            currentMode = appMode,
            savedMode = modePreference.savedMode,
            savedUserId = loadedUser?.userId,
            currentUserId = loadedUser?.userId,
            deliveryStatus = loadedUser?.deliveryStatus,
            isActive = loadedUser?.isActive == true,
            role = loadedUser?.role ?: com.example.food.data.model.UserRole.CUSTOMER,
            activeDeliveryExists = activeExists
        )
        if (decision.leaveDeliveryWithMessage) {
            snackbarHostState.showSnackbar(context.getString(R.string.mode_delivery_access_removed))
        }
        if (decision.mode != appMode) {
            appMode = decision.mode
            loadedUser?.userId?.let { userId ->
                deliveryPreferences.setAppMode(userId, decision.mode)
            }
        }
        if (!decision.showSwitch && appMode == AppMode.DELIVERY) {
            appMode = AppMode.CUSTOMER
        }
        if (decision.showSwitch && loadedUser?.userId != null &&
            !modePreference.guideSeen
        ) {
            showGuide = true
        }
    }

    LaunchedEffect(user?.userId, user?.deliveryStatus, user?.isActive) {
        val loadedUser = user
        if (
            loadedUser?.role == com.example.food.data.model.UserRole.CUSTOMER &&
            loadedUser.deliveryStatus == "approved" &&
            loadedUser.isActive
        ) {
            deliveryViewModel.startObserving(true)
        } else {
            deliveryViewModel.stopObserving()
        }
    }

    LaunchedEffect(user?.userId) {
        val userId = user?.userId
        if (userId == null) {
            appMode = AppMode.CUSTOMER
            lastSignedInUserId?.let { signedOutUserId ->
                scope.launch { deliveryPreferences.clearAppMode(signedOutUserId) }
                lastSignedInUserId = null
            }
        } else {
            lastSignedInUserId = userId
        }
    }

    val customerBottomBarRoutes = listOf(
        Screen.Home.route,
        Screen.Menu.route,
        Screen.Cart.route,
        Screen.Profile.route
    )
    val vendorBottomBarRoutes = listOf(
        Screen.VendorDashboard.route,
        Screen.VendorOrders.route,
        Screen.VendorMenu.route,
        Screen.VendorStore.route
    )
    // Handle Notification Navigation (role-guarded; ignores mismatched routes safely)
    LaunchedEffect(MainActivity.pendingNotificationRoute, user) {
        val route = MainActivity.pendingNotificationRoute ?: return@LaunchedEffect
        val loadedUser = user ?: return@LaunchedEffect
        val canOpen = when {
            route == Screen.DeliveryBoard.route ->
                loadedUser.deliveryStatus == "approved"
            route == "support_tickets_screen" || route == "admin_support_dashboard_screen" -> false
            route == Screen.VendorOrders.route || route.startsWith("vendor_order_detail/") ->
                loadedUser.role == com.example.food.data.model.UserRole.VENDOR
            route.startsWith("order_tracking_screen/") ->
                loadedUser.role == com.example.food.data.model.UserRole.CUSTOMER
            else -> true
        }
        if (canOpen) {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
        MainActivity.clearNotificationRoute()
    }

    // Listen to the customer's own orders while running and show a local notification on status changes.
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val orderStatusDetector = androidx.compose.runtime.remember(user?.userId, user?.role) {
        com.example.food.domain.manager.OrderStatusChangeDetector(
            if (user?.role == com.example.food.data.model.UserRole.VENDOR) {
                com.example.food.domain.manager.NotificationViewerRole.VENDOR
            } else {
                com.example.food.domain.manager.NotificationViewerRole.CUSTOMER
            }
        )
    }
    LaunchedEffect(user?.userId, user?.role) {
        val loadedUser = user
        when (loadedUser?.role) {
            com.example.food.data.model.UserRole.CUSTOMER -> {
                orderViewModel.clearVendorOrders()
                orderViewModel.fetchUserOrders(loadedUser.userId)
                orderViewModel.userOrders.collect { resource ->
                    if (resource is com.example.food.core.util.Resource.Success) {
                        orderStatusDetector.onOrdersSnapshot(resource.data.orEmpty()).forEach {
                            com.example.food.core.util.LocalNotificationHelper.showOrderNotification(
                                context = appContext,
                                userId = loadedUser.userId,
                                notification = it,
                                route = Screen.OrderTracking.createRoute(it.orderId)
                            )
                        }
                    }
                }
            }
            com.example.food.data.model.UserRole.VENDOR -> {
                orderViewModel.clearUserOrders()
                orderViewModel.fetchVendorOrders(loadedUser.userId)
                orderViewModel.vendorOrders.collect { resource ->
                    if (resource is com.example.food.core.util.Resource.Success) {
                        orderStatusDetector.onOrdersSnapshot(resource.data.orEmpty()).forEach {
                            com.example.food.core.util.LocalNotificationHelper.showOrderNotification(
                                context = appContext,
                                userId = loadedUser.userId,
                                notification = it,
                                route = Screen.VendorOrderDetail.createRoute(it.orderId)
                            )
                        }
                    }
                }
            }
            else -> {
            orderStatusDetector.reset()
            orderViewModel.clearUserOrders()
            orderViewModel.clearVendorOrders()
            }
        }
    }

    // Redirect signed-in users to their role-specific entry point after profile loading.
    LaunchedEffect(user, currentRoute) {
        val loadedUser = user ?: return@LaunchedEffect
        if (currentRoute == Screen.DeliveryBoard.route &&
            (loadedUser.deliveryStatus != "approved" || !loadedUser.isActive)
        ) {
            navController.navigate(Screen.Profile.route) {
                popUpTo(Screen.DeliveryBoard.route) { inclusive = true }
            }
            return@LaunchedEffect
        }
        val isOnCustomerScreen = currentRoute in customerBottomBarRoutes
        val isOnSplash = currentRoute == Screen.Splash.route
        
        if (loadedUser.role == com.example.food.data.model.UserRole.VENDOR && (isOnCustomerScreen || isOnSplash)) {
            navController.navigate(Screen.VendorDashboard.route) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        } else if (
            loadedUser.role == com.example.food.data.model.UserRole.ADMIN &&
            (isOnCustomerScreen || isOnSplash) &&
            currentRoute != Screen.AdminWebsite.route
        ) {
            navController.navigate(Screen.AdminWebsite.route) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }

    }

    val approvedAndActive =
        user?.role == com.example.food.data.model.UserRole.CUSTOMER &&
            user?.deliveryStatus == "approved" &&
            user?.isActive == true
    val activeDeliveryExists = deliveryState.activeDeliveries.isNotEmpty()

    fun changeMode(target: AppMode) {
        val canSwitch = approvedAndActive
        val nextMode = if (target == AppMode.DELIVERY && !canSwitch) {
            AppMode.CUSTOMER
        } else {
            target
        }
        if (!canSwitch && target == AppMode.DELIVERY) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.mode_delivery_access_removed)
                )
            }
            return
        }
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        appMode = nextMode
        selectedDeliveryTab = 0
        val userId = user?.userId
        if (userId != null) {
            scope.launch { deliveryPreferences.setAppMode(userId, nextMode) }
        }
        navController.navigate(
            if (nextMode == AppMode.DELIVERY) Screen.DeliveryBoard.route else Screen.Home.route
        ) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
        scope.launch {
            snackbarHostState.showSnackbar(
                context.getString(
                    if (nextMode == AppMode.DELIVERY) R.string.mode_delivery_on
                    else R.string.mode_customer_on
                )
            )
        }
    }

    val modeSwitchState = ModeSwitchState(
        show = approvedAndActive,
        mode = appMode,
        onModeChange = ::changeMode
    )

    CompositionLocalProvider(
        LocalModeSwitchState provides modeSwitchState,
        LocalConnectivityOnline provides isOnline
    ) {
    Scaffold(
        containerColor = if (userRole == com.example.food.data.model.UserRole.VENDOR || userRole == com.example.food.data.model.UserRole.ADMIN) AppColors.Background else androidx.compose.ui.graphics.Color.Unspecified,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        },
        bottomBar = {
            if (userRole == com.example.food.data.model.UserRole.VENDOR) {
                // Vendor Merchant OS Navigation
                if (currentRoute in vendorBottomBarRoutes) {
                    val vendorActiveCount = (vendorOrdersRes as? com.example.food.core.util.Resource.Success)?.data.orEmpty()
                        .count {
                            it.status in setOf(
                                OrderStatus.PLACED,
                                OrderStatus.ACCEPTED,
                                OrderStatus.PREPARING,
                                OrderStatus.READY
                            )
                        }
                    com.example.food.ui.components.VendorBottomNavBar(
                        currentRoute = currentRoute,
                        activeOrdersBadgeCount = vendorActiveCount,
                        onNavigate = { route ->
                            navController.navigate(route) {
                                popUpTo(Screen.VendorDashboard.route) {
                                    saveState = true
                                }

                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            } else if (userRole == com.example.food.data.model.UserRole.CUSTOMER) {
                when {
                    appMode == AppMode.DELIVERY && currentRoute == Screen.DeliveryBoard.route ->
                        AppBottomBar(
                            items = listOf(
                                BottomNavItem.DeliveryAvailable,
                                BottomNavItem.DeliveryActive,
                                BottomNavItem.DeliveryHistory
                            ),
                            currentRoute = when (selectedDeliveryTab) {
                                1 -> BottomNavItem.DeliveryActive.route
                                2 -> BottomNavItem.DeliveryHistory.route
                                else -> Screen.DeliveryBoard.route
                            },
                            deliveryAvailableBadgeCount = deliveryState.openDeliveries.size,
                            deliveryActiveBadgeCount = deliveryState.activeDeliveries.size,
                            onNavigate = { route ->
                                selectedDeliveryTab = when (route) {
                                    BottomNavItem.DeliveryActive.route -> 1
                                    BottomNavItem.DeliveryHistory.route -> 2
                                    else -> 0
                                }
                            }
                        )
                    currentRoute in customerBottomBarRoutes ->
                        AppBottomBar(
                            items = listOf(
                                BottomNavItem.Home,
                                BottomNavItem.Menu,
                                BottomNavItem.Cart,
                                BottomNavItem.Profile
                            ),
                            currentRoute = currentRoute,
                            cartBadgeCount = cartState.meals.sumOf { it.second },
                            onNavigate = { route ->
                                navController.navigate(route) {
                                    popUpTo(Screen.Home.route) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (appMode == AppMode.CUSTOMER && activeDeliveryExists && approvedAndActive) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.mediumSmall, vertical = AppSpacing.small),
                    colors = CardDefaults.cardColors(
                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(AppSpacing.mediumSmall),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.mode_active_delivery_banner),
                            style = androidx.compose.material3.MaterialTheme.typography.labelLarge
                        )
                        Button(onClick = { changeMode(AppMode.DELIVERY) }) {
                            Text(stringResource(R.string.mode_active_delivery_open))
                        }
                    }
                }
            }
            NavHost(
                navController = navController,
                startDestination = Screen.Splash.route,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 840.dp)
                    .fillMaxWidth(),
                enterTransition = {
                    if (systemAnimationsEnabled(context)) {
                        fadeIn(tween(300, easing = FastOutSlowInEasing))
                    } else {
                        EnterTransition.None
                    }
                },
                exitTransition = {
                    if (systemAnimationsEnabled(context)) {
                        fadeOut(tween(300, easing = FastOutSlowInEasing))
                    } else {
                        ExitTransition.None
                    }
                }
            ) {
        
            composable(route = Screen.Splash.route) {
                SplashScreen(
                    onNavigateToHome = {
                        // Always navigate to Home; the reactive vendor redirect LaunchedEffect
                        // in AppNavigation will intercept and send vendors to VendorDashboard
                        // once the Firestore user data loads (fixes the async race condition).
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    },
                    onNavigateToWelcome = {
                        navController.navigate(Screen.Welcome.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    },
                    onNavigateToOnboarding = {
                        navController.navigate(Screen.Onboarding.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(route = Screen.Onboarding.route) {
                val context = androidx.compose.ui.platform.LocalContext.current
                val onboardingViewModel: OnboardingViewModel = viewModel(
                    factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                            return OnboardingViewModel(OnboardingDataStore(context)) as T
                        }
                    }
                )
                OnboardingScreen(
                    viewModel = onboardingViewModel,
                    onNavigateToWelcome = {
                        if (com.google.firebase.auth.FirebaseAuth.getInstance().currentUser != null) {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Onboarding.route) { inclusive = true }
                            }
                        } else {
                            navController.navigate(Screen.Welcome.route) {
                                popUpTo(Screen.Onboarding.route) { inclusive = true }
                            }
                        }
                    }
                )
            }
            
            composable(route = Screen.Welcome.route) {
                WelcomeScreen(
                    onNavigateToLogin = { navController.navigate(Screen.Login.route) },
                    onNavigateToSignUp = { navController.navigate(Screen.SignUp.route) }
                )
            }
            
            composable(route = Screen.Login.route) {
                LoginScreen(
                    onNavigateToHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onNavigateToSignUp = { navController.navigate(Screen.SignUp.route) },
                    onNavigateToForgotPassword = { navController.navigate(Screen.ForgotPassword.route) }
                )
            }

            composable(route = Screen.ForgotPassword.route) {
                ForgotPasswordScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(route = Screen.SignUp.route) {
                SignUpScreen(
                    onNavigateToOnboarding = { role ->
                        if (role == com.example.food.data.model.UserRole.VENDOR) {
                            navController.navigate(Screen.VendorRegistration.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        } else {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                    onNavigateToLogin = { navController.navigate(Screen.Login.route) }
                )
            }
            
            composable(route = Screen.Home.route) {
                HomeScreen(
                    userViewModel = userViewModel,
                    mealViewModel = mealViewModel,
                    onNavigateToDetails = { productId ->
                        navController.navigate(Screen.ProductDetails.createRoute(productId))
                    },
                    onNavigateToSearch = {
                        navController.navigate(Screen.Search.route)
                    },
                    onNavigateToNotifications = {
                        navController.navigate(Screen.Notifications.route)
                    },
                    onNavigateToVendorDiscovery = {
                        navController.navigate(Screen.VendorDiscovery.route)
                    },
                )
            }
            
            composable(route = Screen.Menu.route) {
                MenuScreen(
                    onNavigateToMeal = { mealId -> 
                        navController.navigate(Screen.ProductDetails.createRoute(mealId))
                    },
                    onNavigateToVendor = { vendorId -> 
                        navController.navigate(Screen.VendorStorefront.createRoute(vendorId))
                    },
                    onNavigateToCart = {
                        navController.navigate(Screen.Cart.route)
                    },
                    mealViewModel = mealViewModel,
                    cartViewModel = cartViewModel
                )
            }
            
            composable(route = Screen.Cart.route) {
                CartScreen(
                    cartViewModel = cartViewModel,
                    onNavigateToCheckout = { navController.navigate(Screen.Checkout.route) }
                )
            }

            composable(route = Screen.Checkout.route) {
                val checkoutViewModel: com.example.food.ui.viewmodel.CheckoutViewModel = viewModel()
                CheckoutScreen(
                    userViewModel = userViewModel,
                    orderViewModel = orderViewModel,
                    cartViewModel = cartViewModel,
                    checkoutViewModel = checkoutViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onOrderSuccess = { orderId ->
                        navController.navigate(Screen.OrderSuccess.createRoute(orderId)) {
                            popUpTo(Screen.Cart.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = Screen.OrderSuccess.route,
                arguments = listOf(navArgument("orderId") { type = NavType.StringType })
            ) { backStackEntry ->
                val orderId = backStackEntry.arguments?.getString("orderId") ?: ""
                OrderSuccessScreen(
                    orderId = orderId,
                    onGoToHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    },
                    onViewOrders = {
                        navController.navigate(Screen.OrderHistory.route)
                    },
                    onTrackOrder = { id ->
                        navController.navigate(Screen.OrderTracking.createRoute(id))
                    }
                )
            }
            
            composable(route = Screen.Profile.route) {
                ProfileScreen(
                    userViewModel = userViewModel,
                    onLogout = {
                        navController.navigate(Screen.Welcome.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onNavigateToEdit = { navController.navigate(Screen.ProfileEdit.route) },
                    onNavigateToOrders = { navController.navigate(Screen.OrderHistory.route) },
                    onNavigateToSpending = { navController.navigate(Screen.MonthlySpending.route) },
                    onNavigateToAddresses = { navController.navigate(Screen.Addresses.route) },
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                    onNavigateToVendorDashboard = { navController.navigate(Screen.VendorDashboard.route) },
                    onNavigateToVendorMenu = { navController.navigate(Screen.VendorMenu.route) },
                    onNavigateToVendorRegistration = {
                        navController.navigate(Screen.VendorRegistration.route)
                    },
                    onNavigateToDelivery = {
                        navController.navigate(Screen.DeliveryApplication.route)
                    }
                )
            }

            composable(route = Screen.DeliveryApplication.route) {
                DeliveryApplicationScreen(
                    userViewModel = userViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenDeliveryBoard = {
                        navController.navigate(Screen.DeliveryBoard.route) {
                            popUpTo(Screen.DeliveryApplication.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(route = Screen.DeliveryBoard.route) {
                when {
                    user == null -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                    user?.deliveryStatus == "approved" && user?.isActive == true -> DeliveryDashboardScreen(
                        userViewModel = userViewModel,
                        deliveryViewModel = deliveryViewModel,
                        initialTab = selectedDeliveryTab,
                        onTabSelected = { selectedDeliveryTab = it },
                        onLogout = {
                            navController.navigate(Screen.Welcome.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                    else -> LaunchedEffect(Unit) {
                        navController.navigate(Screen.Profile.route) {
                            popUpTo(Screen.DeliveryBoard.route) { inclusive = true }
                        }
                    }
                }
            }

            composable(route = Screen.ProfileEdit.route) {
                com.example.food.ui.screens.profile.AdvancedProfileEditScreen(
                    onNavigateBack = { navController.popBackStack() },
                    userViewModel = userViewModel
                )
            }


            composable(route = Screen.Notifications.route) {
                NotificationScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToRoute = { route -> navController.navigate(route) }
                )
            }

            composable(route = Screen.Addresses.route) {
                AddressScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToAddAddress = { navController.navigate(Screen.AddressAdd.route) },
                    onNavigateToEditAddress = { id -> navController.navigate(Screen.AddressEdit.createRoute(id)) },
                    userViewModel = userViewModel,
                    addressViewModel = addressViewModel
                )
            }

            composable(route = Screen.AddressAdd.route) {
                AddressFormScreen(
                    onNavigateBack = { navController.popBackStack() },
                    userViewModel = userViewModel,
                    addressViewModel = addressViewModel
                )
            }

            composable(
                route = Screen.AddressEdit.route,
                arguments = listOf(navArgument("addressId") { type = NavType.StringType })
            ) { backStackEntry ->
                val addressId = backStackEntry.arguments?.getString("addressId") ?: ""
                AddressFormScreen(
                    addressId = addressId,
                    onNavigateBack = { navController.popBackStack() },
                    userViewModel = userViewModel,
                    addressViewModel = addressViewModel
                )
            }

            composable(route = Screen.OrderHistory.route) {
                OrderHistoryScreen(
                    userViewModel = userViewModel,
                    orderViewModel = orderViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToFeedback = { orderId ->
                        navController.navigate(Screen.Feedback.createRoute(orderId)) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToTracking = { orderId ->
                        navController.navigate(Screen.OrderTracking.createRoute(orderId))
                    }
                )
            }

            composable(route = Screen.MonthlySpending.route) {
                com.example.food.ui.screens.orders.MonthlySpendingScreen(
                    userViewModel = userViewModel,
                    orderViewModel = orderViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            
            composable(route = Screen.ProductDetails.route) { backStackEntry ->
                val productId = backStackEntry.arguments?.getString("productId") ?: ""
                ProductDetailsScreen(
                    productId = productId,
                    cartViewModel = cartViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(route = Screen.VendorDashboard.route) {
                val vendorUIState by vendorStateManager.uiState.collectAsState()

                LaunchedEffect(user?.userId) {
                    vendorStateManager.startObserving(user?.userId)
                }

                com.example.food.ui.components.VendorStateGuard(
                    state = vendorUIState,
                    onActive = {
                        VendorDashboardScreen(
                            userViewModel = userViewModel,
                            orderViewModel = orderViewModel,
                            vendorStateManager = vendorStateManager,
                            onNavigateToAddMeal = { navController.navigate(Screen.VendorMenu.route) },
                            onNavigateToFeedback = {
                                val currentVendorId = vendorStateManager.vendor.value?.id
                                if (currentVendorId != null) {
                                    navController.navigate(Screen.VendorFeedback.createRoute(currentVendorId))
                                }
                            }
                        )
                    },
                    onPending = {
                        com.example.food.ui.screens.vendor.VendorVerificationStateScreen(
                            state = vendorUIState,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    },
                    onOnboarding = {
                        com.example.food.ui.screens.vendor.VendorRegistrationScreen(
                            userId = user?.userId ?: "",
                            onNavigateBack = { navController.popBackStack() },
                            onRegistrationSuccess = {}
                        )
                    },
                    onRestricted = { restrictedState ->
                        com.example.food.ui.screens.vendor.VendorVerificationStateScreen(
                            state = restrictedState,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                )
            }

            composable(route = Screen.VendorOrders.route) {
                VendorOrdersScreen(
                    userViewModel = userViewModel,
                    orderViewModel = orderViewModel
                )
            }

            composable(route = Screen.VendorMenu.route) {
                VendorMenuManagementScreen(
                    userViewModel = userViewModel,
                    mealViewModel = mealViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(route = Screen.VendorStore.route) {
                VendorStoreScreen(
                    userViewModel = userViewModel,
                    vendorStateManager = vendorStateManager,
                    onLogout = {
                        authViewModel.logout()
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            composable(route = Screen.AdminWebsite.route) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(AppSpacing.large),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Admin works on the website")
                    Spacer(Modifier.height(AppSpacing.medium))
                    Button(
                        onClick = {
                            authViewModel.logout {
                                navController.navigate(Screen.Welcome.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        }
                    ) {
                        Text("Sign out")
                    }
                }
            }

            composable(
                route = Screen.Feedback.route,
                arguments = listOf(navArgument("orderId") { type = NavType.StringType })
            ) { backStackEntry ->
                val orderId = backStackEntry.arguments?.getString("orderId")?.takeIf { it != "none" }
                FeedbackScreen(
                    orderId = orderId,
                    onNavigateBack = { navController.popBackStack() },
                    onSubmitSuccess = {
                        if (orderId != null) {
                            orderViewModel.fetchOrderReview(orderId, forceRefresh = true)
                            navController.previousBackStackEntry?.savedStateHandle
                                ?.set("feedback_submitted", true)
                        }
                        navController.popBackStack()
                    },
                    onAlreadyReviewed = {
                        if (orderId != null) {
                            orderViewModel.fetchOrderReview(orderId, forceRefresh = true)
                        }
                        navController.popBackStack()
                    },
                    userViewModel = userViewModel
                )
            }
            composable(
                route = Screen.OrderTracking.route,
                arguments = listOf(navArgument("orderId") { type = NavType.StringType })
            ) { backStackEntry ->
                val orderId = backStackEntry.arguments?.getString("orderId") ?: ""
                OrderTrackingScreen(
                    orderId = orderId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(route = Screen.Settings.route) {
                SettingsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToNotifications = { navController.navigate(Screen.NotificationSettings.route) },
                    onLogout = {
                        navController.navigate(Screen.Welcome.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    settingsViewModel = settingsViewModel,
                    userViewModel = userViewModel
                )
            }
            composable(route = Screen.Search.route) {
                val context = androidx.compose.ui.platform.LocalContext.current
                val searchViewModel: SearchViewModel = viewModel(
                    factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                            return SearchViewModel(
                                recentSearchRepository = RecentSearchRepository(context)
                            ) as T
                        }
                    }
                )
                GlobalSearchScreen(
                    onNavigateToMeal = { mealId -> 
                        navController.navigate(Screen.ProductDetails.createRoute(mealId))
                    },
                    onNavigateToVendor = { vendorId -> 
                        navController.navigate(Screen.VendorStorefront.createRoute(vendorId))
                    },
                    onNavigateBack = { navController.popBackStack() },
                    viewModel = searchViewModel
                )
            }

            composable(route = Screen.NotificationSettings.route) {
                NotificationSettingsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    settingsViewModel = settingsViewModel
                )
            }
            composable(route = Screen.VendorDiscovery.route) {
                VendorDiscoveryScreen(
                    onNavigateToVendor = { vendorId ->
                        navController.navigate(Screen.VendorStorefront.createRoute(vendorId))
                    },
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.VendorStorefront.route,
                arguments = listOf(navArgument("vendorId") { type = NavType.StringType })
            ) { backStackEntry ->
                val vendorId = backStackEntry.arguments?.getString("vendorId") ?: ""
                com.example.food.ui.screens.vendor.VendorStorefrontScreen(
                    vendorId = vendorId,
                    onNavigateBack = { navController.popBackStack() },
                    onMealClick = { mealId ->
                        navController.navigate(Screen.ProductDetails.createRoute(mealId))
                    }
                )
            }

            composable(
                route = Screen.VendorFeedback.route,
                arguments = listOf(navArgument("vendorId") { type = NavType.StringType })
            ) { backStackEntry ->
                val vendorId = backStackEntry.arguments?.getString("vendorId") ?: ""
                com.example.food.ui.screens.vendor.VendorFeedbackScreen(
                    vendorId = vendorId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(route = Screen.VendorRegistration.route) {
                val user by userViewModel.user.collectAsState()
                com.example.food.ui.screens.vendor.VendorRegistrationScreen(
                    userId = user?.userId ?: "",
                    onNavigateBack = { navController.popBackStack() },
                    onRegistrationSuccess = {
                        navController.navigate(Screen.Profile.route) {
                            popUpTo(Screen.VendorRegistration.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = Screen.VendorOrderDetail.route,
                arguments = listOf(navArgument("orderId") { type = NavType.StringType })
            ) { backStackEntry ->
                val orderId = backStackEntry.arguments?.getString("orderId") ?: ""
                VendorOrdersScreen(
                    userViewModel = userViewModel,
                    orderViewModel = orderViewModel,
                    highlightOrderId = orderId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            }
        }
        if (showGuide) {
            ModalBottomSheet(
                onDismissRequest = {
                    showGuide = false
                    user?.userId?.let { userId ->
                        scope.launch { deliveryPreferences.markGuideSeen(userId) }
                    }
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(AppSpacing.large),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.DeliveryDining,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(AppSpacing.mediumSmall))
                    Text(
                        stringResource(R.string.mode_guide_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(AppSpacing.small))
                    Text(stringResource(R.string.mode_guide_line_one))
                    Text(stringResource(R.string.mode_guide_line_two))
                    Spacer(modifier = Modifier.height(AppSpacing.medium))
                    Button(
                        onClick = {
                            showGuide = false
                            user?.userId?.let { userId ->
                                scope.launch { deliveryPreferences.markGuideSeen(userId) }
                            }
                        }
                    ) {
                        Text(stringResource(R.string.mode_guide_got_it))
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun NotificationPermissionPrompt(userId: String?) {
    val context = LocalContext.current
    val preferences = androidx.compose.runtime.remember(context) {
        context.getSharedPreferences("notification_permission", Context.MODE_PRIVATE)
    }
    var showExplanation by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        preferences.edit().putBoolean("asked_after_login", true).apply()
    }

    LaunchedEffect(userId) {
        if (
            userId != null &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED &&
            !preferences.getBoolean("asked_after_login", false)
        ) {
            showExplanation = true
        }
    }

    if (showExplanation) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                showExplanation = false
                preferences.edit().putBoolean("asked_after_login", true).apply()
            },
            title = { Text(androidx.compose.ui.res.stringResource(R.string.notifications_permission_title)) },
            text = { Text(androidx.compose.ui.res.stringResource(R.string.notifications_permission_explanation)) },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        showExplanation = false
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                ) {
                    Text(androidx.compose.ui.res.stringResource(R.string.notifications_permission_enable))
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        showExplanation = false
                        preferences.edit().putBoolean("asked_after_login", true).apply()
                    }
                ) {
                    Text(androidx.compose.ui.res.stringResource(R.string.notifications_permission_not_now))
                }
            }
        )
    }
}
