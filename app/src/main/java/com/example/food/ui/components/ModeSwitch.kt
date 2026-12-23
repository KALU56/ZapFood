package com.example.food.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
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
import com.example.food.ui.theme.FoodTheme
import androidx.compose.ui.unit.dp
import com.example.food.R
import com.example.food.data.model.AppMode
import com.example.food.ui.theme.AppResponsive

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
        val responsive = AppResponsive.dimensions()
        val target = if (state.mode == AppMode.CUSTOMER) AppMode.DELIVERY else AppMode.CUSTOMER
        val description = stringResource(
            if (state.mode == AppMode.CUSTOMER) R.string.mode_switch_to_delivery
            else R.string.mode_switch_to_customer
        )
        Box(modifier = modifier.size(responsive.touchTarget), contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier.size((responsive.touchTarget.value * 0.82f).dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (state.mode == AppMode.DELIVERY) 2.dp else 1.dp,
                    color = if (state.mode == AppMode.DELIVERY) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline
                )
            ) {}
            IconButton(
                onClick = {
                    state.onModeChange(target)
                },
                modifier = Modifier.size(responsive.touchTarget).clip(CircleShape),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = description,
                    modifier = Modifier.size(responsive.icon)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CustomerModeSwitchPreview() {
    FoodTheme(darkTheme = false) {
        CompositionLocalProvider(
            LocalModeSwitchState provides ModeSwitchState(show = true, mode = AppMode.CUSTOMER)
        ) {
            ModeSwitchAction()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DeliveryModeSwitchPreview() {
    FoodTheme(darkTheme = false) {
        CompositionLocalProvider(
            LocalModeSwitchState provides ModeSwitchState(show = true, mode = AppMode.DELIVERY)
        ) {
            ModeSwitchAction()
        }
    }
}

@Preview(showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CustomerModeSwitchDarkPreview() {
    FoodTheme(darkTheme = true) {
        CompositionLocalProvider(
            LocalModeSwitchState provides ModeSwitchState(show = true, mode = AppMode.CUSTOMER)
        ) {
            ModeSwitchAction()
        }
    }
}

@Preview(showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DeliveryModeSwitchDarkPreview() {
    FoodTheme(darkTheme = true) {
        CompositionLocalProvider(
            LocalModeSwitchState provides ModeSwitchState(show = true, mode = AppMode.DELIVERY)
        ) {
            ModeSwitchAction()
            }
        }
}
