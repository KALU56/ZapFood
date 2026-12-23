package com.example.food.ui.screens.delivery

import com.example.food.ui.theme.AppSpacing
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.R
import com.example.food.data.model.DeliveryApplicationForm
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.viewmodel.DeliveryApplicationViewModel
import com.example.food.ui.viewmodel.UserViewModel

@Composable
fun DeliveryApplicationScreen(
    userViewModel: UserViewModel,
    onNavigateBack: () -> Unit,
    onOpenDeliveryBoard: () -> Unit,
    applicationViewModel: DeliveryApplicationViewModel = viewModel()
) {
    val user by userViewModel.user.collectAsState()
    val state by applicationViewModel.uiState.collectAsState()
    var studentId by remember(user?.userId) { mutableStateOf(user?.studentId.orEmpty()) }
    var nationalId by remember(user?.userId) { mutableStateOf(user?.nationalId.orEmpty()) }
    var department by remember(user?.userId) { mutableStateOf(user?.department.orEmpty()) }
    var phoneNumber by remember(user?.userId) { mutableStateOf(user?.phoneNumber.orEmpty()) }
    var deliveryGender by remember(user?.userId) { mutableStateOf(user?.deliveryGender.takeIf { !it.isNullOrBlank() } ?: "MALE") }
    val status = user?.deliveryStatus ?: "none"

    Column(modifier = Modifier.fillMaxSize()) {
        TopNavBar(title = stringResource(R.string.delivery_application_title), onBackClick = onNavigateBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(AppSpacing.mediumLarge),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)
        ) {
            when (status) {
                "pending" -> {
                    Text(stringResource(R.string.delivery_apply_pending), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.delivery_application_waiting))
                }
                "approved" -> {
                    Text(stringResource(R.string.delivery_apply_approved), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.delivery_apply_approved_message), style = MaterialTheme.typography.titleLarge)
                    Button(onClick = onOpenDeliveryBoard, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text(stringResource(R.string.delivery_apply_open))
                    }
                }
                else -> {
                    if (status == "rejected") {
                        Text(stringResource(R.string.delivery_apply_rejected), fontWeight = FontWeight.Bold)
                        Text(
                            stringResource(R.string.delivery_apply_rejected_message),
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(stringResource(R.string.delivery_apply_not_applied), fontWeight = FontWeight.Bold)
                        Text(
                            stringResource(R.string.delivery_apply_intro),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = studentId,
                        onValueChange = { studentId = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.delivery_apply_student_id)) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = nationalId,
                        onValueChange = { nationalId = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.delivery_apply_national_id)) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = department,
                        onValueChange = { department = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.delivery_apply_department)) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { phoneNumber = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.delivery_apply_phone)) },
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(AppSpacing.xSmall))
                    Text(stringResource(R.string.delivery_apply_gender), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    androidx.compose.foundation.layout.Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpacing.mediumSmall)) {
                        FilterChip(
                            selected = deliveryGender == "MALE",
                            onClick = { deliveryGender = "MALE" },
                            label = { Text(stringResource(R.string.delivery_apply_male)) },
                            modifier = Modifier.weight(1f).height(56.dp)
                        )
                        FilterChip(
                            selected = deliveryGender == "FEMALE",
                            onClick = { deliveryGender = "FEMALE" },
                            label = { Text(stringResource(R.string.delivery_apply_female)) },
                            modifier = Modifier.weight(1f).height(56.dp)
                        )
                    }

                    if (state.errorMessage != null) {
                        Text(
                            stringResource(R.string.delivery_apply_error),
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            applicationViewModel.submit(
                                userId = user?.userId.orEmpty(),
                                form = DeliveryApplicationForm(
                                    studentId = studentId,
                                    nationalId = nationalId,
                                    department = department,
                                    phoneNumber = phoneNumber,
                                    deliveryGender = deliveryGender
                                )
                            )
                        },
                        enabled = !state.isSubmitting,
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        if (state.isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.height(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                stringResource(
                                    if (status == "rejected") R.string.delivery_apply_again
                                    else R.string.delivery_apply_submit
                                )
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(AppSpacing.small))
        }
    }
}
