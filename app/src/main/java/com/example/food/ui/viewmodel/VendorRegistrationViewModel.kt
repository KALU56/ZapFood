package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.data.model.*
import com.example.food.data.repository.VendorRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class VendorRegistrationState {
    object Idle : VendorRegistrationState()
    object Loading : VendorRegistrationState()
    object Success : VendorRegistrationState()
    data class Error(val message: String) : VendorRegistrationState()
}

class VendorRegistrationViewModel(
    private val vendorRepository: VendorRepository = VendorRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<VendorRegistrationState>(VendorRegistrationState.Idle)
    val uiState: StateFlow<VendorRegistrationState> = _uiState.asStateFlow()

    // Form State
    var businessName = MutableStateFlow("")
    var businessAddress = MutableStateFlow("")
    // Hybrid: Multiple types
    var businessTypes = MutableStateFlow(listOf(VendorType.RESTAURANT))
    var description = MutableStateFlow("")
    var phoneNumber = MutableStateFlow("")
    var deliveryRadius = MutableStateFlow(5.0)
    var cuisineTypes = MutableStateFlow(listOf<String>())
    
    // Service Tags
    var serviceTags = MutableStateFlow(listOf<ServiceTag>())
    
    // Payment account details
    var payAccountType = MutableStateFlow("Telebirr")
    var payAccountNumber = MutableStateFlow("")
    var payoutAccountName = MutableStateFlow("")

    fun toggleBusinessType(type: VendorType) {
        val current = businessTypes.value.toMutableList()
        if (current.contains(type)) {
            if (current.size > 1) current.remove(type)
        } else {
            current.add(type)
        }
        businessTypes.value = current
    }

    fun toggleServiceTag(tag: ServiceTag) {
        val current = serviceTags.value.toMutableList()
        if (current.contains(tag)) {
            current.remove(tag)
        } else {
            current.add(tag)
        }
        serviceTags.value = current
    }

    fun register(userId: String) {
        val trimmedName = businessName.value.trim()
        val trimmedLocation = businessAddress.value.trim()
        val trimmedPhone = phoneNumber.value.trim()
        val trimmedAccountType = payAccountType.value.trim()
        val trimmedAccountNumber = payAccountNumber.value.trim()
        val trimmedAccountName = payoutAccountName.value.trim()

        if (trimmedName.isBlank() ||
            trimmedLocation.isBlank() ||
            trimmedPhone.isBlank() ||
            trimmedAccountType.isBlank() ||
            trimmedAccountNumber.isBlank() ||
            trimmedAccountName.isBlank()
        ) {
            _uiState.value = VendorRegistrationState.Error(
                "Please fill in shop name, location, phone, payment account type, account number, and account name."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = VendorRegistrationState.Loading

            val vendor = Vendor(
                id = userId,
                userId = userId,
                businessName = trimmedName,
                businessAddress = trimmedLocation,
                businessTypes = businessTypes.value,
                description = description.value.trim(),
                phoneNumber = trimmedPhone,
                payAccountType = trimmedAccountType,
                payAccountNumber = trimmedAccountNumber,
                payAccountName = trimmedAccountName,
                deliveryRadiusKm = deliveryRadius.value,
                cuisineTypes = cuisineTypes.value,
                serviceTags = serviceTags.value,
                profileCompleted = true
            )

            val success = vendorRepository.registerVendor(vendor)
            if (success) {
                _uiState.value = VendorRegistrationState.Success
            } else {
                _uiState.value = VendorRegistrationState.Error("Registration failed. Please try again.")
            }
        }
    }

    fun resetState() {
        _uiState.value = VendorRegistrationState.Idle
    }
}
