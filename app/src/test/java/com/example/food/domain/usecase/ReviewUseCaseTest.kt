package com.example.food.domain.usecase

import com.example.food.core.util.Resource
import com.example.food.data.model.User
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewUseCaseTest {
    private val reviewUseCase = ReviewUseCase()

    @Test
    fun `review requires an order`() = runBlocking {
        val result = reviewUseCase.submitReview(
            user = User(userId = "customer"),
            rating = 5,
            comment = "",
            orderId = null,
            vendorId = null,
            vendorName = null
        )

        assertTrue(result is Resource.Error)
        assertEquals(
            "A completed order is required to leave a review",
            (result as Resource.Error).message
        )
    }

    @Test
    fun `review requires its order vendor`() = runBlocking {
        val result = reviewUseCase.submitReview(
            user = User(userId = "customer"),
            rating = 5,
            comment = "",
            orderId = "order-1",
            vendorId = null,
            vendorName = null
        )

        assertTrue(result is Resource.Error)
        assertEquals("The order vendor could not be found", (result as Resource.Error).message)
    }
}
