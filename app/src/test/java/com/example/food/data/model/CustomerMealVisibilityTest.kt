package com.example.food.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CustomerMealVisibilityTest {
    @Test
    fun `customer sees available meals only from open vendors`() {
        val openVendorMeal = Meal(id = "open-meal", vendorId = "open-vendor")
        val closedVendorMeal = Meal(id = "closed-meal", vendorId = "closed-vendor")
        val unavailableMeal = Meal(id = "unavailable-meal", vendorId = "open-vendor", isAvailable = false)

        val visibleMeals = filterMealsForOpenVendors(
            listOf(openVendorMeal, closedVendorMeal, unavailableMeal),
            setOf("open-vendor")
        )

        assertEquals(listOf(openVendorMeal), visibleMeals)
    }
}
