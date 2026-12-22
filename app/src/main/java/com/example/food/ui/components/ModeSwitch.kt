package com.example.food.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.food.R
import com.example.food.data.model.AppMode

data class ModeSwitchState(
    val show: Boolean = false,
    val mode: AppMode = AppMode.CUSTOMER,
    val onModeChange: (AppMode) -> Unit = {}
)

val LocalModeSwitchState = compositionLocalOf { ModeSwitchState() }

@Composable
fun ModeSwitchAction(modifier: Modifier = Modifier) {
    val state = LocalModeSwitchState.current
    if (state.show) {
        val target = if (state.mode == AppMode.CUSTOMER) AppMode.DELIVERY else AppMode.CUSTOMER
        val description = stringResource(
            if (state.mode == AppMode.CUSTOMER) R.string.mode_switch_to_delivery
            else R.string.mode_switch_to_customer
        )
        Surface(
            modifier = modifier.size(48.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (state.mode == AppMode.DELIVERY) 2.dp else 1.dp,
                color = if (state.mode == AppMode.DELIVERY) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline
            )
        ) {
            IconButton(
                onClick = { state.onModeChange(target) },
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = description,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CustomerModeSwitchPreview() {
    CompositionLocalProvider(
        LocalModeSwitchState provides ModeSwitchState(show = true, mode = AppMode.CUSTOMER)
    ) {
        ModeSwitchAction()
    }
}

@Preview(showBackground = true)
@Composable
private fun DeliveryModeSwitchPreview() {
    CompositionLocalProvider(
        LocalModeSwitchState provides ModeSwitchState(show = true, mode = AppMode.DELIVERY)
    ) {
        ModeSwitchAction()
    }
}
