package com.example.food.ui.screens.profile

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppColors
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import coil.compose.AsyncImage
import com.example.food.ui.components.ProfileImage
import com.example.food.data.model.UserRole
import com.example.food.ui.components.CustomTextField
import com.example.food.ui.components.PrimaryButton
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.viewmodel.UserViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedProfileEditScreen(
    onNavigateBack: () -> Unit,
    userViewModel: UserViewModel
) {
    val user by userViewModel.user.collectAsState()
    val errorMessage by userViewModel.errorMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var displayName by remember { mutableStateOf(user?.displayName ?: "") }
    var email by remember { mutableStateOf(user?.email ?: "") }
    var phoneNumber by remember { mutableStateOf(user?.phoneNumber ?: "") }
    var bio by remember { mutableStateOf(user?.bio ?: "") }
    var gender by remember { mutableStateOf(user?.gender ?: "") }
    

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            userViewModel.clearError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = AppColors.Background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TopNavBar(title = "Edit Profile", onBackClick = onNavigateBack)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(AppSpacing.large)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ProfileImage(
                    photoUrl = user?.photoUrl,
                    displayName = user?.displayName,
                    modifier = Modifier.size(120.dp),
                    borderWidth = 2.dp,
                    borderColor = AppColors.Primary
                )

                Spacer(modifier = Modifier.height(AppSpacing.xLarge))

                SectionTitle("General Info")
                CustomTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    placeholder = "Full Name",
                    leadingIcon = Icons.Default.Person
                )
                Spacer(modifier = Modifier.height(AppSpacing.medium))
                CustomTextField(
                    value = email,
                    onValueChange = { email = it },
                    placeholder = "Email Address",
                    leadingIcon = Icons.Default.Email
                )
                Spacer(modifier = Modifier.height(AppSpacing.medium))
                CustomTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    placeholder = "Phone Number",
                    leadingIcon = Icons.Default.Phone
                )
                
                Spacer(modifier = Modifier.height(AppSpacing.large))
                
                SectionTitle("Identity & Bio")
                // Gender Selection
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = AppSpacing.medium),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { gender = "Male" }
                    ) {
                        RadioButton(
                            selected = gender.equals("Male", ignoreCase = true),
                            onClick = { gender = "Male" },
                            colors = RadioButtonDefaults.colors(selectedColor = AppColors.Primary, unselectedColor = AppColors.TextMuted)
                        )
                        Text("Male", color = AppColors.TextPrimary, fontSize = AppTextSizes.body)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { gender = "Female" }
                    ) {
                        RadioButton(
                            selected = gender.equals("Female", ignoreCase = true),
                            onClick = { gender = "Female" },
                            colors = RadioButtonDefaults.colors(selectedColor = AppColors.Primary, unselectedColor = AppColors.TextMuted)
                        )
                        Text("Female", color = AppColors.TextPrimary, fontSize = AppTextSizes.body)
                    }
                }
                CustomTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    placeholder = "A short bio about yourself...",
                    leadingIcon = Icons.Default.Info,
                    modifier = Modifier.height(120.dp)
                )


                Spacer(modifier = Modifier.height(48.dp))

                PrimaryButton(
                    text = "Save Profile",
                    onClick = {
                        user?.let { curr ->
                            val updated = curr.copy(
                                displayName = displayName,
                                email = email,
                                phoneNumber = phoneNumber,
                                gender = gender,
                                bio = bio
                            )
                            userViewModel.updateProfile(updated)
                            onNavigateBack()
                        }
                    },
                    backgroundColor = AppColors.Primary
                )
                
                Spacer(modifier = Modifier.height(AppSpacing.xLarge))
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        fontSize = AppTextSizes.body,
        fontWeight = FontWeight.Bold,
        color = AppColors.TextPrimary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = AppSpacing.mediumSmall)
    )
}
