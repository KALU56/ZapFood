package com.example.food.ui.screens.profile

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppShapes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.ui.components.ProfileImage
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.viewmodel.UserViewModel
import com.example.food.ui.screens.auth.AuthViewModel
import com.example.food.data.model.UserRole

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userViewModel: UserViewModel,
    onLogout: () -> Unit,
    onNavigateToEdit: () -> Unit,
    onNavigateToOrders: () -> Unit,
    onNavigateToSpending: () -> Unit,
    onNavigateToAddresses: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToVendorDashboard: () -> Unit,
    onNavigateToVendorMenu: () -> Unit,
    onNavigateToVendorRegistration: () -> Unit,
    onNavigateToDelivery: () -> Unit,
    authViewModel: AuthViewModel = viewModel(),
    vendorStateManager: com.example.food.ui.viewmodel.VendorStateManager = viewModel()
) {
    val user by userViewModel.user.collectAsState()
    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(user) {
        user?.let {
            try {
                vendorStateManager.startObserving(it.userId)
            } catch (e: Exception) {
                android.util.Log.e("ProfileScreen", "Error starting vendor observation: ${e.message}")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        TopNavBar(title = "Profile")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(AppSpacing.large),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ProfileImage(
                photoUrl = user?.photoUrl,
                displayName = user?.displayName,
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(colorScheme.onSurface.copy(alpha = 0.1f))
            )
            Spacer(modifier = Modifier.height(AppSpacing.medium))
            Text(
                text = user?.displayName ?: "User Name",
                fontSize = AppTextSizes.section,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onBackground
            )
            Text(
                text = user?.email ?: "Email not available",
                fontSize = AppTextSizes.small,
                color = colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(AppSpacing.small))
            Surface(
                color = colorScheme.primary.copy(alpha = 0.1f),
                shape = CircleShape
            ) {
                Text(
                    text = user?.role?.name ?: "CUSTOMER",
                    modifier = Modifier.padding(horizontal = AppSpacing.mediumSmall, vertical = AppSpacing.xSmall),
                    fontSize = AppTextSizes.caption,
                    color = colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.xLarge))

            ProfileMenuItem(icon = Icons.Default.Edit, title = "Edit Profile", onClick = onNavigateToEdit)

            ProfileMenuItem(icon = Icons.Default.Receipt, title = "My Orders", onClick = onNavigateToOrders)
            ProfileMenuItem(icon = Icons.Default.BarChart, title = "My spending", onClick = onNavigateToSpending)
            ProfileMenuItem(icon = Icons.Default.LocationOn, title = "Delivery Addresses", onClick = onNavigateToAddresses)

            if (user?.role == UserRole.VENDOR) {
                ProfileMenuItem(icon = Icons.Default.Store, title = "Business Dashboard", onClick = onNavigateToVendorDashboard)
                ProfileMenuItem(icon = Icons.Default.RestaurantMenu, title = "Manage Menu", onClick = onNavigateToVendorMenu)
            }

            val vendorUIState by vendorStateManager.uiState.collectAsState()

            if (user?.role == UserRole.VENDOR && vendorUIState == com.example.food.ui.viewmodel.VendorUIState.OnboardingRequired) {
                Surface(
                    onClick = onNavigateToVendorDashboard, // Now routes through state manager
                    modifier = Modifier.fillMaxWidth().padding(vertical = AppSpacing.small),
                    color = colorScheme.errorContainer.copy(alpha = 0.3f),
                    shape = AppShapes.small,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(AppSpacing.medium),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = colorScheme.error)
                        Spacer(modifier = Modifier.width(AppSpacing.medium))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Complete Business Profile", fontWeight = FontWeight.Bold, color = colorScheme.onErrorContainer)
                            Text("Essential info missing to start selling", fontSize = AppTextSizes.caption, color = colorScheme.onErrorContainer.copy(alpha = 0.7f))
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colorScheme.error)
                    }
                }
            } else if (user?.role == UserRole.VENDOR && (vendorUIState is com.example.food.ui.viewmodel.VendorUIState.PendingReview || vendorUIState is com.example.food.ui.viewmodel.VendorUIState.Verifying)) {
                Surface(
                    onClick = onNavigateToVendorDashboard,
                    modifier = Modifier.fillMaxWidth().padding(vertical = AppSpacing.small),
                    color = colorScheme.primaryContainer.copy(alpha = 0.3f),
                    shape = AppShapes.small,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(AppSpacing.medium),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = colorScheme.primary)
                        Spacer(modifier = Modifier.width(AppSpacing.medium))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Verification in Progress", fontWeight = FontWeight.Bold, color = colorScheme.onPrimaryContainer)
                            Text("We are reviewing your profile", fontSize = AppTextSizes.caption, color = colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colorScheme.primary)
                    }
                }
            }

            if (user?.role == UserRole.CUSTOMER) {
                Spacer(modifier = Modifier.height(AppSpacing.medium))
                Surface(
                    onClick = onNavigateToVendorRegistration,
                    modifier = Modifier.fillMaxWidth(),
                    color = colorScheme.primary.copy(alpha = 0.05f),
                    shape = AppShapes.small,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(AppSpacing.medium),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AddBusiness, contentDescription = null, tint = colorScheme.primary)
                        Spacer(modifier = Modifier.width(AppSpacing.medium))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Become a Vendor", fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                            Text("Sell your food on ZapFood", fontSize = AppTextSizes.caption, color = colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colorScheme.primary)
                    }
                }
                Spacer(modifier = Modifier.height(AppSpacing.medium))
            }

            if (user?.role != UserRole.ADMIN) {
                ProfileMenuItem(
                    icon = Icons.Default.DeliveryDining,
                    title = if (user?.deliveryStatus == "approved") {
                        "Delivery"
                    } else if (user?.deliveryStatus == "pending") {
                        "Delivery application"
                    } else {
                        "Become a deliverer"
                    },
                    onClick = onNavigateToDelivery
                )
            }

            ProfileMenuItem(icon = Icons.Default.Settings, title = "Settings", onClick = onNavigateToSettings)

            Spacer(modifier = Modifier.height(AppSpacing.xLarge))
            
            ProfileMenuItem(
                icon = Icons.AutoMirrored.Filled.ExitToApp,
                title = "Log Out",
                isDestructive = true,
                onClick = {
                    authViewModel.logout()
                    onLogout()
                }
            )
            Spacer(modifier = Modifier.height(64.dp))
        }
    }
}

@Composable
fun ProfileMenuItem(
    icon: ImageVector,
    title: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit = {}
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AppSpacing.medium)
                .clickable { onClick() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            val titleColor = if (isDestructive) colorScheme.error else colorScheme.onSurface
            val iconColor = if (isDestructive) colorScheme.error else colorScheme.primary

            Icon(imageVector = icon, contentDescription = title, tint = iconColor, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(AppSpacing.medium))
            Text(
                text = title,
                fontSize = AppTextSizes.body,
                fontWeight = FontWeight.Medium,
                color = titleColor,
                modifier = Modifier.weight(1f)
            )
            if (!isDestructive) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Navigate",
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        HorizontalDivider(color = colorScheme.outline.copy(alpha = 0.5f))
    }
}
