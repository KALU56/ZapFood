package com.example.food.data.model

data class DeliveryApplicationForm(
    val studentId: String,
    val nationalId: String,
    val department: String,
    val phoneNumber: String
) {
    fun isValid(): Boolean =
        studentId.isNotBlank() &&
            nationalId.isNotBlank() &&
            department.isNotBlank() &&
            phoneNumber.isNotBlank()
}
