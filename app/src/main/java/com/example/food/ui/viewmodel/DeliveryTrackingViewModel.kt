package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.data.model.Order
import com.example.food.data.model.OrderType
import com.example.food.data.model.toSafeOrder
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeliveryTrackingUiState(
    val order: Order? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class DeliveryTrackingViewModel : ViewModel() {
    private val db = FirebaseFirestore.getInstance()
    private val _uiState = MutableStateFlow(DeliveryTrackingUiState())
    val uiState: StateFlow<DeliveryTrackingUiState> = _uiState.asStateFlow()

    private var orderListener: ListenerRegistration? = null

    fun observeDelivery(orderId: String) {
        _uiState.update { it.copy(isLoading = true) }
        orderListener?.remove()
        orderListener = db.collection("orders").document(orderId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.localizedMessage) }
                    return@addSnapshotListener
                }
                val order = snapshot?.toSafeOrder()
                _uiState.update { it.copy(order = order, isLoading = false) }
            }
    }

    override fun onCleared() {
        super.onCleared()
        orderListener?.remove()
    }
}
