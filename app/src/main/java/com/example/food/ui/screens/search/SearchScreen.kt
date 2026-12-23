package com.example.food.ui.screens.search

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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.ui.components.CustomTextField
import com.example.food.ui.components.MealImage
import com.example.food.data.model.Meal
import java.util.UUID

@Composable
fun SearchScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDetails: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    
    val vendorId = java.util.UUID.randomUUID().toString()
    
    // Placeholder items for search
    val allItems = listOf(
        Meal(
            id = java.util.UUID.randomUUID().toString(),
            name = "Classic Cheeseburger",
            description = "Juicy beef patty with cheese",
            price = 8.99,
            imageUrl = "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=500&auto=format&fit=crop",
            vendorId = vendorId,
            businessName = "Burger King"
        ),
        Meal(
            id = java.util.UUID.randomUUID().toString(),
            name = "Pepperoni Pizza",
            description = "Crispy crust with pepperoni",
            price = 12.99,
            imageUrl = "https://images.unsplash.com/photo-1513104890138-7c749659a591?w=500&auto=format&fit=crop",
            vendorId = vendorId,
            businessName = "Pizza Hut"
        ),
        Meal(
            id = java.util.UUID.randomUUID().toString(),
            name = "Spicy Tuna Roll",
            description = "Fresh tuna with spicy mayo",
            price = 10.50,
            imageUrl = "https://images.unsplash.com/photo-1579871494447-9811cf80d66c?w=500&auto=format&fit=crop",
            vendorId = vendorId,
            businessName = "Sushi Zen"
        ),
        Meal(
            id = java.util.UUID.randomUUID().toString(),
            name = "Chicken Salad",
            description = "Fresh greens with grilled chicken",
            price = 9.99,
            imageUrl = "https://images.unsplash.com/photo-1512621776951-a57141f2eefd?w=500&auto=format&fit=crop",
            vendorId = vendorId,
            businessName = "Fresh Grill"
        )
    )

    val filteredItems = allItems.filter { it.name.contains(searchQuery, ignoreCase = true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = AppColors.TextPrimary)
            }
            CustomTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "Search meals...",
                leadingIcon = Icons.Default.Search,
                modifier = Modifier.weight(1f)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppSpacing.mediumLarge),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
        ) {
            items(filteredItems) { item ->
                MealSearchItem(meal = item, onClick = { onNavigateToDetails(item.id) })
            }
            if (filteredItems.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = "No results found", color = AppColors.TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun MealSearchItem(meal: Meal, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        color = AppColors.BackgroundSecondary,
        shape = AppShapes.medium
    ) {
        Row(
            modifier = Modifier.padding(AppSpacing.mediumSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MealImage(
                imageData = meal.imageData,
                imageUrl = meal.imageUrl,
                contentDescription = meal.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(70.dp)
                    .clip(AppShapes.small)
            )
            Spacer(modifier = Modifier.width(AppSpacing.medium))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = meal.name, fontSize = AppTextSizes.body, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
                Text(text = meal.businessName, fontSize = AppTextSizes.caption, color = AppColors.TextMuted)
            }
            Text(
                text = "ETB ${"%,.0f".format(meal.price)}",
                fontSize = AppTextSizes.small,
                fontWeight = FontWeight.Bold,
                color = AppColors.TextPrimary
            )
        }
    }
}
