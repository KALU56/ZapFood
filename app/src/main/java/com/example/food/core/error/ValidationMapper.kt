package com.example.food.core.error

/**
 * ValidationMapper returns translation keys instead of hard-coded English strings.
 * The UI layer resolves these keys using the localization system (t() function).
 */
object ValidationMapper {
    fun getPasswordErrorMessage(password: String): String? {
        if (password.isBlank()) return "auth.validation.password_required"
        if (password.length < 6) return "auth.validation.password_short"
        return null
    }

    fun getEmailErrorMessage(email: String): String? {
        if (email.isBlank()) return "auth.validation.email_required"
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return "auth.validation.email_invalid"
        }
        return null
    }

    fun getDisplayNameErrorMessage(name: String): String? {
        if (name.isBlank()) return "auth.validation.name_required"
        if (name.length < 2) return "auth.validation.name_short"
        return null
    }

    fun getVendorLicenseErrorMessage(uriString: String?): String? {
        if (uriString.isNullOrBlank()) return "auth.validation.license_required"
        return null
    }

    fun getPhoneNumberErrorMessage(phone: String): String? {
        if (phone.isBlank()) return "auth.validation.phone_required"
        // Basic phone validation - adjust pattern as needed
        if (phone.length < 10) return "auth.validation.phone_invalid"
        return null
    }

    fun getPasswordMatchErrorMessage(password: String, confirmPassword: String): String? {
        if (password != confirmPassword) return "auth.validation.password_mismatch"
        return null
    }
}
