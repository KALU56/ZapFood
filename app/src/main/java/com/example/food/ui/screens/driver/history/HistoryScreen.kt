package com.example.food.ui.screens.driver.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.example.food.domain.manager.DeliveryEarningsCalculator
import com.example.food.ui.viewmodel.DeliveryViewModel

@Composable
fun HistoryScreen(viewModel: DeliveryViewModel) {
    val state by viewModel.uiState.collectAsState()
    val earnings = DeliveryEarningsCalculator.calculate(state.historyDeliveries.size)

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Delivery history", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(12.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("${earnings.completedCount} completed deliveries", fontWeight = FontWeight.Bold)
                Text("Total earned: ${earnings.totalEarned.toInt()} birr")
                Spacer(modifier = Modifier.height(4.dp))
                Text("The 20 birr is paid by the customer directly to you.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (state.historyDeliveries.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No completed deliveries yet.", fontSize = 14.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.historyDeliveries) { order ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Order #${order.orderId.takeLast(6)}", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Drop-off: ${com.example.food.core.DropOffPoints.displayNameForKey(order.dropOffKey)}",
                                fontSize = 13.sp
                            )
                            Text("Earned: ${com.example.food.domain.manager.PricingEngine.DELIVERY_FEE.toInt()} birr", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}
