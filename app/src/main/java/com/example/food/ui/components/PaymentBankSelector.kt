package com.example.food.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.food.core.util.TransferPayment

@Composable
fun PaymentBankSelector(
    selectedBank: String,
    onBankSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    androidx.compose.foundation.layout.Box {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(selectedBank.ifBlank { "Choose bank or wallet" })
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            TransferPayment.banks.forEach { bank ->
                DropdownMenuItem(
                    text = { Text(bank) },
                    onClick = {
                        onBankSelected(bank)
                        expanded = false
                    }
                )
            }
        }
    }
}
