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
        Card(modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(stringResource(R.string.delivery_history_deliveries, stats.deliveries))
                Text(
                    stringResource(
                        R.string.delivery_history_average,
                        stats.averageStars?.let { "%.1f".format(it) }
                            ?: stringResource(R.string.delivery_history_no_ratings)
                    )
                )
                Text(stringResource(R.string.delivery_history_late, stats.lateDeliveries))
                Text(stringResource(R.string.delivery_history_fees, stats.totalFees.toInt()))
            }
        }
        Text(
            stringResource(R.string.delivery_late_suspension),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium
        )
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
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.delivery_history_empty))
            }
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
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                    Text(
                        stringResource(R.string.delivery_history_stars, rating.stars),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
