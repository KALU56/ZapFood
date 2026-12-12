package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.example.food.data.model.*
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class RewardRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val rewardsCollection = firestore.collection("rewards")
    private val transactionsCollection = firestore.collection("reward_transactions")

    suspend fun getBalance(userId: String): Reward {
        return try {
            val doc = rewardsCollection.document(userId).get().await()
            doc.toObject(Reward::class.java) ?: Reward(userId = userId)
        } catch (e: Exception) {
            Reward(userId = userId)
        }
    }

    suspend fun processTransaction(transaction: RewardTransaction): Resource<Unit> {
        return try {
            firestore.runTransaction { firestoreTransaction ->
                val rewardRef = rewardsCollection.document(transaction.userId)
                val currentReward = firestoreTransaction.get(rewardRef).toObject(Reward::class.java)
                    ?: Reward(userId = transaction.userId)
                
                val newBalance = if (transaction.type == RewardTransactionType.EARN) {
                    currentReward.pointsBalance + transaction.points
                } else {
                    if (currentReward.pointsBalance < transaction.points) {
                        throw Exception("Insufficient points")
                    }
                    currentReward.pointsBalance - transaction.points
                }
                
                firestoreTransaction.set(rewardRef, currentReward.copy(
                    pointsBalance = newBalance,
                    updatedAt = System.currentTimeMillis()
                ))
                firestoreTransaction.set(transactionsCollection.document(transaction.id), transaction)
            }.await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to process reward")
        }
    }
}
