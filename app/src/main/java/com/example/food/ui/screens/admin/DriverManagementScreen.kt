package com.example.food.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.core.util.Resource
import com.example.food.data.model.*
import com.example.food.domain.usecase.VendorAction
import com.example.food.ui.viewmodel.AdminViewModel
import kotlinx.coroutines.launch

@Composable
fun DriverManagementScreen(
    viewModel: AdminViewModel = viewModel()
) {
    val driversState by viewModel.driversState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.fetchDrivers()
    }

    Scaffold(
        containerColor = Color(0xFF0A0A0A),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(color = Color(0xFF0A0A0A)) {
                Text(
                    text = "Driver Management",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "Driver Applications & Fleet",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(16.dp))

                when (driversState) {
                    is Resource.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Color(0xFFF16B24))
                        }
                    }
                    is Resource.Error -> {
                        Text(text = (driversState as Resource.Error).message ?: "Error loading drivers", color = Color.Red)
                    }
                    is Resource.Success -> {
                        val drivers = (driversState as Resource.Success).data ?: emptyList()
                        if (drivers.isEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text("No drivers found", color = Color.Gray)
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                items(drivers) { driver ->
                                    DriverApprovalCard(
                                        driver = driver,
                                        onAction = { action ->
                                            viewModel.updateDriverStatus(driver.uid, action) { result ->
                                                val message = when (result) {
                                                    is Resource.Success -> if (action == VendorAction.APPROVE) {
                                                        "Driver access synced."
                                                    } else {
                                                        "Driver status updated."
                                                    }
                                                    is Resource.Error -> result.message ?: "Failed to update driver access."
                                                    is Resource.Loading -> "Updating driver access..."
                                                }
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(message)
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DriverApprovalCard(
    driver: Driver,
    onAction: (VendorAction) -> Unit
) {
    val status = driver.verificationStatus.uppercase()
    val isApproved = status == "APPROVED" || status == "ACTIVE"
    val isSuspended = status == "SUSPENDED"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF1A1A1A)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocalShipping, contentDescription = null, tint = Color(0xFFF16B24), modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(text = driver.name.ifEmpty { "Driver" }, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(text = "Phone: ${driver.phone.ifEmpty { "N/A" }} • Vehicle: ${driver.vehicleType}", fontSize = 12.sp, color = Color.Gray)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when {
                        isApproved -> Color(0xFF4CAF50).copy(alpha = 0.2f)
                        isSuspended -> Color.Red.copy(alpha = 0.2f)
                        else -> Color(0xFFFFA000).copy(alpha = 0.2f)
                    }
                ) {
                    Text(
                        text = status,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = when {
                            isApproved -> Color(0xFF4CAF50)
                            isSuspended -> Color.Red
                            else -> Color(0xFFFFA000)
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isApproved) {
                    Button(
                        onClick = { onAction(VendorAction.APPROVE) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Approve")
                    }
                }

                if (!isSuspended && !isApproved) {
                    OutlinedButton(
                        onClick = { onAction(VendorAction.REJECT) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.Red),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reject")
                    }
                }

                if (isApproved) {
                    OutlinedButton(
                        onClick = { onAction(VendorAction.APPROVE) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF4CAF50)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF4CAF50)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Sync Access")
                    }

                    OutlinedButton(
                        onClick = { onAction(VendorAction.SUSPEND) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.Red),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Suspend")
                    }
                }
            }
        }
    }
}
