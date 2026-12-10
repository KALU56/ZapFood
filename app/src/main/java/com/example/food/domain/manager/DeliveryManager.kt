package com.example.food.domain.manager

import com.example.food.core.util.Resource
import com.example.food.data.model.*
import com.example.food.domain.delivery.DeliveryEventType
import com.example.food.domain.delivery.DeliveryNotificationService
import com.example.food.domain.delivery.DeliveryTargetRole
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import kotlinx.coroutines.tasks.await
import java.util.*

class DeliveryManager(
    private val deliveryNotificationService: DeliveryNotificationService = DeliveryNotificationService()
) {
    private val db = FirebaseFirestore.getInstance()
    private val requestsCollection = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
    private val vendorsCollection = db.collection("vendors")
    private val ordersCollection = db.collection("orders")
    private val presenceCollection = db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE)

    companion object {
        const val OFFER_TIMEOUT_SECONDS = 120L
    }

    suspend fun createRequest(order: Order, vendorId: String): Resource<Unit> {
        return try {
            val vendorDoc = vendorsCollection.document(vendorId).get().await()
            val lat = vendorDoc.getDouble("latitude")
            val lon = vendorDoc.getDouble("longitude")
            val vendorAddress = vendorDoc.getString("address") ?: order.businessName

            if (lat == null || lon == null) {
                return Resource.Error("Set your restaurant location first")
            }

            if (order.paymentMethod != PaymentMethod.CASH) {
                if (order.paymentStatus == PaymentStatus.FAILED ||
                    order.paymentStatus == PaymentStatus.REFUNDED) {
                    return Resource.Error("Order payment is failed or refunded")
                }
            }

            val reqRef = requestsCollection.document(order.orderId)
            val contactRef = reqRef.collection(DeliveryConstants.SUBCOLLECTION_PRIVATE).document(DeliveryConstants.DOCUMENT_CONTACT)

            db.runTransaction { tx ->
                val existingSnap = tx.get(reqRef)
                if (existingSnap.exists()) {
                    val status = existingSnap.getString("status")
                    if (status != null && status != "CANCELLED" && status != "EXPIRED") {
                        throw Exception("A delivery request already exists for this order")
                    }
                }

                val now = Timestamp.now()
                val requestData = DeliveryRequest(
                    orderId = order.orderId,
                    vendorId = order.vendorId,
                    vendorName = order.businessName,
                    pickupAddress = vendorAddress,
                    pickupLocation = GeoPoint(lat, lon),
                    dropoffArea = order.deliveryInfo?.city ?: "Addis Ababa",
                    dropoffLocation = if (order.deliveryInfo?.latitude != null && order.deliveryInfo?.longitude != null)
                        GeoPoint(order.deliveryInfo.latitude, order.deliveryInfo.longitude) else null,
                    deliveryFee = order.deliveryFee,
                    status = "OPEN",
                    createdAt = now,
                    declinedBy = emptyList()
                )

                val contactData = DeliveryContact(
                    customerName = order.customerName.substringBefore(" "),
                    customerPhone = order.customerPhone.ifEmpty { order.deliveryInfo?.contactPhone ?: "" },
                    cashToCollect = if (order.paymentMethod == PaymentMethod.CASH) order.totalAmount else null
                )

                tx.set(reqRef, requestData)
                tx.set(contactRef, contactData)
                null
            }.await()

            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to create delivery request")
        }
    }

    suspend fun offerToDriver(orderId: String, driverId: String): Resource<Unit> {
        return try {
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + OFFER_TIMEOUT_SECONDS * 1000))
            requestsCollection.document(orderId).update(
                mapOf(
                    "status" to "OFFERED",
                    "offeredToDriverId" to driverId,
                    "expiresAt" to expiresAt
                )
            ).await()
            deliveryNotificationService.sendEventNotification(
                eventType = DeliveryEventType.OFFERED_TO_DRIVER,
                orderId = orderId,
                targetUserId = driverId,
                targetRole = DeliveryTargetRole.DRIVER
            )
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to offer request to driver")
        }
    }

    suspend fun openToAll(orderId: String): Resource<Unit> {
        return try {
            requestsCollection.document(orderId).update(
                mapOf(
                    "status" to "OPEN",
                    "offeredToDriverId" to null,
                    "expiresAt" to null
                )
            ).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to open request to all")
        }
    }

    suspend fun cancelRequest(orderId: String): Resource<Unit> {
        return try {
            val reqRef = requestsCollection.document(orderId)
            val orderRef = ordersCollection.document(orderId)
            var assignedDriverId: String? = null

            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                if (!reqSnap.exists()) return@runTransaction

                val status = reqSnap.getString("status") ?: "OPEN"
                if (status == "PICKED_UP" || status == "DELIVERED") {
                    throw Exception("Cannot cancel request after pickup")
                }

                val driverId = reqSnap.getString("driverId")

                if (status == "ACCEPTED" && !driverId.isNullOrEmpty()) {
                    assignedDriverId = driverId
                    val presRef = presenceCollection.document(driverId)
                    val presSnap = tx.get(presRef)
                    val isOnline = presSnap.getBoolean("isOnline") ?: false

                    tx.update(orderRef, "deliveryAssignment", null)
                    tx.update(presRef, mapOf(
                        "currentOrderId" to null,
                        "isAvailable" to isOnline,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }

                tx.update(reqRef, mapOf(
                    "status" to "CANCELLED",
                    "offeredToDriverId" to null
                ))
                null
            }.await()

            assignedDriverId?.let { driverUid ->
                deliveryNotificationService.sendEventNotification(
                    eventType = DeliveryEventType.REQUEST_CANCELLED,
                    orderId = orderId,
                    targetUserId = driverUid,
                    targetRole = DeliveryTargetRole.DRIVER
                )
            }

            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to cancel request")
        }
    }

    suspend fun notifyNoDriverAnswered(orderId: String, vendorId: String) {
        deliveryNotificationService.sendEventNotification(
            eventType = DeliveryEventType.NO_DRIVER_ANSWERED,
            orderId = orderId,
            targetUserId = vendorId,
            targetRole = DeliveryTargetRole.VENDOR
        )
    }

    suspend fun cancelRequestForOrder(orderId: String) {
        try {
            cancelRequest(orderId)
        } catch (e: Exception) {
            // ignore
        }
    }
}
