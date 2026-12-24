package com.example.food.ui.screens.vendor.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.food.data.model.Order
import com.example.food.data.model.Vendor
import com.example.food.domain.util.VendorFeeCalculator
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale

@Composable
fun VendorPlatformFeeCard(
    vendor: Vendor,
    orders: List<Order>
) {
    val db = remember { FirebaseFirestore.getInstance() }
    var feeRate by remember { mutableDoubleStateOf(0.02) }
    var accountType by remember { mutableStateOf("Telebirr") }
    var accountNumber by remember { mutableStateOf("") }
    var accountName by remember { mutableStateOf("") }
    var feeStatus by remember { mutableStateOf<String?>(null) }
    var hasInvoice by remember { mutableStateOf(false) }
    var paymentRef by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val cycle = remember(orders, vendor.approvedAt, vendor.createdAt, feeRate) {
        VendorFeeCalculator.calculate(orders, vendor.approvedAt, vendor.createdAt, feeRate)
    }
    val feeDocId = "${vendor.id}_${cycle.cycleIndex}"

    DisposableEffect(feeDocId) {
        val billingReg = db.collection("system_config").document("billing")
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    feeRate = snap.getDouble("feeRate") ?: 0.02
                    accountType = snap.getString("accountType").orEmpty().ifBlank { "Telebirr" }
                    accountNumber = snap.getString("accountNumber").orEmpty()
                    accountName = snap.getString("accountName").orEmpty()
                }
            }
        val feeReg = db.collection("vendor_fees").document(feeDocId)
            .addSnapshotListener { snap, _ ->
                hasInvoice = snap != null && snap.exists()
                feeStatus = if (hasInvoice) snap?.getString("status") ?: "UNPAID" else null
            }
        onDispose {
            billingReg.remove()
            feeReg.remove()
        }
    }

    val ratePct = ((feeRate * 10000).toInt() / 100.0).let {
        if (it % 1.0 == 0.0) "${it.toInt()}%" else "$it%"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppColors.BackgroundSecondary,
        shape = AppShapes.medium,
        border = BorderStroke(1.dp, AppColors.Primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(AppSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Platform Fee ($ratePct)",
                    color = AppColors.TextPrimary,
                    fontSize = AppTextSizes.subheading,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${cycle.daysRemaining}d left",
                    color = AppColors.Primary,
                    fontSize = AppTextSizes.small,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("30-Day Sales", color = AppColors.TextMuted, fontSize = AppTextSizes.micro)
                    Text(
                        String.format(Locale.getDefault(), "ETB %.2f", cycle.totalSales),
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Calculated Fee ($ratePct)", color = AppColors.TextMuted, fontSize = AppTextSizes.micro)
                    Text(
                        String.format(Locale.getDefault(), "ETB %.2f", cycle.feeAmount),
                        color = AppColors.Primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (accountNumber.isNotBlank()) {
                Text(
                    text = "Send to $accountType: $accountNumber (${accountName.ifBlank { "ZapFood Admin" }})",
                    color = AppColors.TextSecondary,
                    fontSize = AppTextSizes.small
                )
            }

            if (hasInvoice && feeStatus != null) {
                Text(
                    text = "Status: $feeStatus",
                    color = when (feeStatus) {
                        "PAID" -> AppColors.Success
                        "REJECTED" -> AppColors.Error
                        else -> AppColors.TextSecondary
                    },
                    fontSize = AppTextSizes.small,
                    fontWeight = FontWeight.SemiBold
                )

                if (feeStatus == "UNPAID" || feeStatus == "REJECTED") {
                    OutlinedTextField(
                        value = paymentRef,
                        onValueChange = { paymentRef = it; feedback = null },
                        label = { Text("Transaction reference") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val ref = paymentRef.trim()
                            if (ref.isEmpty()) {
                                feedback = "Enter the transaction reference."
                                return@Button
                            }
                            submitting = true
                            db.collection("vendor_fees").document(feeDocId)
                                .update(
                                    mapOf(
                                        "paymentRef" to ref,
                                        "status" to "PENDING_CHECK",
                                        "submittedAt" to System.currentTimeMillis()
                                    )
                                )
                                .addOnSuccessListener {
                                    submitting = false
                                    paymentRef = ""
                                    feedback = "Submitted for admin verification."
                                }
                                .addOnFailureListener { e ->
                                    submitting = false
                                    feedback = e.localizedMessage ?: "Failed to submit reference."
                                }
                        },
                        enabled = !submitting,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (submitting) "Submitting..." else "Submit Fee Reference")
                    }
                }
            }

            feedback?.let {
                Text(it, color = AppColors.TextSecondary, fontSize = AppTextSizes.micro)
            }
        }
    }
}
