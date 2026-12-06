package com.example.food.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.food.data.datastore.AppTheme
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.components.LanguageSettingRow
import com.example.food.ui.components.LanguageSelectionDialog
import com.example.food.ui.viewmodel.SettingsViewModel
import com.example.food.ui.viewmodel.UserViewModel
import com.example.food.localization.t

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onLogout: () -> Unit,
    settingsViewModel: SettingsViewModel = viewModel(),
    userViewModel: UserViewModel
) {
    val theme by settingsViewModel.theme.collectAsState()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        TopNavBar(title = t("settings.title"), onBackClick = onNavigateBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {

            // ─── APPEARANCE ───────────────────────────────────────────────
            SectionHeader(t("settings.appearance"))
            Spacer(Modifier.height(12.dp))

            Text(t("settings.theme"), color = colorScheme.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(bottom = 10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThemeChip(
                    label = t("settings.theme.dark"),
                    icon = Icons.Default.DarkMode,
                    selected = theme == AppTheme.DARK,
                    modifier = Modifier.weight(1f)
                ) { settingsViewModel.setTheme(AppTheme.DARK) }

                ThemeChip(
                    label = t("settings.theme.light"),
                    icon = Icons.Default.LightMode,
                    selected = theme == AppTheme.LIGHT,
                    modifier = Modifier.weight(1f)
                ) { settingsViewModel.setTheme(AppTheme.LIGHT) }

                ThemeChip(
                    label = t("settings.theme.system"),
                    icon = Icons.Default.SettingsBrightness,
                    selected = theme == AppTheme.SYSTEM,
                    modifier = Modifier.weight(1f)
                ) { settingsViewModel.setTheme(AppTheme.SYSTEM) }
            }

            Spacer(Modifier.height(24.dp))

            // ─── NOTIFICATIONS ────────────────────────────────────────────
            SectionHeader(t("settings.notifications"))
            Spacer(Modifier.height(12.dp))

            SettingsCard {
                ActionRow(
                    icon = Icons.Default.NotificationsActive,
                    title = t("settings.notification_preferences"),
                    subtitle = t("settings.notification_subtitle"),
                    trailingIcon = Icons.Default.ChevronRight,
                    onClick = onNavigateToNotifications
                )
            }

            Spacer(Modifier.height(24.dp))

            // ─── LANGUAGE ─────────────────────────────────────────────────
            SectionHeader(t("settings.language_section"))
            Spacer(Modifier.height(12.dp))

            SettingsCard {
                LanguageSettingRow(
                    onClick = { showLanguagePicker = true }
                )
            }

            Spacer(Modifier.height(24.dp))

            // ─── ACCOUNT ──────────────────────────────────────────────────
            SectionHeader(t("settings.account"))
            Spacer(Modifier.height(12.dp))

            SettingsCard {
                ActionRow(
                    icon = Icons.Default.Logout,
                    title = t("settings.logout"),
                    subtitle = t("settings.logout_subtitle"),
                    trailingIcon = Icons.Default.ChevronRight,
                    onClick = { showLogoutDialog = true }
                )
                SettingsDivider()
                ActionRow(
                    icon = Icons.Default.DeleteForever,
                    title = t("settings.delete_account"),
                    subtitle = t("settings.delete_subtitle"),
                    trailingIcon = Icons.Default.ChevronRight,
                    titleColor = colorScheme.error,
                    onClick = { showDeleteDialog = true }
                )
            }

            Spacer(Modifier.height(40.dp))

            // Version info
            Text(
                text = t("settings.version"),
                color = colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    // Language Picker Dialog
    if (showLanguagePicker) {
        LanguageSelectionDialog(
            onDismiss = { showLanguagePicker = false }
        )
    }

    // Logout Confirmation Dialog
    if (showLogoutDialog) {
        ConfirmDialog(
            title = t("settings.logout_confirm_title"),
            message = t("settings.logout_confirm_message"),
            confirmLabel = t("settings.logout"),
            confirmColor = colorScheme.primary,
            onConfirm = { showLogoutDialog = false; onLogout() },
            onDismiss = { showLogoutDialog = false }
        )
    }

    // Delete Account Confirmation Dialog
    if (showDeleteDialog) {
        ConfirmDialog(
            title = t("settings.delete_confirm_title"),
            message = t("settings.delete_confirm_message"),
            confirmLabel = t("settings.confirm_delete"),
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
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(vertical = 4.dp),
        content = content
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline
    )
}

@Composable
private fun ThemeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val bgColor by animateColorAsState(
        targetValue = if (selected) colorScheme.primary else colorScheme.surfaceVariant,
        animationSpec = tween(300),
        label = "theme_chip_bg"
    )
    val contentColor = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, if (selected) colorScheme.primary else colorScheme.outline, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = contentColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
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
            .padding(horizontal = 16.dp, vertical = 14.dp),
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
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = finalTitleColor, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = colorScheme.onSurfaceVariant, fontSize = 12.sp)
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
        text = { Text(message, color = colorScheme.onSurfaceVariant, fontSize = 14.sp) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = confirmColor, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t("common.cancel"), color = colorScheme.onSurfaceVariant)
            }
        }
    )
}
