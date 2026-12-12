package com.example.food.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint

object DeliveryConstants {
    const val COLLECTION_DRIVERS = "drivers"
    const val COLLECTION_DELIVERY_REQUESTS = "delivery_requests"

    const val SUBCOLLECTION_PRIVATE = "private"
    const val DOCUMENT_CONTACT = "contact"
}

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
    val driverId: String? = null,
    val createdAt: Timestamp? = null,
    val acceptedAt: Timestamp? = null,
    val pickedUpAt: Timestamp? = null,
    val deliveredAt: Timestamp? = null,
)

data class DeliveryContact(
    val customerName: String = "",
    val customerPhone: String = "",
    val cashToCollect: Double? = null
)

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
