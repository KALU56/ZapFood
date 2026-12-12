package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.data.model.DeliveryContact
import com.example.food.data.model.DeliveryRequest
import com.example.food.data.model.Driver
import com.example.food.data.model.Order
import com.example.food.data.repository.FirebaseDeliveryRepository
import com.example.food.data.repository.OrderRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeliveryUiState(
    val driver: Driver? = null,
    val openRequests: List<DeliveryRequest> = emptyList(),
    val activeRequest: DeliveryRequest? = null,
    val order: Order? = null,
    val customerContact: DeliveryContact? = null,
    val historyRequests: List<DeliveryRequest> = emptyList(),
    val skippedRequestIds: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val isAccepting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class DeliveryViewModel : ViewModel() {
    private val repository = FirebaseDeliveryRepository()
    private val orderRepository = OrderRepository()

    private val _uiState = MutableStateFlow(DeliveryUiState())
    val uiState: StateFlow<DeliveryUiState> = _uiState.asStateFlow()

    private var requestsJob: Job? = null
    private var activeRequestJob: Job? = null
    private var historyJob: Job? = null

    fun initDriver(driver: Driver) {
        _uiState.update { it.copy(driver = driver) }
        observeRequests()
        observeActiveRequest(driver.uid)
        observeHistory(driver.uid)
    }

    fun reportError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    private fun observeRequests() {
        requestsJob?.cancel()
        requestsJob = viewModelScope.launch {
            repository.observeOpenRequests().collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val requests = result.data.orEmpty()
                        _uiState.update { state ->
                            state.copy(
                                openRequests = requests.filter { it.orderId !in state.skippedRequestIds },
                                isLoading = false
                            )
                        }
                    }
                    is Resource.Error -> {
                        _uiState.update { it.copy(errorMessage = result.message, isLoading = false) }
                    }
                    is Resource.Loading -> {
                        _uiState.update { it.copy(isLoading = true) }
                    }
                }
            }
        }
    }

    private fun observeActiveRequest(driverId: String) {
        activeRequestJob?.cancel()
        activeRequestJob = viewModelScope.launch {
            repository.observeActiveRequestForDriver(driverId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val request = result.data
                        _uiState.update {
                            it.copy(
                                activeRequest = request,
                                order = if (request == null) null else it.order,
                                customerContact = if (request == null) null else it.customerContact
                            )
                        }
                        request?.let { fetchOrderAndContact(it.orderId) }
                    }
                    is Resource.Error -> {
                        _uiState.update { it.copy(errorMessage = result.message) }
                    }
                    is Resource.Loading -> Unit
                }
            }
        }
    }

    private fun fetchOrderAndContact(orderId: String) {
        viewModelScope.launch {
            val order = orderRepository.getOrderById(orderId)
            _uiState.update { it.copy(order = order) }
            val contactResult = repository.getCustomerContact(orderId)
            if (contactResult is Resource.Success) {
                _uiState.update { it.copy(customerContact = contactResult.data) }
            }
        }
    }

    private fun observeHistory(driverId: String) {
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            repository.observeDriverHistory(driverId).collect { result ->
                when (result) {
                    is Resource.Success -> _uiState.update {
                        it.copy(historyRequests = result.data.orEmpty())
                    }
                    is Resource.Error -> _uiState.update {
                        it.copy(errorMessage = result.message)
                    }
                    is Resource.Loading -> Unit
                }
            }
        }
    }

    fun acceptRequest(orderId: String) {
        val driver = _uiState.value.driver ?: return
        if (_uiState.value.isAccepting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAccepting = true, errorMessage = null) }
            when (val result = repository.acceptRequest(orderId, driver)) {
                is Resource.Success -> {
                    _uiState.update { it.copy(isAccepting = false, successMessage = "Request accepted.") }
                }
                is Resource.Error -> {
                    val message = if (result.message?.contains("AlreadyTaken") == true) {
                        "This request was already taken by another student."
                    } else {
                        result.message ?: "Failed to accept request."
                    }
                    _uiState.update { it.copy(isAccepting = false, errorMessage = message) }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun skipRequest(orderId: String) {
        _uiState.update { state ->
            val skipped = state.skippedRequestIds + orderId
            state.copy(
                skippedRequestIds = skipped,
                openRequests = state.openRequests.filter { it.orderId !in skipped }
            )
        }
    }

    fun markPickedUp(orderId: String) {
        val driver = _uiState.value.driver ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = repository.markPickedUp(orderId, driver.uid)) {
                is Resource.Success -> _uiState.update {
                    it.copy(isLoading = false, successMessage = "Order marked as picked up.")
                }
                is Resource.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.message ?: "Failed to pick up order.")
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun markDelivered(orderId: String) {
        val driver = _uiState.value.driver ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = repository.markDelivered(orderId, driver.uid)) {
                is Resource.Success -> _uiState.update {
                    it.copy(isLoading = false, successMessage = "Delivery completed.")
                }
                is Resource.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.message ?: "Failed to deliver order.")
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
