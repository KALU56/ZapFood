package com.example.food.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import com.example.food.R
import com.example.food.data.model.AppMode
import android.content.res.Configuration

data class ModeSwitchState(
    val show: Boolean = false,
    val mode: AppMode = AppMode.CUSTOMER,
    val onModeChange: (AppMode) -> Unit = {}
)

val LocalModeSwitchState = compositionLocalOf { ModeSwitchState() }

@Composable
fun ModeSegmentedSwitch(
    mode: AppMode,
    onModeChange: (AppMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            ModeSegment(
                selected = mode == AppMode.CUSTOMER,
                label = stringResource(R.string.mode_customer),
                icon = Icons.Default.ShoppingBag,
                onClick = { onModeChange(AppMode.CUSTOMER) }
            )
            ModeSegment(
                selected = mode == AppMode.DELIVERY,
                label = stringResource(R.string.mode_delivery),
                icon = Icons.Default.DeliveryDining,
                onClick = { onModeChange(AppMode.DELIVERY) }
            )
        }
    }
}

@Composable
private fun ModeSegment(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else
            MaterialTheme.colorScheme.surfaceVariant,
        label = "mode_segment_color"
    )
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else
        MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 8.dp)
    ) {
        Row(
            modifier = Modifier.heightIn(min = 40.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = contentColor)
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}

@Composable
fun ModeSwitchAction(modifier: Modifier = Modifier) {
    val state = LocalModeSwitchState.current
    if (state.show) {
        ModeSegmentedSwitch(
            mode = state.mode,
            onModeChange = state.onModeChange,
            modifier = modifier
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CustomerModeSwitchPreview() {
    ModeSegmentedSwitch(AppMode.CUSTOMER, {})
}

@Preview(showBackground = true)
@Composable
private fun DeliveryModeSwitchPreview() {
    ModeSegmentedSwitch(AppMode.DELIVERY, {})
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CustomerModeSwitchDarkPreview() {
    ModeSegmentedSwitch(AppMode.CUSTOMER, {})
}
