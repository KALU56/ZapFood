package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.data.model.Review
import com.example.food.data.model.User
import com.example.food.domain.usecase.ReviewUseCase
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow

import com.example.food.data.repository.OrderRepository
import com.example.food.core.connectivity.AppNetworkGuard
import com.example.food.core.connectivity.NetworkGuardResult

class FeedbackViewModel(
    private val reviewUseCase: ReviewUseCase = ReviewUseCase(),
    private val orderRepository: OrderRepository = OrderRepository()
) : ViewModel() {

    private val _vendorFeedbackState = MutableStateFlow<Resource<List<Review>>>(Resource.Loading())
    val vendorFeedbackState: StateFlow<Resource<List<Review>>> = _vendorFeedbackState.asStateFlow()

    fun submitFeedback(
        user: User,
        rating: Int,
        comment: String,
        orderId: String? = null,
        onResult: (Resource<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            var vendorId: String? = null
            var vendorName: String? = null

            if (orderId != null) {
                val order = orderRepository.getOrderById(orderId)
                if (order != null) {
                    vendorId = order.vendorId
                    vendorName = order.businessName
                }
            }

            val guarded = AppNetworkGuard.guard.run("review:$orderId:${user.userId}") {
                reviewUseCase.submitReview(user, rating, comment, orderId, vendorId, vendorName)
            }
            when (guarded) {
                is NetworkGuardResult.Success -> onResult(guarded.value)
                is NetworkGuardResult.Offline ->
                    onResult(Resource.Error("No internet. This action needs a connection. Try again when you are online."))
                is NetworkGuardResult.Timeout ->
                    onResult(Resource.Error("Could not reach the server. Check your connection and try again."))
                is NetworkGuardResult.Failure ->
                    onResult(Resource.Error("Could not reach the server. Check your connection and try again."))
                is NetworkGuardResult.Duplicate -> Unit
            }
        }
    }

    fun fetchVendorFeedback(vendorId: String) {
        viewModelScope.launch {
            reviewUseCase.getVendorReviews(vendorId).collect { result ->
                _vendorFeedbackState.value = result
            }
        }
    }
}
