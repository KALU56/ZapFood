package com.example.food.domain.usecase

import com.example.food.core.util.Resource
import com.example.food.data.model.Review
import com.example.food.data.model.User
import com.example.food.data.repository.ReviewRepository
import kotlinx.coroutines.flow.Flow

class ReviewUseCase(
    private val reviewRepository: ReviewRepository = ReviewRepository()
) {
    suspend fun submitReview(
        user: User,
        rating: Int,
        comment: String,
        orderId: String?,
        vendorId: String?,
        vendorName: String?
    ): Resource<Unit> {
        if (orderId.isNullOrBlank()) return Resource.Error("A completed order is required to leave a review")
        if (vendorId.isNullOrBlank()) return Resource.Error("The order vendor could not be found")
        if (rating !in 1..5) return Resource.Error("Rating must be between 1 and 5")
        if (comment.isBlank() && rating < 4) return Resource.Error("Please provide a comment for low ratings")

        return reviewRepository.saveReview(
            Review(
                orderId = orderId,
                customerId = user.userId,
                customerName = user.displayName ?: "Unknown User",
                vendorId = vendorId,
                vendorName = vendorName.orEmpty(),
                rating = rating,
                comment = comment
            )
        )
    }

    fun getVendorReviews(vendorId: String): Flow<Resource<List<Review>>> =
        reviewRepository.getVendorReviews(vendorId)

    suspend fun getReviewByOrderId(orderId: String): Resource<Review?> =
        reviewRepository.getReviewByOrderId(orderId)
}
