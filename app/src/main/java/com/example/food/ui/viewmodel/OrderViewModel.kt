package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import com.example.food.data.model.User
import com.example.food.domain.usecase.OrderUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.example.food.core.connectivity.AppNetworkGuard
import com.example.food.core.connectivity.NetworkGuardResult

class OrderViewModel(
    private val orderUseCase: OrderUseCase = OrderUseCase()
) : ViewModel() {

    private val _userOrders = MutableStateFlow<Resource<List<Order>>>(Resource.Loading())
    val userOrders: StateFlow<Resource<List<Order>>> = _userOrders.asStateFlow()

    private val _vendorOrders = MutableStateFlow<Resource<List<Order>>>(Resource.Loading())
    val vendorOrders: StateFlow<Resource<List<Order>>> = _vendorOrders.asStateFlow()
    private val _pendingOrderWrites = MutableStateFlow<Set<String>>(emptySet())
    val pendingOrderWrites: StateFlow<Set<String>> = _pendingOrderWrites.asStateFlow()

    private var userOrdersJob: Job? = null
    private var observedCustomerId: String? = null
    private var vendorOrdersJob: Job? = null
    private var observedVendorId: String? = null

    fun fetchUserOrders(userId: String) {
        if (userId.isBlank()) return
        if (observedCustomerId == userId && userOrdersJob?.isActive == true) return
        observedCustomerId = userId
        _userOrders.value = Resource.Loading()
        userOrdersJob?.cancel()
        userOrdersJob = viewModelScope.launch {
            orderUseCase.getMyOrders(userId).collect {
                _userOrders.value = it
            }
        }
        viewModelScope.launch {
            delay(10_000)
            if (_userOrders.value is Resource.Loading) {
                _userOrders.value = Resource.Error("No connection")
            }
        }
    }

    fun clearUserOrders() {
        observedCustomerId = null
        userOrdersJob?.cancel()
        userOrdersJob = null
        _userOrders.value = Resource.Loading()
    }

    fun retryFetchUserOrders(userId: String) {
        observedCustomerId = null
        userOrdersJob?.cancel()
        userOrdersJob = null
        fetchUserOrders(userId)
    }

    fun retryFetchVendorOrders(vendorId: String) {
        observedVendorId = null
        vendorOrdersJob?.cancel()
        vendorOrdersJob = null
        fetchVendorOrders(vendorId)
    }

    fun fetchVendorOrders(vendorId: String) {
        if (vendorId.isBlank()) return
        if (observedVendorId == vendorId && vendorOrdersJob?.isActive == true) return
        observedVendorId = vendorId
        _vendorOrders.value = Resource.Loading()
        vendorOrdersJob?.cancel()
        vendorOrdersJob = viewModelScope.launch {
            orderUseCase.getIncomingOrders(vendorId).collect {
                _vendorOrders.value = it
            }
        }
        viewModelScope.launch {
            delay(10_000)
            if (_vendorOrders.value is Resource.Loading) {
                _vendorOrders.value = Resource.Error("No connection")
            }
        }
    }

    fun clearVendorOrders() {
        observedVendorId = null
        vendorOrdersJob?.cancel()
        vendorOrdersJob = null
        _vendorOrders.value = Resource.Loading()
    }

    fun placeOrder(user: User, mealIds: List<String>, onResult: (Resource<Order>) -> Unit) {
        viewModelScope.launch {
            val result = AppNetworkGuard.guard.run("place_order:${user.userId}") {
                orderUseCase.placeOrder(user, mealIds)
            }
            when (result) {
                is NetworkGuardResult.Success -> onResult(result.value)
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

    fun updateStatus(user: User, orderId: String, nextStatus: OrderStatus, onResult: (Resource<Unit>) -> Unit) {
        runOrderWrite(orderId, onResult) { orderUseCase.updateOrderStatus(user, orderId, nextStatus) }
    }

    fun cancelOrder(user: User, orderId: String, onResult: (Resource<Unit>) -> Unit) {
        updateStatus(user, orderId, OrderStatus.CANCELLED, onResult)
    }

    fun acceptOrder(user: User, orderId: String, onResult: (Resource<Unit>) -> Unit) {
        updateStatus(user, orderId, OrderStatus.ACCEPTED, onResult)
    }

    fun markTransferPaymentPaid(orderId: String, onResult: (Resource<Unit>) -> Unit) {
        runOrderWrite(orderId, onResult) { orderUseCase.markTransferPaymentPaid(orderId) }
    }

    fun rejectTransferPayment(orderId: String, onResult: (Resource<Unit>) -> Unit) {
        runOrderWrite(orderId, onResult) { orderUseCase.rejectTransferPayment(orderId) }
    }

    fun handOverDelivery(orderId: String, onResult: (Resource<Unit>) -> Unit) {
        runOrderWrite(orderId, onResult) { orderUseCase.handOverDelivery(orderId) }
    }

    private fun runOrderWrite(
        orderId: String,
        onResult: (Resource<Unit>) -> Unit,
        action: suspend () -> Resource<Unit>
    ) {
        if (orderId in _pendingOrderWrites.value) return
        _pendingOrderWrites.update { it + orderId }
        viewModelScope.launch {
            try {
                val result = AppNetworkGuard.guard.run("order_write:$orderId") { action() }
                when (result) {
                    is NetworkGuardResult.Success -> onResult(result.value)
                    is NetworkGuardResult.Offline ->
                        onResult(Resource.Error("No internet. This action needs a connection. Try again when you are online."))
                    is NetworkGuardResult.Timeout ->
                        onResult(Resource.Error("Could not reach the server. Check your connection and try again."))
                    is NetworkGuardResult.Failure ->
                        onResult(Resource.Error("Could not reach the server. Check your connection and try again."))
                    is NetworkGuardResult.Duplicate -> Unit
                }
            } finally {
                _pendingOrderWrites.update { it - orderId }
            }
        }
    }

}
