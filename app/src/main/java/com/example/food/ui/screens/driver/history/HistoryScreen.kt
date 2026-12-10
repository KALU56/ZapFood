package com.example.food.ui.screens.driver.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.data.model.DeliveryRequest
import com.example.food.ui.viewmodel.DeliveryViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HistoryScreen(
    viewModel: DeliveryViewModel
) {
    val state by viewModel.uiState.collectAsState()
    val history = state.historyRequests

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Delivery History",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "No completed deliveries yet.", fontSize = 16.sp, color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(history) { req ->
                    HistoryCard(request = req)
                }
            }
        }
    }
}

@Composable
fun HistoryCard(request: DeliveryRequest) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
    val dateStr = request.deliveredAt?.toDate()?.let { dateFormat.format(it) } ?: "Recent"

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = request.vendorName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(text = "ETB ${"%.2f".format(request.deliveryFee)}", fontWeight = FontWeight.Bold, color = Color(0xFF009B4D))
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Delivered on: $dateStr", fontSize = 12.sp, color = Color.Gray)
            Text(text = "Drop-off: ${request.dropoffArea}", fontSize = 14.sp)
        }
    }
}
