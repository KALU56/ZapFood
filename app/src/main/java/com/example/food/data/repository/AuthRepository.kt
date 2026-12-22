package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.example.food.core.error.ErrorHandler
import com.example.food.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

open class AuthRepository {
    protected open val firestore by lazy { FirebaseFirestore.getInstance() }
    protected open val auth by lazy { FirebaseAuth.getInstance() }

    open suspend fun registerUser(user: User, password: String): Resource<User> {
        return try {
            // Step 1: Create Firebase Auth account — this logs in the new user automatically
            val authResult = auth.createUserWithEmailAndPassword(user.email, password).await()
            val firebaseUid = authResult.user?.uid
                ?: return Resource.Error("Firebase Auth failed: no UID returned")

            // Step 2: Build the Firestore document with the real Firebase UID
            val userToSave = user.copy(userId = firebaseUid)

            // Step 3: Save profile to Firestore
            firestore.collection("users").document(firebaseUid).set(userToSave).await()
            Resource.Success(userToSave)
        } catch (e: Exception) {
            Resource.Error(ErrorHandler.getReadableMessage(e))
        }
    }
}
