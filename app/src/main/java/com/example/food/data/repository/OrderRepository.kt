package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.example.food.core.util.TransferPayment
import com.example.food.data.model.DeliveryContact
import com.example.food.data.model.Order
import com.example.food.data.model.OrderActor
import com.example.food.data.model.OrderStatus
import com.example.food.data.model.OrderStatusHistory
import com.example.food.data.model.OrderStatusTransition
import com.example.food.data.model.OrderTimeline
import com.example.food.data.model.OrderType
import com.example.food.data.model.PaymentStatus
import com.example.food.data.model.PaymentType
import com.example.food.data.model.toSafeOrder
import com.example.food.domain.manager.PricingEngine
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class OrderRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val ordersCollection = firestore.collection("orders")

    suspend fun saveOrder(order: Order, deliveryContact: DeliveryContact? = null): Resource<Unit> {
        return try {
            require(auth.currentUser?.uid == order.customerId) {
                "You can place orders only for your own account."
            }
            require(order.deliveryFee == if (order.type == OrderType.DELIVERY) PricingEngine.DELIVERY_FEE else 0.0) {
                "Delivery fee does not match the order type."
            }
            require(order.total == order.foodTotal + order.deliveryFee) {
                "Order total must equal food total plus delivery fee."
            }
            if (order.type == OrderType.DELIVERY) {
                val contact = requireNotNull(deliveryContact)
                require(
                    contact.phone.isNotBlank() &&
                        (order.dropOffGroup in listOf("MALE_DORM", "FEMALE_DORM") ||
                            contact.room.isBlank()) &&
                        contact.room.length <= 10 &&
                        contact.note.length <= 60
                ) {
                    "Delivery requires a phone number, a dorm-only room up to 10 characters, and a note up to 60 characters."
                }
            }
            if (order.paymentType == PaymentType.TRANSFER) {
                require(order.paymentStatus == PaymentStatus.AWAITING_PAYMENT) {
                    "Transfer orders must start with AWAITING_PAYMENT payment status."
                }
            } else {
                require(order.paymentStatus == PaymentStatus.NOT_REQUIRED) {
                    "Cash orders must use NOT_REQUIRED payment status."
                }
            }

            val batch = firestore.batch()
            val orderRef = ordersCollection.document(order.orderId)
            batch.set(orderRef, order)
            if (order.type == OrderType.DELIVERY) {
                val contact = requireNotNull(deliveryContact)
                val contactFields = mutableMapOf<String, Any>("phone" to contact.phone)
                if (contact.note.isNotBlank()) contactFields["note"] = contact.note
                if (
                    order.dropOffGroup in listOf("MALE_DORM", "FEMALE_DORM") &&
                    contact.room.isNotBlank()
                ) {
                    contactFields["room"] = contact.room
                }
                batch.set(orderRef.collection("private").document("contact"), contactFields)
            }
            batch.commit().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to save order")
        }
    }

    suspend fun getOrderById(orderId: String): Order? =
        try {
            ordersCollection.document(orderId).get().await().toSafeOrder()
        } catch (_: Exception) {
            null
        }

    fun observeOrderTimeline(orderId: String): Flow<Resource<OrderTimeline>> = callbackFlow {
        trySend(Resource.Loading())
        val listener = ordersCollection.document(orderId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Resource.Error(error.localizedMessage ?: "Timeline fetch failed"))
            } else {
                val order = snapshot?.toSafeOrder()
                if (order == null) {
                    trySend(Resource.Error("Order not found"))
                } else {
                    trySend(
                        Resource.Success(
                            OrderTimeline(
                                orderId = order.orderId,
                                history = emptyList<OrderStatusHistory>(),
                                items = order.items,
                                currentStatus = order.status,
                                orderType = order.type,
                                dropOffKey = order.dropOffKey,
                                dropOffGroup = order.dropOffGroup,
                                dineInNote = order.tableNote,
                                paymentType = order.paymentType,
                                paymentStatus = order.paymentStatus,
                                paymentBank = order.paymentBank,
                                paymentRef = order.paymentRef,
                                paymentExtra = order.paymentExtra,
                                total = order.total,
                                customerId = order.customerId,
                                vendorId = order.vendorId,
                                businessName = order.businessName,
                                foodTotal = order.foodTotal,
                                deliveryFee = order.deliveryFee,
                                delivererId = order.delivererId,
                                delivererName = order.delivererName,
                                delivererPhone = order.delivererPhone,
                                pickedUpAt = order.pickedUpAt,
                                arrivedAt = order.arrivedAt,
                                deliveredAt = order.deliveredAt,
                                problemReported = order.problemReported == true
                            )
                        )
                    )
                }
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun getCustomerDeliveryContact(orderId: String): Resource<DeliveryContact?> = try {
        val snapshot = ordersCollection.document(orderId)
            .collection("private").document("contact").get().await()
        Resource.Success(snapshot.toObject(DeliveryContact::class.java))
    } catch (e: Exception) {
        val denied =
            (e as? com.google.firebase.firestore.FirebaseFirestoreException)?.code ==
                com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED
        Resource.Error(
            if (denied) "Delivery contact is available only to the customer for this order."
            else e.localizedMessage ?: "Could not load delivery contact."
        )
    }

    suspend fun reportDeliveryProblem(orderId: String, reason: String?): Resource<Unit> = try {
        val trimmedReason = reason?.trim().orEmpty()
        require(trimmedReason.length <= 100) { "Problem details must be 100 characters or fewer." }
        val updates = mutableMapOf<String, Any>("problemReported" to true)
        if (trimmedReason.isNotEmpty()) updates["problemReason"] = trimmedReason
        ordersCollection.document(orderId).update(updates).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        val denied =
            (e as? com.google.firebase.firestore.FirebaseFirestoreException)?.code ==
                com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED
        Resource.Error(
            if (denied) "A problem can be reported once, after the deliverer arrives."
            else e.localizedMessage ?: "Could not report this problem."
        )
    }

    fun getOrdersForUser(userId: String): Flow<Resource<List<Order>>> = observeOrders("customerId", userId)

    fun getOrdersForVendor(vendorId: String): Flow<Resource<List<Order>>> = observeOrders("vendorId", vendorId)

    private fun observeOrders(field: String, value: String): Flow<Resource<List<Order>>> = callbackFlow {
        if (auth.currentUser?.uid != value) {
            trySend(Resource.Error("You can observe only your own orders."))
            close()
            return@callbackFlow
        }
        trySend(Resource.Loading())
        val listener = ordersCollection.whereEqualTo(field, value).addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Resource.Error(error.localizedMessage ?: "Query failed"))
            } else {
                val orders = snapshot?.documents?.mapNotNull { it.toSafeOrder() }
                    .orEmpty()
                    .sortedByDescending { it.createdAt }
                trySend(Resource.Success(orders))
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun updateOrderStatus(
        orderId: String,
        status: OrderStatus,
        actor: OrderActor
    ): Resource<Unit> = try {
        val orderRef = ordersCollection.document(orderId)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(orderRef)
            require(snapshot.exists()) { "Order not found." }
            val uid = auth.currentUser?.uid ?: error("Sign in before updating an order.")
            val expectedActorId = when (actor) {
                OrderActor.CUSTOMER -> snapshot.getString("customerId")
                OrderActor.VENDOR -> snapshot.getString("vendorId")
                OrderActor.DELIVERER -> snapshot.getString("delivererId")
            }
            require(expectedActorId == uid) { "You are not allowed to update this order." }
            val currentStatus = OrderStatus.valueOf(snapshot.getString("status") ?: error("Order status is missing."))
            val type = OrderType.valueOf(snapshot.getString("type") ?: error("Order type is missing."))
            val paymentType = PaymentType.valueOf(snapshot.getString("paymentType") ?: "CASH")
            val paymentStatus = PaymentStatus.valueOf(snapshot.getString("paymentStatus") ?: "NOT_REQUIRED")
            require(
                OrderStatusTransition.isAllowed(
                    currentStatus,
                    status,
                    actor,
                    type,
                    paymentType,
                    paymentStatus
                )
            ) {
                "Invalid ${actor.name.lowercase()} transition from $currentStatus to $status."
            }
            transaction.update(orderRef, "status", status.name)
            null
        }.await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.localizedMessage ?: "Failed to update order status")
    }

    suspend fun handOverDelivery(orderId: String): Resource<Unit> = try {
        require(auth.currentUser != null) { "Sign in before handing over a delivery." }
        ordersCollection.document(orderId).update(
            mapOf(
                "status" to OrderStatus.PICKED_UP.name,
                "pickedUpAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        val isDenied =
            (e as? com.google.firebase.firestore.FirebaseFirestoreException)?.code ==
                com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED
        Resource.Error(
            if (isDenied) {
                "This delivery is not ready to hand over. Check that it is paid and claimed."
            } else {
                e.localizedMessage ?: "Could not hand over this delivery."
            }
        )
    }

    suspend fun updatePaymentStatus(orderId: String, status: PaymentStatus): Resource<Unit> {
        if (status == PaymentStatus.PAID) {
            return Resource.Error(
                "A payment reference must be recorded atomically before an order can be marked paid."
            )
        }
        if (status == PaymentStatus.FAILED) return rejectTransferPayment(orderId)
        return Resource.Error("Unsupported payment status update.")
    }

    suspend fun markTransferPaymentPaid(orderId: String): Resource<Unit> =
        recordTransferPayment(orderId, method = "manual", expectedReference = null, verifiedAmount = null)

    suspend fun markTransferPaymentVerified(
        orderId: String,
        expectedReference: String,
        verifiedAmount: Double
    ): Resource<Unit> = recordTransferPayment(
        orderId = orderId,
        method = "verify.et",
        expectedReference = expectedReference,
        verifiedAmount = verifiedAmount
    )

    suspend fun paymentReferenceExists(reference: String): Boolean =
        firestore.collection("paymentRefs")
            .document(TransferPayment.normalizeReference(reference))
            .get()
            .await()
            .exists()

    private suspend fun recordTransferPayment(
        orderId: String,
        method: String,
        expectedReference: String?,
        verifiedAmount: Double?
    ): Resource<Unit> = try {
        val uid = auth.currentUser?.uid ?: error("Sign in before checking a payment.")
        val orderRef = ordersCollection.document(orderId)
        firestore.runTransaction { transaction ->
            val orderSnapshot = transaction.get(orderRef)
            require(orderSnapshot.exists()) { "Order not found." }
            require(orderSnapshot.getString("vendorId") == uid) {
                "Only the order's vendor can check this payment."
            }
            require(orderSnapshot.getString("status") in activePaymentStatuses) {
                "Transfer payment can only be checked for an active order."
            }
            require(orderSnapshot.getString("paymentType") == PaymentType.TRANSFER.name) {
                "This order does not use transfer payment."
            }
            require(orderSnapshot.getString("paymentStatus") == PaymentStatus.PENDING_CHECK.name) {
                "This payment is no longer waiting for a check."
            }
            val rawReference = orderSnapshot.getString("paymentRef").orEmpty()
            val reference = TransferPayment.normalizeReference(rawReference)
            require(
                reference.isNotBlank() &&
                    reference == rawReference &&
                    (expectedReference == null || reference == expectedReference)
            ) {
                "The payment reference changed while it was being checked."
            }
            val foodTotal = orderSnapshot.getDouble("foodTotal")
                ?: orderSnapshot.getDouble("total")
                ?: 0.0
            val amountToRecord = verifiedAmount ?: foodTotal
            require(method == "manual" || amountToRecord >= foodTotal) {
                "Verified amount is below the food total."
            }
            val paymentRef = firestore.collection("paymentRefs").document(reference)
            val paymentRefSnapshot = transaction.get(paymentRef)
            require(!paymentRefSnapshot.exists()) {
                "This reference was already used for another order"
            }

            transaction.update(orderRef, "paymentStatus", PaymentStatus.PAID.name)
            transaction.set(
                paymentRef,
                mapOf(
                    "orderId" to orderId,
                    "vendorId" to uid,
                    "amount" to amountToRecord,
                    "method" to method,
                    "verifiedAt" to FieldValue.serverTimestamp()
                )
            )
            null
        }.await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        val message = generateSequence<Throwable>(e) { it.cause }
            .mapNotNull { it.localizedMessage }
            .firstOrNull { it.contains("already used", ignoreCase = true) }
            ?: e.localizedMessage.orEmpty()
        if (message.contains("already used", ignoreCase = true)) {
            Resource.Error("This reference was already used for another order")
        } else {
            Resource.Error(message.ifBlank { "Failed to mark transfer as paid." })
        }
    }

    suspend fun rejectTransferPayment(orderId: String): Resource<Unit> {
        return try {
            val uid = auth.currentUser?.uid ?: error("Sign in before updating payment status.")
            val orderRef = ordersCollection.document(orderId)
            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(orderRef)
                require(snapshot.exists()) { "Order not found." }
                require(snapshot.getString("vendorId") == uid) {
                    "Only the order's vendor can update payment status."
                }
                require(snapshot.getString("status") in activePaymentStatuses) {
                    "Transfer payment can only be rejected for an active order."
                }
                require(snapshot.getString("paymentType") == PaymentType.TRANSFER.name) {
                    "This order does not use transfer payment."
                }
                require(snapshot.getString("paymentStatus") == PaymentStatus.PENDING_CHECK.name) {
                    "This payment is no longer waiting for a check."
                }
                transaction.update(orderRef, "paymentStatus", PaymentStatus.FAILED.name)
                null
            }.await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to reject transfer payment.")
        }
    }

    suspend fun resubmitTransferPayment(
        orderId: String,
        bank: String,
        referenceInput: String,
        extra: String?
    ): Resource<Unit> {
        val validationError = TransferPayment.validate(bank, referenceInput)
        if (validationError != null) return Resource.Error(validationError)
        return try {
            val uid = auth.currentUser?.uid ?: error("Sign in before updating payment details.")
            val reference = TransferPayment.normalizeReference(referenceInput)
            val orderRef = ordersCollection.document(orderId)
            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(orderRef)
                require(snapshot.exists()) { "Order not found." }
                require(snapshot.getString("customerId") == uid) {
                    "Only the customer who placed this order can update payment details."
                }
                require(snapshot.getString("status") in activePaymentStatuses) {
                    "Payment details can only be submitted for an active order."
                }
                require(snapshot.getString("paymentType") == PaymentType.TRANSFER.name) {
                    "This order does not use transfer payment."
                }
                require(snapshot.getString("paymentStatus") in listOf(
                    PaymentStatus.AWAITING_PAYMENT.name,
                    PaymentStatus.INITIATED.name,
                    PaymentStatus.FAILED.name
                )) {
                    "Payment details can only be submitted when awaiting payment or after rejection."
                }
                transaction.update(
                    orderRef,
                    mapOf(
                        "paymentBank" to bank,
                        "paymentRef" to reference,
                        "paymentExtra" to extra?.trim()?.takeIf(String::isNotEmpty),
                        "paymentStatus" to PaymentStatus.PENDING_CHECK.name
                    )
                )
                null
            }.await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to resubmit payment details.")
        }
    }

    private companion object {
        val activePaymentStatuses = listOf(
            OrderStatus.PLACED.name,
            OrderStatus.ACCEPTED.name,
            OrderStatus.PREPARING.name,
            OrderStatus.READY.name
        )
    }
}
