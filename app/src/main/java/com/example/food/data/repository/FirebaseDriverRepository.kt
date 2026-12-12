package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.example.food.data.model.*
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseDriverRepository : DriverRepository {
    private val db = FirebaseFirestore.getInstance()

    override suspend fun createDriver(driver: Driver): Resource<Unit> {
        return try {
            db.collection(DeliveryConstants.COLLECTION_DRIVERS)
                .document(driver.uid)
                .set(driver)
                .await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to create driver")
        }
    }

    override fun observeDriver(uid: String): Flow<Resource<Driver?>> = callbackFlow {
        trySend(Resource.Loading())
        val listener = db.collection(DeliveryConstants.COLLECTION_DRIVERS)
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(error.localizedMessage ?: "Failed to observe driver"))
                    return@addSnapshotListener
                }
                val driver = snapshot?.toObject(Driver::class.java)
                trySend(Resource.Success(driver))
            }
        awaitClose { listener.remove() }
    }
}
