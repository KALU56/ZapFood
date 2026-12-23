package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.data.model.User
import com.example.food.domain.usecase.ProfileUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.food.core.connectivity.AppNetworkGuard
import com.example.food.core.connectivity.NetworkGuardResult

sealed class ProfileState {
    object Idle : ProfileState()
    object Loading : ProfileState()
    object Success : ProfileState()
    data class Error(val message: String) : ProfileState()
}

class ProfileViewModel(
    private val profileUseCase: ProfileUseCase = ProfileUseCase()
) : ViewModel() {

    private val _profileState = MutableStateFlow<ProfileState>(ProfileState.Idle)
    val profileState: StateFlow<ProfileState> = _profileState.asStateFlow()

    fun updateGeneralProfile(user: User) {
        viewModelScope.launch {
            val guarded = AppNetworkGuard.guard.run("profile_save:${user.userId}") {
                var result: Resource<Unit> = Resource.Loading()
                profileUseCase.updateProfile(user).collect { resource -> result = resource }
                result
            }
            when (guarded) {
                is NetworkGuardResult.Success -> handleResource(guarded.value)
                is NetworkGuardResult.Offline ->
                    handleResource(Resource.Error("No internet. This action needs a connection. Try again when you are online."))
                is NetworkGuardResult.Timeout ->
                    handleResource(Resource.Error("Could not reach the server. Check your connection and try again."))
                is NetworkGuardResult.Failure ->
                    handleResource(Resource.Error("Could not reach the server. Check your connection and try again."))
                is NetworkGuardResult.Duplicate -> Unit
            }
        }
    }

    fun updateCustomerPreferences(userId: String, preferences: List<String>, dietaryNeeds: List<String>) {
        viewModelScope.launch {
            runGuardedProfile("profile_preferences:$userId") {
                profileUseCase.updateCustomerPreferences(userId, preferences, dietaryNeeds)
            }
        }
    }

    fun updateVendorInfo(userId: String, cuisineType: String, address: String) {
        viewModelScope.launch {
            runGuardedProfile("profile_vendor:$userId") {
                profileUseCase.updateVendorBusinessInfo(userId, cuisineType, address)
            }
        }
    }

    private suspend fun runGuardedProfile(
        key: String,
        action: suspend () -> kotlinx.coroutines.flow.Flow<Resource<Unit>>
    ) {
        val guarded = AppNetworkGuard.guard.run(key) {
            var result: Resource<Unit> = Resource.Loading()
            action().collect { resource -> result = resource }
            result
        }
        when (guarded) {
            is NetworkGuardResult.Success -> handleResource(guarded.value)
            is NetworkGuardResult.Offline ->
                handleResource(Resource.Error("No internet. This action needs a connection. Try again when you are online."))
            is NetworkGuardResult.Timeout ->
                handleResource(Resource.Error("Could not reach the server. Check your connection and try again."))
            is NetworkGuardResult.Failure ->
                handleResource(Resource.Error("Could not reach the server. Check your connection and try again."))
            is NetworkGuardResult.Duplicate -> Unit
        }
    }

    private fun handleResource(resource: Resource<Unit>) {
        when (resource) {
            is Resource.Loading -> _profileState.value = ProfileState.Loading
            is Resource.Success -> _profileState.value = ProfileState.Success
            is Resource.Error -> _profileState.value = ProfileState.Error(resource.message ?: "Update failed")
        }
    }

    fun resetState() {
        _profileState.value = ProfileState.Idle
    }
}
