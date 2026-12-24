package com.example.food.ui.screens.address

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.data.model.Address
import com.example.food.ui.components.CardDetailsToggle
import com.example.food.ui.components.ExpandableCardDetails
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.viewmodel.AddressViewModel
import com.example.food.ui.viewmodel.UserViewModel

@Composable
fun AddressScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAddAddress: () -> Unit,
    onNavigateToEditAddress: (String) -> Unit,
    userViewModel: UserViewModel,
    addressViewModel: AddressViewModel
) {
    val user by userViewModel.user.collectAsState()
    val addresses by addressViewModel.addresses.collectAsState()
    val isLoading by addressViewModel.isLoading.collectAsState()

    LaunchedEffect(user) {
        user?.userId?.let { addressViewModel.fetchAddresses(it) }
    }

    Scaffold(
        topBar = { TopNavBar(title = "My Addresses", onBackClick = onNavigateBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToAddAddress,
                containerColor = AppColors.Primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Address")
            }
        },
        containerColor = AppColors.Background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(AppSpacing.medium)
        ) {
            if (isLoading && addresses.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AppColors.Primary)
                }
            } else if (addresses.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No addresses saved yet.", color = AppColors.TextMuted)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)) {
                    items(addresses) { address ->
                        AddressItem(
                            address = address,
                            onSetDefault = { user?.userId?.let { addressViewModel.setDefaultAddress(it, address.addressId) } },
                            onDelete = { user?.userId?.let { addressViewModel.deleteAddress(it, address.addressId) } },
                            onEdit = { onNavigateToEditAddress(address.addressId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddressItem(
    address: Address,
    onSetDefault: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    var detailsExpanded by rememberSaveable(address.label, address.street) {
        mutableStateOf(false)
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() },
        colors = CardDefaults.cardColors(containerColor = AppColors.BackgroundSecondary),
        shape = AppShapes.small
    ) {
        Column(modifier = Modifier.padding(AppSpacing.medium)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = AppColors.Primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.small))
                    Text(
                        text = address.label,
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = AppTextSizes.body
                    )
                }
                
                if (address.isDefault) {
                    Surface(
                        color = AppColors.Primary.copy(alpha = 0.2f),
                        shape = AppShapes.small
                    ) {
                        Text(
                            text = "DEFAULT",
                            color = AppColors.Primary,
                            fontSize = AppTextSizes.micro,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = AppSpacing.small, vertical = AppSpacing.xxSmall)
                        )
                    }
                }
                CardDetailsToggle(
                    expanded = detailsExpanded,
                    onToggle = { detailsExpanded = !detailsExpanded }
                )
            }

            ExpandableCardDetails(expanded = detailsExpanded) {
                Text(
                    text = "${address.city}, ${address.subcity}, Woreda ${address.woreda}",
                    color = AppColors.TextSecondary,
                    fontSize = AppTextSizes.small
                )
                Text(
                    text = "Kebele ${address.kebele}, ${address.street}",
                    color = AppColors.TextSecondary,
                    fontSize = AppTextSizes.small
                )
                if (address.landmark.isNotEmpty()) {
                    Text(
                        text = "Landmark: ${address.landmark}",
                        color = AppColors.TextMuted,
                        fontSize = AppTextSizes.caption
                    )
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.medium))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (!address.isDefault) {
                    TextButton(onClick = onSetDefault) {
                        Text("Set Default", color = AppColors.Primary)
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AppColors.TextMuted)
                }
            }
        }
    }
}
