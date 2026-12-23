package com.example.food.ui.screens.vendor

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppShapes
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.food.data.model.VendorType
import com.example.food.data.model.ServiceTag
import com.example.food.ui.components.PrimaryButton
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.viewmodel.VendorRegistrationState
import com.example.food.ui.viewmodel.VendorRegistrationViewModel

@Composable
fun VendorRegistrationScreen(
    userId: String,
    onNavigateBack: () -> Unit,
    onRegistrationSuccess: () -> Unit,
    viewModel: VendorRegistrationViewModel = viewModel()
) {
    var currentStep by remember { mutableStateOf(1) }
    val uiState by viewModel.uiState.collectAsState()
    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(uiState) {
        if (uiState is VendorRegistrationState.Success) {
            onRegistrationSuccess()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        TopNavBar(title = "Vendor Registration", onBackClick = onNavigateBack)

        // Step Indicator
        RegistrationStepper(currentStep = currentStep)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(AppSpacing.large)
        ) {
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    if (targetState > initialState) {
                        slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it } + fadeOut()
                    } else {
                        slideInHorizontally { -it } + fadeIn() togetherWith slideOutHorizontally { it } + fadeOut()
                    }
                },
                label = "step_transition"
            ) { step ->
                when (step) {
                    1 -> BasicInfoStep(viewModel)
                    2 -> OperationsStep(viewModel)
                    3 -> VerificationStep(viewModel)
                }
            }
        }

        // Bottom Navigation
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.large),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.medium)
        ) {
            if (currentStep > 1) {
                OutlinedButton(
                    onClick = { currentStep-- },
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = AppShapes.small
                ) {
                    Text("Back")
                }
            }

            PrimaryButton(
                text = if (currentStep == 3) "Submit Application" else "Continue",
                onClick = {
                    if (currentStep < 3) {
                        currentStep++
                    } else {
                        viewModel.register(userId)
                    }
                },
                modifier = Modifier.weight(1f),
                isLoading = uiState is VendorRegistrationState.Loading
            )
        }
    }

    if (uiState is VendorRegistrationState.Error) {
        AlertDialog(
            onDismissRequest = { viewModel.resetState() },
            title = { Text("Registration Error") },
            text = { Text((uiState as VendorRegistrationState.Error).message) },
            confirmButton = {
                TextButton(onClick = { viewModel.resetState() }) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
fun RegistrationStepper(currentStep: Int) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp, vertical = AppSpacing.medium),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepCircle(step = 1, currentStep = currentStep, label = "Business")
        StepperLine(active = currentStep >= 2)
        StepCircle(step = 2, currentStep = currentStep, label = "Operations")
        StepperLine(active = currentStep >= 3)
        StepCircle(step = 3, currentStep = currentStep, label = "Payout")
    }
}

@Composable
fun StepCircle(step: Int, currentStep: Int, label: String) {
    val active = step <= currentStep
    val completed = step < currentStep
    val colorScheme = MaterialTheme.colorScheme

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (active) colorScheme.primary else colorScheme.surfaceVariant)
                .border(2.dp, if (active) colorScheme.primary else colorScheme.outline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (completed) {
                Icon(Icons.Default.Check, contentDescription = null, tint = colorScheme.onPrimary, modifier = Modifier.size(16.dp))
            } else {
                Text(
                    text = step.toString(),
                    color = if (active) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                    fontSize = AppTextSizes.small,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(AppSpacing.xSmall))
        Text(label, fontSize = AppTextSizes.micro, color = if (active) colorScheme.primary else colorScheme.onSurfaceVariant)
    }
}

@Composable
fun RowScope.StepperLine(active: Boolean) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(2.dp)
            .padding(horizontal = AppSpacing.xSmall)
            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
    )
}

@Composable
fun BasicInfoStep(viewModel: VendorRegistrationViewModel) {
    val businessName by viewModel.businessName.collectAsState()
    val businessAddress by viewModel.businessAddress.collectAsState()
    val description by viewModel.description.collectAsState()
    val businessTypes by viewModel.businessTypes.collectAsState()

    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumLarge)) {
        Text("Tell us about your shop", fontSize = AppTextSizes.title, fontWeight = FontWeight.Bold)
        
        OutlinedTextField(
            value = businessName,
            onValueChange = { viewModel.businessName.value = it },
            label = { Text("Shop Name") },
            modifier = Modifier.fillMaxWidth(),
            shape = AppShapes.small,
            singleLine = true
        )

        OutlinedTextField(
            value = businessAddress,
            onValueChange = { viewModel.businessAddress.value = it },
            label = { Text("Shop Location") },
            placeholder = { Text("e.g. Main Gate, Building B, Room 3") },
            modifier = Modifier.fillMaxWidth(),
            shape = AppShapes.small,
            singleLine = true
        )

        Text("Business Categories (Select all that apply)", fontSize = AppTextSizes.small, fontWeight = FontWeight.Medium)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            val chunks = VendorType.values().toList().chunked(2)
            chunks.forEach { rowTypes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
                ) {
                    rowTypes.forEach { type ->
                        val selected = businessTypes.contains(type)
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.toggleBusinessType(type) },
                            label = { Text(type.displayName) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = AppShapes.small
                        )
                    }
                    if (rowTypes.size < 2) Spacer(Modifier.weight(1f))
                }
            }
        }

        OutlinedTextField(
            value = description,
            onValueChange = { viewModel.description.value = it },
            label = { Text("Business Description") },
            modifier = Modifier.fillMaxWidth().height(120.dp),
            shape = AppShapes.small,
            maxLines = 4
        )
    }
}

@Composable
fun OperationsStep(viewModel: VendorRegistrationViewModel) {
    val phone by viewModel.phoneNumber.collectAsState()
    val radius by viewModel.deliveryRadius.collectAsState()
    val selectedTags by viewModel.serviceTags.collectAsState()

    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumLarge)) {
        Text("Operational Details", fontSize = AppTextSizes.title, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = phone,
            onValueChange = { viewModel.phoneNumber.value = it },
            label = { Text("Business Phone Number") },
            modifier = Modifier.fillMaxWidth(),
            shape = AppShapes.small,
            leadingIcon = { Text("+251 ", modifier = Modifier.padding(start = AppSpacing.mediumSmall), fontWeight = FontWeight.Bold) }
        )

        Text("Services Offered", fontSize = AppTextSizes.small, fontWeight = FontWeight.Medium)
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
            ServiceTag.entries.forEach { tag ->
                val selected = selectedTags.contains(tag)
                Surface(
                    onClick = { viewModel.toggleServiceTag(tag) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = AppShapes.small,
                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                ) {
                    Row(
                        modifier = Modifier.padding(AppSpacing.medium),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tag.icon, fontSize = AppTextSizes.title)
                        Spacer(Modifier.width(AppSpacing.medium))
                        Text(
                            text = tag.displayName,
                            modifier = Modifier.weight(1f),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Checkbox(
                            checked = selected,
                            onCheckedChange = { viewModel.toggleServiceTag(tag) },
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }
        }

        Column {
            Text("Delivery Radius: ${radius.toInt()} km", fontSize = AppTextSizes.small, fontWeight = FontWeight.Medium)
            Slider(
                value = radius.toFloat(),
                onValueChange = { viewModel.deliveryRadius.value = it.toDouble() },
                valueRange = 1f..50f,
                steps = 49,
                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
fun VerificationStep(viewModel: VendorRegistrationViewModel) {
    val payAccountType by viewModel.payAccountType.collectAsState()
    val payAccountNumber by viewModel.payAccountNumber.collectAsState()
    val payoutAccountName by viewModel.payoutAccountName.collectAsState()
    val accountTypes = listOf("Telebirr", "CBE Birr", "CBE", "Bank")

    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.mediumLarge)) {
        Text("Payment & Verification", fontSize = AppTextSizes.title, fontWeight = FontWeight.Bold)
        Text(
            "An admin verifies your shop in person before approval. No document upload is required.",
            fontSize = AppTextSizes.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text("Payment Account Type", fontSize = AppTextSizes.small, fontWeight = FontWeight.Medium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            accountTypes.forEach { type ->
                val selected = payAccountType.equals(type, ignoreCase = true)
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.payAccountType.value = type },
                    label = { Text(type, fontSize = AppTextSizes.caption) },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = AppShapes.small
                )
            }
        }

        OutlinedTextField(
            value = payAccountType,
            onValueChange = { viewModel.payAccountType.value = it },
            label = { Text("Payment Account Type") },
            placeholder = { Text("e.g. Telebirr, CBE Birr, CBE") },
            modifier = Modifier.fillMaxWidth(),
            shape = AppShapes.small,
            singleLine = true
        )

        OutlinedTextField(
            value = payAccountNumber,
            onValueChange = { viewModel.payAccountNumber.value = it },
            label = { Text("Payment Account Number") },
            placeholder = { Text("Phone or bank account number") },
            modifier = Modifier.fillMaxWidth(),
            shape = AppShapes.small,
            singleLine = true
        )

        OutlinedTextField(
            value = payoutAccountName,
            onValueChange = { viewModel.payoutAccountName.value = it },
            label = { Text("Account Holder Name") },
            modifier = Modifier.fillMaxWidth(),
            shape = AppShapes.small,
            singleLine = true
        )

    }
}
