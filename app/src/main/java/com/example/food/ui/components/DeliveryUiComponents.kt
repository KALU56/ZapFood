package com.example.food.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.food.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import com.example.food.ui.theme.semanticColors
import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppShapes
import com.example.food.ui.theme.FoodTheme

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String,
    initials: String,
    action: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = AppSpacing.medium, vertical = AppSpacing.mediumSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    initials.take(2).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppSpacing.xSmall)) {
            Text(
                stringResource(R.string.mode_greeting),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    subtitle,
                    modifier = Modifier.padding(horizontal = AppSpacing.small, vertical = AppSpacing.xSmall),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1
                )
            }
        }
        action()
    }
}

@Composable
fun StepTimeline(
    labels: List<String>,
    currentIndex: Int,
    times: List<String?> = emptyList(),
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth().animateContentSize(),
        shape = AppShapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(AppSpacing.medium)) {
            labels.forEachIndexed { index, label ->
                val stepColor by animateColorAsState(
                    targetValue = if (index < currentIndex) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                    label = "timeline_line_$index"
                )
                val dotColor by animateColorAsState(
                    targetValue = when {
                        index < currentIndex -> MaterialTheme.colorScheme.primary
                        index == currentIndex -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    label = "timeline_dot_$index"
                )
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            modifier = Modifier.size(
                                if (index == currentIndex) 24.dp else 20.dp
                            ),
                            shape = CircleShape,
                            color = dotColor,
                            border = if (index > currentIndex)
                                BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            else null
                        ) {
                            if (index < currentIndex) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else if (index == currentIndex) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Circle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(8.dp)
                                    )
                                }
                            }
                        }
                        if (index < labels.lastIndex) {
                            Canvas(modifier = Modifier.width(2.dp).weight(1f).padding(vertical = AppSpacing.xSmall)) {
                                drawLine(
                                    color = stepColor,
                                    start = Offset(size.width / 2, 0f),
                                    end = Offset(size.width / 2, size.height),
                                    strokeWidth = 2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppSpacing.xSmall)) {
                        Text(
                            label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (index <= currentIndex) FontWeight.Bold else FontWeight.Normal,
                            color = if (index < currentIndex) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                        times.getOrNull(index)?.let { time ->
                            Text(
                                time,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InfoBanner(text: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth().animateContentSize(),
        shape = AppShapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(AppSpacing.mediumSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun SectionCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth().animateContentSize(),
        shape = AppShapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        content()
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary
) {
    Card(
        modifier = modifier,
        shape = AppShapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = AppSpacing.small, vertical = AppSpacing.mediumSmall),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xSmall)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.xSmall)
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = iconTint)
                }
                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatusDot(available: Boolean, modifier: Modifier = Modifier) {
    val color by animateColorAsState(
        targetValue = if (available) MaterialTheme.semanticColors.success
        else MaterialTheme.colorScheme.outline,
        label = "availability_dot_color"
    )
    Box(
        modifier = modifier
            .size(12.dp)
            .background(
                color = color,
                shape = CircleShape
            )
    )
}

@Composable
fun FilterChipRow(
    labels: List<String>,
    selected: List<Boolean>,
    icons: List<ImageVector?>,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
    ) {
        items(labels.size) { index ->
            val containerColor by animateColorAsState(
                targetValue = if (selected[index]) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surface,
                animationSpec = tween(200, easing = FastOutSlowInEasing),
                label = "area_chip_color_$index"
            )
            val labelColor by animateColorAsState(
                targetValue = if (selected[index]) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurface,
                animationSpec = tween(200, easing = FastOutSlowInEasing),
                label = "area_chip_label_$index"
            )
            FilterChip(
                selected = selected[index],
                onClick = { onSelected(index) },
                label = { Text(labels[index], maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = {
                    androidx.compose.animation.AnimatedContent(
                        targetState = selected[index],
                        transitionSpec = {
                            androidx.compose.animation.fadeIn(tween(150)) togetherWith
                                androidx.compose.animation.fadeOut(tween(150))
                        },
                        label = "area_chip_icon_$index"
                    ) { isSelected ->
                        if (isSelected) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        } else {
                            icons[index]?.let { icon ->
                                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = containerColor,
                    labelColor = labelColor,
                    selectedContainerColor = containerColor,
                    selectedLabelColor = labelColor,
                    selectedLeadingIconColor = labelColor
                )
            )
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(AppSpacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(96.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.DeliveryDining,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
            }
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = AppSpacing.medium),
            textAlign = TextAlign.Center
        )
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = AppSpacing.small),
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            androidx.compose.material3.OutlinedButton(
                onClick = onAction,
                modifier = Modifier
                    .padding(top = AppSpacing.medium)
                    .heightIn(min = 48.dp)
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun InfoBannerPreview() {
    FoodTheme(darkTheme = false) {
        InfoBanner("Keep the app open to receive new delivery alerts.")
    }
}

@Preview(showBackground = true)
@Composable
private fun StatTilePreview() {
    FoodTheme(darkTheme = false) {
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
            StatTile("Today", "3", modifier = Modifier.weight(1f))
            StatTile("This month", "4.8", modifier = Modifier.weight(1f), icon = Icons.Default.Star)
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun AreaChipsPreview() {
    FoodTheme(darkTheme = false) {
        FilterChipRow(
            labels = listOf("All areas", "Male dorm", "Female dorm", "Gates", "Other places"),
            selected = listOf(true, false, false, false, false),
            icons = listOf(
                Icons.Default.Home,
                Icons.Default.Home,
                Icons.Default.Home,
                Icons.Default.LocationOn,
                Icons.Default.LocationOn
            ),
            onSelected = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StepTimelinePreview() {
    FoodTheme(darkTheme = false) {
        StepTimeline(
            labels = listOf("Claimed", "Handed to deliverer", "Arrived at drop-off", "Delivered"),
            currentIndex = 2,
            times = listOf("10:00", "10:05", "10:20", null)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StepTimelineWaitingPreview() {
    FoodTheme(darkTheme = true) {
        StepTimeline(
            labels = listOf("Claimed", "Handed to deliverer", "Arrived at drop-off", "Delivered"),
            currentIndex = 0
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyStatePreview() {
    FoodTheme(darkTheme = false) {
        EmptyState("No deliveries right now", "New orders will appear here")
    }
}

@Preview(showBackground = true, widthDp = 360, fontScale = 1.3f)
@Composable
private fun DeliveryScreenHeaderPreview() {
    FoodTheme(darkTheme = false) {
        ScreenHeader(
            title = "Alex Student",
            subtitle = "Delivery mode",
            initials = "AS",
            action = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 360, fontScale = 1.3f, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DeliveryScreenHeaderDarkPreview() {
    FoodTheme(darkTheme = true) {
        ScreenHeader(
            title = "Alex Student",
            subtitle = "Delivery mode",
            initials = "AS",
            action = {}
        )
    }
}
