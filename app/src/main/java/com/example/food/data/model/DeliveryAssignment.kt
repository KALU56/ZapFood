package com.example.food.data.model

import com.google.firebase.Timestamp

data class DeliveryAssignment(
    val driverId: String? = null,
    val driverName: String? = null,
    val driverPhone: String? = null,
    val vehicleType: String? = null,
    val status: String? = null,
    val assignedAt: Timestamp? = null,
    val pickedUpAt: Timestamp? = null,
    val deliveredAt: Timestamp? = null,
    val estimatedMinutes: Int? = null,
    val estimatedArrivalAt: Timestamp? = null
)
