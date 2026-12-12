package com.example.food.domain.usecase

import com.example.food.core.util.Resource
import com.example.food.core.util.Validator
import com.example.food.data.model.User
import com.example.food.data.model.UserRole
import com.example.food.data.repository.UserRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await

class ProfileUseCase(
    private val userRepository: UserRepository = UserRepository()
) {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    suspend fun updateProfile(user: User): Flow<Resource<Unit>> = flow {
        emit(Resource.Loading())
        if (auth.currentUser?.uid != user.userId) {
            emit(Resource.Error("You can update only your own profile."))
            return@flow
        }
        
        val sanitizedDisplayName = Validator.sanitizeInput(user.displayName ?: "")
        
        try {
            firestore.collection("users").document(user.userId).update(
                mapOf(
                    "displayName" to sanitizedDisplayName,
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
            emit(Resource.Success(Unit))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "Profile update failed"))
        }
    }

    suspend fun updateCustomerPreferences(userId: String, preferences: List<String>, dietaryNeeds: List<String>): Flow<Resource<Unit>> = flow {
        emit(Resource.Loading())
        if (auth.currentUser?.uid != userId) {
            emit(Resource.Error("You can update only your own preferences."))
            return@flow
        }

        try {
            // No strict role check here as any user can have preferences, 
            // but we ensure it's their own record.
            firestore.collection("users").document(userId).update(
                mapOf(
                    "preferences" to preferences,
                    "dietaryNeeds" to dietaryNeeds
                )
            ).await()
            emit(Resource.Success(Unit))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "Update failed"))
        }
    }

    suspend fun updateVendorBusinessInfo(userId: String, cuisineType: String, address: String): Flow<Resource<Unit>> = flow {
        emit(Resource.Loading())
        if (auth.currentUser?.uid != userId) {
            emit(Resource.Error("You can update only your own vendor profile."))
            return@flow
        }

        try {
            // Fetch current user to verify role SECURELY
            val currentUserDoc = firestore.collection("users").document(userId).get().await()
            val currentUser = currentUserDoc.toObject(User::class.java)
            
            if (currentUser == null || currentUser.role != UserRole.VENDOR) {
                emit(Resource.Error("Unauthorized: Vendor role required"))
                return@flow
            }

            firestore.collection("vendors").document(userId).update(
                mapOf(
                    "cuisineType" to cuisineType,
                    "businessAddress" to address
                )
            ).await()
            emit(Resource.Success(Unit))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "Update failed"))
        }
    }
}
