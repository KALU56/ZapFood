package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.example.food.data.model.DeliveryRequest
import com.example.food.data.model.Driver
import com.example.food.data.model.Order
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow

interface DeliveryRepository {
    suspend fun createRequest(order: Order): Resource<Unit>
    suspend fun cancelRequest(orderId: String): Resource<Unit>
    suspend fun offerToDriver(orderId: String, driverId: String, expiresAt: Timestamp?): Resource<Unit>
    fun observeOpenRequests(driverId: String): Flow<Resource<List<DeliveryRequest>>>
    fun observeRequest(orderId: String): Flow<Resource<DeliveryRequest?>>
    suspend fun acceptRequest(orderId: String, driver: Driver): Resource<Unit>
    suspend fun declineRequest(orderId: String, driverId: String): Resource<Unit>
    suspend fun markPickedUp(orderId: String, driverId: String): Resource<Unit>
    suspend fun markDelivered(orderId: String, driverId: String): Resource<Unit>
}
