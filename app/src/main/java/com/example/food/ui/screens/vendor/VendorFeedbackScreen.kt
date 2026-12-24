package com.example.food.ui.screens.vendor

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.core.util.Resource
import com.example.food.data.model.Review
import com.example.food.ui.components.CardDetailsToggle
import com.example.food.ui.components.ExpandableCardDetails
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.viewmodel.FeedbackViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VendorFeedbackScreen(
    vendorId: String,
    onNavigateBack: () -> Unit,
    feedbackViewModel: FeedbackViewModel = viewModel()
) {
    val feedbackState by feedbackViewModel.vendorFeedbackState.collectAsState()

    LaunchedEffect(vendorId) {
        feedbackViewModel.fetchVendorFeedback(vendorId)
    }

    Scaffold(
        containerColor = AppColors.Background,
        topBar = {
            TopNavBar(
                title = "Customer Reviews",
                onBackClick = onNavigateBack
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(AppColors.Background)
        ) {
            when (val state = feedbackState) {
                is Resource.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AppColors.Primary)
                    }
                }
                is Resource.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(AppSpacing.medium), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = state.message ?: "Failed to load feedback",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = AppTextSizes.body
                            )
                            Spacer(modifier = Modifier.height(AppSpacing.medium))
                            Button(
                                onClick = { feedbackViewModel.fetchVendorFeedback(vendorId) },
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
                            ) {
                                Text("Retry", color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
                is Resource.Success -> {
                    val feedbacks = state.data ?: emptyList()
                    if (feedbacks.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No reviews yet.",
                                color = AppColors.TextMuted,
                                fontSize = AppTextSizes.body
                            )
                        }
                    } else {
                        val averageRating = feedbacks.map { it.rating }.average()
                        val totalReviews = feedbacks.size
                        
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(AppSpacing.medium),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
                        ) {
                            item {
                                RatingSummaryCard(
                                    averageRating = averageRating,
                                    totalReviews = totalReviews,
                                    feedbacks = feedbacks
                                )
                            }
                            
                            item {
                                Text(
                                    text = "Recent Feedback",
                                    color = AppColors.TextPrimary,
                                    fontSize = AppTextSizes.subheading,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = AppSpacing.small)
                                )
                            }

                            items(feedbacks, key = { it.orderId }) { feedback ->
                                FeedbackItemRow(feedback = feedback)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RatingSummaryCard(
    averageRating: Double,
    totalReviews: Int,
    feedbacks: List<Review>
) {
    Surface(
        color = AppColors.BackgroundSecondary,
        shape = AppShapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(AppSpacing.large),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1.2f)) {
                Text(
                    text = String.format(Locale.getDefault(), "%.1f", averageRating),
                    fontSize = AppTextSizes.largeHero,
                    fontWeight = FontWeight.Black,
                    color = AppColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(AppSpacing.xSmall))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val stars = averageRating.toInt()
                    for (i in 1..5) {
                        Icon(
                            imageVector = if (i <= stars) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = null,
                            tint = AppColors.Primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(AppSpacing.small))
                Text(
                    text = "$totalReviews reviews",
                    color = AppColors.TextMuted,
                    fontSize = AppTextSizes.small
                )
            }
            
            Column(
                modifier = Modifier.weight(2f),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xSmall)
            ) {
                for (stars in 5 downTo 1) {
                    val count = feedbacks.count { it.rating == stars }
                    val fraction = if (totalReviews > 0) count.toFloat() / totalReviews else 0f
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
                    ) {
                        Text(text = "$stars ★", color = AppColors.TextMuted, fontSize = AppTextSizes.caption, modifier = Modifier.width(24.dp))
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp),
                            color = AppColors.Primary,
                            trackColor = AppColors.ElevatedSurface,
                            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                        Text(
                            text = count.toString(),
                            color = AppColors.TextMuted,
                            fontSize = AppTextSizes.caption,
                            modifier = Modifier.width(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FeedbackItemRow(feedback: Review) {
    var commentExpanded by rememberSaveable(feedback.orderId) { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = AppColors.BackgroundSecondary),
        shape = AppShapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(AppSpacing.medium)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = feedback.customerName.ifBlank { "Anonymous Customer" },
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = AppTextSizes.body
                )
                
                val sdf = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
                val formattedDate = remember(feedback.createdAt) { sdf.format(Date(feedback.createdAt)) }
                Text(
                    text = formattedDate,
                    color = AppColors.TextMuted,
                    fontSize = AppTextSizes.caption
                )
                if (feedback.comment.isNotBlank()) {
                    CardDetailsToggle(
                        expanded = commentExpanded,
                        onToggle = { commentExpanded = !commentExpanded }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(AppSpacing.small))
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                for (i in 1..5) {
                    Icon(
                        imageVector = if (i <= feedback.rating) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = null,
                        tint = AppColors.Primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            
            if (feedback.comment.isNotBlank()) {
                ExpandableCardDetails(expanded = commentExpanded) {
                    Text(
                        text = feedback.comment,
                        color = AppColors.TextSecondary,
                        fontSize = AppTextSizes.small,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}
