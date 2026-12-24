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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.food.data.model.Meal
import com.example.food.data.model.Vendor
import com.example.food.ui.components.OfflineStatusIcon
import com.example.food.ui.components.CardDetailsToggle
import com.example.food.ui.components.ExpandableCardDetails
import com.example.food.data.model.isOpenForCustomers
import com.example.food.ui.components.MealImage
import com.example.food.ui.viewmodel.VendorStorefrontViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendorStorefrontScreen(
    vendorId: String,
    onNavigateBack: () -> Unit,
    onMealClick: (String) -> Unit,
    viewModel: VendorStorefrontViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    var showReviewsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(vendorId) {
        viewModel.loadVendorStorefront(vendorId)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(uiState.vendor?.businessName ?: "Vendor Store", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { /* Share */ }) {
                        Icon(Icons.Default.Share, contentDescription = "Share")
                    }
                    OfflineStatusIcon()
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { padding ->
        if (uiState.isLoading) {
            ShimmerStorefrontContent(padding)
        } else if (uiState.vendor != null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // A. Vendor Header
                item {
                    VendorHeaderSection(vendor = uiState.vendor!!)
                }

                // Vendor Info Card
                item {
                    VendorInfoCard(
                        vendor = uiState.vendor!!,
                        reviewsCount = uiState.reviews.size,
                        onShowReviewsClick = { showReviewsSheet = true }
                    )
                }

                // C. Internal Vendor Search
                item {
                    VendorMealSearchBar(
                        businessName = uiState.vendor!!.businessName,
                        query = uiState.searchQuery,
                        onQueryChanged = viewModel::onSearchQueryChanged
                    )
                }

                // B. Menu Organization (Sticky Category Tabs)
                item {
                    VendorMenuTabs(
                        categories = uiState.categories,
                        selectedCategory = uiState.selectedCategory,
                        onCategorySelected = viewModel::onCategorySelected
                    )
                }

                // D. Menu Display (Meal Grid/List)
                if (uiState.filteredMeals.isEmpty()) {
                    item {
                        EmptyMenuPlaceholder()
                    }
                } else {
                    items(uiState.filteredMeals.chunked(2)) { rowItems ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = AppSpacing.medium, vertical = AppSpacing.small),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.medium)
                        ) {
                            rowItems.forEach { meal ->
                                Box(modifier = Modifier.weight(1f)) {
                                    MealCard(meal = meal, onClick = { onMealClick(meal.id) })
                                }
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReviewsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showReviewsSheet = false },
            containerColor = AppColors.Background,
            contentColor = AppColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.large)
            ) {
                Text(
                    text = "Customer Reviews",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                    modifier = Modifier.padding(bottom = AppSpacing.medium)
                )

                if (uiState.reviews.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No reviews yet for this vendor.",
                            color = AppColors.TextMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    val averageRating = uiState.reviews.map { it.rating }.average().takeIf { !it.isNaN() } ?: 0.0
                    val totalReviews = uiState.reviews.size
                    val ratingsCount = uiState.reviews.groupingBy { it.rating }.eachCount()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = AppSpacing.large),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(end = AppSpacing.large)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f", averageRating),
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.TextPrimary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                repeat(5) { index ->
                                    Icon(
                                        imageVector = if (index < averageRating.toInt()) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = null,
                                        tint = AppColors.Warning,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = "$totalReviews reviews",
                                style = MaterialTheme.typography.bodySmall,
                                color = AppColors.TextMuted,
                                modifier = Modifier.padding(top = AppSpacing.xSmall)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            for (star in 5 downTo 1) {
                                val count = ratingsCount[star] ?: 0
                                val fraction = if (totalReviews > 0) count.toFloat() / totalReviews else 0f
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = AppSpacing.xxSmall)
                                ) {
                                    Text(
                                        text = "$star",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AppColors.TextPrimary,
                                        modifier = Modifier.width(12.dp)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = AppColors.Warning,
                                        modifier = Modifier.size(12.dp).padding(end = AppSpacing.xSmall)
                                    )
                                    LinearProgressIndicator(
                                        progress = fraction,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = AppColors.Warning,
                                        trackColor = AppColors.Border
                                    )
                                }
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)
                    ) {
                        items(uiState.reviews, key = { it.orderId }) { review ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = AppColors.Card),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(AppSpacing.medium)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = review.customerName,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.TextPrimary,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = AppColors.Warning,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(AppSpacing.xSmall))
                                            Text(
                                                text = "${review.rating}/5",
                                                fontWeight = FontWeight.Bold,
                                                color = AppColors.TextPrimary,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                    if (review.comment.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(AppSpacing.small))
                                        Text(
                                            text = review.comment,
                                            color = AppColors.TextSecondary,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(AppSpacing.large))
            }
        }
    }
}

@Composable
fun VendorHeaderSection(vendor: Vendor) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
    ) {
        AsyncImage(
            model = vendor.coverImageUrl ?: "https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?w=800",
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        
        // Ethiopian Flag Accent Overlay (Top)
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
        
        // Gradient Overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, AppColors.Background.copy(alpha = 0.5f))
                    )
                )
        )

        // Logo
        AsyncImage(
            model = vendor.logoUrl ?: "https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?w=200",
            contentDescription = null,
            modifier = Modifier
                .padding(AppSpacing.medium)
                .size(80.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .padding(AppSpacing.xSmall)
                .align(Alignment.BottomStart),
            contentScale = ContentScale.Crop
        )

        // Status Badge
        val isOpen = vendor.isOpenForCustomers()
        Box(
            modifier = Modifier
                .padding(AppSpacing.medium)
                .align(Alignment.BottomEnd)
                .clip(AppShapes.small)
                .background(if (isOpen) AppColors.Success else AppColors.Error)
                .padding(horizontal = AppSpacing.mediumSmall, vertical = AppSpacing.small)
        ) {
            Text(
                if (isOpen) "OPEN NOW" else "CLOSED",
                color = if (isOpen) AppColors.OnSuccess else MaterialTheme.colorScheme.onError,
                fontWeight = FontWeight.Bold,
                fontSize = AppTextSizes.caption
            )
        }
    }
}

@Composable
fun VendorInfoCard(vendor: Vendor, reviewsCount: Int, onShowReviewsClick: () -> Unit) {
    var descriptionExpanded by rememberSaveable(vendor.userId) { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(AppSpacing.medium)
    ) {
        Text(
            text = vendor.businessName,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = vendor.businessTypes.joinToString(" • ") { it.displayName },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (vendor.description.isNotBlank()) {
                CardDetailsToggle(
                    expanded = descriptionExpanded,
                    onToggle = { descriptionExpanded = !descriptionExpanded }
                )
            }
        }

        Spacer(modifier = Modifier.height(AppSpacing.mediumSmall))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            InfoChip(
                icon = Icons.Default.Star,
                label = "${vendor.rating} ($reviewsCount reviews)",
                color = AppColors.Warning,
                onClick = onShowReviewsClick
            )
            InfoChip(icon = Icons.Default.Timer, label = "${vendor.deliveryTimeMin}-${vendor.deliveryTimeMax} min")
            InfoChip(icon = Icons.Default.LocalShipping, label = if (vendor.deliveryFee == 0.0) "Free" else "$${vendor.deliveryFee}")
        }

        Spacer(modifier = Modifier.height(AppSpacing.mediumSmall))

        ExpandableCardDetails(expanded = descriptionExpanded) {
            Text(
                text = vendor.description,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun InfoChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null
) {
    val modifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(vertical = AppSpacing.xSmall)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(AppSpacing.xSmall))
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun VendorMealSearchBar(businessName: String, query: String, onQueryChanged: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChanged,
        modifier = Modifier
            .fillMaxWidth()
            .padding(AppSpacing.medium),
        placeholder = { Text("Search inside $businessName...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        shape = AppShapes.small,
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    )
}

@Composable
fun VendorMenuTabs(categories: List<String>, selectedCategory: String, onCategorySelected: (String) -> Unit) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(horizontal = AppSpacing.medium, vertical = AppSpacing.small),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
    ) {
        items(categories) { category ->
            val isSelected = category == selectedCategory
            FilterChip(
                selected = isSelected,
                onClick = { onCategorySelected(category) },
                label = { Text(category) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                border = if (!isSelected) FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = false,
                    borderColor = MaterialTheme.colorScheme.outline
                ) else null
            )
        }
    }
}

@Composable
fun MealCard(meal: Meal, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = AppShapes.medium,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(modifier = Modifier.height(140.dp)) {
                MealImage(
                    imageData = meal.imageData,
                    imageUrl = meal.imageUrl,
                    contentDescription = meal.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                
                // Badge System
                MealBadgeSystem(meal)
            }

            Column(modifier = Modifier.padding(AppSpacing.mediumSmall)) {
                Text(
                    text = meal.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Spacer(modifier = Modifier.height(AppSpacing.small))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$${meal.price}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(14.dp), tint = AppColors.TextMuted)
                        Spacer(modifier = Modifier.width(AppSpacing.xxSmall))
                        Text("15 min", style = MaterialTheme.typography.labelSmall, color = AppColors.TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun MealBadgeSystem(meal: Meal) {
    Row(
        modifier = Modifier
            .padding(AppSpacing.small)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xSmall)
    ) {
        // Fasting Badge
        if (meal.fastingFriendly) {
            Badge(containerColor = AppColors.Success, contentColor = AppColors.OnSuccess) {
                Text("FASTING", fontSize = AppTextSizes.micro, fontWeight = FontWeight.Bold)
            }
        }

        // Bestseller Badge (Simulated)
        if (meal.popularityScore > 0.8) {
            Badge(containerColor = AppColors.Primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                Text("BESTSELLER", fontSize = AppTextSizes.micro, fontWeight = FontWeight.Bold)
            }
        }

        // Spice Level
        if (meal.spiceLevel.name != "NONE") {
            Badge(containerColor = AppColors.Secondary, contentColor = MaterialTheme.colorScheme.onSecondary) {
                Text(
                    text = when(meal.spiceLevel.name) {
                        "MILD" -> "🌶️"
                        "MEDIUM" -> "🌶️🌶️"
                        "SPICY" -> "🌶️🌶️🌶️"
                        "VERY_SPICY" -> "🔥"
                        else -> ""
                    },
                    fontSize = AppTextSizes.micro
                )
            }
        }
    }
}

@Composable
fun EmptyMenuPlaceholder() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.RestaurantMenu, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
        Spacer(modifier = Modifier.height(AppSpacing.medium))
        Text("No items found in this category", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ShimmerStorefrontContent(padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
    ) {
        // Hero Shimmer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(AppColors.TextSecondary.copy(alpha = 0.3f))
        )

        // Info Shimmer
        Column(modifier = Modifier.padding(AppSpacing.medium)) {
            Box(modifier = Modifier.size(width = 200.dp, height = 32.dp).background(AppColors.TextSecondary.copy(alpha = 0.3f)))
            Spacer(Modifier.height(AppSpacing.small))
            Box(modifier = Modifier.size(width = 150.dp, height = 16.dp).background(AppColors.TextSecondary.copy(alpha = 0.3f)))
            Spacer(Modifier.height(AppSpacing.medium))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                repeat(3) {
                    Box(modifier = Modifier.size(width = 80.dp, height = 24.dp).clip(AppShapes.small).background(AppColors.TextSecondary.copy(alpha = 0.3f)))
                }
            }
        }

        // Search Shimmer
        Box(
            modifier = Modifier
                .padding(AppSpacing.medium)
                .fillMaxWidth()
                .height(56.dp)
                .clip(AppShapes.small)
                .background(AppColors.TextSecondary.copy(alpha = 0.3f))
        )

        // Category Tabs Shimmer
        Row(
            modifier = Modifier.padding(horizontal = AppSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            repeat(4) {
                Box(modifier = Modifier.size(width = 90.dp, height = 32.dp).clip(AppShapes.medium).background(AppColors.TextSecondary.copy(alpha = 0.3f)))
            }
        }

        // Items Shimmer
        Spacer(Modifier.height(AppSpacing.medium))
        repeat(2) {
            Row(
                modifier = Modifier.padding(horizontal = AppSpacing.medium, vertical = AppSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.medium)
            ) {
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(220.dp)
                            .clip(AppShapes.medium)
                            .background(AppColors.TextSecondary.copy(alpha = 0.3f))
                    )
                }
            }
        }
    }
}

