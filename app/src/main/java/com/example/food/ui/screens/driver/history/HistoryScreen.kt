package com.example.food.ui.screens.driver.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import com.example.food.ui.theme.semanticColors
import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppShapes
import com.example.food.ui.theme.FoodTheme
import com.example.food.ui.components.EmptyState
import com.example.food.ui.components.CardDetailsToggle
import com.example.food.ui.components.ExpandableCardDetails
import com.example.food.ui.components.SectionCard
import com.example.food.ui.components.StatTile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.food.R
import com.example.food.data.model.DeliveryHistoryCalculator
import com.example.food.data.model.DeliveryHistoryEntry
import com.example.food.ui.viewmodel.DeliveryViewModel

@Composable
fun HistoryScreen(viewModel: DeliveryViewModel) {
    val state by viewModel.uiState.collectAsState()
    val stats = DeliveryHistoryCalculator.calculate(state.historyDeliveries)

    Column(modifier = Modifier.fillMaxSize().padding(AppSpacing.medium)) {
        Text(
            stringResource(R.string.delivery_history_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        val averageMinutes = stats.entries.mapNotNull { it.rating?.minutes }
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.let { "%.0f".format(it) }
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = AppSpacing.mediumSmall),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            StatTile(
                label = stringResource(R.string.mode_deliveries_month),
                value = stats.deliveries.toString(),
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = stringResource(R.string.mode_average_time),
                value = averageMinutes ?: "—",
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = stringResource(R.string.mode_month_average),
                value = stats.averageStars?.let { "%.1f".format(it) } ?: "—",
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Star,
                iconTint = MaterialTheme.semanticColors.warning
            )
            StatTile(
                label = stringResource(R.string.mode_late_count),
                value = stats.lateDeliveries.toString(),
                modifier = Modifier.weight(1f)
            )
        }
        if (state.isHistoryLoading) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (state.errorMessage != null && stats.entries.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.no_connection_title),
                message = stringResource(R.string.no_connection_description),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                actionLabel = stringResource(R.string.delivery_reload),
                onAction = viewModel::retryObserving
            )
        } else if (stats.entries.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.delivery_history_empty),
                message = stringResource(R.string.mode_new_orders_help),
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(top = AppSpacing.mediumSmall),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
            ) {
                itemsIndexed(stats.entries, key = { _, entry -> entry.order.orderId }) { index, entry ->
                    val context = androidx.compose.ui.platform.LocalContext.current
                    AnimatedVisibility(
                        visible = true,
                        enter = if (com.example.food.ui.components.systemAnimationsEnabled(context)) {
                            fadeIn(tween(180, delayMillis = index.coerceAtMost(2) * 35, easing = FastOutSlowInEasing)) +
                                slideInVertically(
                                    animationSpec = tween(
                                        180,
                                        delayMillis = index.coerceAtMost(2) * 35,
                                        easing = FastOutSlowInEasing
                                    ),
                                    initialOffsetY = { it / 16 }
                                )
                        } else {
                            androidx.compose.animation.EnterTransition.None
                        }
                    ) {
                        DeliveryHistoryCard(entry)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeliveryHistoryCard(entry: DeliveryHistoryEntry) {
    var detailsExpanded by rememberSaveable(entry.order.orderId) { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = AppShapes.large,
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(AppSpacing.mediumSmall)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xSmall)) {
                    val dateMillis = entry.order.deliveredAt?.toDate()?.time ?: entry.order.createdAt
                    Text(
                        SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(dateMillis)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        stringResource(
                            R.string.delivery_history_order,
                            entry.order.orderId.takeLast(6)
                        ),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val rating = entry.rating
                Column(horizontalAlignment = Alignment.End) {
                    if (rating == null) {
                        Text(stringResource(R.string.delivery_history_no_time))
                    } else {
                        Text(stringResource(R.string.delivery_history_minutes, rating.minutes))
                        Row {
                            repeat(5) { index ->
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = if (index == 0) {
                                        stringResource(R.string.delivery_history_stars, rating.stars)
                                    } else null,
                                    tint = if (index < rating.stars) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (rating.isLate) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = AppSpacing.xSmall)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = AppSpacing.small, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onError,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        stringResource(R.string.mode_late_chip),
                                        modifier = Modifier.padding(start = AppSpacing.xSmall),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onError
                                    )
                                }
                            }
                        }
                    }
                }
                CardDetailsToggle(
                    expanded = detailsExpanded,
                    onToggle = { detailsExpanded = !detailsExpanded }
                )
            }
            ExpandableCardDetails(expanded = detailsExpanded) {
                Text(
                    com.example.food.core.DropOffPoints.displayNameForKey(entry.order.dropOffKey),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun HistoryStatTilesPreview() {
    FoodTheme(darkTheme = false) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(AppSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            StatTile("Deliveries", "12", modifier = Modifier.weight(1f))
            StatTile("Average time", "18", modifier = Modifier.weight(1f))
            StatTile(
                "This month",
                "4.7",
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Star,
                iconTint = MaterialTheme.semanticColors.warning
            )
            StatTile("Late count", "1", modifier = Modifier.weight(1f))
        }
    }
}
