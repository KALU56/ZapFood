package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.example.food.data.model.Meal
import com.example.food.data.model.MealFilters
import com.example.food.data.model.filterMealsForOpenVendors
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class MealRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val mealsCollection = firestore.collection("meals")
    private val vendorsCollection = firestore.collection("vendors")

    fun getMeals(): Flow<Resource<List<Meal>>> = getFilteredMeals(MealFilters())

    suspend fun saveMeal(meal: Meal): Resource<Unit> {
        if (!meal.isValid()) {
            return Resource.Error("Invalid meal data: please check the name, price, vendor, and tags.")
        }
        return try {
            mealsCollection.document(meal.id).set(meal).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to save meal")
        }
    }

    suspend fun getMealById(id: String): Meal? {
        return try {
            val doc = mealsCollection.document(id).get().await()
            doc.toObject(Meal::class.java)
        } catch (e: Exception) {
            null
        }
    }

    fun getFilteredMeals(filters: MealFilters): Flow<Resource<List<Meal>>> = callbackFlow {
        trySend(Resource.Loading())

        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid
        val isApprovedOwner = try {
            filters.vendorId != null
                && filters.vendorId == currentUserId
                && isApprovedVendor(currentUserId)
        } catch (e: Exception) {
            trySend(Resource.Error(e.localizedMessage ?: "Unable to check vendor access"))
            return@callbackFlow
        }
        val query = if (isApprovedOwner) {
            mealsCollection.whereEqualTo("vendorId", filters.vendorId)
        } else {
            mealsCollection.whereEqualTo("available", true)
        }

        var latestMeals = emptyList<Meal>()
        var openVendorIds = emptySet<String>()
        var vendorStatusLoaded = isApprovedOwner
        var vendorStatusError: String? = null

        fun emitMeals() {
            vendorStatusError?.let {
                trySend(Resource.Error(it))
                return
            }
            if (!vendorStatusLoaded) return

            val visibleMeals = if (isApprovedOwner) {
                latestMeals
            } else {
                filterMealsForOpenVendors(latestMeals, openVendorIds)
            }
            trySend(Resource.Success(visibleMeals.filter { it.matches(filters) }))
        }

        val mealsListener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Resource.Error(error.localizedMessage ?: "Query failed"))
                return@addSnapshotListener
            }

            latestMeals = snapshot?.documents?.mapNotNull { doc ->
                try {
                    doc.toObject(Meal::class.java)
                } catch (e: Exception) {
                    android.util.Log.e("MealRepository", "Error parsing meal ${doc.id}: ${e.message}")
                    null
                }
            } ?: emptyList()
            emitMeals()
        }

        val vendorsListener = if (isApprovedOwner) {
            null
        } else {
            vendorsCollection.whereEqualTo("isActive", true)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        openVendorIds = emptySet()
                        vendorStatusError = error.localizedMessage ?: "Unable to check vendor availability"
                        emitMeals()
                        return@addSnapshotListener
                    }

                    openVendorIds = snapshot?.documents
                        ?.filter { it.getString("status") == "approved" }
                        ?.map { it.id }
                        ?.toSet()
                        .orEmpty()
                    vendorStatusLoaded = true
                    vendorStatusError = null
                    emitMeals()
                }
        }

        awaitClose {
            mealsListener.remove()
            vendorsListener?.remove()
        }
    }

    private suspend fun isApprovedVendor(userId: String?): Boolean {
        if (userId == null) return false
        val user = firestore.collection("users").document(userId).get().await()
        val vendor = firestore.collection("vendors").document(userId).get().await()
        return user.getString("role") == "VENDOR" && vendor.getString("status") == "approved"
    }

    private fun Meal.matches(filters: MealFilters): Boolean {
        if (filters.vendorId != null && vendorId != filters.vendorId) return false
        if (filters.category != null && category != filters.category.name) return false
        if (filters.cuisineType != null && cuisineType != filters.cuisineType) return false
        if (filters.spiceLevel != null && spiceLevel != filters.spiceLevel) return false
        if (filters.fastingFriendly != null && fastingFriendly != filters.fastingFriendly) return false
        if (filters.veganFriendly != null && veganFriendly != filters.veganFriendly) return false
        if (filters.proteinLevel != null && proteinLevel != filters.proteinLevel) return false
        if (filters.carbLevel != null && carbLevel != filters.carbLevel) return false
        if (filters.oilLevel != null && oilLevel != filters.oilLevel) return false
        if (filters.foodType != null && foodType != filters.foodType) return false
        if (filters.dietType != null && dietType != filters.dietType) return false
        if (filters.mealTime != null && filters.mealTime !in mealTime) return false
        if (filters.tag != null && filters.tag !in tags) return false
        if (!filters.query.isNullOrBlank() &&
            !name.contains(filters.query.trim(), ignoreCase = true)
        ) return false
        return true
    }

    // ── Search Preparation Queries ──────────────────────────

    fun searchMealsByTag(tag: String) = getFilteredMeals(MealFilters(tag = tag))
    
    fun getMealsByTags(tags: List<String>): Flow<Resource<List<Meal>>> {
        // Simple client-side fallback: just query one tag if multiple, or implement multi-tag locally.
        // For simplicity, we query the first tag. Advanced AI backends will handle complex multi-tag.
        return getFilteredMeals(MealFilters(tag = tags.firstOrNull()))
    }

    fun getFastingMeals() = getFilteredMeals(MealFilters(fastingFriendly = true))

    fun getBreakfastMeals() = getFilteredMeals(MealFilters(mealTime = com.example.food.data.model.MealTime.BREAKFAST))

    fun getHighProteinMeals() = getFilteredMeals(MealFilters(proteinLevel = com.example.food.data.model.ProteinLevel.HIGH))

    fun getMealsByCategory(category: com.example.food.data.model.EthiopianFoodCategory) = 
        getFilteredMeals(MealFilters(category = category))

    fun getTraditionalMeals() = getMealsByCategory(com.example.food.data.model.EthiopianFoodCategory.TRADITIONAL)
    
    fun getHealthyMeals() = getMealsByCategory(com.example.food.data.model.EthiopianFoodCategory.HEALTHY)

    fun getMealsByVendor(vendorId: String) = getFilteredMeals(MealFilters(vendorId = vendorId))

    suspend fun deleteMeal(id: String): Resource<Unit> {
        return try {
            mealsCollection.document(id).delete().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to delete meal")
        }
    }

    suspend fun seedMeals(vendorIds: List<String>): Resource<Unit> {
        if (vendorIds.isEmpty()) return Resource.Error("No vendors found to assign meals to")
        
        val seedData = listOf(
            Triple("Classic Cheeseburger", 8.99, "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=800"),
            Triple("Crispy Chicken Sandwich", 7.50, "https://images.unsplash.com/photo-1626700051175-656868edfab9?w=800"),
            Triple("Vegetarian Garden Salad", 6.00, "https://images.unsplash.com/photo-1512621776951-a57141f2eefd?w=800"),
            Triple("Spicy Tuna Roll", 12.00, "https://images.unsplash.com/photo-1579871494447-9811cf80d66c?w=800"),
            Triple("Margarita Pizza", 15.00, "https://images.unsplash.com/photo-1574071318508-1cdbad80ad50?w=800"),
            Triple("Berry Smoothie Bowl", 9.50, "https://images.unsplash.com/photo-1490474418585-ba9bad8fd0ea?w=800")
        )

        return try {
            seedData.forEachIndexed { index, data ->
                val vendorId = vendorIds[index % vendorIds.size]
                val meal = Meal(
                    id = java.util.UUID.randomUUID().toString(),
                    name = data.first,
                    price = data.second,
                    imageUrl = data.third,
                    vendorId = vendorId,
                    businessName = "Demo Vendor ${index + 1}",
                    category = if (index % 2 == 0) com.example.food.data.model.EthiopianFoodCategory.MEAT_FOODS.name else com.example.food.data.model.EthiopianFoodCategory.HEALTHY.name,
                    isAvailable = true
                )
                mealsCollection.document(meal.id).set(meal).await()
            }
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Seeding failed")
        }
    }
    suspend fun seedMealsForVendor(vendorId: String, businessName: String): Resource<Unit> {
        val seedData = listOf(
            Triple("Classic Injera Combo", 8.99, "https://images.unsplash.com/photo-1541014741259-df549af00c67?w=800"),
            Triple("Spicy Shiro", 7.50, "https://images.unsplash.com/photo-1589647363585-f4a7d3877b10?w=800"),
            Triple("Kitfo Special", 12.00, "https://images.unsplash.com/photo-1606787366850-de6330128bfc?w=800")
        )

        return try {
            seedData.forEachIndexed { index, data ->
                val meal = Meal(
                    id = java.util.UUID.randomUUID().toString(),
                    name = data.first,
                    price = data.second,
                    imageUrl = data.third,
                    vendorId = vendorId,
                    businessName = businessName,
                    category = com.example.food.data.model.EthiopianFoodCategory.TRADITIONAL.name,
                    isAvailable = true
                )
                mealsCollection.document(meal.id).set(meal).await()
            }
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Seeding failed")
        }
    }
}
