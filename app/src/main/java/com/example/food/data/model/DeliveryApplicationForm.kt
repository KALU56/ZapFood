package com.example.food.data.model

data class DeliveryApplicationForm(
    val studentId: String,
    val nationalId: String,
    val department: String,
    val phoneNumber: String,
    val deliveryGender: String = "MALE"
) {
    fun isValid(): Boolean =
        studentId.isNotBlank() &&
            nationalId.isNotBlank() &&
            department.isNotBlank() &&
            phoneNumber.isNotBlank() &&
            deliveryGender in listOf("MALE", "FEMALE")
}
