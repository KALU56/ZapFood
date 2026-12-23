package com.example.food.ui.screens.cart

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.ui.components.PrimaryButton

@Composable
fun OrderSuccessScreen(
    orderId: String,
    onGoToHome: () -> Unit,
    onViewOrders: () -> Unit,
    onTrackOrder: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(AppSpacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(100.dp)
        )
        Spacer(modifier = Modifier.height(AppSpacing.xLarge))
        Text(
            text = "Order Placed Successfully!",
            fontSize = AppTextSizes.section,
            fontWeight = FontWeight.Bold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Text(
            text = "Your meal is being prepared. You can track its status in realtime.",
            fontSize = AppTextSizes.small,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(top = AppSpacing.medium, bottom = 48.dp)
        )

        PrimaryButton(
            text = "Track Order",
            onClick = { onTrackOrder(orderId) },
            backgroundColor = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(AppSpacing.medium))
        PrimaryButton(
            text = "Go to Home",
            onClick = onGoToHome,
            backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(AppSpacing.medium))
        TextButton(onClick = onViewOrders) {
            Text(text = "View Order History", fontWeight = FontWeight.Bold)
        }
    }
}
