package com.example.food.domain.usecase

import com.example.food.core.util.Resource
import com.example.food.core.util.Validator
import com.example.food.core.util.ValidationUtils
import com.example.food.data.model.User
import com.example.food.data.model.UserRole
import com.example.food.data.repository.AuthRepository
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AuthUseCase(
    private val authRepository: AuthRepository = AuthRepository()
) {
    suspend fun register(
        fullName: String,
        email: String,
        password: String,
        role: UserRole
    ): Flow<Resource<User>> = flow {
        emit(Resource.Loading())

        val sanitizedName = Validator.sanitizeInput(fullName)
        val sanitizedEmail = Validator.sanitizeInput(email)

        val nameError = ValidationUtils.validateFullName(sanitizedName)
        if (nameError != null) {
            emit(Resource.Error(nameError))
            return@flow
        }
        val emailError = ValidationUtils.validateEmail(sanitizedEmail)
        if (emailError != null) {
            emit(Resource.Error(emailError))
            return@flow
        }
        val passwordError = ValidationUtils.validatePassword(password)
        if (passwordError != null) {
            emit(Resource.Error(passwordError))
            return@flow
        }

        val id = UUID.randomUUID().toString()
        val newUser = User(
            id = id,
            userId = id,
            displayName = sanitizedName,
            email = sanitizedEmail,
            role = role
        )

        emit(authRepository.registerUser(newUser, password))
    }

    suspend fun login(email: String, password: String): Flow<Resource<User>> = flow {
        emit(Resource.Loading())

        val sanitizedEmail = Validator.sanitizeInput(email)
        if (sanitizedEmail.isEmpty() || password.isEmpty()) {
            emit(Resource.Error("Email and password are required"))
            return@flow
        }

        try {
            val authResult = FirebaseAuth.getInstance()
                .signInWithEmailAndPassword(sanitizedEmail, password)
                .await()
            val firebaseUid = authResult.user?.uid
                ?: run {
                    emit(Resource.Error("Login failed: no user returned"))
                    return@flow
                }

            val doc = FirebaseFirestore.getInstance()
                .collection("users")
                .document(firebaseUid)
                .get()
                .await()
            val user = doc.toObject(User::class.java)
                ?: run {
                    emit(Resource.Error("User profile not found"))
                    return@flow
                }

            if (!user.isActive) {
                emit(Resource.Error("Your account has been deactivated. Contact an administrator."))
                return@flow
            }

            emit(Resource.Success(user))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "Login failed"))
        }
    }

    fun isAuthorized(user: User?, requiredRole: UserRole): Boolean {
        if (user == null) return false
        return when (requiredRole) {
            UserRole.ADMIN -> user.role == UserRole.ADMIN
            UserRole.VENDOR -> user.role == UserRole.VENDOR || user.role == UserRole.ADMIN
            UserRole.CUSTOMER -> true
        }
    }

    fun canCreateMeal(user: User?): Boolean = isAuthorized(user, UserRole.VENDOR)
    fun canPlaceOrder(user: User?): Boolean = isAuthorized(user, UserRole.CUSTOMER)
    fun canApproveVendor(user: User?): Boolean = isAuthorized(user, UserRole.ADMIN)
    fun canManageSystem(user: User?): Boolean = isAuthorized(user, UserRole.ADMIN)

    suspend fun requestPasswordReset(email: String): Flow<Resource<String>> = flow {
        emit(Resource.Loading())
        val sanitizedEmail = Validator.sanitizeInput(email)
        val emailError = ValidationUtils.validateEmail(sanitizedEmail)
        if (emailError != null) {
            emit(Resource.Error(emailError))
            return@flow
        }

        try {
            FirebaseAuth.getInstance().sendPasswordResetEmail(sanitizedEmail).await()
            emit(Resource.Success("Password reset email sent to $sanitizedEmail"))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "Failed to send password reset email"))
        }
    }

    suspend fun changePassword(
        userId: String,
        oldPassword: String,
        newPassword: String
    ): Flow<Resource<Unit>> = flow {
        emit(Resource.Loading())
        val passwordError = ValidationUtils.validatePassword(newPassword)
        if (passwordError != null) {
            emit(Resource.Error(passwordError))
            return@flow
        }

        try {
            val firebaseUser = FirebaseAuth.getInstance().currentUser
                ?.takeIf { it.uid == userId }
                ?: run {
                    emit(Resource.Error("Session error: Please re-login"))
                    return@flow
                }
            val email = firebaseUser.email
                ?: run {
                    emit(Resource.Error("An email account is required to change the password"))
                    return@flow
                }

            val credential = EmailAuthProvider.getCredential(email, oldPassword)
            firebaseUser.reauthenticate(credential).await()
            firebaseUser.updatePassword(newPassword).await()
            emit(Resource.Success(Unit))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "Password change failed"))
        }
    }

    suspend fun logout(): Flow<Resource<Unit>> = flow {
        emit(Resource.Loading())
        FirebaseAuth.getInstance().signOut()
        emit(Resource.Success(Unit))
    }
}
