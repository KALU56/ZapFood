package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.data.model.DeliveryAssignment
import com.example.food.data.model.DriverLocation
import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import com.example.food.data.model.OrderType
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeliveryTrackingUiState(
    val order: Order? = null,
    val driverLocation: DriverLocation? = null,
    val isLocationStale: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class DeliveryTrackingViewModel : ViewModel() {
    private val db = FirebaseFirestore.getInstance()
    private val _uiState = MutableStateFlow(DeliveryTrackingUiState())
    val uiState: StateFlow<DeliveryTrackingUiState> = _uiState.asStateFlow()

    private var orderListener: ListenerRegistration? = null
    private var locationListener: ListenerRegistration? = null

    fun observeDelivery(orderId: String) {
        _uiState.update { it.copy(isLoading = true) }
        orderListener?.remove()
        orderListener = db.collection("orders").document(orderId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.localizedMessage) }
                    return@addSnapshotListener
                }
                val order = snapshot?.toObject(Order::class.java)
                _uiState.update { it.copy(order = order, isLoading = false) }

                val driverId = order?.deliveryAssignment?.driverId
                val isOnTheWay = order?.orderStatus == OrderStatus.ON_THE_WAY

                if (isOnTheWay && !driverId.isNullOrEmpty()) {
                    observeDriverLocation(driverId)
                } else {
                    locationListener?.remove()
                    locationListener = null
                    _uiState.update { it.copy(driverLocation = null, isLocationStale = false) }
                }
            }
    }

    private fun observeDriverLocation(driverId: String) {
        locationListener?.remove()
        locationListener = db.collection("driver_locations").document(driverId)
            .addSnapshotListener { snapshot, _ ->
                val loc = snapshot?.toObject(DriverLocation::class.java)
                val updatedAt = loc?.updatedAt?.toDate()?.time ?: 0L
                val isStale = System.currentTimeMillis() - updatedAt > 120_000L // 120 seconds
                _uiState.update { it.copy(driverLocation = loc, isLocationStale = isStale) }
            }
    }

    override fun onCleared() {
        super.onCleared()
        orderListener?.remove()
        locationListener?.remove()
    }
}
