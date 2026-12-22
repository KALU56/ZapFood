package com.example.food.domain.util

import com.example.food.data.model.User
import com.example.food.data.model.Vendor

object VendorDataNormalizer {
    fun normalize(vendor: Vendor, user: User?): Vendor {
        return vendor.copy(
            businessName = if (vendor.businessName.isBlank()) {
                user?.displayName ?: "Unnamed Business"
            } else {
                vendor.businessName
            }
        )
    }
}
