package com.example.food.ui.screens.notifications

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppColors
import com.example.food.MainActivity

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.core.util.Resource
import com.example.food.data.model.Notification
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.components.CardDetailsToggle
import com.example.food.ui.viewmodel.NotificationViewModel
import com.example.food.ui.viewmodel.UserViewModel

/**
 * NotificationScreen — Professional, realtime notification center for the Ethiopian food platform.
 * Synchronizes with Firestore to provide live updates, unread tracking, and pagination.
 */
@Composable
fun NotificationScreen(
    onNavigateBack: () -> Unit,
    onNavigateToRoute: ((String) -> Unit)? = null,
    notificationViewModel: NotificationViewModel = viewModel(),
    userViewModel: UserViewModel = viewModel()
) {
    val user by userViewModel.user.collectAsState()
    val notificationsResource by notificationViewModel.notificationsState
    val unreadCount by notificationViewModel.unreadCountState

    // Start observing when user is available
    LaunchedEffect(user?.userId) {
        user?.userId?.let { userId ->
            notificationViewModel.startObserving(userId)
            
            // If we came here from a notification click, mark that notification as read
            MainActivity.pendingNotificationId?.let { notificationId ->
                notificationViewModel.markAsRead(notificationId)
                MainActivity.clearNotificationId()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopNavBar(
            title = "Notifications", 
            onBackClick = onNavigateBack,
            actions = {
                if (unreadCount > 0) {
                    IconButton(onClick = { 
                        user?.userId?.let { notificationViewModel.markAllAsRead(it) } 
                    }) {
                        Icon(Icons.Default.DoneAll, contentDescription = "Mark all as read")
                    }
                }
            }
        )

        when (val resource = notificationsResource) {
            is Resource.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is Resource.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = resource.message ?: "Failed to load notifications", 
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            is Resource.Success -> {
                val notifications = resource.data ?: emptyList()
                if (notifications.isEmpty()) {
                    EmptyNotificationsState()
                } else {
                    NotificationList(
                        notifications = notifications,
                        onNotificationClick = { notification ->
                            if (!notification.isRead) {
                                notificationViewModel.markAsRead(notification.id)
                            }
                            val orderId = notification.relatedOrderId
                            val role = user?.role
                            val explicitRoute = notification.route?.takeIf { it.isNotBlank() }
                            val fallbackRoute = when {
                                role == com.example.food.data.model.UserRole.CUSTOMER && !orderId.isNullOrBlank() ->
                                    com.example.food.ui.navigation.Screen.OrderTracking.createRoute(orderId)
                                role == com.example.food.data.model.UserRole.VENDOR && !orderId.isNullOrBlank() ->
                                    com.example.food.ui.navigation.Screen.VendorOrderDetail.createRoute(orderId)
                                role == com.example.food.data.model.UserRole.VENDOR ->
                                    com.example.food.ui.navigation.Screen.VendorOrders.route
                                else -> null
                            }
                            val targetRoute = explicitRoute ?: fallbackRoute
                            val isAllowed = when {
                                targetRoute == null -> false
                                targetRoute == com.example.food.ui.navigation.Screen.DeliveryBoard.route ->
                                    user?.deliveryStatus == "approved"
                                targetRoute == com.example.food.ui.navigation.Screen.VendorOrders.route ||
                                    targetRoute.startsWith("vendor_order_detail/") ->
                                    role == com.example.food.data.model.UserRole.VENDOR
                                targetRoute.startsWith("order_tracking_screen/") ->
                                    role == com.example.food.data.model.UserRole.CUSTOMER
                                else -> true
                            }
                            if (isAllowed && onNavigateToRoute != null) {
                                onNavigateToRoute(targetRoute!!)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationList(
    notifications: List<Notification>,
    onNotificationClick: (Notification) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(AppSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)
    ) {
        items(notifications, key = { it.id }) { notification ->
            NotificationItem(
                notification = notification,
                onClick = { onNotificationClick(notification) }
            )
        }
    }
}

@Composable
fun NotificationItem(
    notification: Notification,
    onClick: () -> Unit
) {
    var messageExpanded by rememberSaveable(notification.id) { mutableStateOf(false) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (notification.isRead) 
                MaterialTheme.colorScheme.surface 
            else 
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (notification.isRead) 0.dp else 2.dp),
        border = if (!notification.isRead) 
            null 
        else 
            CardDefaults.outlinedCardBorder()
    ) {
        Row(
            modifier = Modifier.padding(AppSpacing.medium),
            verticalAlignment = Alignment.Top
        ) {
            // Icon with Unread Indicator
            Box(contentAlignment = Alignment.TopEnd) {
                Surface(
                    shape = CircleShape,
                    color = if (notification.isRead) 
                        MaterialTheme.colorScheme.surfaceVariant 
                    else 
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (notification.isRead) 
                                Icons.Default.NotificationsNone 
                            else 
                                Icons.Default.Notifications,
                            contentDescription = null,
                            tint = if (notification.isRead) 
                                MaterialTheme.colorScheme.onSurfaceVariant 
                            else 
                                MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                
                if (!notification.isRead) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(AppColors.Error)
                            .padding(AppSpacing.xxSmall)
                    )
                }
            }

            Spacer(modifier = Modifier.width(AppSpacing.medium))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (notification.isRead) FontWeight.Medium else FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    
                    Spacer(modifier = Modifier.width(AppSpacing.small))
                    
                    Text(
                        text = DateUtils.getRelativeTimeSpanString(notification.createdAt).toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CardDetailsToggle(
                        expanded = messageExpanded,
                        onToggle = { messageExpanded = !messageExpanded }
                    )
                }
                
                Spacer(modifier = Modifier.height(AppSpacing.xSmall))
                
                Text(
                    text = notification.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (messageExpanded) 3 else 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun EmptyNotificationsState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.NotificationsNone,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            )
            Spacer(modifier = Modifier.height(AppSpacing.medium))
            Text(
                text = "No notifications yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.outline
            )
            Text(
                text = "We'll notify you when something important happens.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}
