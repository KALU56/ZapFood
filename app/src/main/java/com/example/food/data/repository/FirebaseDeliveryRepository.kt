package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.example.food.data.model.DeliveryContact
import com.example.food.data.model.DeliveryClaimPolicy
import com.example.food.data.model.ActiveDeliveryLimit
import com.example.food.data.model.DeliveryAreaFilterPolicy
import com.example.food.data.model.Order
import com.example.food.data.model.OrderActor
import com.example.food.data.model.OrderStatus
import com.example.food.data.model.OrderStatusTransition
import com.example.food.data.model.OrderType
import com.example.food.data.model.PaymentStatus
import com.example.food.data.model.PaymentType
import com.example.food.data.model.toSafeOrder
import com.google.firebase.firestore.FieldValue
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseDeliveryRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : DeliveryRepoInterface {
    private val orders = db.collection("orders")

    override fun observeOpenDeliveries(): Flow<Resource<List<Order>>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(Resource.Error("Sign in to view open deliveries."))
            close()
            return@callbackFlow
        }
        trySend(Resource.Loading())
        val listener = try {
            val user = db.collection("users").document(uid).get().await()
            val deliveryGender = user.getString("deliveryGender").orEmpty()
            orders
                .whereEqualTo("type", OrderType.DELIVERY.name)
                .whereEqualTo("delivererId", "")
                .whereEqualTo("status", OrderStatus.READY.name)
                .whereEqualTo("paymentStatus", PaymentStatus.PAID.name)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(Resource.Error(error.localizedMessage ?: "Failed to observe open deliveries"))
                    } else {
                        try {
                            val deliveries = snapshot?.documents
                                ?.map { document ->
                                    document.toSafeOrder()
                                }
                                .orEmpty()
                                .let {
                                    DeliveryAreaFilterPolicy.filter(it, uid, deliveryGender)
                                }
                            trySend(Resource.Success(deliveries))
                        } catch (e: Exception) {
                            trySend(Resource.Error(e.localizedMessage ?: "Failed to parse open deliveries"))
                        }
                    }
                }
        } catch (e: Exception) {
            trySend(Resource.Error(e.localizedMessage ?: "Failed to load deliverer profile"))
            close()
            return@callbackFlow
        }
        awaitClose { listener.remove() }
    }

    override fun observeMyCompletedDeliveries(): Flow<Resource<List<Order>>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(Resource.Error("Sign in to view delivery history."))
            close()
            return@callbackFlow
        }
        trySend(Resource.Loading())
        val listener = orders
            .whereEqualTo("delivererId", uid)
            .whereEqualTo("status", OrderStatus.DELIVERED.name)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(error.localizedMessage ?: "Failed to observe delivery history"))
                } else {
                    try {
                        val deliveries = snapshot?.documents
                            ?.map { document ->
                                document.toSafeOrder()
                            }
                            .orEmpty()
                            .sortedBy { it.createdAt }
                        trySend(Resource.Success(deliveries))
                    } catch (e: Exception) {
                        trySend(Resource.Error(e.localizedMessage ?: "Failed to parse delivery history"))
                    }
                }
            }
        awaitClose { listener.remove() }
    }

    override suspend fun claim(orderId: String): Resource<Unit> = try {
        val uid = auth.currentUser?.uid ?: error("Sign in before claiming a delivery.")
        val userRef = db.collection("users").document(uid)
        val orderRef = orders.document(orderId)
        val activeDeliveries = orders
            .whereEqualTo("delivererId", uid)
            .whereIn(
                "status",
                listOf(OrderStatus.READY.name, OrderStatus.PICKED_UP.name)
            )
            .get()
            .await()
            .documents
            .map { it.toSafeOrder() }
        require(ActiveDeliveryLimit.canClaim(activeDeliveries, uid)) {
            "Finish your current delivery first."
        }
        db.runTransaction { transaction ->
            val user = transaction.get(userRef)
            val order = transaction.get(orderRef)
            require(order.exists()) { "Order not found." }
            val orderModel = order.toSafeOrder()
            require(
                DeliveryClaimPolicy.canClaim(
                    orderModel,
                    uid,
                    user.getString("deliveryStatus").orEmpty(),
                    user.getString("deliveryGender").orEmpty()
                )
            ) {
                "This order is not available for you to claim."
            }

            transaction.update(
                orderRef,
                mapOf(
                    "delivererId" to uid,
                    "delivererName" to user.getString("displayName").orEmpty(),
                    "delivererPhone" to user.getString("phoneNumber").orEmpty()
                )
            )
            null
        }.await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.localizedMessage ?: "Failed to claim delivery")
    }

    override suspend fun release(orderId: String): Resource<Unit> = try {
        val uid = auth.currentUser?.uid ?: error("Sign in before releasing a delivery.")
        val orderRef = orders.document(orderId)
        db.runTransaction { transaction ->
            val snapshot = transaction.get(orderRef)
            require(snapshot.exists()) { "Order not found." }
            require(snapshot.getString("delivererId") == uid) { "You have not claimed this delivery." }
            val status = OrderStatus.valueOf(snapshot.getString("status") ?: error("Order status is missing."))
            require(status in listOf(OrderStatus.ACCEPTED, OrderStatus.PREPARING, OrderStatus.READY)) {
                "A delivery cannot be released after pickup."
            }
            transaction.update(
                orderRef,
                mapOf("delivererId" to "", "delivererName" to "", "delivererPhone" to "")
            )
            null
        }.await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.localizedMessage ?: "Failed to release delivery")
    }

    override suspend fun markPickedUp(orderId: String): Resource<Unit> =
        transitionClaimedOrder(orderId, OrderStatus.PICKED_UP, mapOf("pickedUpAt" to FieldValue.serverTimestamp()))

    override suspend fun markArrived(orderId: String): Resource<Unit> = try {
        val uid = auth.currentUser?.uid ?: error("Sign in before updating a delivery.")
        val orderRef = orders.document(orderId)
        db.runTransaction { transaction ->
            val snapshot = transaction.get(orderRef)
            require(snapshot.exists()) { "Order not found." }
            require(snapshot.getString("delivererId") == uid) { "You have not claimed this delivery." }
            transaction.update(orderRef, "arrivedAt", FieldValue.serverTimestamp())
            null
        }.await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.localizedMessage ?: "Failed to mark arrived")
    }

    override suspend fun markDelivered(orderId: String): Resource<Unit> =
        transitionClaimedOrder(orderId, OrderStatus.DELIVERED, mapOf("deliveredAt" to FieldValue.serverTimestamp()))

    private suspend fun transitionClaimedOrder(
        orderId: String,
        nextStatus: OrderStatus,
        extraFields: Map<String, Any> = emptyMap()
    ): Resource<Unit> = try {
        val uid = auth.currentUser?.uid ?: error("Sign in before updating a delivery.")
        val orderRef = orders.document(orderId)
        db.runTransaction { transaction ->
            val snapshot = transaction.get(orderRef)
            require(snapshot.exists()) { "Order not found." }
            require(snapshot.getString("delivererId") == uid) { "You have not claimed this delivery." }
            val status = OrderStatus.valueOf(snapshot.getString("status") ?: error("Order status is missing."))
            val type = OrderType.valueOf(snapshot.getString("type") ?: error("Order type is missing."))
            val paymentType = PaymentType.valueOf(snapshot.getString("paymentType") ?: "CASH")
            val paymentStatus = PaymentStatus.valueOf(snapshot.getString("paymentStatus") ?: "NOT_REQUIRED")
            require(
                OrderStatusTransition.isAllowed(
                    status,
                    nextStatus,
                    OrderActor.DELIVERER,
                    type,
                    paymentType,
                    paymentStatus
                )
            ) { "Invalid deliverer transition from $status to $nextStatus." }
            val updates = mutableMapOf<String, Any>("status" to nextStatus.name)
            updates.putAll(extraFields)
            transaction.update(orderRef, updates)
            null
        }.await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.localizedMessage ?: "Failed to update delivery")
    }

    override fun observeMyActiveDeliveries(): Flow<Resource<List<Order>>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(Resource.Error("Sign in to view your active delivery."))
            close()
            return@callbackFlow
        }
        trySend(Resource.Loading())
        val listener = orders
            .whereEqualTo("delivererId", uid)
            .whereIn(
                "status",
                listOf(OrderStatus.READY.name, OrderStatus.PICKED_UP.name)
            )
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(error.localizedMessage ?: "Failed to observe active delivery"))
                } else {
                    try {
                        val active = snapshot?.documents
                            ?.map { document ->
                                document.toSafeOrder()
                            }
                            ?.filter {
                                it.status in listOf(OrderStatus.READY, OrderStatus.PICKED_UP)
                            }
                            ?.sortedBy { it.createdAt }
                            .orEmpty()
                        trySend(Resource.Success(active))
                    } catch (e: Exception) {
                        trySend(Resource.Error(e.localizedMessage ?: "Failed to parse active delivery"))
                    }
                }
            }
        awaitClose { listener.remove() }
    }

    override suspend fun getCustomerContact(orderId: String): Resource<DeliveryContact?> = try {
        val snapshot = orders.document(orderId).collection("private").document("contact").get().await()
        Resource.Success(snapshot.toObject(DeliveryContact::class.java))
    } catch (e: Exception) {
        Resource.Error(e.localizedMessage ?: "Failed to load customer contact")
    }
}
