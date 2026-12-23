package com.example.food.data.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VendorOpenStatusTest {
    @Test
    fun `only approved active vendors are open to customers`() {
        assertTrue(Vendor(status = "approved", isActive = true).isOpenForCustomers())
        assertFalse(Vendor(status = "approved", isActive = false).isOpenForCustomers())
        assertFalse(Vendor(status = "pending", isActive = true).isOpenForCustomers())
    }
}
