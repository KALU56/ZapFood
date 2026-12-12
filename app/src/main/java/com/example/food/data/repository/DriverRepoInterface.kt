package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.example.food.data.model.Driver
import kotlinx.coroutines.flow.Flow

interface DriverRepository {
    suspend fun createDriver(driver: Driver): Resource<Unit>
    fun observeDriver(uid: String): Flow<Resource<Driver?>>
}
