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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.R
import com.example.food.core.DropOffGroup
import com.example.food.core.DropOffPoints
import com.example.food.data.model.DeliveryAreaFilterPolicy
import com.example.food.data.model.Order
import com.example.food.data.model.DeliveryHistoryCalculator
import com.example.food.data.model.ActiveDeliveryLimit
import com.example.food.ui.viewmodel.DeliveryViewModel
import com.example.food.ui.components.CardDetailsToggle
import com.example.food.ui.components.ExpandableCardDetails
import kotlinx.coroutines.delay
import java.util.Calendar
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.food.ui.components.EmptyState
import com.example.food.ui.components.FilterChipRow
import com.example.food.ui.components.SectionCard
import com.example.food.ui.components.StatTile
import com.example.food.ui.components.StatusDot
import com.example.food.ui.theme.semanticColors
import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppShapes
import com.example.food.ui.theme.FoodTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing

@Composable
fun DeliveryBoardScreen(
    viewModel: DeliveryViewModel,
    onNavigateToActive: () -> Unit,
    isAvailable: Boolean = true,
    delivererId: String = "",
    areaFilters: Set<String> = setOf(DeliveryAreaFilterPolicy.ALL),
    deliveryGender: String = "",
    onAvailableChange: (Boolean) -> Unit = {},
    onAreaFiltersChange: (Set<String>) -> Unit = {},
    onRetry: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val hasActiveDelivery = ActiveDeliveryLimit.hasActiveDelivery(
        state.activeDeliveries,
        delivererId
    )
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
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = AppSpacing.medium, vertical = AppSpacing.mediumSmall)
    ) {
        val stats = DeliveryHistoryCalculator.calculate(state.historyDeliveries)
        val todayDeliveries = remember(state.historyDeliveries) {
            val today = Calendar.getInstance()
            state.historyDeliveries.count { order ->
                val delivered = order.deliveredAt?.toDate()?.let {
                    Calendar.getInstance().apply { time = it }
                } ?: return@count false
                delivered.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                    delivered.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
            }
        }
        SectionCard(modifier = Modifier.padding(bottom = AppSpacing.mediumSmall)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(AppSpacing.medium),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
                ) {
                    StatusDot(available = isAvailable)
                    Column {
                        Text(
                            stringResource(R.string.delivery_availability),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        androidx.compose.animation.AnimatedContent(
                            targetState = isAvailable,
                            label = "availability_status"
                        ) { available ->
                            Text(
                                stringResource(
                                    if (hasActiveDelivery) R.string.delivery_active_block_hint
                                    else if (available) R.string.mode_available
                                    else R.string.mode_not_available
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (hasActiveDelivery) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = AppSpacing.mediumSmall),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
                            ) {
                                com.example.food.ui.components.InfoBanner(
                                    text = stringResource(R.string.delivery_active_block_hint),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = onNavigateToActive,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(stringResource(R.string.delivery_open_my_delivery))
                                }
                            }
                        }
                    }
                }
                Switch(
                    checked = isAvailable,
                    onCheckedChange = onAvailableChange,
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
            AnimatedVisibility(visible = stats.deliveries > 0 || stats.averageStars != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(
                        start = AppSpacing.medium,
                        end = AppSpacing.medium,
                        bottom = AppSpacing.medium
                    ),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
                ) {
                    StatTile(
                        label = stringResource(R.string.mode_today_stat),
                        value = todayDeliveries.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    stats.averageStars?.let { average ->
                        StatTile(
                            label = stringResource(R.string.mode_this_month_stat),
                            value = "%.1f".format(average),
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Star,
                            iconTint = MaterialTheme.semanticColors.warning
                        )
                    }
                }
            }
        }
        Text(
            text = stringResource(R.string.mode_your_areas),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = AppSpacing.xSmall, bottom = AppSpacing.small)
        )
        val areaLabels = buildList {
            add(stringResource(R.string.delivery_all_areas))
            addAll(DropOffGroup.entries.map { group ->
                when (group) {
                    DropOffGroup.MALE_DORM -> stringResource(R.string.delivery_group_male_dorm)
                    DropOffGroup.FEMALE_DORM -> stringResource(R.string.delivery_group_female_dorm)
                    DropOffGroup.GATE -> stringResource(R.string.delivery_group_gate)
                    DropOffGroup.OTHER -> stringResource(R.string.delivery_group_other)
                }
            })
            addAll(DropOffPoints.list.map { it.displayName })
        }
        val areaSelected = buildList {
            add(DeliveryAreaFilterPolicy.ALL in areaFilters)
            addAll(DropOffGroup.entries.map { group ->
                DeliveryAreaFilterPolicy.ALL in areaFilters ||
                    "group:${group.name}" in areaFilters
            })
            addAll(DropOffPoints.list.map { point ->
                DeliveryAreaFilterPolicy.ALL in areaFilters || point.key in areaFilters
            })
        }
        val areaIcons = buildList<ImageVector?> {
            add(Icons.Default.Home)
            addAll(DropOffGroup.entries.map { group -> iconFor(group) })
            addAll(DropOffPoints.list.map { point -> iconFor(point.group) })
        }
        FilterChipRow(
            labels = areaLabels,
            selected = areaSelected,
            icons = areaIcons,
            onSelected = { index ->
                if (index == 0) {
                    onAreaFiltersChange(
                        DeliveryAreaFilterPolicy.toggle(areaFilters, DeliveryAreaFilterPolicy.ALL)
                    )
                } else if (index <= DropOffGroup.entries.size) {
                    val group = DropOffGroup.entries[index - 1]
                    onAreaFiltersChange(
                        DeliveryAreaFilterPolicy.toggle(areaFilters, "group:${group.name}")
                    )
                } else {
                    val point = DropOffPoints.list[index - DropOffGroup.entries.size - 1]
                    onAreaFiltersChange(
                        DeliveryAreaFilterPolicy.toggle(areaFilters, point.key)
                    )
                }
            },
            modifier = Modifier.padding(bottom = AppSpacing.mediumSmall)
        )

        if (state.isLoading) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
                Text(stringResource(R.string.delivery_loading), modifier = Modifier.padding(AppSpacing.mediumSmall))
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
            if (!isAvailable) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        stringResource(R.string.delivery_unavailable_message),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                if (hasActiveDelivery) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(stringResource(R.string.delivery_active_block_hint))
                        OutlinedButton(
                            onClick = onNavigateToActive,
                            modifier = Modifier.padding(top = AppSpacing.small)
                        ) {
                            Text(stringResource(R.string.delivery_open_my_delivery))
                        }
                    }
                } else {
                    EmptyState(
                        title = stringResource(R.string.mode_no_deliveries_right_now),
                        message = stringResource(R.string.mode_new_orders_help),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)
            ) {
                itemsIndexed(openOrders, key = { _, order -> order.orderId }) { index, order ->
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
                        DeliveryOrderCard(
                            request = order,
                            vendorAddress = state.openVendorAddresses[order.vendorId].orEmpty(),
                            orderedMinutes = ((nowMillis - order.createdAt).coerceAtLeast(0L) / 60_000L).toInt(),
                            isAccepting = state.isClaiming,
                            hasActiveDelivery = hasActiveDelivery,
                            onOpenMyDelivery = onNavigateToActive,
                            onAccept = { viewModel.claim(order.orderId) }
                        )
                    }
                }
            }
        }

        if (state.errorMessage != null && state.openDeliveries.isNotEmpty()) {
            Text(
                stringResource(R.string.delivery_action_failed),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(vertical = AppSpacing.small)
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
    hasActiveDelivery: Boolean = false,
    onOpenMyDelivery: () -> Unit = {},
    onAccept: () -> Unit
) {
    var detailsExpanded by rememberSaveable(request.orderId) { mutableStateOf(false) }
    val group = DropOffPoints.list.firstOrNull { it.key == request.dropOffKey }?.group
    val title = when (request.dropOffGroup) {
        "MALE_DORM" -> stringResource(R.string.delivery_group_male_dorm)
        "FEMALE_DORM" -> stringResource(R.string.delivery_group_female_dorm)
        "GATE" -> stringResource(R.string.delivery_group_gate)
        else -> stringResource(R.string.delivery_group_other)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = AppShapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(AppSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    request.businessName.ifBlank { stringResource(R.string.delivery_vendor) },
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        stringResource(R.string.mode_fee_chip, 20),
                        modifier = Modifier.padding(horizontal = AppSpacing.small, vertical = AppSpacing.xSmall),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                CardDetailsToggle(
                    expanded = detailsExpanded,
                    onToggle = { detailsExpanded = !detailsExpanded }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    "$title · ${DropOffPoints.displayNameForKey(request.dropOffKey)}",
                    modifier = Modifier.padding(start = AppSpacing.small).weight(1f),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
            ExpandableCardDetails(expanded = detailsExpanded) {
                if (vendorAddress.isNotBlank()) {
                    Text(stringResource(R.string.delivery_vendor_place, vendorAddress))
                }
                Text(
                    stringResource(
                        R.string.delivery_food_total,
                        "%,.2f".format(request.foodTotal)
                    )
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.mode_ordered_minutes_ago, orderedMinutes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(horizontalAlignment = Alignment.End) {
                    Button(
                        onClick = onAccept,
                        enabled = !isAccepting && !hasActiveDelivery,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(50)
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
                                Spacer(modifier = Modifier.width(AppSpacing.small))
                            }
                            Text(
                                stringResource(
                                    if (hasActiveDelivery) R.string.delivery_finish_current_first
                                    else R.string.delivery_claim
                                )
                            )
                        }
                    }
                    if (hasActiveDelivery) {
                        androidx.compose.material3.TextButton(onClick = onOpenMyDelivery) {
                            Text(stringResource(R.string.delivery_open_my_delivery))
                        }
                    }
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

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun DeliveryHeaderCardPreview() {
    FoodTheme(darkTheme = false) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(AppSpacing.medium),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(AppSpacing.mediumSmall),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(stringResource(R.string.delivery_availability), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.mode_available), style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = true, onCheckedChange = {})
                Column(horizontalAlignment = Alignment.End) {
                    Text("${stringResource(R.string.mode_today_deliveries)}: 3", style = MaterialTheme.typography.bodySmall)
                    Text("${stringResource(R.string.mode_month_average)}: 4.8", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, fontScale = 1.3f)
@Composable
private fun DeliveryOrderCardPreview() {
    FoodTheme(darkTheme = false) {
        DeliveryOrderCard(
            request = Order(
                businessName = "Campus Kitchen",
                foodTotal = 128.50,
                dropOffGroup = "GATE",
                dropOffKey = "main_gate"
            ),
            vendorAddress = "Main campus",
            orderedMinutes = 8,
            isAccepting = false,
            onAccept = {}
        )
    }
}
