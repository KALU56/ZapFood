package com.example.food.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.food.localization.LocalizationManager
import com.example.food.localization.t

@Composable
fun LanguageSelectionDialog(
    onDismiss: () -> Unit
) {
    val currentLanguage by LocalizationManager.language.collectAsState()
    val colorScheme = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colorScheme.surface,
        title = {
            Text(
                text = t("settings.language.choose"),
                color = colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                LanguageOptionList(
                    selectedLanguage = currentLanguage,
                    onLanguageSelected = { language ->
                        LocalizationManager.setLanguage(language)
                        onDismiss()
                    }
                )
            }
        },
        confirmButton = {}
    )
}
