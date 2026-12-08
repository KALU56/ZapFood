package com.example.food.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint

data class DriverLocation(
    val uid: String = "",
    val orderId: String? = null,
    val location: GeoPoint? = null,
    val updatedAt: Timestamp? = null
)
