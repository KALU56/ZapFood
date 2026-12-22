package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.data.repository.VerifyEtKeyRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class VerifyEtKeyUiState(
    val hasKey: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val message: String? = null
)

class VerifyEtKeyViewModel(
    private val repository: VerifyEtKeyRepository = VerifyEtKeyRepository()
) : ViewModel() {
    private val _uiState = MutableStateFlow(VerifyEtKeyUiState())
    val uiState: StateFlow<VerifyEtKeyUiState> = _uiState.asStateFlow()

    private var observedVendorId: String? = null
    private var observeJob: Job? = null

    fun observe(vendorId: String) {
        if (vendorId.isBlank() || (observedVendorId == vendorId && observeJob?.isActive == true)) return
        observedVendorId = vendorId
        observeJob?.cancel()
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        observeJob = viewModelScope.launch {
            repository.observeKeyExists(vendorId).collect { result ->
                when (result) {
                    is Resource.Success -> _uiState.value = _uiState.value.copy(
                        hasKey = result.data == true,
                        isLoading = false,
                        error = null
                    )
                    is Resource.Error -> _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = result.message
                    )
                    is Resource.Loading -> _uiState.value = _uiState.value.copy(isLoading = true)
                }
            }
        }
    }

    fun save(vendorId: String, key: String, onResult: (Resource<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = repository.saveKey(vendorId, key)
            if (result is Resource.Success) {
                _uiState.value = _uiState.value.copy(hasKey = true, error = null)
            } else if (result is Resource.Error) {
                _uiState.value = _uiState.value.copy(error = result.message)
            }
            onResult(result)
        }
    }

    fun remove(vendorId: String, onResult: (Resource<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = repository.removeKey(vendorId)
            if (result is Resource.Success) {
                _uiState.value = _uiState.value.copy(hasKey = false, error = null)
            } else if (result is Resource.Error) {
                _uiState.value = _uiState.value.copy(error = result.message)
            }
            onResult(result)
        }
    }
}
