package com.example.food.ui.screens.search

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
import coil.compose.AsyncImage
import com.example.food.data.model.Meal
import com.example.food.data.model.Vendor
import com.example.food.data.model.VendorType
import com.example.food.ui.components.MealImage
import com.example.food.ui.components.OfflineStatusIcon
import com.example.food.ui.viewmodel.SearchMode
import com.example.food.ui.viewmodel.SearchViewModel

@Composable
fun GlobalSearchScreen(
    onNavigateToMeal: (String) -> Unit,
    onNavigateToVendor: (String) -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: SearchViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val query by viewModel.query.collectAsState()
    val colorScheme = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            SearchHeader(
                query = query,
                onQueryChanged = viewModel::onQueryChanged,
                onBackClick = onNavigateBack,
                searchMode = uiState.searchMode,
                onModeChanged = viewModel::setMode
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(colorScheme.background)
        ) {
            // Ethiopian Quick Filters
            QuickFilterBar(
                isFasting = uiState.isFastingFilter,
                onFastingToggle = viewModel::toggleFastingFilter
            )

            if (query.isEmpty()) {
                InitialSearchContent(
                    recentSearches = uiState.recentSearches,
                    onRecentSearchClick = viewModel::onQueryChanged,
                    onClearHistory = viewModel::clearHistory
                )
            } else {
                SearchResultsContent(
                    mode = uiState.searchMode,
                    foodResults = uiState.foodResults,
                    vendorResults = uiState.vendorResults,
                    onMealClick = onNavigateToMeal,
                    onVendorClick = onNavigateToVendor,
                    isLoading = uiState.isLoading
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchHeader(
    query: String,
    onQueryChanged: (String) -> Unit,
    onBackClick: () -> Unit,
    searchMode: SearchMode,
    onModeChanged: (SearchMode) -> Unit
) {
    Column(
        modifier = Modifier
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
            
            // Dual Mode Switcher
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = AppSpacing.small)
                    .clip(AppShapes.large)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(AppSpacing.xSmall)
            ) {
                SearchModeTab(
                    title = "Foods",
                    isSelected = searchMode == SearchMode.FOOD,
                    onClick = { onModeChanged(SearchMode.FOOD) },
                    modifier = Modifier.weight(1f)
                )
                SearchModeTab(
                    title = "Vendors",
                    isSelected = searchMode == SearchMode.VENDOR,
                    onClick = { onModeChanged(SearchMode.VENDOR) },
                    modifier = Modifier.weight(1f)
                )
            }
            OfflineStatusIcon()
        }

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChanged,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.medium),
            placeholder = { Text(if (searchMode == SearchMode.FOOD) "Search meals, snacks..." else "Search restaurants, cafes...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChanged("") }) {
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
fun SearchModeTab(title: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(AppShapes.large)
            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = AppSpacing.small),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            fontSize = AppTextSizes.small
        )
    }
}

@Composable
fun QuickFilterBar(isFasting: Boolean, onFastingToggle: () -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = AppSpacing.medium, vertical = AppSpacing.small),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
    ) {
        item {
            FilterChip(
                selected = isFasting,
                onClick = onFastingToggle,
                label = { Text("Fasting Foods") },
                leadingIcon = { if (isFasting) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) },
                shape = AppShapes.small
            )
        }
        item {
            FilterChip(
                selected = false,
                onClick = {},
                label = { Text("Non-Fasting") },
                shape = AppShapes.small
            )
        }
        item {
            FilterChip(
                selected = false,
                onClick = {},
                label = { Text("🔥 Spicy") },
                shape = AppShapes.small
            )
        }
    }
}

@Composable
fun InitialSearchContent(
    recentSearches: List<String>,
    onRecentSearchClick: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        if (recentSearches.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.medium, vertical = AppSpacing.mediumSmall),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Searches", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Clear", 
                        color = MaterialTheme.colorScheme.primary, 
                        fontSize = AppTextSizes.caption,
                        modifier = Modifier.clickable { onClearHistory() }
                    )
                }
            }
            items(recentSearches) { search ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRecentSearchClick(search) }
                        .padding(horizontal = AppSpacing.medium, vertical = AppSpacing.mediumSmall),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(AppSpacing.medium))
                    Text(search, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Text(
                "Trending Meals", 
                fontWeight = FontWeight.Bold, 
                modifier = Modifier.padding(AppSpacing.medium)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = AppSpacing.medium),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)
            ) {
                val trending = listOf("Shiro", "Doro Wat", "Beyaynetu", "Kitfo", "Spris Juice")
                items(trending) { item ->
                    Surface(
                        modifier = Modifier.clickable { onRecentSearchClick(item) },
                        shape = AppShapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(item, modifier = Modifier.padding(horizontal = AppSpacing.medium, vertical = AppSpacing.small), fontSize = AppTextSizes.small)
                    }
                }
            }
        }
    }
}

@Composable
fun SearchResultsContent(
    mode: SearchMode,
    foodResults: List<Meal>,
    vendorResults: List<Vendor>,
    onMealClick: (String) -> Unit,
    onVendorClick: (String) -> Unit,
    isLoading: Boolean
) {
    if (isLoading) {
        SearchShimmerContent(mode)
        return
    }

    if (mode == SearchMode.FOOD) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(AppSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
        ) {
            items(foodResults) { meal ->
                FoodSearchResultCard(meal = meal, onClick = { onMealClick(meal.id) })
            }
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(AppSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
        ) {
            items(vendorResults) { vendor ->
                VendorSearchResultCard(vendor = vendor, onClick = { onVendorClick(vendor.userId) })
            }
        }
    }
}

@Composable
fun FoodSearchResultCard(meal: Meal, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = AppShapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            MealImage(
                imageData = meal.imageData,
                imageUrl = meal.imageUrl,
                contentDescription = meal.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentScale = ContentScale.Crop
            )
            Column(modifier = Modifier.padding(AppSpacing.mediumSmall)) {
                Text(
                    meal.name, 
                    fontWeight = FontWeight.Bold, 
                    maxLines = 1, 
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    meal.businessName, 
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "ETB ${meal.price.toInt()}", 
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = AppColors.Warning, modifier = Modifier.size(12.dp))
                        Text(" ${String.format("%.1f", meal.averageRating)}", fontSize = AppTextSizes.micro)
                    }
                }
            }
        }
    }
}

@Composable
fun VendorSearchResultCard(vendor: Vendor, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = AppShapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(modifier = Modifier.padding(AppSpacing.mediumSmall), verticalAlignment = Alignment.CenterVertically) {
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
                Text(vendor.businessName, fontWeight = FontWeight.Bold, fontSize = AppTextSizes.body)
                Text(
                    vendor.businessTypes.filterNotNull().joinToString(", ") { it.displayName },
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
}

@Composable
fun SearchShimmerContent(mode: SearchMode) {
    if (mode == SearchMode.FOOD) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(AppSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
        ) {
            items(6) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(AppShapes.medium)
                        .background(AppColors.TextSecondary.copy(alpha = 0.3f))
                )
            }
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(AppSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
        ) {
            items(4) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(AppShapes.medium)
                        .background(AppColors.TextSecondary.copy(alpha = 0.3f))
                ) {}
            }
        }
    }
}

