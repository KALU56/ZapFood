package com.example.food.data.repository

import com.example.food.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

import kotlinx.coroutines.tasks.await

class UserProfileRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val usersCollection = firestore.collection("users")

    suspend fun updateProfile(user: User) {
        requireOwner(user.userId)
        usersCollection.document(user.userId).update(
            mapOf(
                "displayName" to user.displayName,
                "email" to user.email,
                "phoneNumber" to user.phoneNumber,
                "photoUrl" to user.photoUrl,
                "lastLogin" to user.lastLogin,
                "bio" to user.bio,
                "gender" to user.gender,
                "businessName" to user.businessName,
                "preferences" to user.preferences,
                "dietaryNeeds" to user.dietaryNeeds
            )
        ).await()
    }

    private fun requireOwner(userId: String) {
        require(auth.currentUser?.uid == userId) {
            "You can update only your own profile."
        }
    }
}
