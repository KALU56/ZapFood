package com.example.food.ui.screens.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import com.example.food.localization.t

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedProfileEditScreen(
    onNavigateBack: () -> Unit,
    userViewModel: UserViewModel
) {
    val user by userViewModel.user.collectAsState()
    val uploadProgress by userViewModel.uploadProgress.collectAsState()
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

    val context = androidx.compose.ui.platform.LocalContext.current
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { userViewModel.uploadProfilePicture(it, context.contentResolver) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color(0xFF0F0F0F)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TopNavBar(title = t("profile.edit.title"), onBackClick = onNavigateBack)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clickable { imagePickerLauncher.launch("image/*") }
                ) {
                    ProfileImage(
                        photoUrl = user?.photoUrl,
                        displayName = user?.displayName,
                        modifier = Modifier.fillMaxSize(),
                        borderWidth = 2.dp,
                        borderColor = Color(0xFFF16B24)
                    )
                    
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF16B24))
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Image",
                            modifier = Modifier.fillMaxSize(),
                            tint = Color.White
                        )
                    }

                    if (uploadProgress != null) {
                        if (uploadProgress == 0) {
                            CircularProgressIndicator(
                                modifier = Modifier.fillMaxSize(),
                                color = Color(0xFFF16B24),
                                strokeWidth = 4.dp
                            )
                        } else {
                            CircularProgressIndicator(
                                progress = uploadProgress!! / 100f,
                                modifier = Modifier.fillMaxSize(),
                                color = Color(0xFFF16B24),
                                strokeWidth = 4.dp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                SectionTitle(t("profile.edit.general_info"))
                CustomTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    placeholder = t("profile.edit.display_name"),
                    leadingIcon = Icons.Default.Person
                )
                Spacer(modifier = Modifier.height(16.dp))
                CustomTextField(
                    value = email,
                    onValueChange = { email = it },
                    placeholder = t("profile.edit.email"),
                    leadingIcon = Icons.Default.Email
                )
                Spacer(modifier = Modifier.height(16.dp))
                CustomTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    placeholder = t("profile.edit.phone"),
                    leadingIcon = Icons.Default.Phone
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                SectionTitle(t("profile.edit.bio"))
                // Gender Selection
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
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
                            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFF16B24), unselectedColor = Color.Gray)
                        )
                        Text("Male", color = Color.White, fontSize = 16.sp)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { gender = "Female" }
                    ) {
                        RadioButton(
                            selected = gender.equals("Female", ignoreCase = true),
                            onClick = { gender = "Female" },
                            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFF16B24), unselectedColor = Color.Gray)
                        )
                        Text("Female", color = Color.White, fontSize = 16.sp)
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
                    text = t("profile.edit.save_changes"),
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
                    backgroundColor = Color(0xFFF16B24)
                )
                
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
    )
}
