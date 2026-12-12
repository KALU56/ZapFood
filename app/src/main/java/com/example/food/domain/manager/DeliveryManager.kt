package com.example.food.domain.manager

import com.example.food.core.util.Resource
import com.example.food.data.model.DeliveryContact
import com.example.food.data.model.DeliveryConstants
import com.example.food.data.model.DeliveryRequest
import com.example.food.data.model.Order
import com.example.food.data.model.PaymentMethod
import com.example.food.data.model.PaymentStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import kotlinx.coroutines.tasks.await

class DeliveryManager {
    private val db = FirebaseFirestore.getInstance()
    private val requestsCollection = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)
    private val vendorsCollection = db.collection("vendors")
    private val ordersCollection = db.collection("orders")

    suspend fun createRequest(order: Order, vendorId: String): Resource<Unit> {
        return try {
            val vendorDoc = vendorsCollection.document(vendorId).get().await()
            val latitude = vendorDoc.getDouble("latitude")
            val longitude = vendorDoc.getDouble("longitude")
            val vendorAddress = vendorDoc.getString("address") ?: order.businessName

            if (order.paymentMethod != PaymentMethod.CASH &&
                (order.paymentStatus == PaymentStatus.FAILED || order.paymentStatus == PaymentStatus.REFUNDED)
            ) {
                return Resource.Error("Order payment is failed or refunded")
            }

            val requestRef = requestsCollection.document(order.orderId)
            val contactRef = requestRef
                .collection(DeliveryConstants.SUBCOLLECTION_PRIVATE)
                .document(DeliveryConstants.DOCUMENT_CONTACT)
            val request = DeliveryRequest(
                orderId = order.orderId,
                vendorId = order.vendorId,
                vendorName = order.businessName,
                pickupAddress = vendorAddress,
                pickupLocation = if (latitude != null && longitude != null) GeoPoint(latitude, longitude) else null,
                dropoffArea = order.deliveryInfo?.address?.takeIf(String::isNotBlank)
                    ?: order.deliveryInfo?.city
                    ?: "Debre Berhan",
                dropoffLocation = if (order.deliveryInfo?.latitude != null && order.deliveryInfo.longitude != null) {
                    GeoPoint(order.deliveryInfo.latitude, order.deliveryInfo.longitude)
                } else {
                    null
                },
                deliveryFee = order.deliveryFee,
                status = "OPEN",
                createdAt = Timestamp.now()
            )
            val contact = DeliveryContact(
                customerName = order.customerName.substringBefore(" "),
                customerPhone = order.customerPhone.ifEmpty { order.deliveryInfo?.contactPhone ?: "" },
                cashToCollect = if (order.paymentMethod == PaymentMethod.CASH) order.totalAmount else null
            )

            db.runTransaction { transaction ->
                val existing = transaction.get(requestRef)
                if (existing.exists()) {
                    val status = existing.getString("status")
                    if (status != "CANCELLED" && status != "EXPIRED") {
                        throw IllegalStateException("A delivery request already exists for this order")
                    }
                }
                transaction.set(requestRef, request)
                transaction.set(contactRef, contact)
                null
            }.await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to create delivery request")
        }
    }

    suspend fun cancelRequest(orderId: String): Resource<Unit> {
        return try {
            val requestRef = requestsCollection.document(orderId)
            val orderRef = ordersCollection.document(orderId)
            db.runTransaction { transaction ->
                val request = transaction.get(requestRef)
                if (!request.exists()) return@runTransaction null
                val status = request.getString("status") ?: "OPEN"
                if (status == "PICKED_UP" || status == "DELIVERED") {
                    throw IllegalStateException("Cannot cancel request after pickup")
                }
                if (status == "ACCEPTED") {
                    transaction.update(orderRef, "deliveryAssignment", null)
                }
                transaction.update(requestRef, "status", "CANCELLED")
                null
            }.await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to cancel request")
        }
    }

    suspend fun cancelRequestForOrder(orderId: String) {
        cancelRequest(orderId)
    }
}
