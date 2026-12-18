package com.example.food.core.error

import com.example.food.core.util.ValidationUtils

object ValidationMapper {
    fun getPasswordErrorMessage(password: String): String? {
        return ValidationUtils.validatePassword(password)
    }

    fun getEmailErrorMessage(email: String): String? {
        return ValidationUtils.validateEmail(email)
    }

    fun getDisplayNameErrorMessage(name: String): String? {
        if (name.isBlank()) return "Please enter your full name."
        if (name.trim().length < 2) return "Name must be at least 2 characters long."
        return null
    }

    fun getVendorLicenseErrorMessage(uriString: String?): String? {
        if (uriString.isNullOrBlank()) return "Please upload your vendor license."
        return null
    }

    fun getGenericRequiredFieldError(fieldName: String): String {
        return "Please provide your $fieldName."
    }
}
