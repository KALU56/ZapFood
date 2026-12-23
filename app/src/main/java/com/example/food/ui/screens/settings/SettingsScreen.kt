package com.example.food.ui.screens.settings

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppShapes
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.data.datastore.AppLanguage
import com.example.food.data.datastore.AppTheme
import com.example.food.ui.components.AppearanceSettingsCard
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.viewmodel.SettingsViewModel
import com.example.food.ui.viewmodel.UserViewModel

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onLogout: () -> Unit,
    settingsViewModel: SettingsViewModel = viewModel(),
    userViewModel: UserViewModel
) {
    val theme by settingsViewModel.theme.collectAsState()
    val language by settingsViewModel.language.collectAsState()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        TopNavBar(title = "Settings", onBackClick = onNavigateBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppSpacing.mediumLarge, vertical = AppSpacing.small)
        ) {

            AppearanceSettingsCard(
                theme = theme,
                onThemeSelected = { settingsViewModel.setTheme(it) }
            )

            Spacer(Modifier.height(AppSpacing.large))

            // ─── NOTIFICATIONS ────────────────────────────────────────────
            SectionHeader("Notifications")
            Spacer(Modifier.height(AppSpacing.mediumSmall))

            SettingsCard {
                ActionRow(
                    icon = Icons.Default.NotificationsActive,
                    title = "Notification Preferences",
                    subtitle = "Manage alerts for orders, promos, and more",
                    trailingIcon = Icons.Default.ChevronRight,
                    onClick = onNavigateToNotifications
                )
            }

            Spacer(Modifier.height(AppSpacing.large))

            // ─── LANGUAGE ─────────────────────────────────────────────────
            SectionHeader("Language")
            Spacer(Modifier.height(AppSpacing.mediumSmall))

            SettingsCard {
                ActionRow(
                    icon = Icons.Default.Language,
                    title = "App Language",
                    subtitle = language.displayName,
                    trailingIcon = Icons.Default.ChevronRight,
                    onClick = { showLanguagePicker = true }
                )
            }

            Spacer(Modifier.height(AppSpacing.large))

            // ─── ACCOUNT ──────────────────────────────────────────────────
            SectionHeader("Account")
            Spacer(Modifier.height(AppSpacing.mediumSmall))

            SettingsCard {
                ActionRow(
                    icon = Icons.Default.Logout,
                    title = "Logout",
                    subtitle = "Sign out from your account",
                    trailingIcon = Icons.Default.ChevronRight,
                    onClick = { showLogoutDialog = true }
                )
                SettingsDivider()
                ActionRow(
                    icon = Icons.Default.DeleteForever,
                    title = "Delete Account",
                    subtitle = "Permanently remove your account",
                    trailingIcon = Icons.Default.ChevronRight,
                    titleColor = colorScheme.error,
                    onClick = { showDeleteDialog = true }
                )
            }

            Spacer(Modifier.height(AppSpacing.xLarge))

            // Version info
            Text(
                text = "ZapFood v1.0.0",
                color = colorScheme.onSurfaceVariant,
                fontSize = AppTextSizes.caption,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(AppSpacing.small))
        }
    }

    // Language Picker Dialog
    if (showLanguagePicker) {
        AlertDialog(
            onDismissRequest = { showLanguagePicker = false },
            containerColor = colorScheme.surface,
            title = {
                Text("Select Language", color = colorScheme.onSurface, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    AppLanguage.entries.forEach { lang ->
                        val isSelected = lang == language
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(AppShapes.small)
                                .background(if (isSelected) colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)
                                .clickable {
                                    settingsViewModel.setLanguage(lang)
                                    showLanguagePicker = false
                                }
                                .padding(AppSpacing.mediumSmall),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lang.displayName,
                                color = if (isSelected) colorScheme.primary else colorScheme.onSurface,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Logout Confirmation Dialog
    if (showLogoutDialog) {
        ConfirmDialog(
            title = "Logout",
            message = "Are you sure you want to sign out?",
            confirmLabel = "Logout",
            confirmColor = colorScheme.primary,
            onConfirm = { showLogoutDialog = false; onLogout() },
            onDismiss = { showLogoutDialog = false }
        )
    }

    // Delete Account Confirmation Dialog
    if (showDeleteDialog) {
        ConfirmDialog(
            title = "Delete Account",
            message = "This action is permanent and cannot be undone. All your data will be lost.",
            confirmLabel = "Delete",
            confirmColor = colorScheme.error,
            onConfirm = {
                showDeleteDialog = false
                userViewModel.deleteAccount {
                    onLogout()
                }
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        fontSize = AppTextSizes.small,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AppShapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(vertical = AppSpacing.xSmall),
        content = content
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = AppSpacing.medium),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline
    )
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingIcon: ImageVector,
    titleColor: Color? = null,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val finalTitleColor = titleColor ?: colorScheme.onSurface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = AppSpacing.medium, vertical = AppSpacing.mediumSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(finalTitleColor.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = finalTitleColor, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(AppSpacing.mediumSmall))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = finalTitleColor, fontSize = AppTextSizes.body, fontWeight = FontWeight.Medium)
            Text(subtitle, color = colorScheme.onSurfaceVariant, fontSize = AppTextSizes.caption)
        }
        Icon(trailingIcon, contentDescription = null, tint = colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    confirmColor: Color,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colorScheme.surface,
        title = { Text(title, color = colorScheme.onSurface, fontWeight = FontWeight.Bold) },
        text = { Text(message, color = colorScheme.onSurfaceVariant, fontSize = AppTextSizes.small) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = confirmColor, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colorScheme.onSurfaceVariant)
            }
        }
    )
}
