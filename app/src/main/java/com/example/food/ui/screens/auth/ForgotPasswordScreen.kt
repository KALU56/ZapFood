package com.example.food.ui.screens.auth

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppColors
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.ui.components.CustomTextField
import com.example.food.ui.components.PrimaryButton
import com.example.food.ui.components.TopNavBar

@Composable
fun ForgotPasswordScreen(
    onNavigateBack: () -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    var email by remember { mutableStateOf("") }
    val authState by authViewModel.authState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        TopNavBar(title = "Forgot Password", onBackClick = onNavigateBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(AppSpacing.large),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Recover your password",
                fontSize = AppTextSizes.section,
                fontWeight = FontWeight.Bold,
                color = AppColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(AppSpacing.small))
            Text(
                text = "Enter your email address to receive a recovery link.",
                fontSize = AppTextSizes.small,
                color = AppColors.TextMuted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Spacer(modifier = Modifier.height(48.dp))

            CustomTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = "Email Address",
                leadingIcon = Icons.Default.Email
            )

            Spacer(modifier = Modifier.height(AppSpacing.xLarge))

            PrimaryButton(
                text = "Send Reset Link",
                onClick = { authViewModel.requestPasswordReset(email) },
                enabled = email.isNotEmpty() && authState !is AdvancedAuthState.Loading,
                backgroundColor = AppColors.Primary
            )

            Spacer(modifier = Modifier.height(AppSpacing.large))

            when (authState) {
                is AdvancedAuthState.Loading -> CircularProgressIndicator(color = AppColors.Primary)
                is AdvancedAuthState.RecoverySent -> {
                    Text(
                        text = (authState as AdvancedAuthState.RecoverySent).message,
                        color = AppColors.Success,
                        fontSize = AppTextSizes.small,
                        fontWeight = FontWeight.Medium
                    )
                }
                is AdvancedAuthState.Error -> {
                    Text(
                        text = (authState as AdvancedAuthState.Error).message,
                        color = AppColors.Error,
                        fontSize = AppTextSizes.small,
                        fontWeight = FontWeight.Medium
                    )
                }
                else -> {}
            }
        }
    }
}
