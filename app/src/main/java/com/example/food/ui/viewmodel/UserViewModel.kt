package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.data.model.User
import com.example.food.data.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class UserViewModel(
    private val userRepository: UserRepository = UserRepository(),
    private val profileRepository: com.example.food.data.repository.UserProfileRepository = com.example.food.data.repository.UserProfileRepository()
) : ViewModel() {

    private val _uploadProgress = MutableStateFlow<Int?>(null)
    val uploadProgress: StateFlow<Int?> = _uploadProgress.asStateFlow()

    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()

    private val _isVendorProfileComplete = MutableStateFlow<Boolean?>(null)
    val isVendorProfileComplete: StateFlow<Boolean?> = _isVendorProfileComplete.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val vendorRepository = com.example.food.data.repository.VendorRepository()

    init {
        fetchUser()
    }

    private fun fetchUser() {
        viewModelScope.launch {
            userRepository.getUserProfile().collect { profile ->
                if (profile != null && profile.role == com.example.food.data.model.UserRole.VENDOR) {
                    try {
                        val vendor = vendorRepository.getVendorByUserId(profile.userId)
                        if (vendor != null) {
                            _user.value = profile.copy(businessName = vendor.businessName)
                            _isVendorProfileComplete.value = true
                        } else {
                            _user.value = profile
                            _isVendorProfileComplete.value = false
                        }
                    } catch (e: Exception) {
                        _user.value = profile
                        _isVendorProfileComplete.value = false
                    }
                } else {
                    _user.value = profile
                    _isVendorProfileComplete.value = null
                }
            }
        }
    }
    fun updateRole(newRole: com.example.food.data.model.UserRole) {
        val currentUser = _user.value ?: return
        _user.value = currentUser.copy(role = newRole)
    }

    fun updateProfile(updatedUser: User) {
        viewModelScope.launch {
            try {
                profileRepository.updateProfile(updatedUser)
                _user.value = updatedUser
                _errorMessage.value = null
            } catch (e: Exception) {
                _errorMessage.value = "Failed to update profile: ${e.localizedMessage}"
            }
        }
    }

    fun uploadProfilePicture(uri: android.net.Uri, contentResolver: android.content.ContentResolver) {
        val userId = _user.value?.userId ?: return
        viewModelScope.launch {
            try {
                profileRepository.uploadProfilePicture(userId, uri, contentResolver).collect { status ->
                    when (status) {
                        is com.example.food.data.repository.UploadStatus.Progress -> {
                            _uploadProgress.value = status.percentage
                        }
                        is com.example.food.data.repository.UploadStatus.Success -> {
                            _uploadProgress.value = null
                            profileRepository.updatePhotoUrl(userId, status.downloadUrl)
                            _user.value = _user.value?.copy(photoUrl = status.downloadUrl)
                            _errorMessage.value = null
                        }
                        is com.example.food.data.repository.UploadStatus.Error -> {
                            _uploadProgress.value = null
                            _errorMessage.value = status.message
                        }
                    }
                }
            } catch (e: Exception) {
                _uploadProgress.value = null
                _errorMessage.value = "Upload failed: ${e.localizedMessage}"
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun deleteAccount(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val result = userRepository.deleteAccount()
            if (result.isSuccess) {
                _user.value = null
                onSuccess()
            } else {
                _errorMessage.value = "Failed to delete account: ${result.exceptionOrNull()?.localizedMessage}"
            }
        }
    }
}
