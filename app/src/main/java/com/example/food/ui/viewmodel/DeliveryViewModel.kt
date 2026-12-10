package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.data.model.*
import com.example.food.data.repository.FirebaseDeliveryRepository
import com.example.food.data.repository.OrderRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class DeliveryUiState(
    val driver: Driver? = null,
    val driverPresence: DriverPresence? = null,
    val openRequests: List<DeliveryRequest> = emptyList(),
    val activeRequest: DeliveryRequest? = null,
    val order: Order? = null,
    val customerContact: DeliveryContact? = null,
    val historyRequests: List<DeliveryRequest> = emptyList(),
    val skippedRequestIds: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val isAccepting: Boolean = false,
    val isUpdatingPresence: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class DeliveryViewModel(
    private val driverRepository: com.example.food.data.repository.DriverRepository =
        com.example.food.data.repository.FirebaseDriverRepository()
) : ViewModel() {
    private val repository = FirebaseDeliveryRepository()
    private val orderRepository = OrderRepository()
    private val db = FirebaseFirestore.getInstance()

    private val _uiState = MutableStateFlow(DeliveryUiState())
    val uiState: StateFlow<DeliveryUiState> = _uiState.asStateFlow()

    private var requestsJob: Job? = null
    private var activeRequestJob: Job? = null
    private var presenceListener: ListenerRegistration? = null
    private var historyJob: Job? = null

    fun initDriver(driver: Driver) {
        _uiState.update { it.copy(driver = driver) }
        observePresence(driver.uid)
        observeRequests(driver.uid)
        observeHistory(driver.uid)
    }

    private fun observePresence(driverId: String) {
        presenceListener?.remove()
        presenceListener = db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE)
            .document(driverId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _uiState.update {
                        it.copy(
                            errorMessage = error.localizedMessage
                                ?: "Couldn't load your online status. Check your connection and try again."
                        )
                    }
                    return@addSnapshotListener
                }
                val presence = snapshot?.toObject(DriverPresence::class.java)
                _uiState.update { state ->
                    state.copy(driverPresence = presence)
                }
                val currentOrderId = presence?.currentOrderId
                if (!currentOrderId.isNullOrEmpty()) {
                    observeActiveRequest(currentOrderId)
                } else {
                    _uiState.update { it.copy(activeRequest = null, order = null, customerContact = null) }
                    activeRequestJob?.cancel()
                }
            }
    }

    fun setOnline(isOnline: Boolean, hasDriverRole: Boolean = true) {
        if (!hasDriverRole) {
            _uiState.update {
                it.copy(errorMessage = "Your driver access is not synced yet. Ask Admin to select Sync Access for your driver account.")
            }
            return
        }
        val driver = _uiState.value.driver ?: run {
            _uiState.update {
                it.copy(errorMessage = "Driver profile is not ready yet. Try again shortly.")
            }
            return
        }
        val verificationStatus = driver.verificationStatus.uppercase()
        if (verificationStatus != "APPROVED" && verificationStatus != "ACTIVE") {
            _uiState.update {
                it.copy(errorMessage = "Your driver account must be approved before going online.")
            }
            return
        }
        if (_uiState.value.isUpdatingPresence) return

        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingPresence = true, errorMessage = null) }
            when (val result = driverRepository.setOnline(driver.uid, isOnline)) {
                is Resource.Success -> {
                    _uiState.update {
                        it.copy(
                            isUpdatingPresence = false,
                            successMessage = if (isOnline) "You are online." else "You are offline."
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isUpdatingPresence = false,
                            errorMessage = result.message ?: "Couldn't update your online status."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun reportError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    private fun observeRequests(driverId: String) {
        requestsJob?.cancel()
        requestsJob = repository.observeOpenRequests(driverId)
            .onEach { res ->
                when (res) {
                    is Resource.Success -> {
                        val requests = res.data ?: emptyList()
                        _uiState.update { state ->
                            val filtered = requests.filter { it.orderId !in state.skippedRequestIds }
                            state.copy(openRequests = filtered, isLoading = false)
                        }
                    }
                    is Resource.Error -> {
                        _uiState.update { it.copy(errorMessage = res.message, isLoading = false) }
                    }
                    is Resource.Loading -> {
                        _uiState.update { it.copy(isLoading = true) }
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeActiveRequest(orderId: String) {
        activeRequestJob?.cancel()
        activeRequestJob = repository.observeRequest(orderId)
            .onEach { res ->
                if (res is Resource.Success) {
                    val req = res.data
                    _uiState.update { it.copy(activeRequest = req) }
                    if (req != null) {
                        fetchOrderAndContact(orderId)
                        if (req.status == "CANCELLED") {
                            _uiState.update { it.copy(errorMessage = "The vendor cancelled this delivery.") }
                            clearActiveDeliveryState()
                        }
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun fetchOrderAndContact(orderId: String) {
        viewModelScope.launch {
            val order = orderRepository.getOrderById(orderId)
            _uiState.update { it.copy(order = order) }
            val contactRes = repository.getCustomerContact(orderId)
            if (contactRes is Resource.Success) {
                _uiState.update { it.copy(customerContact = contactRes.data) }
            }
        }
    }

    private fun clearActiveDeliveryState() {
        val driver = _uiState.value.driver ?: return
        viewModelScope.launch {
            try {
                db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE)
                    .document(driver.uid)
                    .update(mapOf("currentOrderId" to null, "isAvailable" to true))
                    .await()
            } catch (ignored: Exception) {
            }
            _uiState.update { it.copy(activeRequest = null, order = null, customerContact = null) }
        }
    }

    private fun observeHistory(driverId: String) {
        historyJob?.cancel()
        historyJob = repository.observeDriverHistory(driverId)
            .onEach { res ->
                if (res is Resource.Success) {
                    _uiState.update { it.copy(historyRequests = res.data ?: emptyList()) }
                }
            }
            .launchIn(viewModelScope)
    }

    fun acceptRequest(orderId: String) {
        val driver = _uiState.value.driver ?: return
        if (_uiState.value.isAccepting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAccepting = true, errorMessage = null) }
            val result = repository.acceptRequest(orderId, driver)
            when (result) {
                is Resource.Success -> {
                    _uiState.update { it.copy(isAccepting = false, successMessage = "Request accepted successfully!") }
                }
                is Resource.Error -> {
                    val exc = result.message
                    val msg = when {
                        exc?.contains("RequestNotFound") == true -> "This request was not found."
                        exc?.contains("AlreadyTaken") == true -> "This request was already taken by another driver."
                        exc?.contains("DriverBusy") == true -> "You already have an active delivery."
                        exc?.contains("DriverNotReady") == true -> "You must go online first."
                        exc?.contains("Expired") == true -> "This delivery offer has expired."
                        else -> exc ?: "Failed to accept request."
                    }
                    _uiState.update { it.copy(isAccepting = false, errorMessage = msg) }
                }
                is Resource.Loading -> {}
            }
        }
    }

    fun declineRequest(orderId: String) {
        val driver = _uiState.value.driver ?: return
        viewModelScope.launch {
            repository.declineRequest(orderId, driver.uid)
        }
    }

    fun skipRequest(orderId: String) {
        _uiState.update { state ->
            val newSkipped = state.skippedRequestIds + orderId
            val filtered = state.openRequests.filter { it.orderId !in newSkipped }
            state.copy(skippedRequestIds = newSkipped, openRequests = filtered)
        }
    }

    fun markPickedUp(orderId: String) {
        val driver = _uiState.value.driver ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val res = repository.markPickedUp(orderId, driver.uid)
            when (res) {
                is Resource.Success -> {
                    _uiState.update { it.copy(isLoading = false, successMessage = "Order marked as picked up.") }
                }
                is Resource.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = res.message ?: "Failed to pick up order.") }
                }
                is Resource.Loading -> {}
            }
        }
    }

    fun markDelivered(orderId: String) {
        val driver = _uiState.value.driver ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val res = repository.markDelivered(orderId, driver.uid)
            when (res) {
                is Resource.Success -> {
                    _uiState.update { it.copy(isLoading = false, successMessage = "Delivery completed successfully!") }
                }
                is Resource.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = res.message ?: "Failed to deliver order.") }
                }
                is Resource.Loading -> {}
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        presenceListener?.remove()
    }
}
