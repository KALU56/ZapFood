package com.example.food.ui.screens.menu

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppShapes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.food.core.util.Resource
import com.example.food.data.model.Meal
import com.example.food.ui.components.MealImage
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.viewmodel.CartViewModel
import com.example.food.ui.viewmodel.MealViewModel

@Composable
fun MenuScreen(
    onNavigateToMeal: (String) -> Unit,
    onNavigateToVendor: (String) -> Unit,
    onNavigateToCart: () -> Unit,
    mealViewModel: MealViewModel,
    cartViewModel: CartViewModel
) {
    val mealsResource by mealViewModel.mealsState.collectAsState()
    var query by remember { mutableStateOf("") }
    val normalizedQuery = query.trim().lowercase()

    val meals = (mealsResource as? Resource.Success)?.data.orEmpty()
        .filter { meal ->
            meal.isAvailable && (
                normalizedQuery.isEmpty() ||
                    meal.name.lowercase().contains(normalizedQuery) ||
                    meal.businessName.lowercase().contains(normalizedQuery) ||
                    meal.category.lowercase().contains(normalizedQuery)
                )
        }
        .groupBy { it.vendorId }
        .values
        .sortedBy { group -> group.first().businessName.lowercase() }

    val cartState by cartViewModel.cartState.collectAsState()
    val cartCount = cartState.meals.sumOf { it.second }

    Scaffold(
        topBar = {
            TopNavBar(
                title = "Meals",
                actions = {
                    IconButton(onClick = onNavigateToCart) {
                        androidx.compose.material3.BadgedBox(
                            badge = {
                                if (cartCount > 0) {
                                    androidx.compose.material3.Badge(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ) {
                                        Text(if (cartCount > 99) "99+" else cartCount.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = "Open cart")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.medium, vertical = AppSpacing.small),
                label = { Text("Search meals or vendors") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true
            )

            when (val state = mealsResource) {
                is Resource.Loading -> {
                    if (state.data == null) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                    } else {
                        MealGroups(
                            groups = meals,
                            onNavigateToMeal = onNavigateToMeal,
                            onNavigateToVendor = onNavigateToVendor,
                            onAddMeal = cartViewModel::addMeal
                        )
                    }
                }

                is Resource.Error -> {
                    Text(
                        text = state.message ?: "Could not load meals.",
                        modifier = Modifier.padding(AppSpacing.medium),
                        color = MaterialTheme.colorScheme.error
                    )
                }

                is Resource.Success -> {
                    if (meals.isEmpty()) {
                        Text(
                            text = if (normalizedQuery.isEmpty()) {
                                "No meals are available right now."
                            } else {
                                "No meals match your search."
                            },
                            modifier = Modifier.padding(AppSpacing.medium)
                        )
                    } else {
                        MealGroups(
                            groups = meals,
                            onNavigateToMeal = onNavigateToMeal,
                            onNavigateToVendor = onNavigateToVendor,
                            onAddMeal = cartViewModel::addMeal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MealGroups(
    groups: List<List<Meal>>,
    onNavigateToMeal: (String) -> Unit,
    onNavigateToVendor: (String) -> Unit,
    onAddMeal: (Meal) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = AppSpacing.medium, vertical = AppSpacing.small),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)
    ) {
        items(groups, key = { it.first().vendorId }) { group ->
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
                TextButton(onClick = { onNavigateToVendor(group.first().vendorId) }) {
                    Text(
                        text = group.first().businessName.ifBlank { "Campus vendor" },
                        fontWeight = FontWeight.Bold
                    )
                }
                group.forEach { meal ->
                    Card(
                        onClick = { onNavigateToMeal(meal.id) },
                        shape = AppShapes.small
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(AppSpacing.mediumSmall),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)
                        ) {
                            MealImage(
                                imageData = meal.imageData,
                                imageUrl = meal.imageUrl,
                                contentDescription = meal.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(AppShapes.small)
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(meal.name, fontWeight = FontWeight.SemiBold)
                                if (meal.description.isNotBlank()) {
                                    Text(
                                        meal.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2
                                    )
                                }
                                Spacer(modifier = Modifier.height(AppSpacing.xSmall))
                                Text("ETB ${"%,.0f".format(meal.price)}")
                            }

                            Button(onClick = { onAddMeal(meal) }) {
                                Text("Add")
                            }
                        }
                    }
                }
            }
        }
    }
}
