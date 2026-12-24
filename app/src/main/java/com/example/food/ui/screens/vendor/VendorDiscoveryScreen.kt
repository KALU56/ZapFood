package com.example.food.ui.screens.vendor

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.food.data.model.Vendor
import com.example.food.data.model.VendorType
import com.example.food.data.model.isOpenForCustomers
import com.example.food.ui.components.OfflineStatusIcon
import com.example.food.ui.viewmodel.VendorDiscoveryViewModel

@Composable
fun VendorDiscoveryScreen(
    onNavigateToVendor: (String) -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: VendorDiscoveryViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val colorScheme = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            DiscoveryTopBar(
                searchQuery = searchQuery,
                onSearchChanged = viewModel::onSearchQueryChanged,
                onBackClick = onNavigateBack
            )
        }
    ) { padding ->
        if (uiState.isLoading) {
            ShimmerDiscoveryContent(padding)
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(bottom = AppSpacing.large)
            ) {
                // Category Filter
                item {
                VendorCategoryFilter(
                    selectedCategory = selectedCategory,
                    onCategorySelected = viewModel::onCategorySelected
                )
                }

                if (searchQuery.isNotBlank() || selectedCategory != null) {
                    // Search Results
                    item {
                        SectionHeader(title = "Results", showViewAll = false)
                    }
                    items(uiState.filteredVendors) { vendor ->
                        VendorListCard(vendor = vendor, onClick = { onNavigateToVendor(vendor.userId) })
                    }
                } else {
                    // Main Discovery Sections
                    item {
                        VendorSectionRow(
                            title = "Top Rated",
                            vendors = uiState.topRated,
                            onVendorClick = onNavigateToVendor
                        )
                    }

                    item {
                        VendorSectionRow(
                            title = "Popular Near You",
                            vendors = uiState.popular,
                            onVendorClick = onNavigateToVendor
                        )
                    }

                    item {
                        VendorSectionRow(
                            title = "Traditional Ethiopian",
                            vendors = uiState.traditional,
                            onVendorClick = onNavigateToVendor
                        )
                    }

                    item {
                        VendorSectionRow(
                            title = "Fast Delivery",
                            vendors = uiState.fastDelivery,
                            onVendorClick = onNavigateToVendor
                        )
                    }

                    item {
                        VendorSectionRow(
                            title = "Cafes & Coffee",
                            vendors = uiState.cafes,
                            onVendorClick = onNavigateToVendor
                        )
                    }

                    item {
                        VendorSectionRow(
                            title = "New on ZapFood",
                            vendors = uiState.newVendors,
                            onVendorClick = onNavigateToVendor
                        )
                    }

                    item {
                        VendorSectionRow(
                            title = "Budget Friendly",
                            vendors = uiState.budget,
                            onVendorClick = onNavigateToVendor
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoveryTopBar(
    searchQuery: String,
    onSearchChanged: (String) -> Unit,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(bottom = AppSpacing.small)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.medium, vertical = AppSpacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Text(
                "Explore Vendors",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            OfflineStatusIcon()
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChanged,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.medium),
            placeholder = { Text("Search restaurants or cuisines...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChanged("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear")
                    }
                }
            },
            shape = AppShapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            singleLine = true
        )
    }
}

@Composable
fun VendorCategoryFilter(
    selectedCategory: VendorType?,
    onCategorySelected: (VendorType?) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = AppSpacing.medium, vertical = AppSpacing.mediumSmall),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
    ) {
        item {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { onCategorySelected(null) },
                label = { Text("All") },
                shape = AppShapes.small
            )
        }
        items(VendorType.entries) { type ->
            FilterChip(
                selected = selectedCategory == type,
                onClick = { onCategorySelected(type) },
                label = { Text(type.displayName) },
                shape = AppShapes.small
            )
        }
    }
}

@Composable
fun VendorSectionRow(
    title: String,
    vendors: List<Vendor>,
    onVendorClick: (String) -> Unit
) {
    if (vendors.isEmpty()) return

    Column(modifier = Modifier.padding(vertical = AppSpacing.mediumSmall)) {
        SectionHeader(title = title, onViewAllClick = {})
        LazyRow(
            contentPadding = PaddingValues(horizontal = AppSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.medium)
        ) {
            items(vendors) { vendor ->
                VendorCard(vendor = vendor, onClick = { onVendorClick(vendor.userId) })
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, showViewAll: Boolean = true, onViewAllClick: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.medium, vertical = AppSpacing.small),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (showViewAll) {
            Text(
                text = "View All",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { onViewAllClick() }
            )
        }
    }
}

@Composable
fun VendorCard(vendor: Vendor, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .width(280.dp)
            .clickable { onClick() },
        shape = AppShapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(modifier = Modifier.height(160.dp)) {
                AsyncImage(
                    model = vendor.coverImageUrl ?: "https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?w=800",
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                
                // Ethiopian Flag Accent Overlay (Subtle)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .align(Alignment.TopStart)
                        .background(
                            Brush.horizontalGradient(
                                listOf(AppColors.Primary, AppColors.Secondary, AppColors.Primary)
                            )
                        )
                )

                // Logo Overlay
                Surface(
                    modifier = Modifier
                        .padding(AppSpacing.mediumSmall)
                        .size(48.dp)
                        .align(Alignment.BottomEnd),
                    shape = AppShapes.small,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp
                ) {
                    AsyncImage(
                        model = vendor.logoUrl ?: "https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?w=100",
                        contentDescription = null,
                        modifier = Modifier.padding(AppSpacing.xxSmall),
                        contentScale = ContentScale.Crop
                    )
                }

                // Status Badge
                val isOpen = vendor.isOpenForCustomers()
                Surface(
                    modifier = Modifier
                        .padding(AppSpacing.mediumSmall)
                        .align(Alignment.TopEnd),
                    shape = AppShapes.small,
                    color = if (isOpen) AppColors.Success else AppColors.Error
                ) {
                    Text(
                        if (isOpen) "OPEN" else "CLOSED",
                        modifier = Modifier.padding(horizontal = AppSpacing.small, vertical = AppSpacing.xSmall),
                        color = if (isOpen) AppColors.OnSuccess else MaterialTheme.colorScheme.onError,
                        fontSize = AppTextSizes.micro,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Delivery Time Badge
                Surface(
                    modifier = Modifier
                        .padding(AppSpacing.mediumSmall)
                        .align(Alignment.BottomStart),
                    shape = AppShapes.small,
                    color = AppColors.Background.copy(alpha = 0.88f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = AppSpacing.small, vertical = AppSpacing.xSmall),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Timer, contentDescription = null, tint = AppColors.TextPrimary, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(AppSpacing.xSmall))
                        Text(
                            "${vendor.deliveryTimeMin}-${vendor.deliveryTimeMax} min",
                            color = AppColors.TextPrimary,
                            fontSize = AppTextSizes.micro
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(AppSpacing.mediumSmall)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = vendor.businessName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    
                    Surface(
                        shape = AppShapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = AppSpacing.small, vertical = AppSpacing.xxSmall),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = AppColors.Warning, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(AppSpacing.xSmall))
                            Text(
                                String.format("%.1f", vendor.rating),
                                fontWeight = FontWeight.Bold,
                                fontSize = AppTextSizes.caption
                            )
                        }
                    }
                }

                Spacer(Modifier.height(AppSpacing.xSmall))
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = vendor.businessTypes.joinToString(" • ") { it.displayName },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    
                    // Distance (Simulated)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                        Text(
                            "1.2 km",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(AppSpacing.small))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocalShipping, 
                        contentDescription = null, 
                        tint = AppColors.Success, // Ethiopian Green
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(AppSpacing.xSmall))
                    Text(
                        if (vendor.deliveryFee == 0.0) "Free Delivery" else "$${vendor.deliveryFee} Delivery",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = if (vendor.deliveryFee == 0.0) AppColors.Success else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun ShimmerDiscoveryContent(padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
    ) {
        // Shimmer Categories
        LazyRow(
            contentPadding = PaddingValues(horizontal = AppSpacing.medium, vertical = AppSpacing.mediumSmall),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            items(5) {
                Box(
                    modifier = Modifier
                        .size(width = 80.dp, height = 32.dp)
                        .clip(AppShapes.small)
                        .background(AppColors.TextSecondary.copy(alpha = 0.3f))
                )
            }
        }

        // Shimmer Sections
        repeat(3) {
            Column(modifier = Modifier.padding(vertical = AppSpacing.mediumSmall)) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = AppSpacing.medium, vertical = AppSpacing.small)
                        .size(width = 120.dp, height = 24.dp)
                        .background(AppColors.TextSecondary.copy(alpha = 0.3f))
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = AppSpacing.medium),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.medium)
                ) {
                    items(3) {
                        Box(
                            modifier = Modifier
                                .size(width = 280.dp, height = 240.dp)
                                .clip(AppShapes.medium)
                                .background(AppColors.TextSecondary.copy(alpha = 0.3f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VendorListCard(vendor: Vendor, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(AppSpacing.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = vendor.logoUrl ?: "https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?w=200",
            contentDescription = null,
            modifier = Modifier
                .size(80.dp)
                .clip(AppShapes.small),
            contentScale = ContentScale.Crop
        )
        
        Spacer(Modifier.width(AppSpacing.medium))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                vendor.businessName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                vendor.businessTypes.joinToString(", ") { it.displayName },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(AppSpacing.xSmall))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, contentDescription = null, tint = AppColors.Warning, modifier = Modifier.size(14.dp))
                Text(" ${vendor.rating}", fontSize = AppTextSizes.caption, fontWeight = FontWeight.Bold)
                Text(" • ${vendor.deliveryTimeMin} min", fontSize = AppTextSizes.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
    }
}
