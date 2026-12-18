package com.example.food.ui.screens.delivery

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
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
        TopNavBar(title = "Student Delivery", onBackClick = onNavigateBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (status) {
                "pending" -> {
                    Text("Status: pending", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Waiting for admin approval")
                }
                "approved" -> {
                    Text("Status: approved", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Your delivery application is approved.", style = MaterialTheme.typography.titleLarge)
                    Button(onClick = onOpenDeliveryBoard, modifier = Modifier.fillMaxWidth()) {
                        Text("Open Delivery")
                    }
                }
                else -> {
                    if (status == "rejected") {
                        Text("Status: rejected", fontWeight = FontWeight.Bold)
                        Text(
                            "Your application was not approved. Update your details and apply again.",
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text("Status: not applied", fontWeight = FontWeight.Bold)
                        Text(
                            "Apply to deliver student orders on campus.",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = studentId,
                        onValueChange = { studentId = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Student ID") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = nationalId,
                        onValueChange = { nationalId = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("National ID") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = department,
                        onValueChange = { department = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Department") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { phoneNumber = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Phone number") },
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Delivery Gender (Required for dorm assignments)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    androidx.compose.foundation.layout.Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        androidx.compose.material3.FilterChip(
                            selected = deliveryGender == "MALE",
                            onClick = { deliveryGender = "MALE" },
                            label = { Text("Male") },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                        androidx.compose.material3.FilterChip(
                            selected = deliveryGender == "FEMALE",
                            onClick = { deliveryGender = "FEMALE" },
                            label = { Text("Female") },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }

                    state.errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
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
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.isSubmitting) {
                            CircularProgressIndicator()
                        } else {
                            Text(if (status == "rejected") "Apply again" else "Submit application")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
