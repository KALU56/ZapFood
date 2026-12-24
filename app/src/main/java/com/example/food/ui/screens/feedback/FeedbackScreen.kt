package com.example.food.ui.screens.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.R
import com.example.food.core.util.Resource
import com.example.food.ui.components.OfflineStatusIcon
import com.example.food.ui.viewmodel.FeedbackViewModel
import com.example.food.ui.viewmodel.UserViewModel
import com.example.food.ui.theme.AppSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackScreen(
    orderId: String? = null,
    onNavigateBack: () -> Unit,
    onSubmitSuccess: () -> Unit,
    onAlreadyReviewed: () -> Unit,
    userViewModel: UserViewModel,
    feedbackViewModel: FeedbackViewModel = viewModel()
) {
    val user by userViewModel.user.collectAsState()
    val reviewState by feedbackViewModel.orderReviewState.collectAsState()
    var rating by rememberSaveable(orderId) { mutableStateOf(5) }
    var comment by rememberSaveable(orderId) { mutableStateOf("") }
    var submitState by remember(orderId) { mutableStateOf<Resource<Unit>?>(null) }
    val signInRequiredMessage = stringResource(R.string.feedback_sign_in_required)

    LaunchedEffect(orderId) {
        orderId?.let(feedbackViewModel::checkExistingReview)
    }
    LaunchedEffect(orderId, reviewState) {
        if (orderId != null && reviewState is Resource.Success &&
            (reviewState as Resource.Success).data != null
        ) {
            onAlreadyReviewed()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.feedback_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.feedback_back)
                        )
                    }
                },
                actions = { OfflineStatusIcon() }
            )
        }
    ) { padding ->
        val reviewCheckLoading = orderId != null &&
            (reviewState == null || reviewState is Resource.Loading)
        val reviewAlreadyExists = (reviewState as? Resource.Success)?.data != null
        if (reviewCheckLoading || reviewAlreadyExists) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(AppSpacing.medium),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.small),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (star in 1..5) {
                        IconButton(onClick = { rating = star }) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = stringResource(
                                    R.string.feedback_rating_description,
                                    star
                                ),
                                tint = if (star <= rating) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text(stringResource(R.string.feedback_comment_optional)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5
                )

                if (reviewState is Resource.Error) {
                    Text(
                        text = (reviewState as Resource.Error).message.orEmpty(),
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = {
                        orderId?.let {
                            feedbackViewModel.checkExistingReview(it, forceRefresh = true)
                        }
                    }) {
                        Text(stringResource(R.string.customer_try_again))
                    }
                }
                if (submitState is Resource.Error) {
                    Text(
                        text = (submitState as Resource.Error).message.orEmpty(),
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = {
                        val activeUser = user
                        if (activeUser == null) {
                            submitState = Resource.Error(
                                signInRequiredMessage
                            )
                        } else {
                            submitState = Resource.Loading()
                            feedbackViewModel.submitFeedback(
                                activeUser,
                                rating,
                                comment,
                                orderId
                            ) { result ->
                                submitState = result
                                if (result is Resource.Success) onSubmitSuccess()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = submitState !is Resource.Loading &&
                        reviewState !is Resource.Error && !reviewCheckLoading
                ) {
                    if (submitState is Resource.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(AppSpacing.medium),
                            strokeWidth = AppSpacing.xSmall
                        )
                    } else {
                        Text(stringResource(R.string.feedback_send), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
