package com.example.food.data.model

import com.google.firebase.Timestamp

data class DriverPresence(
    val uid: String = "",
    val name: String = "",
    val vehicleType: String = "MOTORBIKE",
    val isOnline: Boolean = false,
    val isAvailable: Boolean = false,
    val currentOrderId: String? = null,
    val updatedAt: Timestamp? = null
)
