package com.example.food.ui.screens.home

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.food.ui.components.MealImage
import com.example.food.ui.components.OfflineStatusIcon
import com.example.food.ui.components.ProfileImage
import com.example.food.ui.viewmodel.UserViewModel
import com.example.food.ui.viewmodel.MealViewModel
import com.example.food.R
import androidx.compose.ui.text.style.TextOverflow
import com.example.food.data.model.Meal
import com.example.food.core.util.Resource
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.example.food.ui.components.ModeSwitchAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.runtime.CompositionLocalProvider
import com.example.food.ui.components.LocalModeSwitchState
import com.example.food.ui.components.ModeSwitchState
import com.example.food.data.model.AppMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.vector.ImageVector

@Composable
fun HomeScreen(
    userViewModel: UserViewModel,
    mealViewModel: MealViewModel,
    onNavigateToDetails: (String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToVendorDiscovery: () -> Unit,
    notificationViewModel: com.example.food.ui.viewmodel.NotificationViewModel = viewModel()
) {
    val user by userViewModel.user.collectAsState()
    val mealsState by mealViewModel.mealsState.collectAsState()
    
    val meals = (mealsState as? Resource.Success)?.data.orEmpty().filter { it.isAvailable }
    
    val colorScheme = MaterialTheme.colorScheme

    val foodFilters = listOf(
        FoodFilter("Fasting", Icons.Default.Eco, com.example.food.data.model.FoodType.FASTING, null),
        FoodFilter("Meat", Icons.Default.Restaurant, com.example.food.data.model.FoodType.NON_FASTING, com.example.food.data.model.DietType.MEAT),
        FoodFilter("Vegan", Icons.Default.Spa, null, com.example.food.data.model.DietType.VEGAN)
    )

    var selectedFilter by remember { mutableStateOf<FoodFilter?>(null) }

    LaunchedEffect(Unit) {
        mealViewModel.fetchMeals()
    }

    LaunchedEffect(user) {
        user?.let {
            notificationViewModel.startObserving(it.userId)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.background),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
        if (mealsState is Resource.Error) {
            val errorMsg = (mealsState as Resource.Error).message
            val isOfflineError = errorMsg.isNullOrBlank() || errorMsg.contains("No connection", ignoreCase = true)
            item {
                com.example.food.ui.components.EmptyState(
                    title = if (isOfflineError) stringResource(R.string.no_connection_title) else "Could not load menu",
                    message = if (isOfflineError) stringResource(R.string.no_connection_description) else errorMsg!!,
                    actionLabel = stringResource(R.string.network_retry),
                    onAction = { mealViewModel.fetchMeals() }
                )
            }
        }
        // Top Header
        item {
            HomeHeader(
                userName = user?.displayName ?: "Explorer",
                userPhotoUrl = user?.photoUrl,
                onNotificationClick = onNavigateToNotifications,
                notificationCount = notificationViewModel.unreadCountState.value
            )
        }

        // Search Bar
        item {
            HomeSearchBar(onSearchClick = onNavigateToSearch)
        }

        // Discovery Center
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.mediumLarge, vertical = AppSpacing.mediumSmall)
            ) {
                Text(
                    text = "Discovery Center",
                    fontSize = AppTextSizes.subheading,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(AppSpacing.mediumSmall))
                com.example.food.ui.components.onboarding.FeatureDiscoveryHint(
                    text = "Find Nearby Restaurants",
                    icon = Icons.Default.LocationOn,
                    modifier = Modifier.fillMaxWidth().clickable { onNavigateToVendorDiscovery() }
                )
            }
        }

        // Featured Promo Banner
        item {
            FeaturedPromoBanner()
        }

        // Ethiopian Classification Filters (Moved Above Food List)
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = AppSpacing.mediumLarge, vertical = AppSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)
            ) {
                items(foodFilters) { filter ->
                    FilterChip(
                        filter = filter,
                        isSelected = selectedFilter == filter,
                        onClick = {
                            selectedFilter = if (selectedFilter == filter) null else filter
                            mealViewModel.updateFilters(
                                mealViewModel.currentFilters.value.copy(
                                    foodType = selectedFilter?.foodType,
                                    dietType = selectedFilter?.dietType
                                )
                            )
                        }
                    )
                }
            }
        }

        item {
            SectionHeader(title = "Available Meals", onActionClick = {})
            LazyRow(
                contentPadding = PaddingValues(horizontal = AppSpacing.mediumLarge),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.medium)
            ) {
                items(meals) { meal ->
                    PopularMealCard(meal = meal, onClick = { onNavigateToDetails(meal.id) })
                }
            }
        }
    }

    }
}

@Composable
fun PopularMealCard(meal: Meal, onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        modifier = Modifier
            .width(160.dp)
            .clickable { onClick() },
        shape = AppShapes.medium,
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceVariant)
    ) {
        Column {
            MealImage(
                imageData = meal.imageData,
                imageUrl = meal.imageUrl,
                contentDescription = meal.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            )
            Column(modifier = Modifier.padding(AppSpacing.mediumSmall)) {
                Text(text = meal.name, fontSize = AppTextSizes.small, fontWeight = FontWeight.Bold, color = colorScheme.onSurface, maxLines = 1)
                Text(text = "ETB ${"%,.0f".format(meal.price)}", fontSize = AppTextSizes.caption, color = colorScheme.primary)
            }
        }
    }
}

@Composable
fun FilterChip(
    filter: FoodFilter,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = AppShapes.large,
        color = if (isSelected) colorScheme.primary else colorScheme.surfaceVariant,
        border = if (isSelected) null else BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppSpacing.medium, vertical = AppSpacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = filter.icon,
                contentDescription = null,
                tint = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(AppSpacing.small))
            Text(
                text = filter.name,
                color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                fontSize = AppTextSizes.small,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
fun HomeSearchBar(onSearchClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.mediumLarge, vertical = AppSpacing.small)
            .height(56.dp)
            .clickable { onSearchClick() },
        shape = AppShapes.medium,
        color = colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(AppSpacing.mediumSmall))
            Text(
                text = "Search for food or restaurants",
                color = colorScheme.onSurfaceVariant,
                fontSize = AppTextSizes.small
            )
        }
    }
}

@Composable
fun HomeHeader(
    userName: String,
    userPhotoUrl: String?,
    onNotificationClick: () -> Unit,
    notificationCount: Int
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(AppSpacing.mediumLarge),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileImage(
                photoUrl = userPhotoUrl,
                displayName = userName,
                modifier = Modifier.size(50.dp)
            )
            Spacer(modifier = Modifier.width(AppSpacing.mediumSmall))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Hello,", fontSize = AppTextSizes.micro, color = colorScheme.onSurfaceVariant)
                Text(
                    text = userName,
                    fontSize = AppTextSizes.body,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            ModeSwitchAction()
            Box {
                IconButton(onClick = onNotificationClick) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = "Notifications",
                        tint = colorScheme.onBackground,
                        modifier = Modifier.size(28.dp)
                    )
                }
                if (notificationCount > 0) {
                    Surface(
                        color = colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(16.dp)
                            .align(Alignment.TopEnd)
                            .offset(x = (-4).dp, y = 4.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = notificationCount.toString(),
                                fontSize = AppTextSizes.micro,
                                color = colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            OfflineStatusIcon()
        }
    }
}

@Preview(showBackground = true, widthDp = 360, fontScale = 1.3f)
@Composable
private fun CustomerHomeHeaderPreview() {
    CompositionLocalProvider(
        LocalModeSwitchState provides ModeSwitchState(show = true, mode = AppMode.CUSTOMER)
    ) {
        HomeHeader(
            userName = "Alex Student",
            userPhotoUrl = null,
            onNotificationClick = {},
            notificationCount = 2
        )
    }
}

@Composable
fun FeaturedPromoBanner() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.mediumLarge, vertical = AppSpacing.small)
            .height(180.dp),
        shape = AppShapes.large
    ) {
        Box {
            AsyncImage(
                model = "https://images.unsplash.com/photo-1513104890138-7c749659a591?q=80&w=1080&auto=format&fit=crop",
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(AppColors.Background.copy(alpha = 0.8f), Color.Transparent),
                            startX = 0f,
                            endX = 600f
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .padding(AppSpacing.large)
                    .align(Alignment.CenterStart)
            ) {
                Surface(
                    color = AppColors.Primary,
                    shape = AppShapes.small
                ) {
                    Text(
                        text = "NEW PROMO",
                        modifier = Modifier.padding(horizontal = AppSpacing.small, vertical = AppSpacing.xSmall),
                        fontSize = AppTextSizes.micro,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Spacer(modifier = Modifier.height(AppSpacing.small))
                Text(
                    text = "Get 30% OFF\non your first plan",
                    fontSize = AppTextSizes.title,
                    fontWeight = FontWeight.ExtraBold,
                    color = AppColors.TextPrimary,
                    lineHeight = 28.sp
                )
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, onActionClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.mediumLarge, vertical = AppSpacing.medium),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = AppTextSizes.title,
            fontWeight = FontWeight.ExtraBold,
            color = colorScheme.onBackground
        )
        Text(
            text = "See all",
            fontSize = AppTextSizes.small,
            color = colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable { onActionClick() }
        )
    }
}

data class FoodFilter(
    val name: String, 
    val icon: ImageVector,
    val foodType: com.example.food.data.model.FoodType?, 
    val dietType: com.example.food.data.model.DietType?
)
