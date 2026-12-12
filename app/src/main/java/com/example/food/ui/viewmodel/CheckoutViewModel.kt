package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.core.util.TransferPayment
import com.example.food.data.model.*
import com.example.food.data.repository.OrderRepository
import com.example.food.domain.manager.UnifiedOrderManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

import com.example.food.data.repository.VendorRepository

data class CheckoutUiState(
    val orderType: OrderType = OrderType.DELIVERY,
    val deliveryInfo: DeliveryDetails = DeliveryDetails(),
    val dineInInfo: DineInDetails = DineInDetails(),
    val paymentType: PaymentType = PaymentType.CASH,
    val paymentBank: String = "",
    val paymentRef: String = "",
    val paymentExtra: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val placedOrder: Order? = null,
    val vendor: Vendor? = null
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

    fun loadVendor(vendorId: String) {
        if (vendorId.isBlank() || _uiState.value.vendor?.id == vendorId) return
        viewModelScope.launch {
            val vendor = vendorRepository.getVendorById(vendorId)
            if (vendor != null) {
                _uiState.value = _uiState.value.copy(vendor = vendor)
            }
        }
    }

    fun setOrderType(type: OrderType) {
        _uiState.value = _uiState.value.copy(orderType = type, error = null)
    }

    fun updateDeliveryInfo(details: DeliveryDetails) {
        _uiState.value = _uiState.value.copy(deliveryInfo = details)
    }

    fun updateDineInInfo(details: DineInDetails) {
        _uiState.value = _uiState.value.copy(dineInInfo = details)
    }

    fun setPaymentMethod(type: PaymentType) {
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

            // Attach the unified info blocks from UI state
            val state = _uiState.value
            if (state.paymentType == PaymentType.TRANSFER) {
                val validationError = TransferPayment.validate(state.paymentBank, state.paymentRef)
                if (validationError != null) {
                    _isPlacingOrder.value = false
                    _uiState.value = _uiState.value.copy(error = validationError)
                    onResult(Resource.Error(validationError))
                    return@launch
                }
            }
            val vendorName = state.vendor?.businessName?.takeIf(String::isNotBlank)
                ?: vendorRepository.getVendorById(order.vendorId)?.businessName.orEmpty()
            val enrichedOrder = order.copy(
                type = state.orderType,
                businessName = vendorName.ifBlank { order.businessName },
                deliveryArea = state.deliveryInfo.city,
                tableNote = state.dineInInfo.tableNumber,
                paymentType = state.paymentType,
                paymentBank = if (state.paymentType == PaymentType.TRANSFER) state.paymentBank else null,
                paymentRef = if (state.paymentType == PaymentType.TRANSFER) {
                    TransferPayment.normalizeReference(state.paymentRef)
                } else {
                    null
                },
                paymentExtra = if (state.paymentType == PaymentType.TRANSFER) {
                    state.paymentExtra.trim().takeIf(String::isNotEmpty)
                } else {
                    null
                },
                paymentStatus = if (state.paymentType == PaymentType.TRANSFER) {
                    PaymentStatus.PENDING_CHECK
                } else {
                    PaymentStatus.NOT_REQUIRED
                },
                deliveryFee = com.example.food.domain.manager.PricingEngine.calculateDeliveryFee(state.orderType),
                total = order.foodTotal + com.example.food.domain.manager.PricingEngine.calculateDeliveryFee(state.orderType)
            )

            val result = unifiedOrderManager.placeOrder(enrichedOrder, deliveryContact)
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
