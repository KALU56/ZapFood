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
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import com.example.food.ui.components.EmptyState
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

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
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
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                icon = Icons.Default.Star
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
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(R.string.delivery_action_failed), color = MaterialTheme.colorScheme.error)
                OutlinedButton(
                    onClick = viewModel::retryObserving,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(R.string.delivery_reload))
                }
            }
        } else if (stats.entries.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.delivery_history_empty),
                message = stringResource(R.string.mode_new_orders_help),
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(stats.entries, key = { it.order.orderId }) { entry ->
                    DeliveryHistoryCard(entry)
                }
            }
        }
    }
}

@Composable
private fun DeliveryHistoryCard(entry: DeliveryHistoryEntry) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                Text(
                    com.example.food.core.DropOffPoints.displayNameForKey(entry.order.dropOffKey),
                    style = MaterialTheme.typography.bodySmall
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
                                contentDescription = null,
                                tint = if (index < rating.stars) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (rating.isLate) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                stringResource(R.string.mode_late_chip),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }
    }
}
