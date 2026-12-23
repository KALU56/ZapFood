package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.data.model.DeliveryApplicationForm
import com.example.food.data.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.food.core.connectivity.AppNetworkGuard
import com.example.food.core.connectivity.NetworkGuardResult

data class DeliveryApplicationUiState(
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

class DeliveryApplicationViewModel(
    private val userRepository: UserRepository = UserRepository()
) : ViewModel() {
    private val _uiState = MutableStateFlow(DeliveryApplicationUiState())
    val uiState: StateFlow<DeliveryApplicationUiState> = _uiState.asStateFlow()

    fun submit(userId: String, form: DeliveryApplicationForm) {
        if (_uiState.value.isSubmitting) return
        if (userId.isBlank()) {
            _uiState.value = DeliveryApplicationUiState(errorMessage = "Sign in to apply.")
            return
        }
        if (!form.isValid()) {
            _uiState.value = DeliveryApplicationUiState(
                errorMessage = "Enter your student ID, national ID, department, and phone number."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = DeliveryApplicationUiState(isSubmitting = true)
            try {
                val guarded = AppNetworkGuard.guard.run("delivery_application:$userId") {
                    userRepository.submitDeliveryApplication(userId, form)
                }
                when (guarded) {
                    is NetworkGuardResult.Success -> _uiState.value = DeliveryApplicationUiState()
                    is NetworkGuardResult.Offline -> _uiState.value = DeliveryApplicationUiState(
                        errorMessage = "No internet. This action needs a connection. Try again when you are online."
                    )
                    is NetworkGuardResult.Timeout, is NetworkGuardResult.Failure ->
                        _uiState.value = DeliveryApplicationUiState(
                            errorMessage = "Could not reach the server. Check your connection and try again."
                        )
                    is NetworkGuardResult.Duplicate -> Unit
                }
            } catch (e: Exception) {
                _uiState.value = DeliveryApplicationUiState(
                    errorMessage = e.localizedMessage ?: "Could not submit the application."
                )
            }
        }
    }
}
