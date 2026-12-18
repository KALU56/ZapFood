package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.example.food.data.model.Driver
import com.example.food.data.model.DriverPresence
import com.google.firebase.firestore.GeoPoint
import kotlinx.coroutines.flow.Flow

interface DriverRepository {
    suspend fun createDriver(driver: Driver): Resource<Unit>
    fun observeDriver(uid: String): Flow<Resource<Driver?>>
    suspend fun setOnline(uid: String, isOnline: Boolean): Resource<Unit>
    suspend fun updateLocation(uid: String, orderId: String?, location: GeoPoint?): Resource<Unit>
    fun observePresence(uid: String): Flow<Resource<DriverPresence?>>
    fun observeOnlineDrivers(): Flow<Resource<List<DriverPresence>>>
}
