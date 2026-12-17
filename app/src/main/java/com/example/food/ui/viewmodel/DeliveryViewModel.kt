package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.data.model.DeliveryContact
import com.example.food.data.model.Order
import com.example.food.domain.manager.DeliveryManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeliveryUiState(
    val openDeliveries: List<Order> = emptyList(),
    val activeDelivery: Order? = null,
    val customerContact: DeliveryContact? = null,
    val historyDeliveries: List<Order> = emptyList(),
    val isLoading: Boolean = false,
    val isClaiming: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class DeliveryViewModel : ViewModel() {
    private val manager = DeliveryManager()
    private val _uiState = MutableStateFlow(DeliveryUiState())
    val uiState: StateFlow<DeliveryUiState> = _uiState.asStateFlow()

    private var openDeliveriesJob: Job? = null
    private var activeDeliveryJob: Job? = null
    private var historyDeliveriesJob: Job? = null
    private var contactJob: Job? = null
    private var isObserving = false

    fun startObserving() {
        if (isObserving) return
        isObserving = true
        observeOpenDeliveries()
        observeMyActiveDelivery()
        observeMyCompletedDeliveries()
    }

    fun reportError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    private fun observeOpenDeliveries() {
        openDeliveriesJob?.cancel()
        openDeliveriesJob = viewModelScope.launch {
            manager.observeOpenDeliveries().collect { result ->
                when (result) {
                    is Resource.Success -> _uiState.update { state ->
                        state.copy(
                            openDeliveries = result.data.orEmpty(),
                            isLoading = false
                        )
                    }
                    is Resource.Error -> _uiState.update {
                        it.copy(errorMessage = result.message, isLoading = false)
                    }
                    is Resource.Loading -> _uiState.update { it.copy(isLoading = true) }
                }
            }
        }
    }

    private fun observeMyCompletedDeliveries() {
        historyDeliveriesJob?.cancel()
        historyDeliveriesJob = viewModelScope.launch {
            manager.observeMyCompletedDeliveries().collect { result ->
                when (result) {
                    is Resource.Success -> _uiState.update {
                        it.copy(historyDeliveries = result.data.orEmpty())
                    }
                    is Resource.Error -> _uiState.update {
                        it.copy(errorMessage = result.message)
                    }
                    is Resource.Loading -> Unit
                }
            }
        }
    }

    private fun observeMyActiveDelivery() {
        activeDeliveryJob?.cancel()
        activeDeliveryJob = viewModelScope.launch {
            manager.observeMyActiveDelivery().collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val order = result.data
                        _uiState.update {
                            it.copy(
                                activeDelivery = order,
                                customerContact = if (order == null) null else it.customerContact
                            )
                        }
                        contactJob?.cancel()
                        if (order != null) loadCustomerContact(order.orderId)
                    }
                    is Resource.Error -> _uiState.update { it.copy(errorMessage = result.message) }
                    is Resource.Loading -> Unit
                }
            }
        }
    }

    private fun loadCustomerContact(orderId: String) {
        contactJob = viewModelScope.launch {
            when (val result = manager.getCustomerContact(orderId)) {
                is Resource.Success -> _uiState.update { it.copy(customerContact = result.data) }
                is Resource.Error -> _uiState.update { it.copy(errorMessage = result.message) }
                is Resource.Loading -> Unit
            }
        }
    }

    fun claim(orderId: String) {
        if (_uiState.value.isClaiming) return
        viewModelScope.launch {
            _uiState.update { it.copy(isClaiming = true, errorMessage = null) }
            when (val result = manager.claim(orderId)) {
                is Resource.Success -> _uiState.update {
                    it.copy(isClaiming = false, successMessage = "Delivery claimed.")
                }
                is Resource.Error -> _uiState.update {
                    it.copy(isClaiming = false, errorMessage = result.message ?: "Failed to claim delivery.")
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun release(orderId: String) {
        viewModelScope.launch {
            when (val result = manager.release(orderId)) {
                is Resource.Success -> _uiState.update {
                    it.copy(successMessage = "Delivery released.")
                }
                is Resource.Error -> _uiState.update {
                    it.copy(errorMessage = result.message ?: "Failed to release delivery.")
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun markPickedUp(orderId: String) = updateDelivery(orderId, manager::markPickedUp)

    fun markArrived(orderId: String) = updateDelivery(orderId, manager::markArrived)

    fun markDelivered(orderId: String) = updateDelivery(orderId, manager::markDelivered)

    private fun updateDelivery(orderId: String, action: suspend (String) -> Resource<Unit>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = action(orderId)) {
                is Resource.Success -> _uiState.update {
                    it.copy(isLoading = false, successMessage = "Delivery status updated.")
                }
                is Resource.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.message ?: "Failed to update delivery.")
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
