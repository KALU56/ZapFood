package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.example.food.data.model.DeliveryRequest
import com.example.food.data.model.Driver
import com.example.food.data.model.Order
import kotlinx.coroutines.flow.Flow

interface DeliveryRepository {
    suspend fun createRequest(order: Order): Resource<Unit>
    suspend fun cancelRequest(orderId: String): Resource<Unit>
    fun observeOpenRequests(): Flow<Resource<List<DeliveryRequest>>>
    fun observeActiveRequestForDriver(driverId: String): Flow<Resource<DeliveryRequest?>>
    fun observeRequest(orderId: String): Flow<Resource<DeliveryRequest?>>
    suspend fun acceptRequest(orderId: String, driver: Driver): Resource<Unit>
    suspend fun markPickedUp(orderId: String, driverId: String): Resource<Unit>
    suspend fun markDelivered(orderId: String, driverId: String): Resource<Unit>
}
