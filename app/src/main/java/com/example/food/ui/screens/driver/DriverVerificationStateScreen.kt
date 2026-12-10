package com.example.food.ui.screens.driver

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DriverVerificationStateScreen(
    status: String,
    onLogout: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF0F0F0F)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val (icon, title, message, color) = when (status.uppercase()) {
                "PENDING", "PENDING_REVIEW" -> Quad(
                    Icons.Default.HourglassEmpty,
                    "Application Pending Approval",
                    "Your driver application has been submitted and is currently under review by the ZapFood Admin team. You will be able to accept deliveries once approved.",
                    Color(0xFFF16B24)
                )
                "SUSPENDED" -> Quad(
                    Icons.Default.Block,
                    "Account Suspended",
                    "Your driver account has been suspended. Please contact ZapFood support for more details.",
                    Color.Red
                )
                "REJECTED" -> Quad(
                    Icons.Default.ErrorOutline,
                    "Application Rejected",
                    "Unfortunately, your driver application was not approved at this time.",
                    Color.Red
                )
                else -> Quad(
                    Icons.Default.Info,
                    "Reviewing Status",
                    "Your account status is being processed.",
                    Color.White
                )
            }

            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(90.dp),
                tint = color
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = Color.Gray,
                lineHeight = 24.sp
            )

            Spacer(modifier = Modifier.height(48.dp))

            Button(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A1A1A)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.Gray)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Log Out", color = Color.White)
            }
        }
    }
}

private data class Quad(
    val icon: ImageVector,
    val title: String,
    val message: String,
    val color: Color
)
