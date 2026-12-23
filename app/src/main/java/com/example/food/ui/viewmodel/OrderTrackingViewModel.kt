package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.data.model.DeliveryContact
import com.example.food.data.model.OrderTimeline
import com.example.food.data.model.Vendor
import com.example.food.data.repository.OrderRepository
import com.example.food.data.repository.VendorRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.food.core.connectivity.AppNetworkGuard
import com.example.food.core.connectivity.NetworkGuardResult

/**
 * OrderTrackingViewModel — Manages the realtime state for order tracking.
 */
class OrderTrackingViewModel(
    private val orderRepository: OrderRepository = OrderRepository()
) : ViewModel() {

    private val vendorRepository = VendorRepository()
    private val auth = FirebaseAuth.getInstance()
    private val _timelineState = MutableStateFlow<Resource<OrderTimeline>>(Resource.Loading())
    val timelineState: StateFlow<Resource<OrderTimeline>> = _timelineState.asStateFlow()
    private val _deliveryContactState =
        MutableStateFlow<Resource<DeliveryContact?>>(Resource.Loading())
    val deliveryContactState: StateFlow<Resource<DeliveryContact?>> =
        _deliveryContactState.asStateFlow()
    private val _vendorState = MutableStateFlow<Resource<Vendor?>>(Resource.Loading())
    val vendorState: StateFlow<Resource<Vendor?>> = _vendorState.asStateFlow()
    private val _isReportingProblem = MutableStateFlow(false)
    val isReportingProblem: StateFlow<Boolean> = _isReportingProblem.asStateFlow()
    private val _isSubmittingPayment = MutableStateFlow(false)
    val isSubmittingPayment: StateFlow<Boolean> = _isSubmittingPayment.asStateFlow()

    private var observedOrderId: String? = null
    private var orderJob: Job? = null
    private var contactJob: Job? = null
    private var vendorJob: Job? = null
    private var loadedContactForOrder: String? = null
    private var loadedVendorForOrder: String? = null

    fun observeOrder(orderId: String) {
        if (observedOrderId == orderId && orderJob?.isActive == true) return
        observedOrderId = orderId
        orderJob?.cancel()
        contactJob?.cancel()
        vendorJob?.cancel()
        loadedContactForOrder = null
        loadedVendorForOrder = null
        _timelineState.value = Resource.Loading()
        _deliveryContactState.value = Resource.Loading()
        _vendorState.value = Resource.Loading()
        orderJob = viewModelScope.launch {
            orderRepository.observeOrderTimeline(orderId).collect {
                _timelineState.value = it
                val timeline = (it as? Resource.Success)?.data ?: return@collect
                if (timeline.orderType == com.example.food.data.model.OrderType.DELIVERY) {
                    if (timeline.customerId == auth.currentUser?.uid &&
                        loadedContactForOrder != orderId
                    ) {
                        loadedContactForOrder = orderId
                        contactJob = viewModelScope.launch {
                            _deliveryContactState.value =
                                orderRepository.getCustomerDeliveryContact(orderId)
                        }
                    } else if (timeline.customerId != auth.currentUser?.uid) {
                        _deliveryContactState.value = Resource.Success(null)
                    }
                    if (loadedVendorForOrder != timeline.vendorId) {
                        loadedVendorForOrder = timeline.vendorId
                        vendorJob = viewModelScope.launch {
                            _vendorState.value = try {
                                Resource.Success(vendorRepository.getVendorById(timeline.vendorId))
                            } catch (e: Exception) {
                                Resource.Error(e.localizedMessage ?: "Could not load vendor payment details.")
                            }
                        }
                    }
                } else {
                    _deliveryContactState.value = Resource.Success(null)
                    _vendorState.value = Resource.Success(null)
                }
            }
        }
    }

    fun retryObserveOrder(orderId: String) {
        observedOrderId = null
        orderJob?.cancel()
        observeOrder(orderId)
    }

    fun resubmitTransferPayment(
        orderId: String,
        bank: String,
        reference: String,
        extra: String?,
        onResult: (Resource<Unit>) -> Unit
    ) {
        if (_isSubmittingPayment.value) return
        _isSubmittingPayment.value = true
        viewModelScope.launch {
            try {
                val guarded = AppNetworkGuard.guard.run("payment_reference:$orderId") {
                    orderRepository.resubmitTransferPayment(orderId, bank, reference, extra)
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
            } finally {
                _isSubmittingPayment.value = false
            }
        }
    }

    fun reportProblem(orderId: String, reason: String?, onResult: (Resource<Unit>) -> Unit) {
        if (_isReportingProblem.value) return
        _isReportingProblem.value = true
        viewModelScope.launch {
            try {
                val guarded = AppNetworkGuard.guard.run("report_problem:$orderId") {
                    orderRepository.reportDeliveryProblem(orderId, reason)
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
            } finally {
                _isReportingProblem.value = false
            }
        }
    }

}
