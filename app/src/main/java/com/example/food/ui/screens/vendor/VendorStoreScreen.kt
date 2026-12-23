package com.example.food.ui.screens.vendor

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.components.AppearanceSettingsCard
import com.example.food.ui.viewmodel.SettingsViewModel
import com.example.food.ui.viewmodel.UserViewModel
import com.example.food.ui.viewmodel.VendorStateManager
import com.example.food.ui.viewmodel.VerifyEtKeyViewModel
import com.example.food.core.util.Resource
import kotlinx.coroutines.launch

@Composable
fun VendorStoreScreen(
    userViewModel: UserViewModel,
    vendorStateManager: VendorStateManager,
    onLogout: () -> Unit,
    verifyEtKeyViewModel: VerifyEtKeyViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    settingsViewModel: SettingsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val user by userViewModel.user.collectAsState()
    val vendor by vendorStateManager.vendor.collectAsState()
    val verifyEtKeyState by verifyEtKeyViewModel.uiState.collectAsState()
    val theme by settingsViewModel.theme.collectAsState()
    var accountType by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    var accountName by remember { mutableStateOf("") }
    var verifyEtKeyInput by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    
    val isStoreOpen = vendor?.isActive == true
    val vendorId = user?.userId ?: vendor?.id.orEmpty()

    LaunchedEffect(vendor?.id, vendor?.payAccountType, vendor?.payAccountNumber, vendor?.payAccountName) {
        accountType = vendor?.payAccountType.orEmpty()
        accountNumber = vendor?.payAccountNumber.orEmpty()
        accountName = vendor?.payAccountName.orEmpty()
    }

    LaunchedEffect(vendorId) {
        if (vendorId.isNotBlank()) verifyEtKeyViewModel.observe(vendorId)
    }
    
    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { TopNavBar(title = "Store Settings") }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(AppSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumLarge)
        ) {
            // Profile Header
            item {
                val displayName = vendor?.businessName ?: user?.displayName ?: "My Business"
                val displayEmail = user?.email ?: ""
                StoreProfileHeader(displayName, displayEmail)
            }

            // Status Section
            item {
                StoreStatusCard(
                    isOnline = isStoreOpen,
                    onToggle = { vendorStateManager.toggleActiveStatus(it) }
                )
            }

            item {
                AppearanceSettingsCard(
                    theme = theme,
                    onThemeSelected = { settingsViewModel.setTheme(it) }
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)) {
                    Text(
                        "Receiving account",
                        color = AppColors.TextPrimary,
                        fontSize = AppTextSizes.subheading,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = accountType,
                        onValueChange = { accountType = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Account type") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = accountNumber,
                        onValueChange = { accountNumber = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Account number") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = accountName,
                        onValueChange = { accountName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Account holder name") },
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                when (val result = vendorStateManager.updatePaymentAccount(
                                    accountType,
                                    accountNumber,
                                    accountName
                                )) {
                                    is Resource.Success<*> -> snackbarHostState.showSnackbar("Receiving account updated.")
                                    is Resource.Error<*> -> snackbarHostState.showSnackbar(
                                        result.message ?: "Could not update receiving account."
                                    )
                                    is Resource.Loading<*> -> Unit
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save receiving account")
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)) {
                    Text(
                        "verify.et API key",
                        color = AppColors.TextPrimary,
                        fontSize = AppTextSizes.subheading,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (verifyEtKeyState.hasKey) {
                            "Saved key: ••••••••"
                        } else {
                            "No verify.et key saved."
                        },
                        color = AppColors.TextMuted
                    )
                    OutlinedTextField(
                        value = verifyEtKeyInput,
                        onValueChange = { verifyEtKeyInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(if (verifyEtKeyState.hasKey) "Paste replacement key" else "Paste API key") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    verifyEtKeyState.error?.let { error ->
                        Text(error, color = MaterialTheme.colorScheme.error)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
                        Button(
                            onClick = {
                                verifyEtKeyViewModel.save(vendorId, verifyEtKeyInput) { result ->
                                    when (result) {
                                        is Resource.Success<*> -> {
                                            verifyEtKeyInput = ""
                                            scope.launch {
                                                snackbarHostState.showSnackbar("verify.et key saved securely.")
                                            }
                                        }
                                        is Resource.Error<*> -> scope.launch {
                                            snackbarHostState.showSnackbar(
                                                result.message ?: "Could not save verify.et key."
                                            )
                                        }
                                        is Resource.Loading<*> -> Unit
                                    }
                                }
                            },
                            enabled = vendorId.isNotBlank() && verifyEtKeyInput.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (verifyEtKeyState.hasKey) "Replace key" else "Save key")
                        }
                        OutlinedButton(
                            onClick = {
                                verifyEtKeyViewModel.remove(vendorId) { result ->
                                    when (result) {
                                        is Resource.Success<*> -> scope.launch {
                                            verifyEtKeyInput = ""
                                            snackbarHostState.showSnackbar("verify.et key removed.")
                                        }
                                        is Resource.Error<*> -> scope.launch {
                                            snackbarHostState.showSnackbar(
                                                result.message ?: "Could not remove verify.et key."
                                            )
                                        }
                                        is Resource.Loading<*> -> Unit
                                    }
                                }
                            },
                            enabled = vendorId.isNotBlank() && verifyEtKeyState.hasKey,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Remove key")
                        }
                    }
                }
            }

            // Logout Button
            item {
                Spacer(Modifier.height(AppSpacing.xLarge))
                Button(
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Error.copy(alpha = 0.1f), contentColor = AppColors.Error),
                    shape = AppShapes.medium
                ) {
                    Icon(Icons.Default.Logout, contentDescription = null)
                    Spacer(Modifier.width(AppSpacing.mediumSmall))
                    Text("Logout from Portal")
                }
            }
        }
    }
}

@Composable
fun StoreProfileHeader(name: String, email: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppColors.BackgroundSecondary,
        shape = AppShapes.large
    ) {
        Row(modifier = Modifier.padding(AppSpacing.large), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(AppColors.Primary),
                contentAlignment = Alignment.Center
            ) {
                val initial = if (name.isNotEmpty()) name.take(1).uppercase() else "V"
                Text(initial, color = AppColors.TextPrimary, fontSize = AppTextSizes.section, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(AppSpacing.medium))
            Column {
                Text(name, color = AppColors.TextPrimary, fontSize = AppTextSizes.title, fontWeight = FontWeight.Bold)
                Text(email, color = AppColors.TextMuted, fontSize = AppTextSizes.small)
            }
        }
    }
}

@Composable
fun StoreStatusCard(
    isOnline: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isOnline) AppColors.Success.copy(alpha = 0.1f) else AppColors.Error.copy(alpha = 0.1f),
        shape = AppShapes.medium,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (isOnline) AppColors.Success.copy(alpha = 0.3f) else AppColors.Error.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(AppSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = if (isOnline) "Store is Online" else "Store is Offline",
                    color = if (isOnline) AppColors.Success else AppColors.Error,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isOnline) "Customers can place orders now" else "You are not receiving new orders",
                    color = AppColors.TextMuted,
                    fontSize = AppTextSizes.caption
                )
            }
            Switch(
                checked = isOnline,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = AppColors.Success,
                    checkedTrackColor = AppColors.Success.copy(alpha = 0.5f)
                )
            )
        }
    }
}
