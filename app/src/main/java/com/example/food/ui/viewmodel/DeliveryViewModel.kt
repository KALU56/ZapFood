package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.data.model.DeliveryContact
import com.example.food.data.model.Order
import com.example.food.domain.manager.DeliveryManager
import com.example.food.data.repository.VendorRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.example.food.core.connectivity.AppNetworkGuard
import com.example.food.core.connectivity.NetworkGuardResult

data class DeliveryUiState(
    val openDeliveries: List<Order> = emptyList(),
    val openVendorAddresses: Map<String, String> = emptyMap(),
    val activeDeliveries: List<Order> = emptyList(),
    val customerContactsByOrder: Map<String, DeliveryContact?> = emptyMap(),
    val historyDeliveries: List<Order> = emptyList(),
    val isLoading: Boolean = false,
    val isActiveLoading: Boolean = false,
    val isHistoryLoading: Boolean = false,
    val isClaiming: Boolean = false,
    val isUpdating: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class DeliveryViewModel : ViewModel() {
    private val manager = DeliveryManager()
    private val vendorRepository = VendorRepository()
    private val _uiState = MutableStateFlow(DeliveryUiState())
    val uiState: StateFlow<DeliveryUiState> = _uiState.asStateFlow()

    private var openDeliveriesJob: Job? = null
    private var activeDeliveryJob: Job? = null
    private var historyDeliveriesJob: Job? = null
    private val contactJobs = mutableMapOf<String, Job>()
    private var isObserving = false
    private var isWatchingOpenDeliveries = false
    private val loadedVendorAddresses = mutableMapOf<String, String>()

    fun startObserving(watchOpenDeliveries: Boolean) {
        if (!isObserving) {
            isObserving = true
            observeMyActiveDeliveries()
            observeMyCompletedDeliveries()
        }
        setAvailableWatching(watchOpenDeliveries)
        viewModelScope.launch {
            delay(10_000)
            val state = _uiState.value
            if (state.isLoading || state.isActiveLoading || state.isHistoryLoading) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isActiveLoading = false,
                        isHistoryLoading = false,
                        errorMessage = if (it.openDeliveries.isEmpty() &&
                            it.activeDeliveries.isEmpty() &&
                            it.historyDeliveries.isEmpty()
                        ) "No connection" else it.errorMessage
                    )
                }
            }
        }
    }

    fun setAvailableWatching(available: Boolean, forceRefresh: Boolean = false) {
        if (!isObserving) return
        if (isWatchingOpenDeliveries == available && !forceRefresh) return
        isWatchingOpenDeliveries = available
        if (available) {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null)
            }
            observeOpenDeliveries()
        } else {
            openDeliveriesJob?.cancel()
            openDeliveriesJob = null
            _uiState.update { it.copy(openDeliveries = emptyList(), isLoading = false) }
        }
    }

    fun stopObserving() {
        isObserving = false
        isWatchingOpenDeliveries = false
        openDeliveriesJob?.cancel()
        activeDeliveryJob?.cancel()
        historyDeliveriesJob?.cancel()
        contactJobs.values.forEach { it.cancel() }
        contactJobs.clear()
        contactJobs.values.forEach { it.cancel() }
        contactJobs.clear()
        openDeliveriesJob = null
        activeDeliveryJob = null
        historyDeliveriesJob = null
        _uiState.update {
            it.copy(openDeliveries = emptyList(), isLoading = false)
        }
    }

    fun retryObserving() {
        val shouldWatchOpenDeliveries = isWatchingOpenDeliveries
        isObserving = false
        isWatchingOpenDeliveries = false
        openDeliveriesJob?.cancel()
        activeDeliveryJob?.cancel()
        historyDeliveriesJob?.cancel()
        _uiState.update {
            it.copy(
                errorMessage = null,
                isLoading = true,
                isActiveLoading = true,
                isHistoryLoading = true
            )
        }
        startObserving(shouldWatchOpenDeliveries)
    }

    fun reportError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    private fun observeOpenDeliveries() {
        openDeliveriesJob?.cancel()
        openDeliveriesJob = viewModelScope.launch {
            manager.observeOpenDeliveries().collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val orders = result.data.orEmpty()
                        _uiState.update { state ->
                            state.copy(openDeliveries = orders, isLoading = false)
                        }
                        loadOpenVendorAddresses(orders)
                    }
                    is Resource.Error -> _uiState.update {
                        it.copy(errorMessage = friendlyError(result.message), isLoading = false)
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
                        it.copy(
                            historyDeliveries = result.data.orEmpty(),
                            isHistoryLoading = false
                        )
                    }
                    is Resource.Error -> _uiState.update {
                        it.copy(errorMessage = friendlyError(result.message), isHistoryLoading = false)
                    }
                    is Resource.Loading -> _uiState.update { it.copy(isHistoryLoading = true) }
                }
            }
        }
    }

    private fun observeMyActiveDeliveries() {
        activeDeliveryJob?.cancel()
        activeDeliveryJob = viewModelScope.launch {
            manager.observeMyActiveDeliveries().collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val orders = result.data.orEmpty().sortedBy { it.createdAt }
                        val retainedIds = orders.mapTo(mutableSetOf<String>()) { it.orderId }
                        contactJobs.keys.filterNot(retainedIds::contains).forEach { orderId ->
                            contactJobs.remove(orderId)?.cancel()
                        }
                        val contacts = _uiState.value.customerContactsByOrder
                            .filterKeys { key -> key in retainedIds }
                        _uiState.update {
                            it.copy(
                                activeDeliveries = orders,
                                customerContactsByOrder = contacts,
                                isActiveLoading = false
                            )
                        }
                        orders.forEach(::loadActiveOrderDetails)
                    }
                    is Resource.Error -> _uiState.update {
                        it.copy(errorMessage = friendlyError(result.message), isActiveLoading = false)
                    }
                    is Resource.Loading -> _uiState.update { it.copy(isActiveLoading = true) }
                }
            }
        }
    }

    private fun loadActiveOrderDetails(order: Order) {
        if (order.orderId !in _uiState.value.customerContactsByOrder &&
            order.orderId !in contactJobs
        ) {
            loadCustomerContact(order.orderId)
        }
    }

    private fun loadOpenVendorAddresses(orders: List<Order>) {
        val vendorIds = orders.map { it.vendorId }.distinct()
            .filter { it.isNotBlank() && it !in loadedVendorAddresses }
        if (vendorIds.isEmpty()) return
        viewModelScope.launch {
            vendorIds.forEach { vendorId ->
                val address = vendorRepository.getVendorById(vendorId)?.businessAddress.orEmpty()
                loadedVendorAddresses[vendorId] = address
            }
            _uiState.update { it.copy(openVendorAddresses = loadedVendorAddresses.toMap()) }
        }
    }

    private fun loadCustomerContact(orderId: String) {
        contactJobs[orderId] = viewModelScope.launch {
            when (val result = manager.getCustomerContact(orderId)) {
                is Resource.Success -> _uiState.update {
                    val updatedContacts = it.customerContactsByOrder + (orderId to result.data)
                    it.copy(
                        customerContactsByOrder = updatedContacts,
                    )
                }
                is Resource.Error -> _uiState.update {
                    it.copy(errorMessage = friendlyError(result.message))
                }
                is Resource.Loading -> Unit
            }
            contactJobs.remove(orderId)
        }
    }

    fun claim(orderId: String) {
        if (_uiState.value.isClaiming) return
        viewModelScope.launch {
            _uiState.update { it.copy(isClaiming = true, errorMessage = null) }
            val guarded = AppNetworkGuard.guard.run("claim_delivery:$orderId") { manager.claim(orderId) }
            when (val result = guarded) {
                is NetworkGuardResult.Success -> when (val action = result.value) {
                    is Resource.Success -> _uiState.update {
                    it.copy(isClaiming = false, successMessage = "Delivery claimed.")
                    }
                    is Resource.Error -> _uiState.update {
                        it.copy(isClaiming = false, errorMessage = friendlyError(action.message))
                    }
                    is Resource.Loading -> _uiState.update { it.copy(isClaiming = false) }
                }
                is NetworkGuardResult.Offline -> _uiState.update {
                    it.copy(isClaiming = false, errorMessage = "No internet. This action needs a connection. Try again when you are online.")
                }
                is NetworkGuardResult.Timeout, is NetworkGuardResult.Failure -> _uiState.update {
                    it.copy(isClaiming = false, errorMessage = "Could not reach the server. Check your connection and try again.")
                }
                is NetworkGuardResult.Duplicate -> Unit
            }
        }
    }

    fun release(orderId: String) {
        if (_uiState.value.isUpdating) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdating = true, errorMessage = null) }
            val guarded = AppNetworkGuard.guard.run("release_delivery:$orderId") { manager.release(orderId) }
            when (val result = guarded) {
                is NetworkGuardResult.Success -> when (val action = result.value) {
                    is Resource.Success -> {
                        _uiState.update {
                            it.copy(isUpdating = false, successMessage = "Delivery released.")
                        }
                        if (isWatchingOpenDeliveries) setAvailableWatching(true, forceRefresh = true)
                    }
                    is Resource.Error -> _uiState.update {
                        it.copy(isUpdating = false, errorMessage = friendlyError(action.message))
                    }
                    is Resource.Loading -> _uiState.update { it.copy(isUpdating = false) }
                }
                is NetworkGuardResult.Offline -> _uiState.update {
                    it.copy(isUpdating = false, errorMessage = "No internet. This action needs a connection. Try again when you are online.")
                }
                is NetworkGuardResult.Timeout, is NetworkGuardResult.Failure -> _uiState.update {
                    it.copy(isUpdating = false, errorMessage = "Could not reach the server. Check your connection and try again.")
                }
                is NetworkGuardResult.Duplicate -> Unit
            }
        }
    }

    fun markPickedUp(orderId: String) = updateDelivery(orderId, manager::markPickedUp)

    fun markArrived(orderId: String) = updateDelivery(orderId, manager::markArrived)

    fun markDelivered(orderId: String) = updateDelivery(orderId, manager::markDelivered)

    private fun updateDelivery(orderId: String, action: suspend (String) -> Resource<Unit>) {
        if (_uiState.value.isUpdating) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdating = true, errorMessage = null) }
            val guarded = AppNetworkGuard.guard.run("update_delivery:$orderId") { action(orderId) }
            when (val result = guarded) {
                is NetworkGuardResult.Success -> when (val value = result.value) {
                    is Resource.Success -> {
                        _uiState.update {
                            it.copy(isUpdating = false, successMessage = "Delivery status updated.")
                        }
                        if (isWatchingOpenDeliveries) setAvailableWatching(true, forceRefresh = true)
                    }
                    is Resource.Error -> _uiState.update {
                        it.copy(isUpdating = false, errorMessage = friendlyError(value.message))
                    }
                    is Resource.Loading -> _uiState.update { it.copy(isUpdating = false) }
                }
                is NetworkGuardResult.Offline -> _uiState.update {
                    it.copy(isUpdating = false, errorMessage = "No internet. This action needs a connection. Try again when you are online.")
                }
                is NetworkGuardResult.Timeout, is NetworkGuardResult.Failure -> _uiState.update {
                    it.copy(isUpdating = false, errorMessage = "Could not reach the server. Check your connection and try again.")
                }
                is NetworkGuardResult.Duplicate -> Unit
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    private fun friendlyError(message: String?): String =
        if (message?.contains("permission denied", ignoreCase = true) == true) {
            "This action is not available for this delivery. Refresh and try again."
        } else {
            message ?: "Could not complete this delivery action. Try again."
        }
}
