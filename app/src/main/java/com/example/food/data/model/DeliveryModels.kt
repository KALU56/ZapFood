package com.example.food.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint

object DeliveryConstants {
    const val COLLECTION_DRIVERS = "drivers"
    const val COLLECTION_DRIVER_PRESENCE = "driver_presence"
    const val COLLECTION_DRIVER_LOCATIONS = "driver_locations"
    const val COLLECTION_DELIVERY_REQUESTS = "delivery_requests"

    const val SUBCOLLECTION_PRIVATE = "private"
    const val DOCUMENT_CONTACT = "contact"
}

internal fun isDriverAvailable(isOnline: Boolean, currentOrderId: String?): Boolean =
    isOnline && currentOrderId.isNullOrBlank()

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

data class DriverPresence(
    val uid: String = "",
    val name: String = "",
    val vehicleType: String = "MOTORBIKE",
    val isOnline: Boolean = false,
    val isAvailable: Boolean = false,
    val currentOrderId: String? = null,
    val updatedAt: Timestamp? = null
)

data class DriverLocation(
    val uid: String = "",
    val orderId: String? = null,
    val location: GeoPoint? = null,
    val updatedAt: Timestamp? = null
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
    val offeredToDriverId: String? = null,
    val driverId: String? = null,
    val createdAt: Timestamp? = null,
    val acceptedAt: Timestamp? = null,
    val pickedUpAt: Timestamp? = null,
    val deliveredAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    val declinedBy: List<String> = emptyList()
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
