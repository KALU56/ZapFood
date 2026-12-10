package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.example.food.data.model.*
import com.example.food.domain.delivery.DeliveryEventType
import com.example.food.domain.delivery.DeliveryNotificationService
import com.example.food.domain.delivery.DeliveryTargetRole
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

sealed class DeliveryException(message: String) : Exception(message) {
    object RequestNotFound : DeliveryException("Delivery request not found.")
    object AlreadyTaken : DeliveryException("This request was already taken by another driver.")
    object DriverBusy : DeliveryException("Driver already has an active delivery.")
    object DriverNotReady : DeliveryException("Driver is not online or ready.")
    object Expired : DeliveryException("This delivery offer has expired.")
}

class FirebaseDeliveryRepository(
    private val deliveryNotificationService: DeliveryNotificationService = DeliveryNotificationService()
) : DeliveryRepository {
    private val db = FirebaseFirestore.getInstance()
    private val orderRepository = OrderRepository()

    override suspend fun createRequest(order: Order): Resource<Unit> {
        return try {
            val req = DeliveryRequest(
                orderId = order.orderId,
                vendorId = order.vendorId,
                vendorName = order.businessName,
                pickupAddress = order.deliveryInfo?.address ?: "",
                pickupLocation = if (order.deliveryInfo?.latitude != null && order.deliveryInfo?.longitude != null)
                    com.google.firebase.firestore.GeoPoint(order.deliveryInfo.latitude, order.deliveryInfo.longitude) else null,
                dropoffArea = order.deliveryInfo?.city ?: "Addis Ababa",
                deliveryFee = order.deliveryFee,
                status = "OPEN",
                createdAt = Timestamp.now()
            )
            db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
                .document(order.orderId)
                .set(req)
                .await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error<Unit>(e.localizedMessage ?: "Failed to create delivery request")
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
            Resource.Error<Unit>(e.localizedMessage ?: "Failed to cancel request")
        }
    }

    override suspend fun offerToDriver(orderId: String, driverId: String, expiresAt: Timestamp?): Resource<Unit> {
        return try {
            db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
                .document(orderId)
                .update(
                    mapOf(
                        "status" to "OFFERED",
                        "offeredToDriverId" to driverId,
                        "expiresAt" to expiresAt
                    )
                )
                .await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error<Unit>(e.localizedMessage ?: "Failed to offer request")
        }
    }

    override fun observeOpenRequests(driverId: String): Flow<Resource<List<DeliveryRequest>>> = callbackFlow {
        trySend(Resource.Loading())
        val listener = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error<List<DeliveryRequest>>(error.localizedMessage ?: "Failed to observe requests"))
                    return@addSnapshotListener
                }
                val now = System.currentTimeMillis()
                val list = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        doc.toObject(DeliveryRequest::class.java)
                    } catch (e: Exception) {
                        null
                    }
                }?.filter { req ->
                    if (req.declinedBy.contains(driverId)) return@filter false
                    if (req.status == "OPEN") return@filter true
                    if (req.status == "OFFERED" && req.offeredToDriverId == driverId) {
                        if (req.expiresAt != null && req.expiresAt.toDate().time < now) {
                            return@filter false
                        }
                        return@filter true
                    }
                    false
                } ?: emptyList()
                trySend(Resource.Success(list))
            }
        awaitClose { listener.remove() }
    }

    override fun observeRequest(orderId: String): Flow<Resource<DeliveryRequest?>> = callbackFlow {
        trySend(Resource.Loading())
        val listener = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
            .document(orderId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error<DeliveryRequest?>(error.localizedMessage ?: "Failed to observe request"))
                    return@addSnapshotListener
                }
                val req = snapshot?.toObject(DeliveryRequest::class.java)
                trySend(Resource.Success(req))
            }
        awaitClose { listener.remove() }
    }

    override suspend fun acceptRequest(orderId: String, driver: Driver): Resource<Unit> {
        return try {
            val reqRef = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS).document(orderId)
            val presRef = db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE).document(driver.uid)
            val orderRef = db.collection("orders").document(orderId)

            var vendorId = ""
            var customerId = ""

            db.runTransaction { tx ->
                val req = tx.get(reqRef).toObject(DeliveryRequest::class.java)
                    ?: throw DeliveryException.RequestNotFound
                val pres = tx.get(presRef).toObject(DriverPresence::class.java)
                    ?: throw DeliveryException.DriverNotReady
                val orderSnap = tx.get(orderRef)

                if (!pres.isOnline) throw DeliveryException.DriverNotReady
                if (pres.currentOrderId != null) throw DeliveryException.DriverBusy
                val offeredToMe = req.status == "OFFERED" && req.offeredToDriverId == driver.uid
                if (req.status != "OPEN" && !offeredToMe) throw DeliveryException.AlreadyTaken
                if (req.status == "OFFERED" && req.expiresAt != null &&
                    req.expiresAt.toDate().time < System.currentTimeMillis()) throw DeliveryException.Expired

                vendorId = req.vendorId
                customerId = orderSnap.getString("customerId") ?: ""

                val now = FieldValue.serverTimestamp()
                tx.update(reqRef, mapOf(
                    "status" to "ACCEPTED",
                    "driverId" to driver.uid,
                    "acceptedAt" to now,
                    "offeredToDriverId" to null
                ))
                tx.update(presRef, mapOf(
                    "currentOrderId" to orderId,
                    "isAvailable" to false,
                    "updatedAt" to now
                ))
                tx.update(orderRef, "deliveryAssignment", mapOf(
                    "driverId" to driver.uid,
                    "driverName" to driver.name,
                    "driverPhone" to driver.phone,
                    "vehicleType" to driver.vehicleType,
                    "status" to "ACCEPTED",
                    "assignedAt" to now
                ))
                null
            }.await()

            deliveryNotificationService.sendEventNotification(
                eventType = DeliveryEventType.DRIVER_ACCEPTED,
                orderId = orderId,
                targetUserId = vendorId,
                driverName = driver.name,
                targetRole = DeliveryTargetRole.VENDOR
            )
            deliveryNotificationService.sendEventNotification(
                eventType = DeliveryEventType.DRIVER_ASSIGNED,
                orderId = orderId,
                targetUserId = customerId,
                driverName = driver.name,
                targetRole = DeliveryTargetRole.CUSTOMER
            )

            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error<Unit>(e.localizedMessage ?: "Failed to accept request")
        }
    }

    override suspend fun declineRequest(orderId: String, driverId: String): Resource<Unit> {
        return try {
            val reqRef = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS).document(orderId)
            db.runTransaction { tx ->
                val req = tx.get(reqRef).toObject(DeliveryRequest::class.java)
                    ?: throw DeliveryException.RequestNotFound
                if (req.offeredToDriverId == driverId) {
                    val updatedDeclinedBy = req.declinedBy + driverId
                    tx.update(reqRef, mapOf(
                        "status" to "OPEN",
                        "offeredToDriverId" to null,
                        "declinedBy" to updatedDeclinedBy
                    ))
                }
                null
            }.await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error<Unit>(e.localizedMessage ?: "Failed to decline request")
        }
    }

    override suspend fun markPickedUp(orderId: String, driverId: String): Resource<Unit> {
        return try {
            val reqRef = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS).document(orderId)
            val orderRef = db.collection("orders").document(orderId)

            var driverName = ""
            var customerId = ""
            db.runTransaction { tx ->
                val req = tx.get(reqRef).toObject(DeliveryRequest::class.java)
                    ?: throw DeliveryException.RequestNotFound
                if (req.driverId != driverId) throw Exception("Unauthorized driver")
                if (req.status != "ACCEPTED") throw Exception("Request must be in ACCEPTED state to pick up")

                val orderSnap = tx.get(orderRef)
                val assignment = orderSnap.get("deliveryAssignment") as? Map<*, *>
                driverName = assignment?.get("driverName") as? String ?: ""
                customerId = orderSnap.getString("customerId") ?: ""

                val now = FieldValue.serverTimestamp()
                tx.update(reqRef, mapOf(
                    "status" to "PICKED_UP",
                    "pickedUpAt" to now
                ))
                tx.update(orderRef, "deliveryAssignment.status", "PICKED_UP")
                tx.update(orderRef, "deliveryAssignment.pickedUpAt", now)
                null
            }.await()

            // Reuse OrderRepository status change to ON_THE_WAY
            orderRepository.updateOrderStatus(
                orderId = orderId,
                status = OrderStatus.ON_THE_WAY,
                actor = "DRIVER",
                actorName = driverName,
                notes = "Driver picked up order"
            )

            deliveryNotificationService.sendEventNotification(
                eventType = DeliveryEventType.PICKED_UP,
                orderId = orderId,
                targetUserId = customerId,
                driverName = driverName,
                targetRole = DeliveryTargetRole.CUSTOMER
            )

            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error<Unit>(e.localizedMessage ?: "Failed to mark picked up")
        }
    }

    override suspend fun markDelivered(orderId: String, driverId: String): Resource<Unit> {
        return try {
            val reqRef = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS).document(orderId)
            val presRef = db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE).document(driverId)
            val driverRef = db.collection(DeliveryConstants.COLLECTION_DRIVERS).document(driverId)
            val orderRef = db.collection("orders").document(orderId)

            var driverName = ""
            var vendorId = ""
            var customerId = ""
            db.runTransaction { tx ->
                val req = tx.get(reqRef).toObject(DeliveryRequest::class.java)
                    ?: throw DeliveryException.RequestNotFound
                if (req.driverId != driverId) throw Exception("Unauthorized driver")
                if (req.status != "PICKED_UP") throw Exception("Request must be in PICKED_UP state to deliver")

                val pres = tx.get(presRef).toObject(DriverPresence::class.java)
                val isOnline = pres?.isOnline ?: false

                val orderSnap = tx.get(orderRef)
                val assignment = orderSnap.get("deliveryAssignment") as? Map<*, *>
                driverName = assignment?.get("driverName") as? String ?: ""
                vendorId = req.vendorId
                customerId = orderSnap.getString("customerId") ?: ""

                val now = FieldValue.serverTimestamp()
                tx.update(reqRef, mapOf(
                    "status" to "DELIVERED",
                    "deliveredAt" to now
                ))
                tx.update(orderRef, "deliveryAssignment.status", "DELIVERED")
                tx.update(orderRef, "deliveryAssignment.deliveredAt", now)

                tx.update(presRef, mapOf(
                    "currentOrderId" to null,
                    "isAvailable" to isOnline,
                    "updatedAt" to now
                ))

                tx.update(driverRef, "totalDeliveries", FieldValue.increment(1))
                null
            }.await()

            // Reuse OrderRepository status change to DELIVERED
            orderRepository.updateOrderStatus(
                orderId = orderId,
                status = OrderStatus.DELIVERED,
                actor = "DRIVER",
                actorName = driverName,
                notes = "Driver delivered order"
            )

            deliveryNotificationService.sendEventNotification(
                eventType = DeliveryEventType.DELIVERED,
                orderId = orderId,
                targetUserId = customerId,
                driverName = driverName,
                targetRole = DeliveryTargetRole.CUSTOMER
            )
            deliveryNotificationService.sendEventNotification(
                eventType = DeliveryEventType.DELIVERED,
                orderId = orderId,
                targetUserId = vendorId,
                driverName = driverName,
                targetRole = DeliveryTargetRole.VENDOR
            )

            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error<Unit>(e.localizedMessage ?: "Failed to mark delivered")
        }
    }

    suspend fun getCustomerContact(orderId: String): Resource<DeliveryContact?> {
        return try {
            val doc = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
                .document(orderId)
                .collection(DeliveryConstants.SUBCOLLECTION_PRIVATE)
                .document(DeliveryConstants.DOCUMENT_CONTACT)
                .get()
                .await()
            val contact = doc.toObject(DeliveryContact::class.java)
            Resource.Success(contact)
        } catch (e: Exception) {
            Resource.Error<DeliveryContact?>(e.localizedMessage ?: "Failed to get customer contact")
        }
    }

    fun observeDriverHistory(driverId: String): Flow<Resource<List<DeliveryRequest>>> = callbackFlow {
        trySend(Resource.Loading())
        val listener = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
            .whereEqualTo("driverId", driverId)
            .whereEqualTo("status", "DELIVERED")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error<List<DeliveryRequest>>(error.localizedMessage ?: "Failed to load history"))
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        doc.toObject(DeliveryRequest::class.java)
                    } catch (e: Exception) {
                        null
                    }
                }?.sortedByDescending { it.deliveredAt?.toDate()?.time ?: 0L } ?: emptyList()
                trySend(Resource.Success(list))
            }
        awaitClose { listener.remove() }
    }
}
