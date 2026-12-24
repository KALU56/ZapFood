package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.example.food.data.model.Review
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ReviewRepository {
    private val firestore by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val reviewsCollection by lazy { firestore.collection("reviews") }

    suspend fun saveReview(review: Review): Resource<Unit> {
        if (auth.currentUser?.uid != review.customerId) {
            return Resource.Error("You can submit reviews only for your own account.")
        }
        return try {
            reviewsCollection.document(review.orderId).set(review).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to save review")
        }
    }

    suspend fun getReviewByOrderId(orderId: String): Resource<Review?> = try {
        val snapshot = reviewsCollection.document(orderId).get().await()
        Resource.Success(snapshot.toObject(Review::class.java))
    } catch (e: Exception) {
        Resource.Error(e.localizedMessage ?: "Failed to fetch order review")
    }

    fun getVendorReviews(vendorId: String): Flow<Resource<List<Review>>> = callbackFlow {
        trySend(Resource.Loading())
        val listener = reviewsCollection
            .whereEqualTo("vendorId", vendorId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(error.localizedMessage ?: "Failed to fetch reviews"))
                    return@addSnapshotListener
                }
                val reviews = snapshot?.documents
                    ?.mapNotNull { it.toObject(Review::class.java) }
                    ?.sortedByDescending { it.createdAt }
                    ?: emptyList()
                trySend(Resource.Success(reviews))
            }
        awaitClose { listener.remove() }
    }
}
