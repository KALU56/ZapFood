package com.example.food.ui.screens.auth

import com.example.food.data.remote.FCMTokenManager

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.core.error.ValidationMapper
import com.example.food.data.model.*
import com.example.food.domain.usecase.AuthUseCase
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.FirebaseAuth
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

sealed class AdvancedAuthState {
    object Idle : AdvancedAuthState()
    object Loading : AdvancedAuthState()
    data class Success(val userId: String, val role: UserRole) : AdvancedAuthState()
    data class Error(val message: String) : AdvancedAuthState()
    data class RecoverySent(val message: String) : AdvancedAuthState()
}

sealed class PhoneAuthState {
    object Idle : PhoneAuthState()
    object Loading : PhoneAuthState()
    data class CodeSent(val verificationId: String, val resendToken: com.google.firebase.auth.PhoneAuthProvider.ForceResendingToken) : PhoneAuthState()
    object Verified : PhoneAuthState()
    data class Error(val message: String) : PhoneAuthState()
}

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val authUseCase = AuthUseCase(application)

    // Validation State Flows
    private val _emailError = MutableStateFlow<String?>(null)
    val emailError: StateFlow<String?> = _emailError.asStateFlow()

    private val _passwordError = MutableStateFlow<String?>(null)
    val passwordError: StateFlow<String?> = _passwordError.asStateFlow()

    private val _fullNameError = MutableStateFlow<String?>(null)
    val fullNameError: StateFlow<String?> = _fullNameError.asStateFlow()

    private val _confirmPasswordError = MutableStateFlow<String?>(null)
    val confirmPasswordError: StateFlow<String?> = _confirmPasswordError.asStateFlow()

    fun onEmailChanged(email: String) {
        _emailError.value = ValidationMapper.getEmailErrorMessage(email)
    }

    fun onPasswordChanged(password: String) {
        _passwordError.value = ValidationMapper.getPasswordErrorMessage(password)
    }

    fun onFullNameChanged(name: String) {
        _fullNameError.value = ValidationMapper.getDisplayNameErrorMessage(name)
    }

    fun onConfirmPasswordChanged(confirm: String, password: String) {
        _confirmPasswordError.value = ValidationMapper.getPasswordMatchErrorMessage(password, confirm)
    }

    fun clearValidationErrors() {
        _emailError.value = null
        _passwordError.value = null
        _fullNameError.value = null
        _confirmPasswordError.value = null
    }

    private val _authState = MutableStateFlow<AdvancedAuthState>(AdvancedAuthState.Idle)
    val authState: StateFlow<AdvancedAuthState> = _authState.asStateFlow()

    private var loginAttempts = 0
    private var lastAttemptTime = 0L

    fun login(email: String, password: String) {
        if (isRateLimited()) return

        viewModelScope.launch {
            authUseCase.login(email, password).collect { resource ->
                when (resource) {
                    is Resource.Loading -> _authState.value = AdvancedAuthState.Loading
                    is Resource.Success -> {
                        loginAttempts = 0
                        val (user, tokens) = resource.data!!
                        FCMTokenManager().syncToken()
                        _authState.value = AdvancedAuthState.Success(user.userId, user.role)
                    }
                    is Resource.Error -> {
                        loginAttempts++
                        lastAttemptTime = System.currentTimeMillis()
                        _authState.value = AdvancedAuthState.Error(mapFirebaseErrorToKey(resource.message ?: "auth.error.login_failed"))
                    }
                }
            }
        }
    }

    fun register(fullName: String, email: String, password: String, role: UserRole) {
        viewModelScope.launch {
            authUseCase.register(fullName, email, password, role).collect { resource ->
                when (resource) {
                    is Resource.Loading -> _authState.value = AdvancedAuthState.Loading
                    is Resource.Success -> {
                        FCMTokenManager().syncToken()
                        _authState.value = AdvancedAuthState.Success(resource.data!!.userId, resource.data.role)
                    }
                    is Resource.Error -> {
                        _authState.value = AdvancedAuthState.Error(mapFirebaseErrorToKey(resource.message ?: "auth.error.registration_failed"))
                    }
                }
            }
        }
    }

    fun requestPasswordReset(email: String) {
        viewModelScope.launch {
            authUseCase.requestPasswordReset(email).collect { resource ->
                when (resource) {
                    is Resource.Loading -> _authState.value = AdvancedAuthState.Loading
                    is Resource.Success -> _authState.value = AdvancedAuthState.RecoverySent("auth.success.reset_sent")
                    is Resource.Error -> _authState.value = AdvancedAuthState.Error(mapFirebaseErrorToKey(resource.message ?: "auth.error.reset_failed"))
                }
            }
        }
    }

    fun resetPassword(token: String, newPassword: String) {
        viewModelScope.launch {
            authUseCase.resetPassword(token, newPassword).collect { resource ->
                when (resource) {
                    is Resource.Loading -> _authState.value = AdvancedAuthState.Loading
                    is Resource.Success -> _authState.value = AdvancedAuthState.Idle
                    is Resource.Error -> _authState.value = AdvancedAuthState.Error(mapFirebaseErrorToKey(resource.message ?: "auth.error.reset_failed"))
                }
            }
        }
    }

    private val _phoneAuthState = MutableStateFlow<PhoneAuthState>(PhoneAuthState.Idle)
    val phoneAuthState: StateFlow<PhoneAuthState> = _phoneAuthState.asStateFlow()

    fun sendOtp(activity: android.app.Activity, phone: String) {
        val formattedPhone = formatEthiopianPhone(phone)
        viewModelScope.launch {
            _phoneAuthState.value = PhoneAuthState.Loading
            val phoneAuthService = com.example.food.data.auth.FirebasePhoneAuthService(activity)
            phoneAuthService.sendVerificationCode(
                phoneNumber = formattedPhone,
                onCodeSent = { verificationId, token ->
                    _phoneAuthState.value = PhoneAuthState.CodeSent(verificationId, token)
                },
                onVerificationCompleted = { credential ->
                    verifyPhoneWithCredential(credential)
                },
                onVerificationFailed = { e ->
                    _phoneAuthState.value = PhoneAuthState.Error(mapFirebaseErrorToKey(e.localizedMessage ?: "auth.error.verification_failed"))
                }
            )
        }
    }

    fun resendOtp(activity: android.app.Activity, phone: String, token: com.google.firebase.auth.PhoneAuthProvider.ForceResendingToken) {
        val formattedPhone = formatEthiopianPhone(phone)
        viewModelScope.launch {
            _phoneAuthState.value = PhoneAuthState.Loading
            val phoneAuthService = com.example.food.data.auth.FirebasePhoneAuthService(activity)
            phoneAuthService.resendVerificationCode(
                phoneNumber = formattedPhone,
                token = token,
                onCodeSent = { verificationId, _ ->
                    _phoneAuthState.value = PhoneAuthState.CodeSent(verificationId, token)
                },
                onVerificationFailed = { e ->
                    _phoneAuthState.value = PhoneAuthState.Error(mapFirebaseErrorToKey(e.localizedMessage ?: "auth.error.verification_failed"))
                }
            )
        }
    }

    fun verifyOtp(verificationId: String, code: String, isLinking: Boolean = false) {
        val credential = com.google.firebase.auth.PhoneAuthProvider.getCredential(verificationId, code)
        if (isLinking) {
            linkPhoneWithCredential(credential)
        } else {
            verifyPhoneWithCredential(credential)
        }
    }

    private fun linkPhoneWithCredential(credential: com.google.firebase.auth.PhoneAuthCredential) {
        viewModelScope.launch {
            _phoneAuthState.value = PhoneAuthState.Loading
            authUseCase.linkPhoneToAccount(credential).collect { resource ->
                when (resource) {
                    is Resource.Loading -> _phoneAuthState.value = PhoneAuthState.Loading
                    is Resource.Success -> {
                        _phoneAuthState.value = PhoneAuthState.Verified
                        // Update UserViewModel if needed (usually happens via flow)
                    }
                    is Resource.Error -> {
                        _phoneAuthState.value = PhoneAuthState.Error(mapFirebaseErrorToKey(resource.message ?: "auth.error.verification_failed"))
                    }
                }
            }
        }
    }

    private fun verifyPhoneWithCredential(credential: com.google.firebase.auth.PhoneAuthCredential) {
        viewModelScope.launch {
            _phoneAuthState.value = PhoneAuthState.Loading
            authUseCase.loginWithPhone(credential).collect { resource ->
                when (resource) {
                    is Resource.Loading -> _phoneAuthState.value = PhoneAuthState.Loading
                    is Resource.Success -> {
                        _phoneAuthState.value = PhoneAuthState.Verified
                        FCMTokenManager().syncToken()
                        _authState.value = AdvancedAuthState.Success(resource.data!!.userId, resource.data.role)
                    }
                    is Resource.Error -> {
                        _phoneAuthState.value = PhoneAuthState.Error(mapFirebaseErrorToKey(resource.message ?: "auth.error.verification_failed"))
                    }
                }
            }
        }
    }

    private fun formatEthiopianPhone(phone: String): String {
        var p = phone.trim()
        if (p.startsWith("09")) {
            p = "+251" + p.substring(1)
        } else if (p.startsWith("251") && !p.startsWith("+")) {
            p = "+" + p
        } else if (!p.startsWith("+")) {
            // Assume 9xxxxxxxx
            p = "+251" + p
        }
        return p
    }

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            _authState.value = AdvancedAuthState.Loading
            try {
                val credentialManager = CredentialManager.create(context)
                
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId("11912048812-qstohuc1b0mmq3l5sb3bnd7s23r0eurf.apps.googleusercontent.com")
                    .setAutoSelectEnabled(true)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val result = credentialManager.getCredential(context, request)
                val credential = result.credential
                
                when (credential) {
                    is GoogleIdTokenCredential -> {
                        val googleIdToken = credential.idToken
                        val firebaseCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                        val authResult = FirebaseAuth.getInstance().signInWithCredential(firebaseCredential).await()
                        val user = authResult.user
                        if (user != null) {
                            FCMTokenManager().syncToken()
                            _authState.value = AdvancedAuthState.Success(user.uid, UserRole.CUSTOMER)
                        } else {
                            _authState.value = AdvancedAuthState.Error("auth.error.login_failed")
                        }
                    }
                    else -> {
                        // Sometimes it comes back as a CustomCredential with the Google ID Token type
                        try {
                            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                            val googleIdToken = googleIdTokenCredential.idToken
                            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                            val authResult = FirebaseAuth.getInstance().signInWithCredential(firebaseCredential).await()
                            val user = authResult.user
                            if (user != null) {
                                _authState.value = AdvancedAuthState.Success(user.uid, UserRole.CUSTOMER)
                            } else {
                                _authState.value = AdvancedAuthState.Error("auth.error.login_failed")
                            }
                        } catch (e: Exception) {
                            _authState.value = AdvancedAuthState.Error(mapFirebaseErrorToKey(e.localizedMessage ?: "auth.error.login_failed"))
                        }
                    }
                }
            } catch (e: Exception) {
                _authState.value = AdvancedAuthState.Error(mapFirebaseErrorToKey(e.localizedMessage ?: "auth.error.login_failed"))
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authUseCase.logout().collect { resource ->
                if (resource is Resource.Success) {
                    _authState.value = AdvancedAuthState.Idle
                }
            }
        }
    }

    fun logoutAllDevices(userId: String) {
        viewModelScope.launch {
            authUseCase.logoutAllDevices(userId).collect { resource ->
                if (resource is Resource.Success) {
                    _authState.value = AdvancedAuthState.Idle
                }
            }
        }
    }

    private fun isRateLimited(): Boolean {
        if (loginAttempts >= 5) {
            val waitTime = (System.currentTimeMillis() - lastAttemptTime) / 1000
            if (waitTime < 60) {
                _authState.value = AdvancedAuthState.Error("auth.error.too_many_requests")
                return true
            } else {
                loginAttempts = 0 // Reset after wait
            }
        }
        return false
    }

    fun resetState() {
        _authState.value = AdvancedAuthState.Idle
        clearValidationErrors()
    }

    /**
     * Maps Firebase error messages to translation keys.
     * Provides fallback for unknown errors.
     */
    private fun mapFirebaseErrorToKey(errorMessage: String): String {
        return when {
            errorMessage.contains("user not found", ignoreCase = true) ||
            errorMessage.contains("no user record", ignoreCase = true) -> "auth.error.user_not_found"
            
            errorMessage.contains("wrong password", ignoreCase = true) ||
            errorMessage.contains("invalid credentials", ignoreCase = true) ||
            errorMessage.contains("invalid-credential", ignoreCase = true) -> "auth.error.invalid_credentials"
            
            errorMessage.contains("email already", ignoreCase = true) ||
            errorMessage.contains("already in use", ignoreCase = true) -> "auth.error.email_already_exists"
            
            errorMessage.contains("weak password", ignoreCase = true) ||
            errorMessage.contains("password should be at least", ignoreCase = true) -> "auth.error.weak_password"
            
            errorMessage.contains("network", ignoreCase = true) ||
            errorMessage.contains("connection", ignoreCase = true) -> "auth.error.network_error"
            
            errorMessage.contains("too many", ignoreCase = true) ||
            errorMessage.contains("requests", ignoreCase = true) -> "auth.error.too_many_requests"
            
            errorMessage.contains("invalid verification", ignoreCase = true) ||
            errorMessage.contains("invalid code", ignoreCase = true) -> "auth.error.invalid_code"
            
            errorMessage.contains("expired", ignoreCase = true) -> "auth.error.code_expired"
            
            errorMessage.startsWith("auth.error.") -> errorMessage // Already a key
            errorMessage.startsWith("auth.") -> errorMessage // Already a key
            
            else -> "auth.error.unknown"
        }
    }
}
