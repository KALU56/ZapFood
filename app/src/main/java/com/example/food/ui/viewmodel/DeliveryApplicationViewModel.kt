package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.data.model.DeliveryApplicationForm
import com.example.food.data.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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
                userRepository.submitDeliveryApplication(userId, form)
                _uiState.value = DeliveryApplicationUiState()
            } catch (e: Exception) {
                _uiState.value = DeliveryApplicationUiState(
                    errorMessage = e.localizedMessage ?: "Could not submit the application."
                )
            }
        }
    }
}
