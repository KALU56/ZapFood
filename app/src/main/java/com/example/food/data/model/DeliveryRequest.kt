package com.example.food.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint

data class DeliveryRequest(
    val orderId: String = "",
    val vendorId: String = "",
    val vendorName: String = "",
    val pickupAddress: String = "",
    val pickupLocation: GeoPoint? = null,
    val dropoffArea: String = "",
    val dropoffLocation: GeoPoint? = null,
    val deliveryFee: Double = 0.0,
    val status: String = "OPEN",
    val offeredToDriverId: String? = null,
    val driverId: String? = null,
    val createdAt: Timestamp? = null,
    val acceptedAt: Timestamp? = null,
    val pickedUpAt: Timestamp? = null,
    val deliveredAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    val declinedBy: List<String> = emptyList()
)
