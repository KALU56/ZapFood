package com.example.food.data.repository

import com.example.food.data.model.Address
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AddressRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private fun userDocument(userId: String) = firestore.collection("users").document(userId)

    suspend fun getAddresses(userId: String): List<Address> {
        requireOwner(userId)
        val snapshot = userDocument(userId).get().await()
        return addressesFrom(snapshot)
    }

    suspend fun addAddress(userId: String, address: Address) {
        requireOwner(userId)
        val addressId = address.addressId.ifBlank { UUID.randomUUID().toString() }
        val finalAddress = address.copy(addressId = addressId)
        val userRef = userDocument(userId)

        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(userRef)
            require(snapshot.exists()) { "User profile not found." }
            val existing = addressesFrom(snapshot)
            val normalized = if (finalAddress.isDefault) {
                existing.map { it.copy(isDefault = false) }
            } else {
                existing
            }
            val index = normalized.indexOfFirst { it.addressId == addressId }
            val updated = normalized.toMutableList()
            if (index >= 0) {
                updated[index] = finalAddress
            } else {
                updated += finalAddress
            }
            require(updated.size <= MAX_SAVED_ADDRESSES) {
                "You can save up to $MAX_SAVED_ADDRESSES addresses."
            }
            transaction.update(userRef, "savedAddresses", updated.map(::toFirestoreMap))
            null
        }.await()
    }

    suspend fun deleteAddress(userId: String, addressId: String) {
        requireOwner(userId)
        val userRef = userDocument(userId)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(userRef)
            require(snapshot.exists()) { "User profile not found." }
            val updated = addressesFrom(snapshot).filterNot { it.addressId == addressId }
            transaction.update(userRef, "savedAddresses", updated.map(::toFirestoreMap))
            null
        }.await()
    }

    suspend fun setDefaultAddress(userId: String, addressId: String) {
        requireOwner(userId)
        val userRef = userDocument(userId)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(userRef)
            require(snapshot.exists()) { "User profile not found." }
            val addresses = addressesFrom(snapshot)
            require(addresses.any { it.addressId == addressId }) {
                "Address not found."
            }
            val updated = addresses.map { it.copy(isDefault = it.addressId == addressId) }
            transaction.update(userRef, "savedAddresses", updated.map(::toFirestoreMap))
            null
        }.await()
    }

    private fun requireOwner(userId: String) {
        require(auth.currentUser?.uid == userId) {
            "You can manage only your own saved addresses."
        }
    }

    private fun addressesFrom(snapshot: DocumentSnapshot): List<Address> {
        val saved = snapshot.get("savedAddresses") as? List<*> ?: return emptyList()
        return saved.map { value ->
            val data = value as? Map<*, *> ?: error("Saved address data is invalid.")
            Address(
                addressId = data.string("addressId"),
                label = data.string("label", "Home"),
                city = data.string("city", "Addis Ababa"),
                subcity = data.string("subcity"),
                woreda = data.string("woreda"),
                kebele = data.string("kebele"),
                street = data.string("street"),
                landmark = data.string("landmark"),
                phoneNumber = data.string("phoneNumber"),
                isDefault = data["isDefault"] as? Boolean ?: false,
                latitude = (data["latitude"] as? Number)?.toDouble(),
                longitude = (data["longitude"] as? Number)?.toDouble()
            )
        }
    }

    private fun Map<*, *>.string(field: String, default: String = ""): String {
        return this[field] as? String ?: default
    }

    private fun toFirestoreMap(address: Address): Map<String, Any?> = mapOf(
        "addressId" to address.addressId,
        "label" to address.label,
        "city" to address.city,
        "subcity" to address.subcity,
        "woreda" to address.woreda,
        "kebele" to address.kebele,
        "street" to address.street,
        "landmark" to address.landmark,
        "phoneNumber" to address.phoneNumber,
        "isDefault" to address.isDefault,
        "latitude" to address.latitude,
        "longitude" to address.longitude
    )

    private companion object {
        const val MAX_SAVED_ADDRESSES = 20
    }
}
