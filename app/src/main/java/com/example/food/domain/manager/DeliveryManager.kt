package com.example.food.domain.manager

import com.example.food.core.util.Resource
import com.example.food.data.model.DeliveryContact
import com.example.food.data.model.Order
import com.example.food.data.repository.DeliveryRepoInterface
import com.example.food.data.repository.FirebaseDeliveryRepository
import kotlinx.coroutines.flow.Flow

class DeliveryManager(
    private val repository: DeliveryRepoInterface = FirebaseDeliveryRepository()
) {
    fun observeOpenDeliveries(): Flow<Resource<List<Order>>> = repository.observeOpenDeliveries()

    suspend fun claim(orderId: String): Resource<Unit> = repository.claim(orderId)

    suspend fun release(orderId: String): Resource<Unit> = repository.release(orderId)

    suspend fun markPickedUp(orderId: String): Resource<Unit> = repository.markPickedUp(orderId)

    suspend fun markArrived(orderId: String): Resource<Unit> = repository.markArrived(orderId)

    suspend fun markDelivered(orderId: String): Resource<Unit> = repository.markDelivered(orderId)

    fun observeMyActiveDeliveries(): Flow<Resource<List<Order>>> = repository.observeMyActiveDeliveries()

    fun observeMyCompletedDeliveries(): Flow<Resource<List<Order>>> =
        repository.observeMyCompletedDeliveries()

    suspend fun getCustomerContact(orderId: String): Resource<DeliveryContact?> =
        repository.getCustomerContact(orderId)
}
