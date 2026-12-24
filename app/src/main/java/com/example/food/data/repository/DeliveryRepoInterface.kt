package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.example.food.data.model.DeliveryContact
import com.example.food.data.model.Order
import kotlinx.coroutines.flow.Flow

interface DeliveryRepoInterface {
    fun observeOpenDeliveries(): Flow<Resource<List<Order>>>
    suspend fun claim(orderId: String): Resource<Unit>
    suspend fun release(orderId: String): Resource<Unit>
    suspend fun markPickedUp(orderId: String): Resource<Unit>
    suspend fun markArrived(orderId: String): Resource<Unit>
    suspend fun markDelivered(orderId: String): Resource<Unit>
    fun observeMyActiveDeliveries(): Flow<Resource<List<Order>>>
    fun observeMyCompletedDeliveries(): Flow<Resource<List<Order>>>
    suspend fun getCustomerContact(orderId: String): Resource<DeliveryContact?>
}
