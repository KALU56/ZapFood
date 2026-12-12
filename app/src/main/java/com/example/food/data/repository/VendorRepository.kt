package com.example.food.data.repository

import android.util.Log
import com.example.food.core.util.Resource
import com.example.food.data.model.Vendor
import com.example.food.data.model.VendorType
import com.example.food.data.model.ServiceTag
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Singleton

@Singleton
class VendorRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val vendorsCollection = firestore.collection("vendors")

    suspend fun registerVendor(vendor: Vendor): Boolean {
        return try {
            require(auth.currentUser?.uid == vendor.userId) {
                "You can register only your own vendor profile."
            }
            // Use userId as the document ID to prevent duplicates
            vendorsCollection.document(vendor.userId).set(vendor).await()
            true
        } catch (e: Exception) {
            Log.e("VendorRepository", "Error registering vendor: ${e.message}")
            false
        }
    }

    suspend fun getVendorByUserId(userId: String): Vendor? {
        return try {
            vendorsCollection.document(userId).get().await()
                .toObject(Vendor::class.java)
                ?.copy(id = userId)
        } catch (e: Exception) {
            Log.e("VendorRepository", "Error fetching vendor by userId: ${e.message}")
            null
        }
    }

    /** Real-time listener — emits every time the vendor doc changes in Firestore */
    fun listenToVendorByUserId(userId: String): kotlinx.coroutines.flow.Flow<Vendor?> = callbackFlow {
        val listener = vendorsCollection
            .document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("VendorRepository", "Vendor listener error: ${error.message}")
                    trySend(null)
                    return@addSnapshotListener
                }
                val vendor = snapshot?.takeIf { it.exists() }?.let { doc ->
                    try { 
                        doc.toObject(Vendor::class.java)?.copy(id = doc.id) 
                    } catch (e: Exception) { null }
                }
                trySend(vendor)
            }
        awaitClose { listener.remove() }
    }

    suspend fun getVendorById(vendorId: String): Vendor? {
        return try {
            vendorsCollection.document(vendorId).get().await()
                .toObject(Vendor::class.java)
                ?.copy(id = vendorId)
        } catch (e: Exception) {
            Log.e("VendorRepository", "Error fetching vendor by id: ${e.message}")
            null
        }
    }

    suspend fun updatePaymentAccount(
        vendorId: String,
        accountType: String,
        accountNumber: String,
        accountName: String
    ): Resource<Unit> = try {
        require(auth.currentUser?.uid == vendorId) {
            "You can update only your own receiving account."
        }
        require(accountType.isNotBlank() && accountNumber.isNotBlank() && accountName.isNotBlank()) {
            "Account type, number, and holder name are required."
        }
        vendorsCollection.document(vendorId).update(
            mapOf(
                "payAccountType" to accountType.trim(),
                "payAccountNumber" to accountNumber.trim(),
                "payAccountName" to accountName.trim()
            )
        ).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.localizedMessage ?: "Failed to update receiving account.")
    }

    /**
     * Comprehensive Search and Filter
     */
    fun getVendors(
        type: VendorType? = null,
        tag: ServiceTag? = null,
        queryText: String? = null,
        sortBy: String? = null, // "rating", "createdAt", "totalOrders"
        limit: Long = 20
    ): Flow<Resource<List<Vendor>>> = callbackFlow {
        trySend(Resource.Loading())

        val listener = vendorsCollection
            .whereEqualTo("status", "approved")
            .addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Resource.Error(error.localizedMessage ?: "Query failed"))
                return@addSnapshotListener
            }

            val vendors = snapshot?.documents?.mapNotNull { doc ->
                try {
                    doc.toObject(Vendor::class.java)?.copy(id = doc.id)
                } catch (e: Exception) {
                    Log.e("VendorRepository", "Error parsing vendor ${doc.id}: ${e.message}")
                    null
                }
            }.orEmpty()
                .filter { type == null || type in it.businessTypes }
                .filter { tag == null || tag in it.serviceTags }
                .filter {
                    queryText.isNullOrBlank() ||
                        it.businessName.startsWith(queryText.trim(), ignoreCase = true)
                }
            val ordered = when (sortBy) {
                "rating" -> vendors.sortedByDescending { it.rating }
                "createdAt" -> vendors.sortedByDescending { it.createdAt }
                "totalOrders" -> vendors.sortedByDescending { it.totalOrders }
                else -> vendors
            }
            trySend(Resource.Success(ordered.take(limit.coerceAtLeast(0).toInt())))
        }

        awaitClose { listener.remove() }
    }

    /**
     * Specific Section Queries
     */
    fun getTopRatedVendors() = getVendors(sortBy = "rating", limit = 10)
    fun getPopularVendors() = getVendors(sortBy = "totalOrders", limit = 10)
    fun getNewVendors() = getVendors(sortBy = "createdAt", limit = 10)
    
}
