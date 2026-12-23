package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.data.model.*
import com.example.food.data.repository.OrderRepository
import com.example.food.domain.manager.UnifiedOrderManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.food.core.connectivity.AppNetworkGuard
import com.example.food.core.connectivity.NetworkGuardResult
import kotlinx.coroutines.Job
import javax.inject.Inject

import com.example.food.data.repository.VendorRepository

data class CheckoutUiState(
    val orderType: OrderType = OrderType.DELIVERY,
    val deliveryInfo: DeliveryDetails = DeliveryDetails(),
    val dineInInfo: DineInDetails = DineInDetails(),
    val paymentType: PaymentType = PaymentType.TRANSFER,
    val paymentBank: String = "",
    val paymentRef: String = "",
    val paymentExtra: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val placedOrder: Order? = null,
    val vendor: Vendor? = null,
    val vendorStatusLoadedFor: String? = null
)

class CheckoutViewModel @Inject constructor() : ViewModel() {

    private val orderRepository = OrderRepository()
    private val vendorRepository = VendorRepository()
    private val unifiedOrderManager = UnifiedOrderManager(
        orderRepository = orderRepository
    )

    private val _uiState = MutableStateFlow(CheckoutUiState())
    val uiState: StateFlow<CheckoutUiState> = _uiState.asStateFlow()

    private val _isPlacingOrder = MutableStateFlow(false)
    val isPlacingOrder: StateFlow<Boolean> = _isPlacingOrder.asStateFlow()
    private var vendorStatusJob: Job? = null
    private var observedVendorId: String? = null

    fun loadVendor(vendorId: String) {
        if (vendorId.isBlank()) {
            vendorStatusJob?.cancel()
            vendorStatusJob = null
            observedVendorId = null
            _uiState.value = _uiState.value.copy(vendor = null, vendorStatusLoadedFor = null)
            return
        }
        if (observedVendorId == vendorId && vendorStatusJob?.isActive == true) return

        vendorStatusJob?.cancel()
        observedVendorId = vendorId
        _uiState.value = _uiState.value.copy(vendor = null, vendorStatusLoadedFor = null)
        vendorStatusJob = viewModelScope.launch {
            vendorRepository.listenToVendorByUserId(vendorId).collect { vendor ->
                _uiState.value = _uiState.value.copy(
                    vendor = vendor,
                    vendorStatusLoadedFor = vendorId
                )
            }
        }
    }

    fun setOrderType(type: OrderType) {
        val paymentType = if (type == OrderType.DELIVERY) PaymentType.TRANSFER else _uiState.value.paymentType
        _uiState.value = _uiState.value.copy(orderType = type, paymentType = paymentType, error = null)
    }

    fun updateDeliveryInfo(details: DeliveryDetails) {
        _uiState.value = _uiState.value.copy(deliveryInfo = details)
    }

    fun updateDineInInfo(details: DineInDetails) {
        _uiState.value = _uiState.value.copy(dineInInfo = details)
    }

    fun setPaymentMethod(type: PaymentType) {
        if (_uiState.value.orderType == OrderType.DELIVERY && type != PaymentType.TRANSFER) return
        _uiState.value = _uiState.value.copy(paymentType = type, error = null)
    }

    fun setPaymentRef(reference: String) {
        _uiState.value = _uiState.value.copy(paymentRef = reference, error = null)
    }

    fun setPaymentBank(bank: String) {
        _uiState.value = _uiState.value.copy(paymentBank = bank, error = null)
    }

    fun setPaymentExtra(extra: String) {
        _uiState.value = _uiState.value.copy(paymentExtra = extra, error = null)
    }

    fun setPlacingOrder(placing: Boolean) {
        _isPlacingOrder.value = placing
    }

    /**
     * Builds and submits the order through [UnifiedOrderManager].
     * Caller supplies the partially-constructed [Order]; the manager
     * will validate type-specific info and persist it.
     */
    fun placeOrder(
        order: Order,
        deliveryContact: DeliveryContact?,
        onResult: (Resource<Order>) -> Unit
    ) {
        viewModelScope.launch {
            _isPlacingOrder.value = true
            _uiState.value = _uiState.value.copy(error = null)

            val currentVendor = vendorRepository.getVendorById(order.vendorId)
            if (currentVendor?.isOpenForCustomers() != true) {
                val result = Resource.Error<Order>("This vendor is closed or unavailable.")
                _isPlacingOrder.value = false
                _uiState.value = _uiState.value.copy(error = result.message)
                onResult(result)
                return@launch
            }

            val state = _uiState.value
            val vendorName = state.vendor?.businessName?.takeIf(String::isNotBlank)
                ?: currentVendor.businessName
            val enrichedOrder = order.copy(
                type = state.orderType,
                businessName = vendorName.ifBlank { order.businessName },
                dropOffKey = state.deliveryInfo.dropOffKey,
                dropOffGroup = state.deliveryInfo.dropOffGroup,
                tableNote = state.dineInInfo.tableNumber,
                paymentType = state.paymentType,
                paymentBank = null,
                paymentRef = null,
                paymentExtra = null,
                paymentStatus = if (state.paymentType == PaymentType.TRANSFER) {
                    PaymentStatus.AWAITING_PAYMENT
                } else {
                    PaymentStatus.NOT_REQUIRED
                },
                deliveryFee = com.example.food.domain.manager.PricingEngine.calculateDeliveryFee(state.orderType),
                total = order.foodTotal + com.example.food.domain.manager.PricingEngine.calculateDeliveryFee(state.orderType)
            )

            val guarded = AppNetworkGuard.guard.run("checkout_place_order:${enrichedOrder.orderId}") {
                unifiedOrderManager.placeOrder(enrichedOrder, deliveryContact)
            }
            val result: Resource<Order> = when (guarded) {
                is NetworkGuardResult.Success -> guarded.value
                is NetworkGuardResult.Offline ->
                    Resource.Error("No internet. This action needs a connection. Try again when you are online.")
                is NetworkGuardResult.Timeout ->
                    Resource.Error("Could not reach the server. Check your connection and try again.")
                is NetworkGuardResult.Failure ->
                    Resource.Error("Could not reach the server. Check your connection and try again.")
                is NetworkGuardResult.Duplicate -> {
                    _isPlacingOrder.value = false
                    return@launch
                }
            }
            _isPlacingOrder.value = false

            if (result is Resource.Error) {
                _uiState.value = _uiState.value.copy(error = result.message)
            } else if (result is Resource.Success) {
                _uiState.value = _uiState.value.copy(placedOrder = result.data)
            }

            onResult(result)
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
