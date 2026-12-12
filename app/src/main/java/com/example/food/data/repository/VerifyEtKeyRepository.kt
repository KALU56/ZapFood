package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class VerifyEtKeyRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    fun observeKeyExists(vendorId: String): Flow<Resource<Boolean>> = callbackFlow {
        if (auth.currentUser?.uid != vendorId) {
            trySend(Resource.Error("You can access only your own verify.et key."))
            close()
            return@callbackFlow
        }
        val listener = keyDocument(vendorId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Resource.Error(error.localizedMessage ?: "Could not read verify.et key state."))
            } else {
                trySend(Resource.Success(snapshot?.getString("verifyKey").isNullOrBlank().not()))
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun readKey(vendorId: String): Resource<String?> = try {
        require(auth.currentUser?.uid == vendorId) {
            "You can access only your own verify.et key."
        }
        Resource.Success(keyDocument(vendorId).get().await().getString("verifyKey"))
    } catch (e: Exception) {
        Resource.Error(e.localizedMessage ?: "Could not read verify.et key.")
    }

    suspend fun saveKey(vendorId: String, key: String): Resource<Unit> = try {
        require(auth.currentUser?.uid == vendorId) {
            "You can save only your own verify.et key."
        }
        val trimmedKey = key.trim()
        require(trimmedKey.isNotEmpty()) { "Enter a verify.et API key." }
        keyDocument(vendorId).set(mapOf("verifyKey" to trimmedKey)).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.localizedMessage ?: "Could not save verify.et key.")
    }

    suspend fun removeKey(vendorId: String): Resource<Unit> = try {
        require(auth.currentUser?.uid == vendorId) {
            "You can remove only your own verify.et key."
        }
        keyDocument(vendorId).delete().await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.localizedMessage ?: "Could not remove verify.et key.")
    }

    private fun keyDocument(vendorId: String) =
        firestore.collection("vendors").document(vendorId)
            .collection("private").document("keys")
}
