package com.example.food.ui.screens.driver.requests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.R
import com.example.food.core.DropOffGroup
import com.example.food.core.DropOffPoints
import com.example.food.data.model.DeliveryAreaFilterPolicy
import com.example.food.data.model.Order
import com.example.food.ui.viewmodel.DeliveryViewModel
import kotlinx.coroutines.delay

@Composable
fun DeliveryBoardScreen(
    viewModel: DeliveryViewModel,
    onNavigateToActive: () -> Unit,
    isAvailable: Boolean = true,
    areaFilters: Set<String> = setOf(DeliveryAreaFilterPolicy.ALL),
    deliveryGender: String = "",
    onAvailableChange: (Boolean) -> Unit = {},
    onAreaFiltersChange: (Set<String>) -> Unit = {},
    onRetry: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val openOrders = remember(state.openDeliveries, deliveryGender, areaFilters, isAvailable) {
        if (!isAvailable) emptyList() else state.openDeliveries
            .filter { it.dropOffGroup != "FEMALE_DORM" || deliveryGender == "FEMALE" }
            .filter { DeliveryAreaFilterPolicy.matches(it, areaFilters) }
            .sortedBy { it.createdAt }
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(60_000)
        }
    }
    LaunchedEffect(state.activeDelivery?.orderId) {
        if (state.activeDelivery != null &&
            state.activeDelivery?.status != com.example.food.data.model.OrderStatus.DELIVERED
        ) {
            onNavigateToActive()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            stringResource(R.string.delivery_local_alert_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                stringResource(R.string.delivery_tabs_available),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.delivery_availability), fontWeight = FontWeight.SemiBold)
                Switch(
                    checked = isAvailable,
                    onCheckedChange = onAvailableChange,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = DeliveryAreaFilterPolicy.ALL in areaFilters,
                    onClick = {
                        onAreaFiltersChange(
                            DeliveryAreaFilterPolicy.toggle(areaFilters, DeliveryAreaFilterPolicy.ALL)
                        )
                    },
                    label = { Text(stringResource(R.string.delivery_all_areas)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
            items(DropOffGroup.entries.toList()) { group ->
                val token = "group:${group.name}"
                val title = when (group) {
                    DropOffGroup.MALE_DORM -> stringResource(R.string.delivery_group_male_dorm)
                    DropOffGroup.FEMALE_DORM -> stringResource(R.string.delivery_group_female_dorm)
                    DropOffGroup.GATE -> stringResource(R.string.delivery_group_gate)
                    DropOffGroup.OTHER -> stringResource(R.string.delivery_group_other)
                }
                FilterChip(
                    selected = DeliveryAreaFilterPolicy.ALL in areaFilters || token in areaFilters,
                    onClick = {
                        onAreaFiltersChange(DeliveryAreaFilterPolicy.toggle(areaFilters, token))
                    },
                    label = { Text(title) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    leadingIcon = {
                        Icon(
                            imageVector = iconFor(group),
                            contentDescription = null,
                            tint = colorFor(group)
                        )
                    }
                )
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DropOffPoints.list) { point ->
                FilterChip(
                    selected = DeliveryAreaFilterPolicy.ALL in areaFilters ||
                        point.key in areaFilters,
                    onClick = {
                        onAreaFiltersChange(
                            DeliveryAreaFilterPolicy.toggle(areaFilters, point.key)
                        )
                    },
                    label = { Text(point.displayName) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    leadingIcon = {
                        Icon(
                            imageVector = iconFor(point.group),
                            contentDescription = null,
                            tint = colorFor(point.group)
                        )
                    }
                )
            }
        }

        if (state.isLoading) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
                Text(stringResource(R.string.delivery_loading), modifier = Modifier.padding(12.dp))
            }
        } else if (state.errorMessage != null && state.openDeliveries.isEmpty()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    stringResource(R.string.delivery_action_failed),
                    color = MaterialTheme.colorScheme.error
                )
                OutlinedButton(onClick = onRetry, modifier = Modifier.height(48.dp)) {
                    Text(stringResource(R.string.delivery_reload))
                }
            }
        } else if (!isAvailable || openOrders.isEmpty()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (!isAvailable) stringResource(R.string.delivery_unavailable_message)
                    else stringResource(R.string.delivery_no_open_orders),
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(openOrders, key = { it.orderId }) { order ->
                    DeliveryOrderCard(
                        request = order,
                        vendorAddress = state.openVendorAddresses[order.vendorId].orEmpty(),
                        orderedMinutes = ((nowMillis - order.createdAt).coerceAtLeast(0L) / 60_000L).toInt(),
                        isAccepting = state.isClaiming,
                        onAccept = { viewModel.claim(order.orderId) }
                    )
                }
            }
        }

        if (state.errorMessage != null && state.openDeliveries.isNotEmpty()) {
            Text(
                stringResource(R.string.delivery_action_failed),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
fun DeliveryOrderCard(
    request: Order,
    vendorAddress: String,
    orderedMinutes: Int,
    isAccepting: Boolean,
    onAccept: () -> Unit
) {
    val group = DropOffPoints.list.firstOrNull { it.key == request.dropOffKey }?.group
    val title = when (request.dropOffGroup) {
        "MALE_DORM" -> stringResource(R.string.delivery_group_male_dorm)
        "FEMALE_DORM" -> stringResource(R.string.delivery_group_female_dorm)
        "GATE" -> stringResource(R.string.delivery_group_gate)
        else -> stringResource(R.string.delivery_group_other)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                request.businessName.ifBlank { stringResource(R.string.delivery_vendor) },
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (vendorAddress.isNotBlank()) {
                Text(stringResource(R.string.delivery_vendor_place, vendorAddress))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = iconFor(group),
                    contentDescription = null,
                    tint = colorFor(group)
                )
                Text(
                    "$title · ${DropOffPoints.displayNameForKey(request.dropOffKey)}",
                    modifier = Modifier.padding(start = 8.dp),
                    fontWeight = FontWeight.SemiBold,
                    color = colorFor(group)
                )
            }
            if (request.dropOffGroup == "FEMALE_DORM") {
                Text(
                    stringResource(R.string.delivery_group_female_dorm),
                    color = Color(0xFFAD1457),
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                stringResource(
                    R.string.delivery_food_total,
                    "%,.2f".format(request.foodTotal)
                )
            )
            Text(
                stringResource(R.string.delivery_fee_you_get),
                color = Color(0xFF2E7D32),
                fontWeight = FontWeight.Bold
            )
            Text(stringResource(R.string.delivery_ordered_minutes, orderedMinutes))
            Button(
                onClick = onAccept,
                enabled = !isAccepting,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF009B4D))
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isAccepting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(stringResource(R.string.delivery_claim))
                }
            }
        }
    }
}

private fun iconFor(group: DropOffGroup?) = when (group) {
    DropOffGroup.MALE_DORM, DropOffGroup.FEMALE_DORM -> Icons.Default.Home
    DropOffGroup.GATE -> Icons.Default.LocationOn
    DropOffGroup.OTHER, null -> Icons.Default.Place
}

private fun colorFor(group: DropOffGroup?): Color = when (group) {
    DropOffGroup.MALE_DORM -> Color(0xFF1565C0)
    DropOffGroup.FEMALE_DORM -> Color(0xFFAD1457)
    DropOffGroup.GATE -> Color(0xFF2E7D32)
    DropOffGroup.OTHER, null -> Color(0xFF616161)
}
