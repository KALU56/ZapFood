package com.example.food.ui.screens.vendor

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppColors
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.ui.viewmodel.VendorUIState

@Composable
fun VendorVerificationStateScreen(
    state: VendorUIState,
    onNavigateBack: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(AppSpacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val (icon, title, message, color) = when (state) {
                VendorUIState.PendingReview -> Quad(
                    Icons.Default.HourglassEmpty,
                    "Application Received",
                    "We have received your business profile. An admin will verify your shop in person before approving your account.",
                    MaterialTheme.colorScheme.primary
                )
                VendorUIState.Verifying -> Quad(
                    Icons.Default.VerifiedUser,
                    "Verification in Progress",
                    "We are currently verifying your credentials. You will be notified once your account is activated.",
                    AppColors.Secondary
                )
                VendorUIState.Suspended -> Quad(
                    Icons.Default.Block,
                    "Account Suspended",
                    "Your vendor account has been suspended due to a policy violation. Contact an administrator for more information.",
                    MaterialTheme.colorScheme.error
                )
                VendorUIState.Rejected -> Quad(
                    Icons.Default.ErrorOutline,
                    "Application Rejected",
                    "Unfortunately, your application was not approved at this time. Please check your email for detailed feedback.",
                    MaterialTheme.colorScheme.error
                )
                else -> Quad(
                    Icons.Default.Info,
                    "Status Update",
                    "Your account status is being updated.",
                    MaterialTheme.colorScheme.onSurface
                )
            }

            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(100.dp),
                tint = color
            )

            Spacer(modifier = Modifier.height(AppSpacing.large))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(AppSpacing.medium))

            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 24.sp
            )

            Spacer(modifier = Modifier.height(48.dp))

            TextButton(
                onClick = onNavigateBack,
                modifier = Modifier.padding(top = AppSpacing.small)
            ) {
                Text("Go Back to Profile")
            }
        }
    }
}

private data class Quad(
    val icon: ImageVector,
    val title: String,
    val message: String,
    val color: Color
)
