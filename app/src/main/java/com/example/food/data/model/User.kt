package com.example.food.data.model

import com.google.firebase.firestore.Exclude

enum class UserRole {
    CUSTOMER, VENDOR, ADMIN, DRIVER
}

data class User(
    @get:Exclude val id: String = java.util.UUID.randomUUID().toString(), // Local-only, excluded from Firestore
    val userId: String = "", // Firebase UID — used for all Firestore identity
    val displayName: String? = null,
    val email: String = "",
    val phoneNumber: String = "",
    val photoUrl: String? = null,
    val role: UserRole = UserRole.CUSTOMER,
    val createdAt: Long = System.currentTimeMillis(),
    val lastLogin: Long = 0,
    val isActive: Boolean = true,
    val fcmToken: String? = null,
    val bio: String? = null,
    val gender: String? = null,
    val businessName: String? = null,

    // Role-specific extensions
    val preferences: List<String> = emptyList(), // For Customer
    val dietaryNeeds: List<String> = emptyList(), // For Customer
    val deliveryStatus: String = "none",
    val deliveryGender: String = "",
    val studentId: String = "",
    val nationalId: String = "",
    val department: String = ""
)
