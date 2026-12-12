package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.example.food.data.model.DeliveryContact
import com.example.food.data.model.DeliveryConstants
import com.example.food.data.model.DeliveryRequest
import com.example.food.data.model.Driver
import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

sealed class DeliveryException(message: String) : Exception(message) {
    object RequestNotFound : DeliveryException("Delivery request not found.")
    object AlreadyTaken : DeliveryException("This request was already taken by another student.")
}

class FirebaseDeliveryRepository : DeliveryRepository {
    private val db = FirebaseFirestore.getInstance()
    private val orderRepository = OrderRepository()

    override suspend fun createRequest(order: Order): Resource<Unit> {
        return try {
            val request = DeliveryRequest(
                orderId = order.orderId,
                vendorId = order.vendorId,
                vendorName = order.businessName,
                pickupAddress = order.deliveryInfo?.address ?: "",
                pickupLocation = if (order.deliveryInfo?.latitude != null && order.deliveryInfo.longitude != null) {
                    com.google.firebase.firestore.GeoPoint(
                        order.deliveryInfo.latitude,
                        order.deliveryInfo.longitude
                    )
                } else {
                    null
                },
                dropoffArea = order.deliveryInfo?.city ?: "Debre Berhan",
                deliveryFee = order.deliveryFee,
                status = "OPEN",
                createdAt = Timestamp.now()
            )
            db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
                .document(order.orderId)
                .set(request)
                .await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to create delivery request")
        }
    }

    override suspend fun cancelRequest(orderId: String): Resource<Unit> {
        return try {
            db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
                .document(orderId)
                .update("status", "CANCELLED")
                .await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to cancel request")
        }
    }

    override fun observeOpenRequests(): Flow<Resource<List<DeliveryRequest>>> = callbackFlow {
        trySend(Resource.Loading())
        val listener = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
            .whereEqualTo("status", "OPEN")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(error.localizedMessage ?: "Failed to observe requests"))
                    return@addSnapshotListener
                }
                val requests = snapshot?.documents?.mapNotNull { document ->
                    try {
                        document.toObject(DeliveryRequest::class.java)
                    } catch (e: Exception) {
                        null
                    }
                }.orEmpty()
                trySend(Resource.Success(requests))
            }
        awaitClose { listener.remove() }
    }

    override fun observeActiveRequestForDriver(driverId: String): Flow<Resource<DeliveryRequest?>> = callbackFlow {
        trySend(Resource.Loading())
        val listener = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
            .whereEqualTo("driverId", driverId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(error.localizedMessage ?: "Failed to observe active delivery"))
                    return@addSnapshotListener
                }
                val request = snapshot?.documents?.mapNotNull { document ->
                    try {
                        document.toObject(DeliveryRequest::class.java)
                    } catch (e: Exception) {
                        null
                    }
                }?.firstOrNull { it.status == "ACCEPTED" || it.status == "PICKED_UP" }
                trySend(Resource.Success(request))
            }
        awaitClose { listener.remove() }
    }

    override fun observeRequest(orderId: String): Flow<Resource<DeliveryRequest?>> = callbackFlow {
        trySend(Resource.Loading())
        val listener = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
            .document(orderId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(error.localizedMessage ?: "Failed to observe request"))
                    return@addSnapshotListener
                }
                trySend(Resource.Success(snapshot?.toObject(DeliveryRequest::class.java)))
            }
        awaitClose { listener.remove() }
    }

    override suspend fun acceptRequest(orderId: String, driver: Driver): Resource<Unit> {
        return try {
            val requestRef = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS).document(orderId)
            val orderRef = db.collection("orders").document(orderId)
            db.runTransaction { transaction ->
                val request = transaction.get(requestRef).toObject(DeliveryRequest::class.java)
                    ?: throw DeliveryException.RequestNotFound
                val orderSnapshot = transaction.get(orderRef)
                if (!orderSnapshot.exists()) throw DeliveryException.RequestNotFound
                if (request.status != "OPEN") throw DeliveryException.AlreadyTaken

                val now = FieldValue.serverTimestamp()
                transaction.update(requestRef, mapOf(
                    "status" to "ACCEPTED",
                    "driverId" to driver.uid,
                    "acceptedAt" to now
                ))
                transaction.update(orderRef, "deliveryAssignment", mapOf(
                    "driverId" to driver.uid,
                    "driverName" to driver.name,
                    "driverPhone" to driver.phone,
                    "vehicleType" to driver.vehicleType,
                    "status" to "ACCEPTED",
                    "assignedAt" to now
                ))
                null
            }.await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to accept request")
        }
    }

    override suspend fun markPickedUp(orderId: String, driverId: String): Resource<Unit> {
        return try {
            val requestRef = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS).document(orderId)
            val orderRef = db.collection("orders").document(orderId)
            var driverName = ""
            db.runTransaction { transaction ->
                val request = transaction.get(requestRef).toObject(DeliveryRequest::class.java)
                    ?: throw DeliveryException.RequestNotFound
                if (request.driverId != driverId) throw Exception("Unauthorized student")
                if (request.status != "ACCEPTED") throw Exception("Request must be accepted before pickup")

                val orderSnapshot = transaction.get(orderRef)
                val assignment = orderSnapshot.get("deliveryAssignment") as? Map<*, *>
                driverName = assignment?.get("driverName") as? String ?: ""
                val now = FieldValue.serverTimestamp()
                transaction.update(requestRef, mapOf(
                    "status" to "PICKED_UP",
                    "pickedUpAt" to now
                ))
                transaction.update(orderRef, "deliveryAssignment.status", "PICKED_UP")
                transaction.update(orderRef, "deliveryAssignment.pickedUpAt", now)
                null
            }.await()

            orderRepository.updateOrderStatus(
                orderId = orderId,
                status = OrderStatus.ON_THE_WAY,
                actor = "DRIVER",
                actorName = driverName,
                notes = "Student picked up order"
            )
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to mark picked up")
        }
    }

    override suspend fun markDelivered(orderId: String, driverId: String): Resource<Unit> {
        return try {
            val requestRef = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS).document(orderId)
            val driverRef = db.collection(DeliveryConstants.COLLECTION_DRIVERS).document(driverId)
            val orderRef = db.collection("orders").document(orderId)
            var driverName = ""
            db.runTransaction { transaction ->
                val request = transaction.get(requestRef).toObject(DeliveryRequest::class.java)
                    ?: throw DeliveryException.RequestNotFound
                if (request.driverId != driverId) throw Exception("Unauthorized student")
                if (request.status != "PICKED_UP") throw Exception("Request must be picked up before delivery")

                val orderSnapshot = transaction.get(orderRef)
                val assignment = orderSnapshot.get("deliveryAssignment") as? Map<*, *>
                driverName = assignment?.get("driverName") as? String ?: ""
                val now = FieldValue.serverTimestamp()
                transaction.update(requestRef, mapOf(
                    "status" to "DELIVERED",
                    "deliveredAt" to now
                ))
                transaction.update(orderRef, "deliveryAssignment.status", "DELIVERED")
                transaction.update(orderRef, "deliveryAssignment.deliveredAt", now)
                transaction.update(driverRef, "totalDeliveries", FieldValue.increment(1))
                null
            }.await()

            orderRepository.updateOrderStatus(
                orderId = orderId,
                status = OrderStatus.DELIVERED,
                actor = "DRIVER",
                actorName = driverName,
                notes = "Student delivered order"
            )
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to mark delivered")
        }
    }

    suspend fun getCustomerContact(orderId: String): Resource<DeliveryContact?> {
        return try {
            val document = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
                .document(orderId)
                .collection(DeliveryConstants.SUBCOLLECTION_PRIVATE)
                .document(DeliveryConstants.DOCUMENT_CONTACT)
                .get()
                .await()
            Resource.Success(document.toObject(DeliveryContact::class.java))
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to get customer contact")
        }
    }

    fun observeDriverHistory(driverId: String): Flow<Resource<List<DeliveryRequest>>> = callbackFlow {
        trySend(Resource.Loading())
        val listener = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
            .whereEqualTo("driverId", driverId)
            .whereEqualTo("status", "DELIVERED")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(error.localizedMessage ?: "Failed to load history"))
                    return@addSnapshotListener
                }
                val requests = snapshot?.documents?.mapNotNull { document ->
                    try {
                        document.toObject(DeliveryRequest::class.java)
                    } catch (e: Exception) {
                        null
                    }
                }?.sortedByDescending { it.deliveredAt?.toDate()?.time ?: 0L }.orEmpty()
                trySend(Resource.Success(requests))
            }
        awaitClose { listener.remove() }
    }
}
