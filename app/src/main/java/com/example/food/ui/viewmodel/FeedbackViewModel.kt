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
    private val _orderReviewState = MutableStateFlow<Resource<Review?>?>(null)
    val orderReviewState: StateFlow<Resource<Review?>?> = _orderReviewState.asStateFlow()
    private var checkedOrderId: String? = null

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

    fun checkExistingReview(orderId: String, forceRefresh: Boolean = false) {
        if (
            !forceRefresh && checkedOrderId == orderId &&
            _orderReviewState.value !is Resource.Error && _orderReviewState.value != null
        ) return
        checkedOrderId = orderId
        _orderReviewState.value = Resource.Loading()
        viewModelScope.launch {
            val guarded = AppNetworkGuard.guard.run("review_check:$orderId") {
                reviewUseCase.getReviewByOrderId(orderId)
            }
            _orderReviewState.value = when (guarded) {
                is NetworkGuardResult.Success -> guarded.value
                is NetworkGuardResult.Offline ->
                    Resource.Error("No internet. This action needs a connection. Try again when you are online.")
                is NetworkGuardResult.Timeout, is NetworkGuardResult.Failure ->
                    Resource.Error("Could not reach the server. Check your connection and try again.")
                is NetworkGuardResult.Duplicate ->
                    Resource.Error("Could not reach the server. Check your connection and try again.")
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
