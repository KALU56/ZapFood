package com.example.food.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.food.R

val LocalConnectivityOnline = staticCompositionLocalOf { true }

@Composable
fun OfflineStatusIcon(modifier: Modifier = Modifier) {
    if (!LocalConnectivityOnline.current) {
        Icon(
            imageVector = Icons.Default.CloudOff,
            contentDescription = stringResource(R.string.connectivity_offline),
            tint = MaterialTheme.colorScheme.error,
            modifier = modifier.size(20.dp)
        )
    }
}
