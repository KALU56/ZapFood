package com.example.food.ui.components

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun CustomSnackbar(
    snackbarData: SnackbarData,
    isError: Boolean = false
) {
    val backgroundColor = if (isError) AppColors.Error else AppColors.Success
    val contentColor = if (isError) MaterialTheme.colorScheme.onError else AppColors.OnSuccess
    val icon = if (isError) Icons.Default.Error else Icons.Default.CheckCircle

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(AppSpacing.medium)
            .background(backgroundColor, AppShapes.small)
            .padding(AppSpacing.medium)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = if (isError) "Error" else "Success",
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = snackbarData.visuals.message,
                color = contentColor,
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun ErrorSnackbar(snackbarData: SnackbarData) {
    CustomSnackbar(snackbarData = snackbarData, isError = true)
}

@Composable
fun SuccessSnackbar(snackbarData: SnackbarData) {
    CustomSnackbar(snackbarData = snackbarData, isError = false)
}

/**
 * A reusable SnackbarHost that styles snackbars automatically based on actionLabel.
 * If actionLabel is "ERROR", it renders an ErrorSnackbar. Otherwise, a SuccessSnackbar.
 */
@Composable
fun AppSnackbarHost(hostState: SnackbarHostState) {
    SnackbarHost(hostState = hostState) { data ->
        if (data.visuals.actionLabel == "ERROR") {
            ErrorSnackbar(snackbarData = data)
        } else if (data.visuals.actionLabel == "SUCCESS") {
            SuccessSnackbar(snackbarData = data)
        } else {
            // Fallback to default
            Snackbar(snackbarData = data)
        }
    }
}
