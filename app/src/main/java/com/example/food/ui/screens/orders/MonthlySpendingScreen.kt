package com.example.food.ui.screens.orders

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.food.core.util.Resource
import com.example.food.data.model.Order
import com.example.food.domain.util.MonthlySpendingCalculator
import com.example.food.domain.util.VendorSpendingSummary
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.viewmodel.OrderViewModel
import com.example.food.ui.viewmodel.UserViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun MonthlySpendingScreen(
    userViewModel: UserViewModel,
    orderViewModel: OrderViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val currentUser by userViewModel.user.collectAsState()
    val ordersState by orderViewModel.userOrders.collectAsState()

    val now = remember { Calendar.getInstance() }
    var selectedYear by remember { mutableIntStateOf(now.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(now.get(Calendar.MONTH) + 1) }
    val isCurrentMonth = selectedYear == now.get(Calendar.YEAR) && selectedMonth == now.get(Calendar.MONTH) + 1

    LaunchedEffect(currentUser?.userId) {
        currentUser?.userId?.let { orderViewModel.fetchUserOrders(it) }
    }

    val orders = (ordersState as? Resource.Success)?.data.orEmpty()
    val statement = remember(orders, selectedYear, selectedMonth) {
        MonthlySpendingCalculator.calculate(orders, selectedYear, selectedMonth)
    }
    val monthLabel = remember(selectedYear, selectedMonth) {
        MonthlySpendingCalculator.formatMonthLabel(selectedYear, selectedMonth)
    }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    Scaffold(
        topBar = { TopNavBar(title = "My spending", onBackClick = onNavigateBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MonthPickerCard(
                    label = monthLabel,
                    canGoNext = !isCurrentMonth,
                    onPrevious = {
                        if (selectedMonth == 1) {
                            selectedMonth = 12; selectedYear--
                        } else selectedMonth--
                    },
                    onNext = {
                        if (!isCurrentMonth) {
                            if (selectedMonth == 12) {
                                selectedMonth = 1; selectedYear++
                            } else selectedMonth++
                        }
                    }
                )
            }

            when (ordersState) {
                is Resource.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is Resource.Error -> item {
                    Text(
                        text = (ordersState as Resource.Error).message ?: "Failed to load orders",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                else -> {
                    if (statement.orderCount == 0) {
                        item { EmptySpendingState() }
                    } else {
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricCard("Food spent", formatEtb(statement.totalFoodSpent), Modifier.weight(1f))
                                MetricCard("Delivery fees", formatEtb(statement.totalDeliveryFees), Modifier.weight(1f))
                                MetricCard("Orders", statement.orderCount.toString(), Modifier.weight(0.75f))
                            }
                        }

                        item {
                            OutlinedButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "ZapFood Statement - $monthLabel")
                                        putExtra(Intent.EXTRA_TEXT, MonthlySpendingCalculator.formatShareText(statement))
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share statement"))
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Share statement")
                            }
                        }

                        item { SectionHeader("By vendor") }
                        items(statement.vendorBreakdown, key = { it.vendorId }) { VendorRow(it) }

                        item { SectionHeader("Orders") }
                        items(statement.orders, key = { it.orderId }) { OrderRow(it, dateFormat) }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatementCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp), content = content)
    }
}

@Composable
private fun MonthPickerCard(
    label: String,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPrevious) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = onNext, enabled = canGoNext) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next month",
                    tint = if (canGoNext) LocalContentColor.current else Color.Gray.copy(alpha = 0.4f)
                )
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    StatementCard(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.Gray, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun VendorRow(summary: VendorSpendingSummary) {
    StatementCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(summary.vendorName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${summary.orderCount} order(s)", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Text(formatEtb(summary.totalSpent), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun OrderRow(order: Order, dateFormat: SimpleDateFormat) {
    StatementCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(order.businessName.ifBlank { "Vendor" }, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(dateFormat.format(Date(order.createdAt)), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Text(formatEtb(order.foodTotal + order.deliveryFee), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun EmptySpendingState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(56.dp), tint = Color.Gray.copy(alpha = 0.6f))
        Text("No orders this month", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.Gray)
    }
}

private fun formatEtb(amount: Double): String = String.format(Locale.getDefault(), "ETB %.2f", amount)
