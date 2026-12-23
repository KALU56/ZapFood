package com.example.food.ui.screens.auth

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.data.model.UserRole
import com.example.food.ui.components.CustomTextField
import com.example.food.ui.components.PrimaryButton
import com.example.food.ui.components.TopNavBar

@Composable
fun SignUpScreen(
    onNavigateToOnboarding: (com.example.food.data.model.UserRole) -> Unit,
    onNavigateToLogin: () -> Unit,
    viewModel: AuthViewModel = viewModel()
) {
    val authState by viewModel.authState.collectAsState()
    var selectedRole by remember { mutableStateOf(com.example.food.data.model.UserRole.CUSTOMER) }

    val emailError by viewModel.emailError.collectAsState()
    val passwordError by viewModel.passwordError.collectAsState()
    val fullNameError by viewModel.fullNameError.collectAsState()
    val confirmPasswordError by viewModel.confirmPasswordError.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.clearValidationErrors()
    }

    LaunchedEffect(authState) {
        if (authState is AdvancedAuthState.Success) {
            onNavigateToOnboarding(selectedRole)
        }
    }

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    val isFormValid = fullName.isNotEmpty() && email.isNotEmpty() && password.isNotEmpty() && confirmPassword.isNotEmpty() &&
            fullNameError == null && emailError == null && passwordError == null && confirmPasswordError == null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        TopNavBar(title = "Sign Up", onBackClick = onNavigateToLogin)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = AppSpacing.large)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(AppSpacing.medium))
            Text(
                text = "Create Account",
                fontSize = AppTextSizes.headline,
                fontWeight = FontWeight.Bold,
                color = AppColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(AppSpacing.small))
            Text(
                text = "Join ZapFood today",
                fontSize = AppTextSizes.body,
                color = AppColors.TextMuted
            )
            
            Spacer(modifier = Modifier.height(AppSpacing.xLarge))

            // Role Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.BackgroundSecondary, AppShapes.small)
                    .padding(AppSpacing.xSmall)
            ) {
                RoleTab(
                    text = "Customer",
                    isSelected = selectedRole == UserRole.CUSTOMER,
                    onClick = { selectedRole = UserRole.CUSTOMER },
                    modifier = Modifier.weight(1f)
                )
                RoleTab(
                    text = "Vendor",
                    isSelected = selectedRole == UserRole.VENDOR,
                    onClick = { selectedRole = UserRole.VENDOR },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.large))

            CustomTextField(
                value = fullName,
                onValueChange = { 
                    fullName = it
                    viewModel.onFullNameChanged(it)
                },
                placeholder = "Full Name",
                leadingIcon = Icons.Default.Person,
                errorText = fullNameError
            )
            Spacer(modifier = Modifier.height(AppSpacing.medium))

            CustomTextField(
                value = email,
                onValueChange = { 
                    email = it
                    viewModel.onEmailChanged(it)
                },
                placeholder = "Email Address",
                leadingIcon = Icons.Default.Email,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                errorText = emailError
            )
            Spacer(modifier = Modifier.height(AppSpacing.medium))

            CustomTextField(
                value = password,
                onValueChange = { 
                    password = it
                    viewModel.onPasswordChanged(it)
                    if (confirmPassword.isNotEmpty()) {
                        viewModel.onConfirmPasswordChanged(confirmPassword, it)
                    }
                },
                placeholder = "Password",
                leadingIcon = Icons.Default.Lock,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                errorText = passwordError,
                trailingIcon = {
                    val image = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(imageVector = image, contentDescription = "Toggle password visibility", tint = AppColors.TextMuted)
                    }
                }
            )
            Spacer(modifier = Modifier.height(AppSpacing.medium))

            CustomTextField(
                value = confirmPassword,
                onValueChange = { 
                    confirmPassword = it
                    viewModel.onConfirmPasswordChanged(it, password)
                },
                placeholder = "Confirm Password",
                leadingIcon = Icons.Default.Lock,
                visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                errorText = confirmPasswordError,
                trailingIcon = {
                    val image = if (confirmPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                    IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                        Icon(imageVector = image, contentDescription = "Toggle password visibility", tint = AppColors.TextMuted)
                    }
                }
            )

            Spacer(modifier = Modifier.height(AppSpacing.xLarge))
            
            PrimaryButton(
                text = "Create Account",
                onClick = { viewModel.register(fullName, email, password, selectedRole) },
                enabled = isFormValid && authState !is AdvancedAuthState.Loading,
                isLoading = authState is AdvancedAuthState.Loading,
                backgroundColor = AppColors.Primary
            )

            Spacer(modifier = Modifier.height(AppSpacing.medium))
            
            val context = LocalContext.current
            OutlinedButton(
                onClick = { viewModel.signInWithGoogle(context) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = AppShapes.small,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.Primary),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Primary)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(AppSpacing.mediumSmall))
                Text(text = "Sign Up with Google", fontWeight = FontWeight.Bold)
            }

            if (authState is AdvancedAuthState.Error) {
                Text(
                    text = (authState as AdvancedAuthState.Error).message,
                    color = AppColors.Error,
                    modifier = Modifier.padding(top = AppSpacing.medium)
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.xLarge))
            Row(
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Already have an account? ", color = AppColors.TextMuted)
                Text(
                    text = "Log In",
                    color = AppColors.Primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onNavigateToLogin() }
                )
            }
            Spacer(modifier = Modifier.height(AppSpacing.xLarge))
        }
    }
}

@Composable
fun RoleTab(text: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable { onClick() },
        color = if (isSelected) AppColors.Primary else Color.Transparent,
        shape = AppShapes.small
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                color = if (isSelected) AppColors.TextPrimary else AppColors.TextMuted,
                fontWeight = FontWeight.Bold,
                fontSize = AppTextSizes.small
            )
        }
    }
}
