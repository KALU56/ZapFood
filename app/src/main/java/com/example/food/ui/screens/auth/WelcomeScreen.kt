package com.example.food.ui.screens.auth

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.food.ui.components.PrimaryButton

@Composable
fun WelcomeScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToSignUp: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Background Image
        AsyncImage(
            model = "https://images.unsplash.com/photo-1504674900247-0877df9cc836?q=80&w=1080&auto=format&fit=crop", // Darker, rustic food image
            contentDescription = "Welcome Background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Dark Gradient Overlay for readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, AppColors.Background.copy(alpha = 0.9f)),
                        startY = 300f
                    )
                )
        )

        // Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(AppSpacing.large),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "Welcome to",
                fontSize = AppTextSizes.display,
                fontWeight = FontWeight.Light,
                color = AppColors.TextPrimary
            )
            Text(
                text = "ZapFood",
                fontSize = AppTextSizes.largeHero,
                fontWeight = FontWeight.ExtraBold,
                color = AppColors.Primary
            )
            
            Spacer(modifier = Modifier.height(AppSpacing.medium))
            
            Text(
                text = "Discover the best food around you and get it delivered to your doorstep.",
                fontSize = AppTextSizes.body,
                color = AppColors.TextSecondary.copy(alpha = 0.8f),
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Log in Button (Solid Orange)
            PrimaryButton(
                text = "Log In",
                onClick = onNavigateToLogin,
                backgroundColor = AppColors.Primary
            )

            Spacer(modifier = Modifier.height(AppSpacing.medium))

            // Sign Up Button (Outlined)
            OutlinedButton(
                onClick = onNavigateToSignUp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = AppShapes.small,
                border = BorderStroke(1.dp, AppColors.Primary),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = AppColors.Primary
                )
            ) {
                Text(
                    text = "Sign Up",
                    fontSize = AppTextSizes.body,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.medium))

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}
