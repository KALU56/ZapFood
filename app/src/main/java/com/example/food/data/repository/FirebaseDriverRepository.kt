package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.example.food.data.model.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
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

    override suspend fun setOnline(uid: String, isOnline: Boolean): Resource<Unit> {
        return try {
            val presenceRef = db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE).document(uid)
            val driverRef = db.collection(DeliveryConstants.COLLECTION_DRIVERS).document(uid)
            db.runTransaction { transaction ->
                val presenceSnapshot = transaction.get(presenceRef)
                val driverSnapshot = transaction.get(driverRef)
                val currentOrderId = presenceSnapshot.getString("currentOrderId")
                val driver = driverSnapshot.toObject(Driver::class.java)
                val existingPresence = presenceSnapshot.toObject(DriverPresence::class.java)
                val data = mutableMapOf<String, Any>(
                    "uid" to uid,
                    "name" to (existingPresence?.name?.takeIf(String::isNotBlank)
                        ?: driver?.name.orEmpty()),
                    "vehicleType" to (existingPresence?.vehicleType?.takeIf(String::isNotBlank)
                        ?: driver?.vehicleType.orEmpty()),
                    "isOnline" to isOnline,
                    "isAvailable" to isDriverAvailable(isOnline, currentOrderId),
                    "updatedAt" to Timestamp.now()
                )
                if (currentOrderId != null) data["currentOrderId"] = currentOrderId
                transaction.set(presenceRef, data, com.google.firebase.firestore.SetOptions.merge())
                null
            }.await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to set online status")
        }
    }

    override suspend fun updateLocation(uid: String, orderId: String?, location: GeoPoint?): Resource<Unit> {
        return try {
            val docRef = db.collection(DeliveryConstants.COLLECTION_DRIVER_LOCATIONS).document(uid)
            val data = DriverLocation(
                uid = uid,
                orderId = orderId,
                location = location,
                updatedAt = Timestamp.now()
            )
            docRef.set(data, com.google.firebase.firestore.SetOptions.merge()).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to update location")
        }
    }

    override fun observePresence(uid: String): Flow<Resource<DriverPresence?>> = callbackFlow {
        trySend(Resource.Loading())
        val listener = db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE)
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(error.localizedMessage ?: "Failed to observe presence"))
                    return@addSnapshotListener
                }
                val presence = snapshot?.toObject(DriverPresence::class.java)
                trySend(Resource.Success(presence))
            }
        awaitClose { listener.remove() }
    }

    override fun observeOnlineDrivers(): Flow<Resource<List<DriverPresence>>> = callbackFlow {
        trySend(Resource.Loading())
        val listener = db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE)
            .whereEqualTo("isOnline", true)
            .whereEqualTo("isAvailable", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(error.localizedMessage ?: "Failed to observe online drivers"))
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { it.toObject(DriverPresence::class.java) } ?: emptyList()
                trySend(Resource.Success(list))
            }
        awaitClose { listener.remove() }
    }
}
