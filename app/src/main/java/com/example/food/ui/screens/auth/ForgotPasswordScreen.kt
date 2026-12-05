package com.example.food.ui.screens.auth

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
import com.example.food.localization.t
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

    // Translate messages in Composable context
    val recoveryMessage = if (authState is AdvancedAuthState.RecoverySent) {
        t((authState as AdvancedAuthState.RecoverySent).message)
    } else null
    
    val errorMessage = if (authState is AdvancedAuthState.Error) {
        t((authState as AdvancedAuthState.Error).message)
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F))
    ) {
        TopNavBar(title = t("auth.forgot_password_title"), onBackClick = onNavigateBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = t("auth.forgot_password_title"),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = t("auth.forgot_password_subtitle"),
                fontSize = 14.sp,
                color = Color.Gray,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Spacer(modifier = Modifier.height(48.dp))

            CustomTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = t("auth.email"),
                leadingIcon = Icons.Default.Email
            )

            Spacer(modifier = Modifier.height(32.dp))

            PrimaryButton(
                text = t("auth.send_reset_link"),
                onClick = { authViewModel.requestPasswordReset(email) },
                enabled = email.isNotEmpty() && authState !is AdvancedAuthState.Loading,
                backgroundColor = Color(0xFFF16B24)
            )

            Spacer(modifier = Modifier.height(24.dp))

            when (authState) {
                is AdvancedAuthState.Loading -> CircularProgressIndicator(color = Color(0xFFF16B24))
                is AdvancedAuthState.RecoverySent -> {
                    if (recoveryMessage != null) {
                        Text(
                            text = recoveryMessage,
                            color = Color(0xFF4CAF50),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                is AdvancedAuthState.Error -> {
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage,
                            color = Color(0xFFE57373),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                else -> {}
            }
        }
    }
}
