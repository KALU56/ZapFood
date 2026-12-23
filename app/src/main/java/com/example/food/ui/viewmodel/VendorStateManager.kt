package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.data.model.Vendor
import com.example.food.data.repository.VendorRealtimeRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import com.example.food.core.connectivity.AppNetworkGuard
import com.example.food.core.connectivity.NetworkGuardResult

sealed class VendorUIState {
    object Loading : VendorUIState()
    object OnboardingRequired : VendorUIState()
    object PendingReview : VendorUIState()
    object Verifying : VendorUIState()
    object Active : VendorUIState()
    object Suspended : VendorUIState()
    object Rejected : VendorUIState()
    object NotAVendor : VendorUIState()
}

class VendorStateManager @Inject constructor(
    private val repository: VendorRealtimeRepository = VendorRealtimeRepository(),
    private val statusListener: com.example.food.data.repository.VendorStatusListener = com.example.food.data.repository.VendorStatusListener(),
    private val vendorRepository: com.example.food.data.repository.VendorRepository = com.example.food.data.repository.VendorRepository()
) : ViewModel() {

    private val _vendor = MutableStateFlow<Vendor?>(null)
    val vendor: StateFlow<Vendor?> = _vendor.asStateFlow()

    private val _uiState = MutableStateFlow<VendorUIState>(VendorUIState.Loading)
    val uiState: StateFlow<VendorUIState> = _uiState.asStateFlow()

    private var observationJob: kotlinx.coroutines.Job? = null

    fun startObserving(userId: String?) {
        if (userId == null || userId.isBlank()) {
            _uiState.value = VendorUIState.NotAVendor
            return
        }

        observationJob?.cancel()
        observationJob = viewModelScope.launch {
            statusListener.listenToStatusChanges(userId).collect { vendor: com.example.food.data.model.Vendor? ->
                _vendor.value = vendor
                _uiState.value = mapVendorToUIState(vendor)
            }
        }
    }

    private fun mapVendorToUIState(vendor: Vendor?): VendorUIState {
        if (vendor == null) return VendorUIState.OnboardingRequired
        
        if (!vendor.profileCompleted) return VendorUIState.OnboardingRequired

        return when (vendor.status) {
            "pending" -> VendorUIState.PendingReview
            "approved" -> VendorUIState.Active
            "suspended" -> VendorUIState.Suspended
            "rejected" -> VendorUIState.Rejected
            else -> VendorUIState.OnboardingRequired
        }
    }

    fun completeOnboarding(vendorId: String) {
        viewModelScope.launch {
            repository.completeOnboarding(vendorId)
        }
    }

    fun toggleActiveStatus(isActive: Boolean) {
        val currentVendor = _vendor.value ?: return
        viewModelScope.launch {
            val guarded = AppNetworkGuard.guard.run("vendor_available:${currentVendor.id}") {
                com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .collection("vendors")
                    .document(currentVendor.id)
                    .update("isActive", isActive)
                    .await()
            }
            if (guarded is NetworkGuardResult.Success) return@launch
            android.util.Log.e("VendorStateManager", "Could not update store availability")
        }
    }

    suspend fun updatePaymentAccount(
        accountType: String,
        accountNumber: String,
        accountName: String
    ): com.example.food.core.util.Resource<Unit> {
        val vendorId = _vendor.value?.id
            ?: return com.example.food.core.util.Resource.Error("Vendor profile is unavailable.")
        val guarded = AppNetworkGuard.guard.run("vendor_payment_account:$vendorId") {
            vendorRepository.updatePaymentAccount(vendorId, accountType, accountNumber, accountName)
        }
        return when (guarded) {
            is NetworkGuardResult.Success -> guarded.value
            is NetworkGuardResult.Offline ->
                com.example.food.core.util.Resource.Error("No internet. This action needs a connection. Try again when you are online.")
            is NetworkGuardResult.Timeout ->
                com.example.food.core.util.Resource.Error("Could not reach the server. Check your connection and try again.")
            is NetworkGuardResult.Failure ->
                com.example.food.core.util.Resource.Error("Could not reach the server. Check your connection and try again.")
            is NetworkGuardResult.Duplicate ->
                com.example.food.core.util.Resource.Error("This action is already in progress.")
        }
    }
}

