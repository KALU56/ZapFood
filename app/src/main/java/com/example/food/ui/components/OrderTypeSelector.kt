package com.example.food.ui.components

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppShapes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.data.model.OrderType

@Composable
fun OrderTypeSelector(
    selectedType: OrderType,
    onTypeSelected: (OrderType) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Column(modifier = modifier.padding(AppSpacing.medium)) {
        Text(
            text = "Select Service Type",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = AppSpacing.mediumSmall)
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            OrderTypeCard(
                type = OrderType.DELIVERY,
                title = "Delivery",
                subtitle = "To your door",
                icon = Icons.Default.LocalShipping,
                isSelected = selectedType == OrderType.DELIVERY,
                onClick = { if (enabled) onTypeSelected(OrderType.DELIVERY) },
                modifier = Modifier.weight(1f),
                enabled = enabled
            )
            
            OrderTypeCard(
                type = OrderType.TAKEAWAY,
                title = "Takeaway",
                subtitle = "Pick up food",
                icon = Icons.Default.ShoppingBag,
                isSelected = selectedType == OrderType.TAKEAWAY,
                onClick = { if (enabled) onTypeSelected(OrderType.TAKEAWAY) },
                modifier = Modifier.weight(1f),
                enabled = enabled
            )
            
            OrderTypeCard(
                type = OrderType.ONSITE,
                title = "On-site",
                subtitle = "Eat at venue",
                icon = Icons.Default.Restaurant,
                isSelected = selectedType == OrderType.ONSITE,
                onClick = { if (enabled) onTypeSelected(OrderType.ONSITE) },
                modifier = Modifier.weight(1f),
                enabled = enabled
            )
        }

    }
}

@Composable
private fun OrderTypeCard(
    type: OrderType,
    title: String,
    subtitle: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

    OutlinedCard(
        modifier = modifier
            .height(110.dp)
            .alpha(if (enabled || isSelected) 1f else 0.5f)
            .clickable(enabled = enabled) { onClick() },
        shape = AppShapes.medium,
        border = BorderStroke(1.dp, borderColor),
        colors = CardDefaults.outlinedCardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(AppSpacing.small),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else contentColor,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(AppSpacing.small))
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = AppTextSizes.caption,
                color = contentColor
            )
            Text(
                text = subtitle,
                fontSize = AppTextSizes.micro,
                color = contentColor.copy(alpha = 0.7f),
                fontWeight = FontWeight.Medium
            )
        }
    }
}
