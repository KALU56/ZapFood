package com.example.food.ui.components.onboarding

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ContextualTooltip(
    text: String,
    isVisible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Surface(
            modifier = modifier
                .padding(horizontal = AppSpacing.medium, vertical = AppSpacing.small)
                .fillMaxWidth(),
            color = AppColors.Primary,
            shape = AppShapes.small,
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier.padding(AppSpacing.mediumSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(end = AppSpacing.mediumSmall)
                )
                Text(
                    text = text,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = AppTextSizes.small,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun FeatureDiscoveryHint(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(AppColors.BackgroundSecondary, AppShapes.large)
            .padding(horizontal = AppSpacing.mediumSmall, vertical = AppSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AppColors.Primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(AppSpacing.small))
        Text(
            text = text,
            color = AppColors.TextMuted,
            fontSize = AppTextSizes.caption,
            fontWeight = FontWeight.Bold
        )
    }
}
