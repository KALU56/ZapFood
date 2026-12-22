package com.example.food.data.model

import com.google.firebase.Timestamp

data class Driver(
    val uid: String = "",
    val name: String = "",
    val phone: String = "",
    val vehicleType: String = "MOTORBIKE",
    val plateNumber: String? = null,
    val verificationStatus: String = "PENDING",
    val rating: Double = 0.0,
    val totalDeliveries: Int = 0,
    val createdAt: Timestamp? = null,
    val verifiedAt: Timestamp? = null,
    val verifiedBy: String? = null,
    val rejectionReason: String? = null,
    val suspendedReason: String? = null
)
