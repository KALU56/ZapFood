package com.example.food.ui.screens.details

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.ui.components.MealImage
import com.example.food.ui.components.PrimaryButton
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.viewmodel.CartViewModel
import com.example.food.ui.viewmodel.MealViewModel
import com.example.food.core.util.Resource

@Composable
fun ProductDetailsScreen(
    productId: String,
    cartViewModel: CartViewModel,
    onNavigateBack: () -> Unit,
    mealViewModel: MealViewModel = viewModel()
) {
    val mealsState by mealViewModel.mealsState.collectAsState()
    var quantity by remember { mutableIntStateOf(1) }
    
    val product = (mealsState as? Resource.Success)?.data?.find { it.id == productId }
    if (product == null) {
        val message = when (val state = mealsState) {
            is Resource.Loading -> "Checking meal availability..."
            is Resource.Error -> state.message ?: "Could not load this meal."
            is Resource.Success -> "This meal is unavailable."
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.Background)
        ) {
            TopNavBar(title = "Meal Details", onBackClick = onNavigateBack)
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(message, color = AppColors.TextPrimary)
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        TopNavBar(
            title = "Meal Details",
            onBackClick = onNavigateBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            MealImage(
                imageData = product.imageData,
                imageUrl = product.imageUrl,
                contentDescription = product.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            )
            
            Column(modifier = Modifier.padding(AppSpacing.large)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = product.name,
                        fontSize = AppTextSizes.section,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "ETB ${"%,.0f".format(product.price)}",
                        fontSize = AppTextSizes.title,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.Primary
                    )
                }
                
                Spacer(modifier = Modifier.height(AppSpacing.medium))
                
                Text(
                    text = "Description",
                    fontSize = AppTextSizes.subheading,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(AppSpacing.small))
                Text(
                    text = "Delicious ${product.name} prepared by ${product.businessName} with premium ingredients.",
                    fontSize = AppTextSizes.small,
                    color = AppColors.TextMuted,
                    lineHeight = 20.sp
                )
            }
        }
        
        // Bottom action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.large),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Quantity Selector
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(AppColors.BackgroundSecondary, AppShapes.medium)
                    .padding(horizontal = AppSpacing.small, vertical = AppSpacing.xSmall)
            ) {
                IconButton(
                    onClick = { if (quantity > 1) quantity-- },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(imageVector = Icons.Default.Remove, contentDescription = "Decrease", tint = AppColors.TextPrimary)
                }
                Text(
                    text = quantity.toString(),
                    fontSize = AppTextSizes.subheading,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = AppSpacing.mediumSmall)
                )
                IconButton(
                    onClick = { quantity++ },
                    modifier = Modifier
                        .size(36.dp)
                        .background(AppColors.Primary, CircleShape)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Increase", tint = AppColors.TextPrimary)
                }
            }
            
            Spacer(modifier = Modifier.width(AppSpacing.medium))
            
            PrimaryButton(
                text = "Add to Cart",
                onClick = { 
                    repeat(quantity) {
                        cartViewModel.addMeal(product) 
                    }
                    onNavigateBack()
                },
                modifier = Modifier.weight(1f),
                backgroundColor = AppColors.Primary
            )
        }
    }
}
